package com.techmas.goal_tracker.ai;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Tests run without the ai profile (AI is off in src/test/resources/application.yaml),
// so these check what happens when there's no model. They never call OCI.
@SpringBootTest
@AutoConfigureMockMvc
class AskApiTest {

    @Autowired
    MockMvc mvc;

    @Test
    @DisplayName("AI switched off → 503 that says how to turn it on")
    void aiOff() throws Exception {
        mvc.perform(get("/api/ai/ask").param("q", "Give me one tip"))
                .andExpect(status().isServiceUnavailable())                                       // 503
                .andExpect(jsonPath("$.detail").value("AI is switched off: run with the ai profile"));
    }

    @Test
    @DisplayName("empty question → 400")
    void emptyQuestion() throws Exception {
        mvc.perform(get("/api/ai/ask").param("q", "  "))
                .andExpect(status().isBadRequest());                                              // 400
    }
}
