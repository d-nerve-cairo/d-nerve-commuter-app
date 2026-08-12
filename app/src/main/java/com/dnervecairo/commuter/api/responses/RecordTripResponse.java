package com.dnervecairo.commuter.api.responses;

import com.google.gson.annotations.SerializedName;

/**
 * Response from POST /commuters/trips/record
 */
public class RecordTripResponse {

    @SerializedName("success")
    private boolean success;

    @SerializedName("message")
    private String message;

    @SerializedName("trip_history_id")
    private int tripHistoryId;

    public boolean isSuccess() { return success; }
    public String getMessage() { return message; }
    public int getTripHistoryId() { return tripHistoryId; }
}
