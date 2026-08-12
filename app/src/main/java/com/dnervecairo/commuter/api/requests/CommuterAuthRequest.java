package com.dnervecairo.commuter.api.requests;

import com.google.gson.annotations.SerializedName;

/**
 * Request model for commuter registration and login.
 * Matches backend CommuterRegister and CommuterLogin schemas.
 */
public class CommuterAuthRequest {

    @SerializedName("email")
    private String email;

    @SerializedName("password")
    private String password;

    @SerializedName("first_name")
    private String firstName;

    @SerializedName("last_name")
    private String lastName;

    @SerializedName("phone")
    private String phone;

    // ============ Constructors ============

    /**
     * Constructor for login (email + password only)
     */
    public CommuterAuthRequest(String email, String password) {
        this.email = email;
        this.password = password;
    }

    /**
     * Constructor for registration (all fields)
     */
    public CommuterAuthRequest(String email, String password, String firstName, 
                                String lastName, String phone) {
        this.email = email;
        this.password = password;
        this.firstName = firstName;
        this.lastName = lastName;
        this.phone = phone;
    }

    // ============ Builder Pattern ============

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private String email;
        private String password;
        private String firstName;
        private String lastName;
        private String phone;

        public Builder email(String email) {
            this.email = email;
            return this;
        }

        public Builder password(String password) {
            this.password = password;
            return this;
        }

        public Builder firstName(String firstName) {
            this.firstName = firstName;
            return this;
        }

        public Builder lastName(String lastName) {
            this.lastName = lastName;
            return this;
        }

        public Builder phone(String phone) {
            this.phone = phone;
            return this;
        }

        public CommuterAuthRequest build() {
            return new CommuterAuthRequest(email, password, firstName, lastName, phone);
        }

        public CommuterAuthRequest buildForLogin() {
            return new CommuterAuthRequest(email, password);
        }
    }

    // ============ Getters & Setters ============

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }
}
