package com.techmas.goal_tracker.checkin;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Without a vector store (the normal test setup), search is off.
// Check-ins still work; only search answers 503.
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CheckInSearchOffTest {

    @Autowired
    MockMvc mvc;

    @Test
    @DisplayName("search switched off → check-ins still save, search answers 503")
    void searchOff() throws Exception {
        String goal = mvc.perform(post("/api/goals")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "title": "Run a half marathon" }
                                """))
                .andReturn().getResponse().getHeader("Location");

        mvc.perform(post(goal + "/check-ins")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "onTrack": false, "note": "Exhausted" }
                                """))
                .andExpect(status().isCreated());                                // 201, as before

        mvc.perform(get(goal + "/check-ins/search").param("q", "tired"))
                .andExpect(status().isServiceUnavailable())                      // 503
                .andExpect(jsonPath("$.detail").value("Search is switched off: run with the oracle and ai profiles"));
    }
}
