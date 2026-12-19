package com.cahitkarahan.thekey.ai;

/**
 * A failed AI request. {@link #httpCode} is the HTTP status, or one of the negative
 * constants below for failures that never got an HTTP answer. {@link #getMessage()} is a
 * short human-friendly English sentence, followed by the provider's own (truncated) error
 * text when there was one; that text alone is in {@link #detail}. The API key is never
 * part of either.
 */
public final class AiException extends Exception {
    public static final int NETWORK = 0, CANCELLED = -1, BAD_RESPONSE = -2, NO_KEY = -3,
            TIMEOUT = -4, NO_MODEL = -5, BLOCKED = -6, BAD_URL = -7, CUT_OFF = -8;

    private static final long serialVersionUID = 1L;

    public final int httpCode;
    /** Provider's own error text (may be null). */
    public final String detail;

    public AiException(int httpCode, String headline, String detail) {
        super(detail == null || detail.length() == 0 ? headline : headline + ": " + detail);
        this.httpCode = httpCode;
        this.detail = detail;
    }

    /** Builds an exception for an HTTP error status with the friendly headline for it. */
    public static AiException http(int code, String detail) {
        return new AiException(code, headline(code), detail);
    }

    /** Friendly English headline for a code (HTTP status or one of the constants). */
    public static String headline(int code) {
        switch (code) {
            case NETWORK: return "No connection";
            case CANCELLED: return "Cancelled";
            case BAD_RESPONSE: return "Unexpected answer from the AI service";
            case NO_KEY: return "Add an API key first";
            case TIMEOUT: case 408: case 504: return "The AI service took too long to answer";
            case NO_MODEL: return "Choose a model first";
            case BLOCKED: return "The AI service refused to answer (safety filter)";
            case BAD_URL: return "Invalid server address";
            case CUT_OFF: return "The answer was cut off";
            case 400: case 422: return "The request was rejected (check the model name and settings)";
            case 401: return "The API key was rejected";
            case 402: return "Out of credit";
            case 403: return "Access denied (check the key and your plan)";
            case 404: return "Not found (check the address and the model name)";
            case 413: return "The request is too large";
            case 429: return "Rate limited or out of credit";
            case 529: return "The AI service is overloaded, try again soon";
            default: return code >= 500 ? "The AI service is having trouble, try again later"
                    : "Request failed (HTTP " + code + ")";
        }
    }
}
