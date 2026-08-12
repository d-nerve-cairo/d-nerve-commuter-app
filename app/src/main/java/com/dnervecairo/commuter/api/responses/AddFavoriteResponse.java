package com.dnervecairo.commuter.api.responses;

import com.google.gson.annotations.SerializedName;

/**
 * Response for POST /commuters/favorites.
 * Matches backend AddFavoriteResponse schema.
 */
public class AddFavoriteResponse {

    @SerializedName("success")
    private boolean success;

    @SerializedName("message")
    private String message;

    @SerializedName("route_id")
    private int routeId;

    @SerializedName("favorites_count")
    private int favoritesCount;

    public boolean isSuccess() { return success; }
    public String getMessage() { return message; }
    public int getRouteId() { return routeId; }
    public int getFavoritesCount() { return favoritesCount; }
}
