package com.dnervecairo.commuter.api.requests;

import com.google.gson.annotations.SerializedName;

/**
 * Request body for POST /commuters/trips/history/{id}/rate
 */
public class RateTripRequest {

    @SerializedName("rating")
    private int rating;

    @SerializedName("comment")
    private String comment;

    public RateTripRequest() {}

    public RateTripRequest(int rating, String comment) {
        this.rating = rating;
        this.comment = comment;
    }

    public int getRating() { return rating; }
    public void setRating(int rating) { this.rating = rating; }
    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }
}
