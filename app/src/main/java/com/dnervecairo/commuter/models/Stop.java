package com.dnervecairo.commuter.models;

import android.os.Parcel;
import android.os.Parcelable;

import com.google.gson.annotations.SerializedName;

/**
 * Model representing a stop along a microbus route.
 * Implements Parcelable for safe navigation.
 *
 * Accepts both formats:
 * - Backend stops JSON: {"name", "lat", "lon", "order"}
 * - Legacy format: {"name", "latitude", "longitude", "sequence"}
 */
public class Stop implements Parcelable {

    @SerializedName("id")
    private String id;

    @SerializedName("name")
    private String name;

    @SerializedName("name_ar")
    private String nameAr;

    @SerializedName(value = "latitude", alternate = {"lat"})
    private double latitude;

    @SerializedName(value = "longitude", alternate = {"lon"})
    private double longitude;

    @SerializedName(value = "sequence", alternate = {"order"})
    private int sequence;

    @SerializedName("estimated_arrival_minutes")
    private int estimatedArrivalMinutes;

    @SerializedName("is_major_stop")
    private boolean isMajorStop;

    @SerializedName("landmark")
    private String landmark;

    // ============ Constructors ============

    public Stop() {}

    public Stop(String id, String name, double latitude, double longitude, int sequence) {
        this.id = id;
        this.name = name;
        this.latitude = latitude;
        this.longitude = longitude;
        this.sequence = sequence;
    }

    // ============ Parcelable Implementation ============

    protected Stop(Parcel in) {
        id = in.readString();
        name = in.readString();
        nameAr = in.readString();
        latitude = in.readDouble();
        longitude = in.readDouble();
        sequence = in.readInt();
        estimatedArrivalMinutes = in.readInt();
        isMajorStop = in.readByte() != 0;
        landmark = in.readString();
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(id);
        dest.writeString(name);
        dest.writeString(nameAr);
        dest.writeDouble(latitude);
        dest.writeDouble(longitude);
        dest.writeInt(sequence);
        dest.writeInt(estimatedArrivalMinutes);
        dest.writeByte((byte) (isMajorStop ? 1 : 0));
        dest.writeString(landmark);
    }

    @Override
    public int describeContents() {
        return 0;
    }

    public static final Creator<Stop> CREATOR = new Creator<Stop>() {
        @Override
        public Stop createFromParcel(Parcel in) {
            return new Stop(in);
        }

        @Override
        public Stop[] newArray(int size) {
            return new Stop[size];
        }
    };

    // ============ Getters ============

    public String getId() {
        return id;
    }

    public String getName() {
        return name != null ? name : "";
    }

    public String getNameAr() {
        return nameAr != null ? nameAr : getName();
    }

    public String getLocalizedName(boolean isArabic) {
        if (isArabic && nameAr != null && !nameAr.isEmpty()) {
            return nameAr;
        }
        return getName();
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public int getSequence() {
        return sequence;
    }

    public int getEstimatedArrivalMinutes() {
        return estimatedArrivalMinutes;
    }

    public String getFormattedArrival() {
        if (estimatedArrivalMinutes <= 0) return "Now";
        if (estimatedArrivalMinutes < 60) {
            return estimatedArrivalMinutes + " min";
        }
        int hours = estimatedArrivalMinutes / 60;
        int mins = estimatedArrivalMinutes % 60;
        return hours + "h " + mins + "m";
    }

    public boolean isMajorStop() {
        return isMajorStop;
    }

    public String getLandmark() {
        return landmark;
    }

    public boolean hasLandmark() {
        return landmark != null && !landmark.isEmpty();
    }

    // ============ Setters ============

    public void setId(String id) {
        this.id = id;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setNameAr(String nameAr) {
        this.nameAr = nameAr;
    }

    public void setLatitude(double latitude) {
        this.latitude = latitude;
    }

    public void setLongitude(double longitude) {
        this.longitude = longitude;
    }

    public void setSequence(int sequence) {
        this.sequence = sequence;
    }

    public void setEstimatedArrivalMinutes(int estimatedArrivalMinutes) {
        this.estimatedArrivalMinutes = estimatedArrivalMinutes;
    }

    public void setMajorStop(boolean majorStop) {
        isMajorStop = majorStop;
    }

    public void setLandmark(String landmark) {
        this.landmark = landmark;
    }

    @Override
    public String toString() {
        return "Stop{" +
                "id='" + id + '\'' +
                ", name='" + name + '\'' +
                ", sequence=" + sequence +
                ", lat=" + latitude +
                ", lon=" + longitude +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Stop stop = (Stop) o;
        if (id != null && stop.id != null) return id.equals(stop.id);
        return name != null && name.equals(stop.name)
                && latitude == stop.latitude && longitude == stop.longitude;
    }

    @Override
    public int hashCode() {
        return id != null ? id.hashCode() : (name != null ? name.hashCode() : 0);
    }
}
