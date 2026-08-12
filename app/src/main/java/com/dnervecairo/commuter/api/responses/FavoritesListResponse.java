package com.dnervecairo.commuter.api.responses;

import com.google.gson.annotations.SerializedName;
import java.util.List;

/**
 * Response for GET /commuters/favorites.
 * Matches backend FavoritesListResponse schema.
 */
public class FavoritesListResponse {

    @SerializedName("success")
    private boolean success;

    @SerializedName("count")
    private int count;

    @SerializedName("favorites")
    private List<FavoriteRouteItem> favorites;

    public boolean isSuccess() { return success; }
    public int getCount() { return count; }
    public List<FavoriteRouteItem> getFavorites() { return favorites; }

    /**
     * Single favorite route item.
     * Matches backend FavoriteRouteResponse schema.
     */
    public static class FavoriteRouteItem {

        @SerializedName("route_id")
        private int routeId;

        @SerializedName("route_name")
        private String routeName;

        @SerializedName("origin")
        private String origin;

        @SerializedName("destination")
        private String destination;

        @SerializedName("estimated_fare")
        private double estimatedFare;

        @SerializedName("avg_duration_minutes")
        private int avgDurationMinutes;

        @SerializedName("total_stops")
        private int totalStops;

        @SerializedName("is_active")
        private boolean isActive;

        @SerializedName("added_at")
        private String addedAt;

        public int getRouteId() { return routeId; }
        public String getRouteName() { return routeName != null ? routeName : ""; }
        public String getOrigin() { return origin != null ? origin : ""; }
        public String getDestination() { return destination != null ? destination : ""; }
        public String getRouteDescription() { return getOrigin() + " \u2192 " + getDestination(); }
        public double getEstimatedFare() { return estimatedFare; }
        public String getFormattedFare() { return String.format("%.0f EGP", estimatedFare); }
        public int getAvgDurationMinutes() { return avgDurationMinutes; }
        public int getTotalStops() { return totalStops; }
        public boolean isActive() { return isActive; }
        public String getAddedAt() { return addedAt; }
    }
}
