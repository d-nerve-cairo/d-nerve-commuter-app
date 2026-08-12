package com.dnervecairo.commuter.api.responses;

import com.google.gson.annotations.SerializedName;

/**
 * Response from POST /commuters/trips/history/{id}/rate
 */
public class RateTripResponse {

    @SerializedName("success")
    private boolean success;

    @SerializedName("message")
    private String message;

    public boolean isSuccess() { return success; }
    public String getMessage() { return message; }
}
