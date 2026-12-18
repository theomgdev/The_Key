package com.cahitkarahan.thekey.ai;

/** One chat turn. Role is "system", "user" or "assistant". Immutable. */
public final class AiMessage {
    public static final String SYSTEM = "system", USER = "user", ASSISTANT = "assistant";

    public final String role, text;

    public AiMessage(String role, String text) {
        this.role = role == null ? USER : role;
        this.text = text == null ? "" : text;
    }
}
