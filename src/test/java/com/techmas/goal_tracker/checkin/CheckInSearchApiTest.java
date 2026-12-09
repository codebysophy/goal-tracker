package com.techmas.goal_tracker.checkin;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.Embedding;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Search tests with a FAKE embedding model and an in-memory vector store.
// Nothing here calls OCI or needs Oracle: fast, free, and the same every time.
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CheckInSearchApiTest {

    // The fake model turns text into 2 numbers instead of 1024:
    //   [how tired it sounds, how good it sounds]
    // It only knows a few words, but that's enough to test the plumbing.
    static class FakeEmbeddingModel implements EmbeddingModel {

        @Override
        public EmbeddingResponse call(EmbeddingRequest request) {
            List<Embedding> embeddings = new ArrayList<>();
            for (String text : request.getInstructions()) {
                embeddings.add(new Embedding(vector(text), embeddings.size()));
            }
            return new EmbeddingResponse(embeddings);
        }

        @Override
        public float[] embed(Document document) {
            return vector(document.getText());
        }

        private static float[] vector(String text) {
            String t = text.toLowerCase();
            boolean tired = t.contains("tired") || t.contains("exhausted") || t.contains("burnt");
            return tired ? new float[] {1f, 0.1f} : new float[] {0.1f, 1f};
        }
    }

    // In place of Oracle: Spring AI's SimpleVectorStore, which keeps vectors in memory.
    // It's a VectorStore too, so CheckInSearch can't tell the difference.
    @TestConfiguration
    static class FakeSearch {
        @Bean
        VectorStore vectorStore() {
            return SimpleVectorStore.builder(new FakeEmbeddingModel()).build();
        }
    }

    @Autowired
    MockMvc mvc;

    @Test
    @DisplayName("a feeling finds the note that matches it, closest first")
    void closestFirst() throws Exception {
        String goal = createGoal();
        checkIn(goal, "2026-11-02", "Great week, ran three times");
        checkIn(goal, "2026-11-09", "Exhausted, skipped two runs");

        // "burnt out" isn't in either note, but the tired one is closest.
        mvc.perform(get(goal + "/check-ins/search").param("q", "burnt out"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].checkIn.note").value("Exhausted, skipped two runs"))
                .andExpect(jsonPath("$[0].score").value(1.0));
    }

    @Test
    @DisplayName("search only returns check-ins from the goal you asked about")
    void onlyThisGoal() throws Exception {
        String running = createGoal();
        String reading = createGoal();
        checkIn(running, "2026-11-02", "So tired this week");
        checkIn(reading, "2026-11-02", "Too tired to read");

        mvc.perform(get(running + "/check-ins/search").param("q", "tired"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].checkIn.note").value("So tired this week"));
    }

    @Test
    @DisplayName("reindex twice → no copies")
    void reindexTwice() throws Exception {
        String goal = createGoal();
        checkIn(goal, "2026-11-02", "Exhausted");
        checkIn(goal, "2026-11-09", null);                                   // no note: nothing to embed

        mvc.perform(post(goal + "/check-ins/reindex"))
                .andExpect(jsonPath("$.indexed").value(1));
        mvc.perform(post(goal + "/check-ins/reindex"))
                .andExpect(jsonPath("$.indexed").value(1));

        // Embedded on save, then reindexed twice, and still only one result.
        mvc.perform(get(goal + "/check-ins/search").param("q", "tired"))
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    @DisplayName("empty query → 400")
    void emptyQuery() throws Exception {
        String goal = createGoal();
        mvc.perform(get(goal + "/check-ins/search").param("q", "  "))
                .andExpect(status().isBadRequest());                         // 400
    }

    // Creates a goal and returns its address, like /api/goals/1.
    private String createGoal() throws Exception {
        return mvc.perform(post("/api/goals")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "title": "Run a half marathon" }
                                """))
                .andReturn().getResponse().getHeader("Location");
    }

    // Checks in for the week of that date, with that note (or none).
    private void checkIn(String goal, String date, String note) throws Exception {
        String noteJson = note == null ? "null" : "\"" + note + "\"";
        mvc.perform(post(goal + "/check-ins")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "onTrack": true, "note": %s, "date": "%s" }
                                """.formatted(noteJson, date)))
                .andExpect(status().isCreated());
    }
}
