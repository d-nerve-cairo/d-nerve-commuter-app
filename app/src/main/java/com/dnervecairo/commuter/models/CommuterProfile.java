package com.dnervecairo.commuter.models;

import com.google.gson.annotations.SerializedName;

public class CommuterProfile {

    @SerializedName("commuter_id")
    private String commuterId;
    @SerializedName("email")
    private String email;
    @SerializedName("phone")
    private String phone;
    @SerializedName("first_name")
    private String firstName;
    @SerializedName("last_name")
    private String lastName;
    @SerializedName("profile_image_url")
    private String profileImageUrl;
    @SerializedName("preferred_language")
    private String preferredLanguage;
    @SerializedName("dark_mode_enabled")
    private boolean darkModeEnabled;
    @SerializedName("notifications_enabled")
    private boolean notificationsEnabled;
    @SerializedName("total_trips")
    private int totalTrips;
    @SerializedName("total_ratings_given")
    private int totalRatingsGiven;
    @SerializedName("favorites_count")
    private int favoritesCount;
    @SerializedName("is_verified")
    private boolean isVerified;
    @SerializedName("created_at")
    private String createdAt;

    public String getId() { return commuterId; }
    public String getCommuterId() { return commuterId; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getProfileImageUrl() { return profileImageUrl; }
    public boolean isDarkModeEnabled() { return darkModeEnabled; }
    public boolean isNotificationsEnabled() { return notificationsEnabled; }
    public int getTotalTrips() { return totalTrips; }
    public int getTotalRatingsGiven() { return totalRatingsGiven; }
    public int getFavoritesCount() { return favoritesCount; }
    public boolean isVerified() { return isVerified; }
    public String getCreatedAt() { return createdAt; }

    public String getPreferredLanguage() {
        return preferredLanguage != null ? preferredLanguage : "en";
    }

    public String getFirstName() {
        return firstName != null ? firstName : "";
    }

    public String getLastName() {
        return lastName != null ? lastName : "";
    }

    public String getFullName() {
        String first = getFirstName();
        String last = getLastName();
        if (first.isEmpty() && last.isEmpty()) {
            return email != null ? email.split("@")[0] : "User";
        }
        return (first + " " + last).trim();
    }

    public String getInitials() {
        String first = getFirstName();
        String last = getLastName();
        StringBuilder sb = new StringBuilder();
        if (!first.isEmpty()) sb.append(first.charAt(0));
        if (!last.isEmpty()) sb.append(last.charAt(0));
        if (sb.length() == 0 && email != null && !email.isEmpty()) {
            sb.append(Character.toUpperCase(email.charAt(0)));
        }
        return sb.toString().toUpperCase();
    }

    public void setFirstName(String v) { this.firstName = v; }
    public void setLastName(String v) { this.lastName = v; }
    public void setPhone(String v) { this.phone = v; }
    public void setProfileImageUrl(String v) { this.profileImageUrl = v; }

    @Override
    public String toString() {
        return "CommuterProfile{id=" + commuterId + ", name=" + getFullName() + "}";
    }
}
