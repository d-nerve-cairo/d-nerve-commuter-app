package com.dnervecairo.commuter.api;

import com.dnervecairo.commuter.api.requests.CommuterAuthRequest;
import com.dnervecairo.commuter.api.responses.*;
import com.dnervecairo.commuter.api.requests.RecordTripRequest;
import com.dnervecairo.commuter.api.requests.RateTripRequest;
import com.dnervecairo.commuter.models.CommuterProfile;
import com.dnervecairo.commuter.models.Route;
import java.util.List;
import java.util.Map;
import retrofit2.Call;
import retrofit2.http.*;

public interface ApiService {

    // Auth
    @POST("commuters/register")
    Call<CommuterAuthResponse> register(@Body CommuterAuthRequest request);

    @POST("commuters/login")
    Call<CommuterAuthResponse> login(@Body CommuterAuthRequest request);

    @POST("commuters/logout")
    Call<ApiResponse> logout();

    // Profile
    @GET("commuters/me")
    Call<CommuterProfile> getProfile();

    @PUT("commuters/me")
    Call<CommuterProfile> updateProfile(@Body Map<String, Object> updates);

    @PUT("commuters/me/location")
    Call<ApiResponse> updateLocation(@Body Map<String, Double> location);

    @POST("commuters/me/change-password")
    Call<ApiResponse> changePassword(@Body Map<String, String> passwords);

    @DELETE("commuters/me")
    Call<ApiResponse> deleteAccount();

    // Favorites — backend expects route_id as integer
    @GET("commuters/favorites")
    Call<FavoritesListResponse> getFavoriteRoutes();

    @POST("commuters/favorites")
    Call<AddFavoriteResponse> addFavorite(@Body Map<String, Integer> body);

    @DELETE("commuters/favorites/{route_id}")
    Call<RemoveFavoriteResponse> removeFavorite(@Path("route_id") int routeId);

    @GET("commuters/favorites/check/{route_id}")
    Call<Map<String, Boolean>> checkFavorite(@Path("route_id") int routeId);

    // Trip History
    @GET("commuters/trips/history")
    Call<TripHistoryResponse> getTripHistory(
            @Query("page") int page,
            @Query("page_size") int pageSize,
            @Query("status_filter") String statusFilter);

    @POST("commuters/trips/record")
    Call<RecordTripResponse> recordTrip(@Body RecordTripRequest request);

    @PUT("commuters/trips/history/{id}/complete")
    Call<ApiResponse> completeTrip(
            @Path("id") int tripHistoryId,
            @Query("alighting_stop") String stop,
            @Query("alighting_latitude") Double lat,
            @Query("alighting_longitude") Double lon);

    @POST("commuters/trips/history/{id}/rate")
    Call<RateTripResponse> rateTrip(
            @Path("id") int tripHistoryId,
            @Body RateTripRequest request);

    // FCM
    @PUT("commuters/fcm-token")
    Call<ApiResponse> updateFcmToken(@Query("fcm_token") String token);

    // Routes
    @GET("routes/nearby")
    Call<NearbyRoutesResponse> getNearbyRoutes(
            @Query("lat") double lat, @Query("lon") double lon,
            @Query("radius_km") double radiusKm);

    @GET("routes")
    Call<List<NearbyRoutesResponse.NearbyRouteItem>> getAllRoutes();

    @GET("routes/{route_id}")
    Call<Route> getRouteDetails(@Path("route_id") String routeId);

    // Live Trip Tracking
    @GET("trips/active")
    Call<ActiveTripsResponse> getActiveTrips(@Query("route_id") String routeId);

    @GET("trips/active")
    Call<ActiveTripsResponse> getAllActiveTrips();

    // ETA — uses GET /commuter/route-eta with query params
    @GET("commuter/route-eta")
    Call<EtaResponse> predictEta(
            @Query("route_id") String routeId,
            @Query("origin_lat") double originLat,
            @Query("origin_lon") double originLon);
}
