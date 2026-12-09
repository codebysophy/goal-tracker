package com.techmas.goal_tracker.checkin;

import com.techmas.goal_tracker.goal.Goal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;

// Search check-in notes by meaning.
// Every note is stored in the vector store as a Document: the note's text,
// its embedding (the numbers), and a few labels (metadata) saying which check-in it is.
@Service
public class CheckInSearch {

    private static final Logger log = LoggerFactory.getLogger(CheckInSearch.class);

    // How many results a search sends back, at most.
    private static final int TOP_K = 5;

    // Same idea as the ChatModel in AskController: "a VectorStore, IF there is one".
    // There's only one when BOTH the oracle and ai profiles are on.
    private final ObjectProvider<VectorStore> vectorStore;

    public CheckInSearch(ObjectProvider<VectorStore> vectorStore) {
        this.vectorStore = vectorStore;
    }

    // Embed one check-in's note and store it. Does nothing if search is off
    // or the check-in has no note.
    // If OCI fails, we log it and carry on: the check-in itself is already saved.
    public void add(CheckIn checkIn) {
        VectorStore store = vectorStore.getIfAvailable();
        if (store == null || checkIn.getNote() == null || checkIn.getNote().isBlank()) {
            return;
        }
        try {
            store.add(List.of(toDocument(checkIn)));
        } catch (RuntimeException e) {
            log.warn("Couldn't embed check-in {}: {}", checkIn.getId(), e.getMessage());
        }
    }

    // Embed many check-ins at once (for the backfill). Returns how many were stored.
    public int addAll(List<CheckIn> checkIns) {
        List<Document> documents = checkIns.stream()
                .filter(c -> c.getNote() != null && !c.getNote().isBlank())
                .map(CheckInSearch::toDocument)
                .toList();
        if (!documents.isEmpty()) {
            store().add(documents);
        }
        return documents.size();
    }

    // The notes closest in meaning to the query, closest first, for ONE goal only.
    public List<Document> search(Goal goal, String query) {
        return store().similaritySearch(SearchRequest.builder()
                .query(query)
                .topK(TOP_K)
                // Only this goal's notes. Spring AI turns this into a WHERE on the metadata.
                .filterExpression("goalId == " + goal.getId())
                .build());
    }

    // Forget every note of a goal (when the goal is deleted).
    public void removeGoal(Goal goal) {
        VectorStore store = vectorStore.getIfAvailable();
        if (store != null) {
            store.delete("goalId == " + goal.getId());
        }
    }

    // Which check-in a search result is about, read back from its labels.
    // Oracle hands the label back as its own JSON type, not a Java number,
    // so we read it as text ("7") and turn that into a number.
    public static Long checkInId(Document document) {
        return Long.parseLong(document.getMetadata().get("checkInId").toString());
    }

    // The vector store, or 503 if search is switched off.
    private VectorStore store() {
        VectorStore store = vectorStore.getIfAvailable();
        if (store == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Search is switched off: run with the oracle and ai profiles");
        }
        return store;
    }

    // One check-in → one Document: the note, plus labels saying which goal and check-in it is.
    // The ids are stored as int, not Long: Oracle's vector store only keeps text, int,
    // decimals and true/false in its labels, and silently drops anything else.
    private static Document toDocument(CheckIn checkIn) {
        return new Document(documentId(checkIn), checkIn.getNote(), Map.of(
                "goalId", Math.toIntExact(checkIn.getGoalId()),
                "checkInId", Math.toIntExact(checkIn.getId()),
                "weekOf", checkIn.getWeekOf().toString()));
    }

    // The same check-in always gets the same document id. So embedding it twice
    // (say, running the backfill again) replaces the old row instead of adding a copy.
    private static String documentId(CheckIn checkIn) {
        return UUID.nameUUIDFromBytes(("check-in-" + checkIn.getId()).getBytes(StandardCharsets.UTF_8)).toString();
    }
}
