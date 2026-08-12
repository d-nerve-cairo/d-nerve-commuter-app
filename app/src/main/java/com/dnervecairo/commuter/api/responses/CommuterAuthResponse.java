package com.dnervecairo.commuter.api.responses;

import com.dnervecairo.commuter.models.CommuterProfile;
import com.google.gson.annotations.SerializedName;

/**
 * Response model for authentication (login/register).
 * Matches backend CommuterAuthResponse schema:
 * {success, message, commuter_id, token, commuter: {...}}
 */
public class CommuterAuthResponse {

    @SerializedName("success")
    private boolean success;

    @SerializedName("message")
    private String message;

    @SerializedName("commuter_id")
    private String commuterId;

    @SerializedName("token")
    private String token;

    @SerializedName("commuter")
    private CommuterProfile commuter;

    public boolean isSuccess() { return success; }
    public String getMessage() { return message != null ? message : ""; }
    public String getCommuterId() { return commuterId; }
    public String getToken() { return token; }
    public CommuterProfile getCommuter() { return commuter; }

    public boolean isValid() {
        return success && token != null && !token.isEmpty();
    }

    public String getBearerToken() {
        return "Bearer " + token;
    }

    public String getUserEmail() {
        return commuter != null ? commuter.getEmail() : null;
    }

    public String getUserFullName() {
        return commuter != null ? commuter.getFullName() : null;
    }

    @Override
    public String toString() {
        return "CommuterAuthResponse{success=" + success +
                ", commuterId=" + commuterId +
                ", token=" + (token != null ? "[PRESENT]" : "null") + "}";
    }
}
