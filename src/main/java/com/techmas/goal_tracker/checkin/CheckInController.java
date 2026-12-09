package com.techmas.goal_tracker.checkin;

import com.techmas.goal_tracker.goal.Goal;
import com.techmas.goal_tracker.goal.GoalController;
import com.techmas.goal_tracker.goal.GoalRepository;
import com.techmas.goal_tracker.progress.StreakCalculator;
import jakarta.validation.Valid;
import org.springframework.ai.document.Document;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

// The API for check-ins.
//   GET  /api/goals/{goalId}/check-ins  → this goal's check-ins, newest first
//   POST /api/goals/{goalId}/check-ins  → check in for this week (409 if you already did)
//   GET  /api/goals/{goalId}/check-ins/search?q=...  → check-ins whose notes are closest in meaning
//   POST /api/goals/{goalId}/check-ins/reindex       → embed every note this goal already has

// {goalId} in the address is a blank that gets filled in by each request:
// /api/goals/1/check-ins, /api/goals/2/check-ins, and so on.
@RestController
@RequestMapping("/api/goals/{goalId}/check-ins")
public class CheckInController {

    // It needs both repositories: goals to check the goal exists,
    // check-ins to save and load. Spring passes them in, like in GoalController.
    private final GoalRepository goals;
    private final CheckInRepository checkIns;
    private final CheckInSearch search;

    public CheckInController(GoalRepository goals, CheckInRepository checkIns, CheckInSearch search) {
        this.goals = goals;
        this.checkIns = checkIns;
        this.search = search;
    }

    // One search result: how close it is (1 = same meaning), and the check-in.
    record Match(double score, CheckIn checkIn) {}

    // GET → one goal's check-ins, newest week first. 404 if there's no such goal.
    @GetMapping
    public List<CheckIn> list(@PathVariable Long goalId) {
        return checkIns.findByGoalOrderByWeekOfDesc(findGoal(goalId));
    }

    // POST → check in. Status 201, or 400 / 404 / 409 if something is wrong.
    // @ResponseStatus sets the code for when it works: 201 Created.
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CheckIn create(@PathVariable Long goalId, @Valid @RequestBody NewCheckIn request) {
        // 1. Make sure the goal exists (404 if not).
        Goal goal = findGoal(goalId);

        // 2. Which day is this check-in for? The date they sent, or today if they sent none.
        LocalDate day = request.date() != null ? request.date() : LocalDate.now();

        // 3. Turn that day into its week's Monday. A Wednesday becomes the
        //    Monday before it; a Monday stays as it is.
        //    TemporalAdjusters comes with Java: ready-made ways to move a date
        //    to a nearby one. previousOrSame(MONDAY) is "the most recent Monday,
        //    or this day if it already is one". with(...) applies it and hands
        //    back a new date, so we don't do the calendar math ourselves.
        LocalDate weekOf = StreakCalculator.mondayOf(day);

        // 4. Already checked in for that week? Answer 409 Conflict.
        if (checkIns.existsByGoalAndWeekOf(goal, weekOf)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Already checked in for the week of " + weekOf);
        }

        // 5. Save it.
        CheckIn saved = checkIns.save(new CheckIn(goal, weekOf, request.onTrack(), request.note()));

        // 6. Embed the note so search can find it. If that fails, the check-in is still saved.
        search.add(saved);

        // 7. Send back the stored check-in.
        return saved;
    }

    // GET .../search?q=burnt out → up to 5 check-ins, closest in meaning first.
    // 400 if q is empty, 404 if no such goal, 503 if search is switched off.
    @GetMapping("/search")
    public List<Match> search(@PathVariable Long goalId, @RequestParam String q) {
        // 1. An empty query is our mistake to catch: 400.
        if (q.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "q can't be empty");
        }

        // 2. Make sure the goal exists (404 if not).
        Goal goal = findGoal(goalId);

        // 3. Ask the vector store for the closest notes. Each one carries its check-in's id.
        List<Document> documents = search.search(goal, q);

        // 4. Load those check-ins from the database, in one go, by id.
        List<Long> ids = documents.stream().map(CheckInSearch::checkInId).toList();
        Map<Long, CheckIn> byId = checkIns.findAllById(ids).stream()
                .collect(Collectors.toMap(CheckIn::getId, Function.identity()));

        // 5. Pair each check-in with its score, keeping the closest-first order.
        //    Skip any check-in that no longer exists.
        return documents.stream()
                .filter(d -> byId.containsKey(CheckInSearch.checkInId(d)))
                .map(d -> new Match(
                        Math.round(d.getScore() * 100) / 100.0,     // 0.7134... → 0.71
                        byId.get(CheckInSearch.checkInId(d))))
                .toList();
    }

    // POST .../reindex → embed every note this goal already has. Safe to run twice.
    @PostMapping("/reindex")
    public Map<String, Integer> reindex(@PathVariable Long goalId) {
        Goal goal = findGoal(goalId);
        int count = search.addAll(checkIns.findByGoalOrderByWeekOfDesc(goal));
        return Map.of("indexed", count);
    }

    // Used by every method: load the goal, or answer 404 with the same
    // message GoalController uses.
    private Goal findGoal(Long goalId) {
        return goals.findById(goalId).orElseThrow(() -> GoalController.notFound(goalId));
    }
}
