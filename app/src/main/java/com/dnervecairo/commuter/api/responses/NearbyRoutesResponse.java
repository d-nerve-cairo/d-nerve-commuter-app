package com.dnervecairo.commuter.api.responses;

import com.google.gson.annotations.SerializedName;
import java.util.List;

/**
 * Response for GET /routes/nearby.
 * Backend returns wrapped object: {"routes": [...], "total": N, "location": {...}, "radius_km": N}
 */
public class NearbyRoutesResponse {

    @SerializedName("routes")
    private List<NearbyRouteItem> routes;

    @SerializedName("total")
    private int total;

    @SerializedName("radius_km")
    private double radiusKm;

    public List<NearbyRouteItem> getRoutes() { return routes; }
    public int getTotal() { return total; }
    public double getRadiusKm() { return radiusKm; }

    /**
     * Single route item from /routes/nearby.
     * Matches backend route_to_response() output.
     */
    public static class NearbyRouteItem {
        @SerializedName("route_id")
        private String routeId;

        @SerializedName("start_name")
        private String startName;

        @SerializedName("end_name")
        private String endName;

        @SerializedName("estimated_duration")
        private int estimatedDuration;

        @SerializedName("popularity")
        private int popularity;

        @SerializedName("distance_km")
        private double distanceKm;

        @SerializedName("fare_egp")
        private Double fareEgp;

        @SerializedName("origin_lat")
        private Double originLat;

        @SerializedName("origin_lon")
        private Double originLon;

        @SerializedName("dest_lat")
        private Double destLat;

        @SerializedName("dest_lon")
        private Double destLon;

        @SerializedName("distance_from_user_km")
        private Double distanceFromUserKm;

        public String getRouteId() { return routeId; }
        public String getStartName() { return startName != null ? startName : ""; }
        public String getEndName() { return endName != null ? endName : ""; }
        public int getEstimatedDuration() { return estimatedDuration; }
        public int getPopularity() { return popularity; }
        public double getDistanceKm() { return distanceKm; }
        public Double getFareEgp() { return fareEgp; }
        public Double getOriginLat() { return originLat; }
        public Double getOriginLon() { return originLon; }
        public Double getDestLat() { return destLat; }
        public Double getDestLon() { return destLon; }
        public Double getDistanceFromUserKm() { return distanceFromUserKm; }
    }
}
