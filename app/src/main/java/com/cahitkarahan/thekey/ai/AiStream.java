package com.cahitkarahan.thekey.ai;

/** Receives streamed text pieces. Called on the thread that called {@link AiClient#chat}. */
public interface AiStream {
    void onDelta(String chunk);
}
