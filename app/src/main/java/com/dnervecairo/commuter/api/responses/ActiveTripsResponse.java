package com.dnervecairo.commuter.api.responses;

import com.google.gson.annotations.SerializedName;
import com.dnervecairo.commuter.utils.Constants;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Response for GET /trips/active
 * Returns currently active drivers on routes.
 */
public class ActiveTripsResponse {

    @SerializedName("active_trips")
    private List<ActiveTrip> activeTrips;

    @SerializedName("total")
    private int total;

    @SerializedName("as_of")
    private String asOf;

    public List<ActiveTrip> getActiveTrips() { return activeTrips; }
    public int getTotal() { return total; }
    public String getAsOf() { return asOf; }

    /**
     * Single active trip — a driver currently on a route.
     */
    public static class ActiveTrip {
        @SerializedName("trip_id")
        private String tripId;

        @SerializedName("driver_id")
        private String driverId;

        @SerializedName("driver_name")
        private String driverName;

        @SerializedName("route_id")
        private String routeId;

        @SerializedName("last_lat")
        private Double lastLat;

        @SerializedName("last_lon")
        private Double lastLon;

        @SerializedName("last_updated")
        private String lastUpdated;

        @SerializedName("speed_kph")
        private Double speedKph;

        @SerializedName("started_at")
        private String startedAt;

        @SerializedName("minutes_active")
        private int minutesActive;

        @SerializedName("passenger_count")
        private int passengerCount;

        public String getTripId() { return tripId; }
        public String getDriverId() { return driverId; }
        public String getDriverName() { return driverName != null ? driverName : "Driver"; }
        public String getRouteId() { return routeId; }
        public Double getLastLat() { return lastLat; }
        public Double getLastLon() { return lastLon; }
        public String getLastUpdated() { return lastUpdated; }
        public Double getSpeedKph() { return speedKph; }
        public String getStartedAt() { return startedAt; }
        public int getMinutesActive() { return minutesActive; }
        public int getPassengerCount() { return passengerCount; }

        /** Is the driver currently moving? */
        public boolean isMoving() {
            return speedKph != null && speedKph > 5;
        }

        /**
         * Check if driver location is stale (>2 minutes since last update).
         * Returns true if location may be outdated.
         */
        public boolean isLocationStale() {
            if (lastUpdated == null) return true;
            try {
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
                sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
                // Strip trailing Z or timezone info
                String cleanDate = lastUpdated.replace("Z", "").split("\\+")[0];
                Date updated = sdf.parse(cleanDate);
                if (updated == null) return true;
                long ageMs = System.currentTimeMillis() - updated.getTime();
                return ageMs > Constants.LOCATION_STALE_WARNING;
            } catch (ParseException e) {
                return true;
            }
        }

        /**
         * Get a display string for the driver's status.
         * Includes staleness warning if applicable.
         */
        public String getStatusDisplay() {
            StringBuilder sb = new StringBuilder();

            if (isLocationStale()) {
                sb.append("⚠️ Location may be outdated • ");
            } else {
                sb.append("🟢 ");
            }

            sb.append(getDriverName());

            if (isMoving()) {
                sb.append(String.format(Locale.US, " • %.0f km/h", speedKph));
            } else {
                sb.append(" • stopped");
            }

            sb.append(String.format(Locale.US, " • %d min active", minutesActive));

            if (passengerCount > 0) {
                sb.append(String.format(Locale.US, " • %d passengers", passengerCount));
            }

            return sb.toString();
        }
    }
}
