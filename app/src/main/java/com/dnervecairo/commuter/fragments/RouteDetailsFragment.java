package com.dnervecairo.commuter.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.dnervecairo.commuter.R;
import com.dnervecairo.commuter.adapters.LiveTimelineAdapter;
import com.dnervecairo.commuter.adapters.StopTimelineAdapter;
import com.dnervecairo.commuter.api.ApiClient;
import com.dnervecairo.commuter.api.responses.ActiveTripsResponse;
import com.dnervecairo.commuter.api.responses.EtaResponse;
import com.dnervecairo.commuter.databinding.FragmentRouteDetailsBinding;
import com.dnervecairo.commuter.models.Route;
import com.dnervecairo.commuter.models.Stop;
import com.dnervecairo.commuter.utils.CairoLocations;
import com.dnervecairo.commuter.utils.Constants;
import com.dnervecairo.commuter.utils.NetworkUtils;
import com.dnervecairo.commuter.utils.OsrmRouteHelper;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.PolylineOptions;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import com.dnervecairo.commuter.api.responses.AddFavoriteResponse;
import com.dnervecairo.commuter.api.responses.RemoveFavoriteResponse;

/**
 * Route details with draggable bottom sheet and live driver tracking.
 * "Start Navigation" opens TripStateFragment for the full trip flow.
 */
public class RouteDetailsFragment extends Fragment implements OnMapReadyCallback {

    private FragmentRouteDetailsBinding binding;
    private GoogleMap googleMap;
    private Route route;
    private StopTimelineAdapter stopsAdapter;
    private LiveTimelineAdapter timelineAdapter;
    private BottomSheetBehavior<View> bottomSheetBehavior;
    private boolean isTimelineVisible = false;

    // Multiple active driver markers — one per live trip on this route
    private final List<Marker> driverMarkers = new ArrayList<>();

    // Track current active driver info for passing to TripStateFragment
    private String currentDriverName;
    private String currentDriverId;

    private final Handler pollHandler = new Handler(Looper.getMainLooper());
    private Runnable pollRunnable;
    private boolean isPolling = false;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentRouteDetailsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (getArguments() != null) {
            route = getArguments().getParcelable("route");
        }

        if (route == null) {
            showError(getString(R.string.error_generic));
            goBack();
            return;
        }

        setupMap();
        setupBottomSheet();
        setupUI();
        setupRecyclerView();
        setupTimelineOverlay();
        setupListeners();
        loadRouteDetails();
        loadEta();
        startEntryAnimations();
        startDriverPolling();
    }

    private void setupMap() {
        if (binding.mapView != null) {
            binding.mapView.onCreate(null);
            binding.mapView.getMapAsync(this);
        }
    }

    private void setupBottomSheet() {
        bottomSheetBehavior = BottomSheetBehavior.from(binding.bottomSheet);
        bottomSheetBehavior.setState(BottomSheetBehavior.STATE_COLLAPSED);
        int peekHeight = (int) (getResources().getDisplayMetrics().density * 320);
        bottomSheetBehavior.setPeekHeight(peekHeight);
        bottomSheetBehavior.setHideable(false);

        bottomSheetBehavior.addBottomSheetCallback(new BottomSheetBehavior.BottomSheetCallback() {
            @Override public void onStateChanged(@NonNull View bottomSheet, int newState) {}
            @Override public void onSlide(@NonNull View bottomSheet, float slideOffset) {
                if (binding.backButton != null) binding.backButton.setAlpha(1 - slideOffset);
            }
        });
    }

    private void setupUI() {
        if (binding == null || route == null) return;

        binding.routeName.setText(route.getDisplayName());
        binding.routeDescription.setText(route.getRouteDescription());

        binding.etaValue.setText(String.valueOf(route.getEstimatedTimeMinutes()));
        binding.etaUnit.setText(getString(R.string.eta_minutes));

        binding.distanceValue.setText(route.getFormattedDistance());
        binding.fareValue.setText(route.getFormattedFare());
        binding.stopsCount.setText(getString(R.string.route_stops, route.getStopCount()));

        if (route.getFrequencyMinutes() > 0) {
            binding.frequencyValue.setText(route.getFormattedFrequency());
            binding.frequencyValue.setVisibility(View.VISIBLE);
        }

        if (route.getAvgRating() > 0) {
            binding.ratingBar.setRating(route.getAvgRating());
            binding.ratingText.setText(String.format("%.1f (%d)", route.getAvgRating(), route.getTotalRatings()));
            binding.ratingSection.setVisibility(View.VISIBLE);
        }

        updateFavoriteButton();
    }

    private void setupRecyclerView() {
        List<Stop> stops = route.getStops();
        if (stops == null) stops = new ArrayList<>();

        stopsAdapter = new StopTimelineAdapter(requireContext(), stops);
        binding.stopsRecyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.stopsRecyclerView.setAdapter(stopsAdapter);
        binding.stopsRecyclerView.setNestedScrollingEnabled(false);
    }

    private void setupListeners() {
        binding.backButton.setOnClickListener(v -> goBack());

        binding.favoriteButton.setOnClickListener(v -> {
            v.animate().scaleX(0.8f).scaleY(0.8f).setDuration(100)
                    .withEndAction(() -> v.animate().scaleX(1f).scaleY(1f).setDuration(100).start())
                    .start();
            toggleFavorite();
        });

        binding.shareButton.setOnClickListener(v -> shareRoute());

        // Start Navigation → opens TripStateFragment
        binding.startNavigationButton.setOnClickListener(v -> {
            v.animate().scaleX(0.95f).scaleY(0.95f).setDuration(80)
                    .withEndAction(() -> v.animate().scaleX(1f).scaleY(1f).setDuration(80).start())
                    .start();
            startNavigation();
        });

        binding.expandStopsButton.setOnClickListener(v -> {
            boolean isExpanded = binding.stopsRecyclerView.getVisibility() == View.VISIBLE;
            binding.stopsRecyclerView.setVisibility(isExpanded ? View.GONE : View.VISIBLE);
            binding.expandStopsIcon.animate()
                    .rotation(isExpanded ? 0 : 180)
                    .setDuration(200).start();
        });

        binding.btnShowTimeline.setOnClickListener(v -> showTimeline());
        binding.btnShowMap.setOnClickListener(v -> showMapView());
    }

    // ============================================================
    // Route Timeline Overlay
    // ============================================================

    private void setupTimelineOverlay() {
        List<Stop> stops = route != null ? route.getStops() : new ArrayList<>();
        if (stops.isEmpty()) {
            binding.btnShowTimeline.setVisibility(View.GONE);
            return;
        }

        timelineAdapter = new LiveTimelineAdapter(stops);
        binding.timelineRecycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.timelineRecycler.setAdapter(timelineAdapter);

        String routeDisplay = (route.getOrigin() != null ? route.getOrigin() : "") +
                " → " + (route.getDestination() != null ? route.getDestination() : "");
        binding.timelineRouteName.setText(routeDisplay);
    }

    private void showTimeline() {
        isTimelineVisible = true;
        binding.timelineContainer.setVisibility(View.VISIBLE);
        binding.mapView.setVisibility(View.GONE);
        binding.btnShowTimeline.setVisibility(View.GONE);
    }

    private void showMapView() {
        isTimelineVisible = false;
        binding.timelineContainer.setVisibility(View.GONE);
        binding.mapView.setVisibility(View.VISIBLE);
        binding.btnShowTimeline.setVisibility(View.VISIBLE);
    }

    private int findNearestStopIndex(double lat, double lon) {
        List<Stop> stops = route != null ? route.getStops() : null;
        if (stops == null || stops.isEmpty()) return -1;

        double minDist = Double.MAX_VALUE;
        int nearestIdx = -1;

        for (int i = 0; i < stops.size(); i++) {
            Stop s = stops.get(i);
            if (s.getLatitude() == 0 && s.getLongitude() == 0) continue;

            double dist = CairoLocations.haversineKm(lat, lon, s.getLatitude(), s.getLongitude());
            if (dist < minDist) {
                minDist = dist;
                nearestIdx = i;
            }
        }
        return nearestIdx;
    }

    private void startEntryAnimations() {
        binding.headerCard.setTranslationY(-50);
        binding.headerCard.setAlpha(0f);
        binding.headerCard.animate().translationY(0).alpha(1f).setDuration(300).start();

        View[] cards = {binding.etaCard, binding.distanceCard, binding.fareCard};
        for (int i = 0; i < cards.length; i++) {
            View card = cards[i];
            card.setScaleX(0.8f); card.setScaleY(0.8f); card.setAlpha(0f);
            card.animate().scaleX(1f).scaleY(1f).alpha(1f)
                    .setDuration(300).setStartDelay(100L + (i * 50L)).start();
        }

        binding.stopsSection.setTranslationY(30); binding.stopsSection.setAlpha(0f);
        binding.stopsSection.animate().translationY(0).alpha(1f).setDuration(300).setStartDelay(250).start();
    }

    // ============================================================
    // Map
    // ============================================================

    @Override
    public void onMapReady(@NonNull GoogleMap map) {
        googleMap = map;
        googleMap.getUiSettings().setZoomControlsEnabled(false);
        googleMap.getUiSettings().setMapToolbarEnabled(false);
        googleMap.getUiSettings().setScrollGesturesEnabled(true);
        googleMap.getUiSettings().setZoomGesturesEnabled(true);
        drawRouteOnMap();
    }

    private void drawRouteOnMap() {
        if (googleMap == null || route == null) return;

        List<Stop> stops = route.getStops();
        if (stops == null || stops.isEmpty()) {
            googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(
                    new LatLng(Constants.DEFAULT_LATITUDE, Constants.DEFAULT_LONGITUDE), 12));
            return;
        }

        // Place stop markers and compute camera bounds
        LatLngBounds.Builder boundsBuilder = new LatLngBounds.Builder();
        for (int i = 0; i < stops.size(); i++) {
            Stop stop = stops.get(i);
            LatLng position = new LatLng(stop.getLatitude(), stop.getLongitude());
            boundsBuilder.include(position);
            
            // Only draw physical red markers for Origin and Destination 
            // to avoid map clutter now that Timeline handles intermediates.
            if (i == 0 || i == stops.size() - 1) {
                MarkerOptions marker = new MarkerOptions().position(position).title(stop.getName());
                if (i == 0) marker.snippet("Origin");
                else marker.snippet("Destination");
                googleMap.addMarker(marker);
            }
        }

        // Fit camera to all stops
        try {
            googleMap.moveCamera(CameraUpdateFactory.newLatLngBounds(boundsBuilder.build(), 100));
        } catch (Exception e) {
            googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(
                    new LatLng(stops.get(0).getLatitude(), stops.get(0).getLongitude()), 14));
        }

        // Fetch road-following polyline from OSRM (origin → destination)
        Stop first = stops.get(0);
        Stop last = stops.get(stops.size() - 1);
        LatLng origin = new LatLng(first.getLatitude(), first.getLongitude());
        LatLng dest   = new LatLng(last.getLatitude(), last.getLongitude());

        OsrmRouteHelper.fetchRoute(origin, dest, new OsrmRouteHelper.RouteCallback() {
            @Override
            public void onRouteReady(java.util.List<LatLng> points) {
                if (googleMap == null) return;
                // Draw smooth, road-following polyline
                googleMap.addPolyline(new PolylineOptions()
                        .addAll(points)
                        .color(route.getColorInt())
                        .width(8));
            }

            @Override
            public void onRouteFailed() {
                if (googleMap == null) return;
                // Fallback: draw straight stop-to-stop lines
                PolylineOptions fallback = new PolylineOptions().color(route.getColorInt()).width(8);
                for (Stop s : route.getStops()) {
                    fallback.add(new LatLng(s.getLatitude(), s.getLongitude()));
                }
                googleMap.addPolyline(fallback);
            }
        });
    }

    // ============================================================
    // Live Driver Tracking
    // ============================================================

    private void startDriverPolling() {
        if (route == null || route.getId() == null) return;
        if (isPolling) return;
        isPolling = true;
        checkForActiveDriver();

        pollRunnable = () -> {
            if (binding != null && isPolling) {
                checkForActiveDriver();
                pollHandler.postDelayed(pollRunnable, Constants.COMMUTER_DETAILS_POLL_INTERVAL);
            }
        };
        pollHandler.postDelayed(pollRunnable, Constants.COMMUTER_DETAILS_POLL_INTERVAL);
    }

    private void stopDriverPolling() {
        isPolling = false;
        pollHandler.removeCallbacksAndMessages(null);
    }

    private void checkForActiveDriver() {
        if (!NetworkUtils.isNetworkAvailable(requireContext())) return;
        if (route == null || route.getId() == null) return;

        ApiClient.getAuthenticatedApiService(requireContext())
                .getActiveTrips(route.getId())
                .enqueue(new Callback<ActiveTripsResponse>() {
                    @Override
                    public void onResponse(Call<ActiveTripsResponse> call,
                                           Response<ActiveTripsResponse> response) {
                        if (binding == null) return;
                        if (response.isSuccessful() && response.body() != null
                                && response.body().getTotal() > 0) {
                            List<ActiveTripsResponse.ActiveTrip> trips =
                                    response.body().getActiveTrips();
                            // Use first trip as the "selected" driver for boarding flow
                            currentDriverName = trips.get(0).getDriverName();
                            currentDriverId = trips.get(0).getDriverId();
                            showLiveDrivers(trips);
                        } else {
                            currentDriverName = null;
                            currentDriverId = null;
                            hideLiveDriver();
                        }
                    }

                    @Override
                    public void onFailure(Call<ActiveTripsResponse> call, Throwable t) {}
                });
    }

    private void showLiveDrivers(List<ActiveTripsResponse.ActiveTrip> trips) {
        if (googleMap == null) return;

        // Update indicator text
        String statusText = trips.size() == 1
                ? trips.get(0).getStatusDisplay()
                : trips.size() + " drivers active";
        binding.liveIndicator.setVisibility(View.VISIBLE);
        binding.liveIndicatorText.setText(statusText);

        // Clear old markers, rebuild
        for (Marker m : driverMarkers) m.remove();
        driverMarkers.clear();

        for (ActiveTripsResponse.ActiveTrip trip : trips) {
            if (trip.getLastLat() == null || trip.getLastLon() == null) continue;
            LatLng driverPos = new LatLng(trip.getLastLat(), trip.getLastLon());
            float markerColor = trip.isLocationStale()
                    ? BitmapDescriptorFactory.HUE_ORANGE : BitmapDescriptorFactory.HUE_BLUE;

            String snippet = String.format(Locale.US, "%s • %d passengers",
                    trip.isMoving()
                            ? String.format(Locale.US, "%.0f km/h", trip.getSpeedKph())
                            : "Stopped",
                    trip.getPassengerCount());

            Marker marker = googleMap.addMarker(new MarkerOptions()
                    .position(driverPos)
                    .title(trip.getDriverName())
                    .snippet(snippet)
                    .icon(BitmapDescriptorFactory.defaultMarker(markerColor)));
            if (marker != null) driverMarkers.add(marker);
        }

        // Update timeline overlay heartbeat to first moving driver
        if (timelineAdapter != null && trips.size() > 0) {
            ActiveTripsResponse.ActiveTrip firstTrip = trips.get(0);
            if (firstTrip.getLastLat() != null && firstTrip.getLastLon() != null) {
                int nearestIdx = findNearestStopIndex(firstTrip.getLastLat(), firstTrip.getLastLon());
                if (nearestIdx >= 0) {
                    timelineAdapter.setCurrentStopIndex(nearestIdx);
                    if (isTimelineVisible) {
                        binding.timelineRecycler.smoothScrollToPosition(nearestIdx);
                    }
                }
            }
        }
    }

    private void hideLiveDriver() {
        if (binding != null) binding.liveIndicator.setVisibility(View.GONE);
        for (Marker m : driverMarkers) m.remove();
        driverMarkers.clear();
    }

    // ============================================================
    // Route Details & ETA Loading
    // ============================================================

    private void loadRouteDetails() {
        if (!NetworkUtils.isNetworkAvailable(requireContext())) return;
        ApiClient.getAuthenticatedApiService(requireContext())
                .getRouteDetails(route.getId())
                .enqueue(new Callback<Route>() {
                    @Override
                    public void onResponse(Call<Route> call, Response<Route> response) {
                        if (binding == null) return;
                        if (response.isSuccessful() && response.body() != null) {
                            route = response.body();
                            setupUI();
                            setupRecyclerView();
                            drawRouteOnMap();
                        }
                    }
                    @Override public void onFailure(Call<Route> call, Throwable t) {}
                });
    }

    private void loadEta() {
        if (!NetworkUtils.isNetworkAvailable(requireContext())) return;
        ApiClient.getAuthenticatedApiService(requireContext())
                .predictEta(route.getId(), Constants.DEFAULT_LATITUDE, Constants.DEFAULT_LONGITUDE)
                .enqueue(new Callback<EtaResponse>() {
                    @Override
                    public void onResponse(Call<EtaResponse> call, Response<EtaResponse> response) {
                        if (binding == null) return;
                        if (response.isSuccessful() && response.body() != null) updateEtaUI(response.body());
                    }
                    @Override public void onFailure(Call<EtaResponse> call, Throwable t) {}
                });
    }

    private void updateEtaUI(EtaResponse eta) {
        binding.etaValue.setText(eta.getFormattedEtaShort());
        if (eta.getTrafficDisplay() != null) {
            binding.trafficStatus.setText(eta.getTrafficDisplay());
            binding.trafficStatus.setTextColor(eta.getTrafficColor());
            binding.trafficSection.setVisibility(View.VISIBLE);
        }
        if (eta.getConfidence() > 0) {
            binding.confidenceText.setText(eta.getConfidenceLevel());
            binding.confidenceText.setVisibility(View.VISIBLE);
        }
    }

    // ============================================================
    // Actions
    // ============================================================

    /**
     * Start Navigation — opens TripStateFragment.
     * Passes the route and active driver info (if any).
     * TripStateFragment handles: walking directions → waiting → boarding → trip → rating.
     */
    private void startNavigation() {
        stopDriverPolling();

        TripStateFragment tripFragment = new TripStateFragment();
        Bundle args = new Bundle();
        args.putParcelable("route", route);
        if (currentDriverName != null) args.putString("driver_name", currentDriverName);
        if (currentDriverId != null) args.putString("driver_id", currentDriverId);
        tripFragment.setArguments(args);

        getParentFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, tripFragment)
                .addToBackStack("trip_state")
                .commit();
    }

    /**
     * Extract numeric part from route ID string (e.g. "route_023" -> 23)
     */
    private int extractRouteNumber(String routeId) {
        if (routeId == null) return -1;
        String digits = routeId.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) return -1;
        return Integer.parseInt(digits);
    }

    private void toggleFavorite() {
        if (!NetworkUtils.isNetworkAvailable(requireContext())) {
            showError(getString(R.string.error_network));
            return;
        }

        final boolean isNowFavorite = !route.isFavorite();
        int routeNumber = extractRouteNumber(route.getId());
        
        if (routeNumber < 0) {
            showError(getString(R.string.error_generic));
            return;
        }

        // Optimistically update UI
        route.setFavorite(isNowFavorite);
        updateFavoriteButton();

        if (isNowFavorite) {
            Map<String, Integer> body = new HashMap<>();
            body.put("route_id", routeNumber);

            ApiClient.getAuthenticatedApiService(requireContext())
                    .addFavorite(body)
                    .enqueue(new Callback<AddFavoriteResponse>() {
                        @Override
                        public void onResponse(Call<AddFavoriteResponse> call, Response<AddFavoriteResponse> response) {
                            if (response.isSuccessful()) {
                                Snackbar.make(binding.getRoot(), getString(R.string.favorites_added), Snackbar.LENGTH_SHORT).show();
                            } else {
                                revertFavorite(false);
                            }
                        }
                        @Override
                        public void onFailure(Call<AddFavoriteResponse> call, Throwable t) {
                            revertFavorite(false);
                        }
                    });
        } else {
            ApiClient.getAuthenticatedApiService(requireContext())
                    .removeFavorite(routeNumber)
                    .enqueue(new Callback<RemoveFavoriteResponse>() {
                        @Override
                        public void onResponse(Call<RemoveFavoriteResponse> call, Response<RemoveFavoriteResponse> response) {
                            if (response.isSuccessful()) {
                                Snackbar.make(binding.getRoot(), getString(R.string.favorites_removed), Snackbar.LENGTH_SHORT).show();
                            } else {
                                revertFavorite(true);
                            }
                        }
                        @Override
                        public void onFailure(Call<RemoveFavoriteResponse> call, Throwable t) {
                            revertFavorite(true);
                        }
                    });
        }
    }

    private void revertFavorite(boolean fallbackState) {
        route.setFavorite(fallbackState);
        updateFavoriteButton();
        showError(getString(R.string.error_generic));
    }

    private void updateFavoriteButton() {
        binding.favoriteButton.setImageResource(
                route.isFavorite() ? R.drawable.ic_favorite_filled : R.drawable.ic_favorite_outline);
    }

    private void shareRoute() {
        String shareText = String.format("%s\n%s\nETA: %d min | Fare: %s",
                route.getDisplayName(), route.getRouteDescription(),
                route.getEstimatedTimeMinutes(), route.getFormattedFare());
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(Intent.EXTRA_TEXT, shareText);
        startActivity(Intent.createChooser(shareIntent, getString(R.string.route_share)));
    }

    private void goBack() {
        stopDriverPolling();
        if (getParentFragmentManager().getBackStackEntryCount() > 0)
            getParentFragmentManager().popBackStack();
    }

    private void showError(String message) {
        if (binding != null) Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
    }

    // ============================================================
    // Lifecycle
    // ============================================================

    @Override public void onResume() {
        super.onResume();
        if (binding != null && binding.mapView != null) binding.mapView.onResume();
        if (!isPolling) startDriverPolling();
    }
    @Override public void onPause() {
        super.onPause();
        if (binding != null && binding.mapView != null) binding.mapView.onPause();
        stopDriverPolling();
    }
    @Override public void onDestroyView() {
        stopDriverPolling();
        if (binding != null && binding.mapView != null) binding.mapView.onDestroy();
        binding = null;
        super.onDestroyView();
    }
    @Override public void onLowMemory() {
        super.onLowMemory();
        if (binding != null && binding.mapView != null) binding.mapView.onLowMemory();
    }
}
