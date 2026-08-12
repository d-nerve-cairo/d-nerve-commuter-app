package com.dnervecairo.commuter.models;

import android.os.Parcel;
import android.os.Parcelable;

import com.google.gson.Gson;
import com.google.gson.annotations.SerializedName;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

/**
 * Model representing a microbus route.
 * Implements Parcelable for safe fragment navigation.
 *
 * Note: Backend returns 'stops' as a JSON string, not an array.
 * This class stores the raw string and parses it lazily in getStops().
 */
public class Route implements Parcelable {

    @SerializedName(value = "id", alternate = {"route_id"})
    private String id;

    @SerializedName("name")
    private String name;

    @SerializedName("origin")
    private String origin;

    @SerializedName("destination")
    private String destination;

    @SerializedName(value = "estimated_time_minutes", alternate = {"avg_duration_minutes"})
    private int estimatedTimeMinutes;

    @SerializedName("distance_km")
    private double distanceKm;

    @SerializedName(value = "fare_amount", alternate = {"fare_egp"})
    private double fareAmount;

    @SerializedName("fare_currency")
    private final String fareCurrency;

    /**
     * Raw stops JSON string from backend.
     * Backend sends: "[{\"name\":\"Abbassia\",\"lat\":30.07,\"lon\":31.28,\"order\":0}, ...]"
     * Parsed lazily in getStops().
     */
    @SerializedName("stops")
    private String stopsJson;

    /** Cached parsed stops — populated on first getStops() call */
    private transient List<Stop> parsedStops;

    @SerializedName("polyline")
    private String polyline;

    @SerializedName("color")
    private String color;

    @SerializedName("is_active")
    private final boolean isActive;

    @SerializedName("frequency_minutes")
    private int frequencyMinutes;

    @SerializedName("avg_rating")
    private float avgRating;

    @SerializedName("total_ratings")
    private int totalRatings;

    @SerializedName("is_favorite")
    private boolean isFavorite;

    // ============ Constructors ============

    public Route() {
        this.fareCurrency = "EGP";
        this.isActive = true;
    }

    // ============ Parcelable Implementation ============

    protected Route(Parcel in) {
        id = in.readString();
        name = in.readString();
        origin = in.readString();
        destination = in.readString();
        estimatedTimeMinutes = in.readInt();
        distanceKm = in.readDouble();
        fareAmount = in.readDouble();
        fareCurrency = in.readString();
        stopsJson = in.readString();
        polyline = in.readString();
        color = in.readString();
        isActive = in.readByte() != 0;
        frequencyMinutes = in.readInt();
        avgRating = in.readFloat();
        totalRatings = in.readInt();
        isFavorite = in.readByte() != 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(id);
        dest.writeString(name);
        dest.writeString(origin);
        dest.writeString(destination);
        dest.writeInt(estimatedTimeMinutes);
        dest.writeDouble(distanceKm);
        dest.writeDouble(fareAmount);
        dest.writeString(fareCurrency);
        dest.writeString(stopsJson);
        dest.writeString(polyline);
        dest.writeString(color);
        dest.writeByte((byte) (isActive ? 1 : 0));
        dest.writeInt(frequencyMinutes);
        dest.writeFloat(avgRating);
        dest.writeInt(totalRatings);
        dest.writeByte((byte) (isFavorite ? 1 : 0));
    }

    @Override
    public int describeContents() {
        return 0;
    }

    public static final Creator<Route> CREATOR = new Creator<Route>() {
        @Override
        public Route createFromParcel(Parcel in) {
            return new Route(in);
        }

        @Override
        public Route[] newArray(int size) {
            return new Route[size];
        }
    };

    // ============ Getters ============

    public String getId() {
        return id;
    }

    public String getName() {
        return name != null ? name : "";
    }

    public String getOrigin() {
        return origin != null ? origin : "";
    }

    public String getDestination() {
        return destination != null ? destination : "";
    }

    public String getDisplayName() {
        if (name != null && !name.isEmpty()) {
            return "Route " + name;
        }
        return getOrigin() + " → " + getDestination();
    }

    public String getRouteDescription() {
        return getOrigin() + " → " + getDestination();
    }

    public int getEstimatedTimeMinutes() {
        return estimatedTimeMinutes;
    }

    public String getFormattedTime() {
        if (estimatedTimeMinutes < 60) {
            return estimatedTimeMinutes + " min";
        }
        int hours = estimatedTimeMinutes / 60;
        int mins = estimatedTimeMinutes % 60;
        return hours + "h " + mins + "m";
    }

    public double getDistanceKm() {
        return distanceKm;
    }

    public String getFormattedDistance() {
        if (distanceKm < 1) {
            return String.format("%.0f m", distanceKm * 1000);
        }
        return String.format("%.1f km", distanceKm);
    }

    public double getFareAmount() {
        return fareAmount;
    }

    public String getFareCurrency() {
        return fareCurrency != null ? fareCurrency : "EGP";
    }

    public String getFormattedFare() {
        return String.format("%.0f %s", fareAmount, getFareCurrency());
    }

    /**
     * Get parsed stops list.
     * Parses the raw JSON string from backend on first call, then caches.
     * Returns empty list if no stops or parse fails.
     */
    public List<Stop> getStops() {
        if (parsedStops != null) {
            return parsedStops;
        }

        if (stopsJson == null || stopsJson.isEmpty()) {
            parsedStops = new ArrayList<>();
            return parsedStops;
        }

        try {
            Gson gson = new Gson();
            Type listType = new TypeToken<List<Stop>>(){}.getType();
            parsedStops = gson.fromJson(stopsJson, listType);
            if (parsedStops == null) {
                parsedStops = new ArrayList<>();
            }
        } catch (Exception e) {
            parsedStops = new ArrayList<>();
        }

        return parsedStops;
    }

    /** Get raw stops JSON string */
    public String getStopsJson() {
        return stopsJson;
    }

    public int getStopCount() {
        return getStops().size();
    }

    public String getPolyline() {
        return polyline;
    }

    public String getColor() {
        return color != null ? color : "#1E88E5";
    }

    public int getColorInt() {
        try {
            return android.graphics.Color.parseColor(getColor());
        } catch (Exception e) {
            return android.graphics.Color.parseColor("#1E88E5");
        }
    }

    public boolean isActive() {
        return isActive;
    }

    public int getFrequencyMinutes() {
        return frequencyMinutes;
    }

    public String getFormattedFrequency() {
        if (frequencyMinutes <= 0) return "Variable";
        return "Every " + frequencyMinutes + " min";
    }

    public float getAvgRating() {
        return avgRating;
    }

    public int getTotalRatings() {
        return totalRatings;
    }

    public boolean isFavorite() {
        return isFavorite;
    }

    // ============ Setters ============

    public void setId(String id) {
        this.id = id;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setOrigin(String origin) {
        this.origin = origin;
    }

    public void setDestination(String destination) {
        this.destination = destination;
    }

    public void setEstimatedTimeMinutes(int estimatedTimeMinutes) {
        this.estimatedTimeMinutes = estimatedTimeMinutes;
    }

    public void setDistanceKm(double distanceKm) {
        this.distanceKm = distanceKm;
    }

    public void setFareAmount(double fareAmount) {
        this.fareAmount = fareAmount;
    }

    /**
     * Set stops from a List — converts to JSON string internally.
     */
    public void setStops(List<Stop> stops) {
        this.parsedStops = stops;
        if (stops != null && !stops.isEmpty()) {
            this.stopsJson = new Gson().toJson(stops);
        } else {
            this.stopsJson = null;
        }
    }

    /** Set raw stops JSON string directly */
    public void setStopsJson(String stopsJson) {
        this.stopsJson = stopsJson;
        this.parsedStops = null; // Clear cache so next getStops() re-parses
    }

    public void setFavorite(boolean favorite) {
        isFavorite = favorite;
    }

    @Override
    public String toString() {
        return "Route{" +
                "id='" + id + '\'' +
                ", name='" + name + '\'' +
                ", origin='" + origin + '\'' +
                ", destination='" + destination + '\'' +
                ", eta=" + estimatedTimeMinutes + "min" +
                ", fare=" + fareAmount +
                ", stops=" + getStopCount() +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Route route = (Route) o;
        return id != null && id.equals(route.id);
    }

    @Override
    public int hashCode() {
        return id != null ? id.hashCode() : 0;
    }
}
