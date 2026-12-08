package com.techmas.goal_tracker.ai;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

//   GET /api/ai/ask?q=... → sends your question to the AI model and returns its answer
@RestController
public class AskController {

    // What we send back: the question, and the model's answer.
    record Answer(String question, String answer) {}

    // ObjectProvider<ChatModel> means "a ChatModel, IF there is one".
    // Without the ai profile there's no ChatModel, and asking for a plain
    // ChatModel here would stop the whole app from starting.
    private final ObjectProvider<ChatModel> chatModel;

    public AskController(ObjectProvider<ChatModel> chatModel) {
        this.chatModel = chatModel;
    }

    @GetMapping("/api/ai/ask")
    public Answer ask(@RequestParam String q) {
        // 1. An empty question is our mistake to catch, not the model's: 400.
        if (q.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "q can't be empty");
        }

        // 2. No ChatModel → AI is switched off: 503 Service Unavailable.
        ChatModel model = chatModel.getIfAvailable();
        if (model == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "AI is switched off: run with the ai profile");
        }

        // 3. Wrap the model in a ChatClient, send the question, and take the text that comes back.
        String answer = ChatClient.create(model)
                .prompt()
                .user(q)
                .call()
                .content();

        return new Answer(q, answer);
    }
}
