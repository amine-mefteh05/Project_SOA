package com.parksmart.ui.service;

import com.parksmart.ui.model.AssistantReply;

import java.util.Map;

/** Assistant intelligent (REST /assistant). */
public final class AssistantApi {

    private AssistantApi() {
    }

    public static AssistantReply ask(String message) {
        return ApiClient.get().post("/assistant/ask", Map.of("message", message), AssistantReply.class);
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> status() {
        return ApiClient.get().get("/assistant/status", Map.class);
    }
}
