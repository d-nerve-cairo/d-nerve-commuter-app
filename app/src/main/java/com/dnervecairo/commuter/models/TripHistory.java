package com.dnervecairo.commuter.models;

import android.os.Parcel;
import android.os.Parcelable;

import com.google.gson.annotations.SerializedName;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/**
 * Model representing a commuter's trip history.
 * Matches backend TripHistoryItem schema exactly:
 * {id, trip_id, route_id, route_name, origin_name, destination_name,
 *  driver_name, driver_id, boarding_stop, alighting_stop,
 *  boarded_at, alighted_at, fare_paid, rating_given, status, created_at}
 */
public class TripHistory implements Parcelable {

    @SerializedName("id")
    private int id;

    @SerializedName("trip_id")
    private int tripId;

    @SerializedName("route_id")
    private int routeId;

    @SerializedName("route_name")
    private String routeName;

    @SerializedName("origin_name")
    private String originName;

    @SerializedName("destination_name")
    private String destinationName;

    @SerializedName("driver_name")
    private String driverName;

    @SerializedName("driver_id")
    private String driverId;

    @SerializedName("boarding_stop")
    private String boardingStop;

    @SerializedName("alighting_stop")
    private String alightingStop;

    @SerializedName("boarded_at")
    private String boardedAt;

    @SerializedName("alighted_at")
    private String alightedAt;

    @SerializedName("fare_paid")
    private double farePaid;

    @SerializedName("rating_given")
    private int ratingGiven;

    @SerializedName("status")
    private String status;

    @SerializedName("created_at")
    private String createdAt;

    // ============ Constructors ============

    public TripHistory() {
        this.status = "completed";
    }

    // ============ Parcelable Implementation ============

    protected TripHistory(Parcel in) {
        id = in.readInt();
        tripId = in.readInt();
        routeId = in.readInt();
        routeName = in.readString();
        originName = in.readString();
        destinationName = in.readString();
        driverName = in.readString();
        driverId = in.readString();
        boardingStop = in.readString();
        alightingStop = in.readString();
        boardedAt = in.readString();
        alightedAt = in.readString();
        farePaid = in.readDouble();
        ratingGiven = in.readInt();
        status = in.readString();
        createdAt = in.readString();
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeInt(id);
        dest.writeInt(tripId);
        dest.writeInt(routeId);
        dest.writeString(routeName);
        dest.writeString(originName);
        dest.writeString(destinationName);
        dest.writeString(driverName);
        dest.writeString(driverId);
        dest.writeString(boardingStop);
        dest.writeString(alightingStop);
        dest.writeString(boardedAt);
        dest.writeString(alightedAt);
        dest.writeDouble(farePaid);
        dest.writeInt(ratingGiven);
        dest.writeString(status);
        dest.writeString(createdAt);
    }

    @Override
    public int describeContents() {
        return 0;
    }

    public static final Creator<TripHistory> CREATOR = new Creator<TripHistory>() {
        @Override
        public TripHistory createFromParcel(Parcel in) {
            return new TripHistory(in);
        }

        @Override
        public TripHistory[] newArray(int size) {
            return new TripHistory[size];
        }
    };

    // ============ Getters ============

    public int getId() {
        return id;
    }

    public int getTripId() {
        return tripId;
    }

    public int getRouteId() {
        return routeId;
    }

    public String getRouteName() {
        return routeName != null ? routeName : "";
    }

    public String getOriginName() {
        return originName != null ? originName : "";
    }

    public String getDestinationName() {
        return destinationName != null ? destinationName : "";
    }

    public String getTripDescription() {
        return getOriginName() + " \u2192 " + getDestinationName();
    }

    public String getDriverName() {
        return driverName;
    }

    public String getDriverId() {
        return driverId;
    }

    public boolean hasDriver() {
        return driverName != null && !driverName.isEmpty();
    }

    public String getBoardingStop() {
        return boardingStop;
    }

    public String getAlightingStop() {
        return alightingStop;
    }

    public String getBoardedAt() {
        return boardedAt;
    }

    public String getAlightedAt() {
        return alightedAt;
    }

    public Date getBoardedDate() {
        return parseDate(boardedAt);
    }

    public Date getAlightedDate() {
        return parseDate(alightedAt);
    }

    public String getFormattedBoardedTime() {
        Date date = getBoardedDate();
        if (date == null) return "";
        return new SimpleDateFormat("h:mm a", Locale.getDefault()).format(date);
    }

    public String getFormattedDate() {
        Date date = getBoardedDate();
        if (date == null) {
            // Fall back to created_at
            date = parseDate(createdAt);
        }
        if (date == null) return "";
        return new SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(date);
    }

    public String getRelativeDate() {
        Date date = getBoardedDate();
        if (date == null) date = parseDate(createdAt);
        if (date == null) return "";

        long diffMillis = System.currentTimeMillis() - date.getTime();
        long diffDays = TimeUnit.MILLISECONDS.toDays(diffMillis);

        if (diffDays == 0) return "Today";
        if (diffDays == 1) return "Yesterday";
        if (diffDays < 7) return diffDays + " days ago";
        if (diffDays < 30) return (diffDays / 7) + " weeks ago";
        if (diffDays < 365) return (diffDays / 30) + " months ago";
        return (diffDays / 365) + " years ago";
    }

    /** Calculate duration from boarded_at and alighted_at */
    public int getDurationMinutes() {
        Date start = getBoardedDate();
        Date end = getAlightedDate();
        if (start == null || end == null) return 0;
        long diffMs = end.getTime() - start.getTime();
        return (int) TimeUnit.MILLISECONDS.toMinutes(diffMs);
    }

    public String getFormattedDuration() {
        int mins = getDurationMinutes();
        if (mins <= 0) return "--";
        if (mins < 60) return mins + " min";
        int hours = mins / 60;
        int remainder = mins % 60;
        if (remainder == 0) return hours + " hr";
        return hours + "h " + remainder + "m";
    }

    public double getFarePaid() {
        return farePaid;
    }

    public String getFormattedFare() {
        if (farePaid <= 0) return "--";
        return String.format(Locale.getDefault(), "%.0f EGP", farePaid);
    }

    public int getRatingGiven() {
        return ratingGiven;
    }

    public boolean hasRating() {
        return ratingGiven > 0;
    }

    public String getStatus() {
        return status != null ? status : "completed";
    }

    public boolean isCompleted() {
        return "completed".equalsIgnoreCase(status);
    }

    public boolean isOngoing() {
        return "ongoing".equalsIgnoreCase(status);
    }

    public boolean isCancelled() {
        return "cancelled".equalsIgnoreCase(status);
    }

    public String getStatusDisplay() {
        if (status == null) return "Completed";
        switch (status.toLowerCase()) {
            case "ongoing":
                return "In Progress";
            case "cancelled":
                return "Cancelled";
            case "completed":
            default:
                return "Completed";
        }
    }

    public int getStatusColor() {
        if (status == null) return android.graphics.Color.parseColor("#4CAF50");
        switch (status.toLowerCase()) {
            case "ongoing":
                return android.graphics.Color.parseColor("#2196F3");
            case "cancelled":
                return android.graphics.Color.parseColor("#F44336");
            case "completed":
            default:
                return android.graphics.Color.parseColor("#4CAF50");
        }
    }

    public String getCreatedAt() {
        return createdAt;
    }

    // ============ Setters ============

    public void setRatingGiven(int rating) {
        this.ratingGiven = rating;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    // ============ Helper Methods ============

    private Date parseDate(String dateStr) {
        if (dateStr == null) return null;
        // Try ISO format first (backend default)
        String[] patterns = {
            "yyyy-MM-dd'T'HH:mm:ss.SSSSSS",
            "yyyy-MM-dd'T'HH:mm:ss",
            "yyyy-MM-dd HH:mm:ss"
        };
        for (String pattern : patterns) {
            try {
                return new SimpleDateFormat(pattern, Locale.getDefault()).parse(dateStr);
            } catch (ParseException ignored) {}
        }
        return null;
    }

    @Override
    public String toString() {
        return "TripHistory{id=" + id +
                ", route=" + routeName +
                ", trip=" + getTripDescription() +
                ", status=" + status + "}";
    }
}
