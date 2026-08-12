package com.dnervecairo.commuter.api.responses;

import com.google.gson.annotations.SerializedName;
import java.util.List;

/**
 * Response from GET /commuters/trips/history
 */
public class TripHistoryResponse {

    @SerializedName("success")
    private boolean success;

    @SerializedName("trips")
    private List<TripHistoryItem> trips;

    @SerializedName("total")
    private int total;

    @SerializedName("page")
    private int page;

    public boolean isSuccess() { return success; }
    public List<TripHistoryItem> getTrips() { return trips; }
    public int getTotal() { return total; }
    public int getPage() { return page; }

    public static class TripHistoryItem {
        @SerializedName("id")
        private int id;

        @SerializedName("route_name")
        private String routeName;

        @SerializedName("origin_name")
        private String originName;

        @SerializedName("destination_name")
        private String destinationName;

        @SerializedName("driver_name")
        private String driverName;

        @SerializedName("boarding_stop")
        private String boardingStop;

        @SerializedName("alighting_stop")
        private String alightingStop;

        @SerializedName("boarded_at")
        private String boardedAt;

        @SerializedName("alighted_at")
        private String alightedAt;

        @SerializedName("fare_paid")
        private Double farePaid;

        @SerializedName("rating_given")
        private Integer ratingGiven;

        @SerializedName("status")
        private String status;

        @SerializedName("created_at")
        private String createdAt;

        public int getId() { return id; }
        public String getRouteName() { return routeName; }
        public String getOriginName() { return originName != null ? originName : ""; }
        public String getDestinationName() { return destinationName != null ? destinationName : ""; }
        public String getDriverName() { return driverName != null ? driverName : "Unknown"; }
        public String getBoardingStop() { return boardingStop; }
        public String getAlightingStop() { return alightingStop; }
        public String getBoardedAt() { return boardedAt; }
        public String getAlightedAt() { return alightedAt; }
        public Double getFarePaid() { return farePaid; }
        public Integer getRatingGiven() { return ratingGiven; }
        public String getStatus() { return status != null ? status : "completed"; }
        public String getCreatedAt() { return createdAt; }

        public String getDisplayRoute() {
            return getOriginName() + " → " + getDestinationName();
        }

        public String getDisplayDate() {
            if (createdAt == null) return "";
            // Return date portion only
            return createdAt.length() >= 10 ? createdAt.substring(0, 10) : createdAt;
        }

        public String getDisplayFare() {
            if (farePaid == null || farePaid <= 0) return "";
            return String.format("%.0f EGP", farePaid);
        }

        public boolean isRated() {
            return ratingGiven != null && ratingGiven > 0;
        }
    }
}
