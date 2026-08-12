package com.dnervecairo.commuter.api.responses;

import com.google.gson.annotations.SerializedName;

/**
 * Response for DELETE /commuters/favorites/{route_id}.
 * Matches backend RemoveFavoriteResponse schema.
 */
public class RemoveFavoriteResponse {

    @SerializedName("success")
    private boolean success;

    @SerializedName("message")
    private String message;

    @SerializedName("favorites_count")
    private int favoritesCount;

    public boolean isSuccess() { return success; }
    public String getMessage() { return message; }
    public int getFavoritesCount() { return favoritesCount; }
}
