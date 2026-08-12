package com.dnervecairo.commuter.api.responses;

import com.google.gson.annotations.SerializedName;

/**
 * ETA response from GET /commuter/route-eta.
 *
 * Backend returns:
 * {
 *   "route_id": "route_012",
 *   "route_name": "Tahrir Square - Maadi",
 *   "walk_distance_km": 1.5,
 *   "walk_time_minutes": 18.0,
 *   "route_duration_minutes": 17,
 *   "total_eta_minutes": 35.0,
 *   "fare_egp": 8.0,
 *   "confidence": "medium"
 * }
 */
public class EtaResponse {

    @SerializedName("route_id")
    private String routeId;

    @SerializedName("route_name")
    private String routeName;

    @SerializedName("walk_distance_km")
    private double walkDistanceKm;

    @SerializedName("walk_time_minutes")
    private double walkTimeMinutes;

    @SerializedName("route_duration_minutes")
    private double routeDurationMinutes;

    @SerializedName("total_eta_minutes")
    private double totalEtaMinutes;

    @SerializedName("fare_egp")
    private double fareEgp;

    @SerializedName("confidence")
    private String confidence;

    // ============ Getters ============

    public String getRouteId() { return routeId; }
    public String getRouteName() { return routeName; }
    public double getWalkDistanceKm() { return walkDistanceKm; }
    public double getWalkTimeMinutes() { return walkTimeMinutes; }
    public double getRouteDurationMinutes() { return routeDurationMinutes; }
    public double getTotalEtaMinutes() { return totalEtaMinutes; }
    public double getFareEgp() { return fareEgp; }
    public String getConfidenceRaw() { return confidence; }

    // ============ Display Helpers (used by RouteDetailsFragment) ============

    /**
     * Total ETA as integer for display.
     * Includes walk time + route duration.
     */
    public int getEtaMinutes() {
        return (int) Math.round(totalEtaMinutes);
    }

    /**
     * Short ETA string for the big number display.
     */
    public String getFormattedEtaShort() {
        int mins = getEtaMinutes();
        if (mins <= 0) return "<1";
        return String.valueOf(mins);
    }

    /**
     * Full formatted ETA string.
     */
    public String getFormattedEta() {
        int mins = getEtaMinutes();
        if (mins <= 0) return "< 1 min";
        if (mins < 60) return mins + " min";
        int hours = mins / 60;
        int rem = mins % 60;
        if (rem == 0) return hours + " hr";
        return hours + "h " + rem + "m";
    }

    /**
     * Walking time formatted.
     */
    public String getFormattedWalkTime() {
        int mins = (int) Math.round(walkTimeMinutes);
        if (mins <= 0) return "< 1 min walk";
        return mins + " min walk";
    }

    /**
     * Walking distance formatted.
     */
    public String getFormattedWalkDistance() {
        if (walkDistanceKm < 0.1) return "nearby";
        return String.format("%.1f km", walkDistanceKm);
    }

    /**
     * Confidence as float for comparison (0.0 to 1.0).
     * Maps "high" → 0.9, "medium" → 0.7, "low" → 0.4
     */
    public float getConfidence() {
        if (confidence == null) return 0;
        switch (confidence.toLowerCase()) {
            case "high": return 0.9f;
            case "medium": return 0.7f;
            case "low": return 0.4f;
            default: return 0.5f;
        }
    }

    /**
     * Confidence level as display string.
     */
    public String getConfidenceLevel() {
        if (confidence == null) return "Unknown";
        switch (confidence.toLowerCase()) {
            case "high": return "High confidence";
            case "medium": return "Medium confidence";
            case "low": return "Low confidence";
            default: return confidence;
        }
    }

    /**
     * Traffic display based on walk time / route duration ratio.
     * Since this endpoint doesn't return traffic data directly,
     * we infer from the ETA vs expected duration.
     */
    public String getTrafficDisplay() {
        if (routeDurationMinutes <= 0) return null;
        // No direct traffic data from this endpoint
        return null;
    }

    /**
     * Traffic color — not available from this endpoint.
     */
    public int getTrafficColor() {
        return android.graphics.Color.parseColor("#FF9800"); // Orange default
    }

    /**
     * This endpoint doesn't provide live status.
     */
    public boolean isLive() {
        return false;
    }

    // ============ Setters ============

    public void setRouteId(String routeId) { this.routeId = routeId; }
    public void setRouteName(String routeName) { this.routeName = routeName; }
    public void setWalkDistanceKm(double walkDistanceKm) { this.walkDistanceKm = walkDistanceKm; }
    public void setWalkTimeMinutes(double walkTimeMinutes) { this.walkTimeMinutes = walkTimeMinutes; }
    public void setRouteDurationMinutes(double routeDurationMinutes) { this.routeDurationMinutes = routeDurationMinutes; }
    public void setTotalEtaMinutes(double totalEtaMinutes) { this.totalEtaMinutes = totalEtaMinutes; }
    public void setFareEgp(double fareEgp) { this.fareEgp = fareEgp; }
    public void setConfidence(String confidence) { this.confidence = confidence; }

    @Override
    public String toString() {
        return "EtaResponse{" +
                "routeId='" + routeId + '\'' +
                ", totalEta=" + totalEtaMinutes +
                ", walkTime=" + walkTimeMinutes +
                ", routeDuration=" + routeDurationMinutes +
                ", confidence='" + confidence + '\'' +
                '}';
    }
}
