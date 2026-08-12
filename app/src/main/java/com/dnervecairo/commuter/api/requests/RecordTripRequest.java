package com.dnervecairo.commuter.api.requests;

import com.google.gson.annotations.SerializedName;

/**
 * Request body for POST /commuters/trips/record
 *
 * Backend schema (extra=forbid) accepts ONLY these fields:
 * - route_id (int, required)
 * - trip_id (int, optional)
 * - driver_id (string, optional)
 * - boarding_stop (string, optional)
 * - alighting_stop (string, optional)
 * - boarding_latitude (float, optional)
 * - boarding_longitude (float, optional)
 * - fare_paid (float, optional)
 *
 * Backend looks up route_name, origin, destination from Route table.
 * Backend looks up driver_name from Driver table using driver_id.
 */
public class RecordTripRequest {

    @SerializedName("route_id")
    private int routeId;

    @SerializedName("trip_id")
    private Integer tripId;

    @SerializedName("driver_id")
    private String driverId;

    @SerializedName("boarding_stop")
    private String boardingStop;

    @SerializedName("alighting_stop")
    private String alightingStop;

    @SerializedName("boarding_latitude")
    private Double boardingLatitude;

    @SerializedName("boarding_longitude")
    private Double boardingLongitude;

    @SerializedName("fare_paid")
    private Double farePaid;

    public RecordTripRequest() {}

    // Builder-style setters
    public RecordTripRequest setRouteId(int routeId) { this.routeId = routeId; return this; }
    public RecordTripRequest setTripId(Integer tripId) { this.tripId = tripId; return this; }
    public RecordTripRequest setDriverId(String driverId) { this.driverId = driverId; return this; }
    public RecordTripRequest setBoardingStop(String boardingStop) { this.boardingStop = boardingStop; return this; }
    public RecordTripRequest setAlightingStop(String alightingStop) { this.alightingStop = alightingStop; return this; }
    public RecordTripRequest setBoardingLatitude(Double boardingLatitude) { this.boardingLatitude = boardingLatitude; return this; }
    public RecordTripRequest setBoardingLongitude(Double boardingLongitude) { this.boardingLongitude = boardingLongitude; return this; }
    public RecordTripRequest setFarePaid(Double farePaid) { this.farePaid = farePaid; return this; }
}
