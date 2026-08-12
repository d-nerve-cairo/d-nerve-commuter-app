package com.dnervecairo.commuter.fragments;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.dnervecairo.commuter.R;
import com.dnervecairo.commuter.adapters.LiveTimelineAdapter;
import com.dnervecairo.commuter.api.ApiClient;
import com.dnervecairo.commuter.api.requests.RecordTripRequest;
import com.dnervecairo.commuter.api.responses.ActiveTripsResponse;
import com.dnervecairo.commuter.api.responses.ApiResponse;
import com.dnervecairo.commuter.api.responses.RecordTripResponse;
import com.dnervecairo.commuter.databinding.FragmentTripStateBinding;
import com.dnervecairo.commuter.models.Route;
import com.dnervecairo.commuter.models.Stop;
import com.dnervecairo.commuter.utils.CairoLocations;
import com.dnervecairo.commuter.utils.Constants;
import com.dnervecairo.commuter.utils.NetworkUtils;
import com.dnervecairo.commuter.utils.OsrmRouteHelper;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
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
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Trip state management fragment.
 *
 * Flow: WAITING → BOARDING (when driver nearby) → ONGOING → END → RATE
 *
 * Smart pickup:
 * - Shows all route stops on map as markers
 * - Green marker = recommended nearest stop (auto-selected)
 * - Orange markers = other available pickup points
 * - Commuter taps any marker to change pickup point
 * - Google Maps walking directions go to selected pickup
 */
public class TripStateFragment extends Fragment implements OnMapReadyCallback {

    private enum TripState { WAITING, BOARDING, ONGOING }

    private FragmentTripStateBinding binding;
    private GoogleMap googleMap;
    private Route route;

    private TripState currentState = TripState.WAITING;

    // Smart pickup — resolved from nearest stop to commuter
    private double pickupLat = Constants.DEFAULT_LATITUDE;
    private double pickupLon = Constants.DEFAULT_LONGITUDE;
    private String pickupStopName = null;

    // All stop markers on map (for recoloring on selection)
    private final List<Marker> stopMarkers = new ArrayList<>();

    // Driver info (from active trip polling)
    private String activeDriverName;
    private String activeDriverId;
    private Double driverLat;
    private Double driverLon;
    private Marker driverMarker;

    // Trip tracking
    private int tripHistoryId = -1;
    private long boardedAtMillis = 0;
    private boolean navigationOpened = false;

    // User location
    private FusedLocationProviderClient fusedLocationClient;
    private double userLat = Constants.DEFAULT_LATITUDE;
    private double userLon = Constants.DEFAULT_LONGITUDE;

    // Polling
    private final Handler pollHandler = new Handler(Looper.getMainLooper());
    private Runnable pollRunnable;
    private boolean isPolling = false;

    // Timer
    private final Handler timerHandler = new Handler(Looper.getMainLooper());
    private Runnable timerRunnable;

    // ETA live countdown (ticks between driver proximity polls)
    private int currentEtaSeconds = -1;
    private final Handler etaCountdownHandler = new Handler(Looper.getMainLooper());
    private Runnable etaCountdownRunnable;

    // Route Timeline
    private LiveTimelineAdapter timelineAdapter;
    private boolean isTimelineVisible = false;

    // Proximity threshold: 200 meters
    private static final double BOARDING_PROXIMITY_KM = 0.2;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentTripStateBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (getArguments() != null) {
            route = getArguments().getParcelable("route");
            activeDriverName = getArguments().getString("driver_name");
            activeDriverId = getArguments().getString("driver_id");
        }

        if (route == null) {
            goBack();
            return;
        }

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity());

        setupMap();
        setupBottomSheet();
        setupListeners();
        setupTimeline();
        showWaitingState();
        startDriverPolling();

        // Get user location, then resolve nearest pickup stop
        getUserLocationThenResolvePickup();
    }

    // ============================================================
    // Smart Pickup Resolution
    // ============================================================

    /**
     * Get the commuter's GPS, then find the nearest route stop as pickup.
     */
    private void getUserLocationThenResolvePickup() {
        if (ActivityCompat.checkSelfPermission(requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            resolvePickupFromOrigin();
            showAllStopsOnMap();
            recordTripStart();
            return;
        }

        fusedLocationClient.getLastLocation()
                .addOnSuccessListener(requireActivity(), location -> {
                    if (binding == null) return;

                    if (location != null) {
                        userLat = location.getLatitude();
                        userLon = location.getLongitude();
                    }

                    resolveNearestStop();
                    showAllStopsOnMap();
                    recordTripStart();
                })
                .addOnFailureListener(e -> {
                    if (binding == null) return;
                    resolvePickupFromOrigin();
                    showAllStopsOnMap();
                    recordTripStart();
                });
    }

    /**
     * Find the nearest stop on this route to the commuter's current position.
     */
    private void resolveNearestStop() {
        List<Stop> stops = route.getStops();

        if (stops == null || stops.isEmpty()) {
            resolvePickupFromOrigin();
            return;
        }

        double minDistance = Double.MAX_VALUE;
        Stop nearestStop = null;

        for (Stop stop : stops) {
            if (stop.getLatitude() == 0 && stop.getLongitude() == 0) continue;

            double dist = CairoLocations.haversineKm(
                    userLat, userLon,
                    stop.getLatitude(), stop.getLongitude());

            if (dist < minDistance) {
                minDistance = dist;
                nearestStop = stop;
            }
        }

        if (nearestStop != null) {
            pickupLat = nearestStop.getLatitude();
            pickupLon = nearestStop.getLongitude();
            pickupStopName = nearestStop.getName();
            updateWalkingHint(minDistance);
        } else {
            resolvePickupFromOrigin();
        }
    }

    /**
     * Fallback: use route origin from CairoLocations when stops unavailable.
     */
    private void resolvePickupFromOrigin() {
        pickupStopName = route.getOrigin();
        if (route.getOrigin() != null && !route.getOrigin().isEmpty()) {
            double[] coords = CairoLocations.getCoordinates(route.getOrigin());
            if (coords != null) {
                pickupLat = coords[0];
                pickupLon = coords[1];
            }
        }
    }

    /**
     * Update the walking hint text with stop name and walk time.
     */
    private void updateWalkingHint(double distKm) {
        if (binding == null) return;

        if (distKm <= BOARDING_PROXIMITY_KM) {
            String text = pickupStopName != null
                    ? String.format("You're near %s. Wait for the driver.", pickupStopName)
                    : getString(R.string.trip_at_pickup);
            binding.walkingHint.setText(text);
        } else {
            int walkMinutes = (int) Math.ceil((distKm / 5.0) * 60); // ~5 km/h walking
            String hint = String.format(Locale.US,
                    "Nearest pickup: %s (%d min walk)",
                    pickupStopName != null ? pickupStopName : "Pickup",
                    walkMinutes);
            binding.walkingHint.setText(hint);
        }
    }

    // ============================================================
    // Map
    // ============================================================

    private void setupMap() {
        if (binding.mapView != null) {
            binding.mapView.onCreate(null);
            binding.mapView.getMapAsync(this);
        }
    }

    @Override
    public void onMapReady(@NonNull GoogleMap map) {
        googleMap = map;
        googleMap.getUiSettings().setScrollGesturesEnabled(true);
        googleMap.getUiSettings().setZoomGesturesEnabled(true);
        googleMap.getUiSettings().setZoomControlsEnabled(false);

        // Tap a stop marker to select it as pickup
        googleMap.setOnMarkerClickListener(marker -> {
            // Ignore driver marker
            if (marker.equals(driverMarker)) {
                marker.showInfoWindow();
                return true;
            }

            // Find which stop this marker represents
            Object tag = marker.getTag();
            if (tag instanceof Stop) {
                selectPickupStop((Stop) tag);
                return true;
            }

            marker.showInfoWindow();
            return true;
        });

        showAllStopsOnMap();
    }

    /**
     * Show all route stops as markers on the map.
     * Green = selected pickup, Orange = other stops.
     * Draws a polyline connecting all stops.
     */
    private void showAllStopsOnMap() {
        if (googleMap == null || route == null) return;

        // Clear previous stop markers (but keep driver marker)
        for (Marker m : stopMarkers) {
            m.remove();
        }
        stopMarkers.clear();

        List<Stop> stops = route.getStops();
        if (stops == null || stops.isEmpty()) {
            // No stops — just show pickup point
            showSinglePickupMarker();
            return;
        }

        LatLngBounds.Builder boundsBuilder = new LatLngBounds.Builder();

        // Always place stop markers — they show immediately
        for (int i = 0; i < stops.size(); i++) {
            Stop stop = stops.get(i);
            if (stop.getLatitude() == 0 && stop.getLongitude() == 0) continue;

            LatLng position = new LatLng(stop.getLatitude(), stop.getLongitude());
            boundsBuilder.include(position);

            boolean isSelected = stop.getName().equals(pickupStopName)
                    && Math.abs(stop.getLatitude() - pickupLat) < 0.001
                    && Math.abs(stop.getLongitude() - pickupLon) < 0.001;
                    
            // To prevent map clutter, only draw the origin, destination, and the selected pickup marker
            if (i == 0 || i == stops.size() - 1 || isSelected) {
                float markerColor = isSelected
                        ? BitmapDescriptorFactory.HUE_GREEN
                        : BitmapDescriptorFactory.HUE_ORANGE;

                String snippet = isSelected ? "✓ Your pickup point" : stop.getName();

                Marker marker = googleMap.addMarker(new MarkerOptions()
                        .position(position)
                        .title(stop.getName())
                        .snippet(snippet)
                        .icon(BitmapDescriptorFactory.defaultMarker(markerColor)));

                if (marker != null) {
                    marker.setTag(stop);
                    stopMarkers.add(marker);
                    if (isSelected) marker.showInfoWindow();
                }
            }
        }

        // Include user location in bounds and fit camera
        boundsBuilder.include(new LatLng(userLat, userLon));
        try {
            LatLngBounds bounds = boundsBuilder.build();
            googleMap.moveCamera(CameraUpdateFactory.newLatLngBounds(bounds, 100));
        } catch (Exception e) {
            googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(
                    new LatLng(pickupLat, pickupLon), 14));
        }

        // Fetch road-following polyline from OSRM (origin → destination)
        Stop first = stops.get(0);
        Stop last  = stops.get(stops.size() - 1);
        LatLng origin = new LatLng(first.getLatitude(), first.getLongitude());
        LatLng dest   = new LatLng(last.getLatitude(), last.getLongitude());

        OsrmRouteHelper.fetchRoute(origin, dest, new OsrmRouteHelper.RouteCallback() {
            @Override
            public void onRouteReady(java.util.List<LatLng> points) {
                if (googleMap == null) return;
                googleMap.addPolyline(new PolylineOptions()
                        .addAll(points)
                        .color(route.getColorInt())
                        .width(6));
            }

            @Override
            public void onRouteFailed() {
                if (googleMap == null) return;
                // Fallback: straight stop-to-stop lines
                PolylineOptions fallback = new PolylineOptions()
                        .color(route.getColorInt()).width(6);
                for (Stop s : route.getStops()) {
                    if (s.getLatitude() == 0 && s.getLongitude() == 0) continue;
                    fallback.add(new LatLng(s.getLatitude(), s.getLongitude()));
                }
                googleMap.addPolyline(fallback);
            }
        });
    }

    /**
     * Fallback: show single pickup marker when no stops data.
     */
    private void showSinglePickupMarker() {
        if (googleMap == null) return;

        LatLng pickup = new LatLng(pickupLat, pickupLon);
        String title = pickupStopName != null ? pickupStopName : "Pickup";

        Marker marker = googleMap.addMarker(new MarkerOptions()
                .position(pickup)
                .title(title)
                .snippet("Pickup point")
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN)));

        if (marker != null) {
            stopMarkers.add(marker);
        }

        googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(pickup, 15));
    }

    /**
     * Commuter tapped a stop marker — select it as the new pickup point.
     * Recolors all markers: green for selected, orange for others.
     */
    private void selectPickupStop(Stop stop) {
        pickupLat = stop.getLatitude();
        pickupLon = stop.getLongitude();
        pickupStopName = stop.getName();

        // Recolor all markers
        for (Marker m : stopMarkers) {
            Object tag = m.getTag();
            if (tag instanceof Stop) {
                Stop tagStop = (Stop) tag;
                boolean isSelected = tagStop.getName().equals(pickupStopName)
                        && Math.abs(tagStop.getLatitude() - pickupLat) < 0.001
                        && Math.abs(tagStop.getLongitude() - pickupLon) < 0.001;

                m.setIcon(BitmapDescriptorFactory.defaultMarker(
                        isSelected ? BitmapDescriptorFactory.HUE_GREEN : BitmapDescriptorFactory.HUE_ORANGE));
                m.setSnippet(isSelected ? "✓ Your pickup point" : "Tap to select as pickup");

                if (isSelected) {
                    m.showInfoWindow();
                }
            }
        }

        // Update walking hint
        double distKm = CairoLocations.haversineKm(userLat, userLon, pickupLat, pickupLon);
        updateWalkingHint(distKm);

        // Show confirmation
        Snackbar.make(binding.getRoot(),
                "Pickup changed to " + pickupStopName, Snackbar.LENGTH_SHORT)
                .setAction("Navigate", v -> openWalkingDirections())
                .show();
    }

    private void updateDriverOnMap(double lat, double lon, String name) {
        if (googleMap == null) return;

        LatLng driverPos = new LatLng(lat, lon);

        if (driverMarker == null) {
            driverMarker = googleMap.addMarker(new MarkerOptions()
                    .position(driverPos)
                    .title(name)
                    .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_BLUE)));
        } else {
            driverMarker.setPosition(driverPos);
        }
    }

    // ============================================================
    // Bottom Sheet
    // ============================================================

    private void setupBottomSheet() {
        BottomSheetBehavior<View> behavior = BottomSheetBehavior.from(binding.bottomSheet);
        behavior.setState(BottomSheetBehavior.STATE_COLLAPSED);
        int peekHeight = (int) (getResources().getDisplayMetrics().density * 280);
        behavior.setPeekHeight(peekHeight);
        behavior.setHideable(false);
    }

    // ============================================================
    // Listeners
    // ============================================================

    private void setupListeners() {
        binding.backButton.setOnClickListener(v -> goBack());

        binding.cancelTripButton.setOnClickListener(v -> {
            cancelTrip();
            goBack();
        });

        binding.boardButton.setOnClickListener(v -> {
            v.animate().scaleX(0.95f).scaleY(0.95f).setDuration(80)
                    .withEndAction(() -> v.animate().scaleX(1f).scaleY(1f).setDuration(80).start())
                    .start();
            transitionToOngoing();
        });

        binding.endTripButton.setOnClickListener(v -> {
            v.animate().scaleX(0.95f).scaleY(0.95f).setDuration(80)
                    .withEndAction(() -> v.animate().scaleX(1f).scaleY(1f).setDuration(80).start())
                    .start();
            endTrip();
        });

        // Timeline toggle buttons
        binding.btnShowTimeline.setOnClickListener(v -> showTimeline());
        binding.btnShowMap.setOnClickListener(v -> showMapView());

        // External Navigation buttons
        binding.btnNavigatePickup.setOnClickListener(v -> openWalkingDirections());
        binding.btnNavigateDestination.setOnClickListener(v -> openDestinationDirections());
    }

    // ============================================================
    // Route Timeline
    // ============================================================

    /**
     * Initialize the route timeline RecyclerView.
     * Shows all stops vertically with a connected line.
     */
    private void setupTimeline() {
        List<Stop> stops = route != null ? route.getStops() : new ArrayList<>();
        if (stops.isEmpty()) {
            // No stops data — hide the toggle button
            binding.btnShowTimeline.setVisibility(View.GONE);
            return;
        }

        timelineAdapter = new LiveTimelineAdapter(stops);
        binding.timelineRecycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.timelineRecycler.setAdapter(timelineAdapter);

        // Set route name in timeline header
        String routeDisplay = (route.getOrigin() != null ? route.getOrigin() : "") +
                " → " + (route.getDestination() != null ? route.getDestination() : "");
        binding.timelineRouteName.setText(routeDisplay);

        // Tap a stop in timeline to select as pickup
        timelineAdapter.setOnStopClickListener((stop, position) -> {
            selectPickupStop(stop);
            timelineAdapter.setSelectedPickupIndex(position);
        });

        // Mark the initial pickup stop in the timeline
        if (pickupStopName != null) {
            for (int i = 0; i < stops.size(); i++) {
                if (stops.get(i).getName().equals(pickupStopName)) {
                    timelineAdapter.setSelectedPickupIndex(i);
                    break;
                }
            }
        }
    }

    /**
     * Show the route timeline overlay, hiding the map.
     */
    private void showTimeline() {
        isTimelineVisible = true;
        binding.timelineContainer.setVisibility(View.VISIBLE);
        binding.mapView.setVisibility(View.GONE);
        binding.btnShowTimeline.setVisibility(View.GONE);
    }

    /**
     * Show the map view, hiding the timeline.
     */
    private void showMapView() {
        isTimelineVisible = false;
        binding.timelineContainer.setVisibility(View.GONE);
        binding.mapView.setVisibility(View.VISIBLE);
        binding.btnShowTimeline.setVisibility(View.VISIBLE);
    }

    /**
     * Find the index of the nearest stop to the given lat/lon.
     * Used to determine which stop the driver is currently at.
     */
    private int findNearestStopIndex(double lat, double lon) {
        List<Stop> stops = route != null ? route.getStops() : null;
        if (stops == null || stops.isEmpty()) return -1;

        double minDist = Double.MAX_VALUE;
        int nearestIdx = -1;

        for (int i = 0; i < stops.size(); i++) {
            Stop s = stops.get(i);
            if (s.getLatitude() == 0 && s.getLongitude() == 0) continue;

            double dist = CairoLocations.haversineKm(lat, lon,
                    s.getLatitude(), s.getLongitude());
            if (dist < minDist) {
                minDist = dist;
                nearestIdx = i;
            }
        }

        return nearestIdx;
    }

    // ============================================================
    // State Transitions
    // ============================================================

    private void showWaitingState() {
        currentState = TripState.WAITING;
        binding.waitingState.setVisibility(View.VISIBLE);
        binding.ongoingState.setVisibility(View.GONE);

        String routeDisplay = (route.getOrigin() != null ? route.getOrigin() : "") +
                " → " + (route.getDestination() != null ? route.getDestination() : "");
        binding.waitingRouteName.setText(routeDisplay);

        if (activeDriverName != null) {
            binding.driverInfoCard.setVisibility(View.VISIBLE);
            binding.driverNameText.setText("🚐 " + activeDriverName);
            binding.driverStatusText.setText(getString(R.string.trip_waiting_for_driver));
            binding.waitingTitle.setText(getString(R.string.trip_waiting_for_driver));
        } else {
            binding.driverInfoCard.setVisibility(View.GONE);
            binding.waitingTitle.setText(getString(R.string.trip_waiting_no_driver));
        }
    }

    private void showBoardingPrompt(String driverName) {
        // [UX Redesign] Instead of hijacking the UI, we just gently notify the commuter
        Snackbar.make(binding.getRoot(), "🚐 " + driverName + " is arriving at your stop!", 
                      Snackbar.LENGTH_LONG).show();
    }

    private void transitionToOngoing() {
        currentState = TripState.ONGOING;
        binding.waitingState.setVisibility(View.GONE);
        binding.ongoingState.setVisibility(View.VISIBLE);

        String routeDisplay = (route.getOrigin() != null ? route.getOrigin() : "") +
                " → " + (route.getDestination() != null ? route.getDestination() : "");
        binding.ongoingRouteName.setText(routeDisplay);

        boardedAtMillis = SystemClock.elapsedRealtime();
        startTripTimer();

        // [BUGFIX] Actually inform the backend that the commuter has boarded 
        // to generate a tripHistoryId for when they end the trip.
        recordTripStart();

        Snackbar.make(binding.getRoot(), getString(R.string.trip_started), Snackbar.LENGTH_SHORT).show();
    }

    // ============================================================
    // Trip Timer
    // ============================================================

    private void startTripTimer() {
        timerRunnable = () -> {
            if (binding == null || currentState != TripState.ONGOING) return;

            long elapsed = SystemClock.elapsedRealtime() - boardedAtMillis;
            int totalSeconds = (int) (elapsed / 1000);
            int minutes = totalSeconds / 60;
            int seconds = totalSeconds % 60;

            binding.tripTimer.setText(String.format(Locale.US, "%d:%02d", minutes, seconds));
            timerHandler.postDelayed(timerRunnable, 1000);
        };

        timerHandler.post(timerRunnable);
    }

    private void stopTripTimer() {
        timerHandler.removeCallbacksAndMessages(null);
    }

    // ============================================================
    // C5 — ETA Live Countdown
    // ============================================================

    /**
     * Start a per-second countdown from totalSeconds.
     * Updates driverStatusText live between polls so the UI feels alive.
     */
    private void startEtaCountdown(int totalSeconds) {
        stopEtaCountdown();
        currentEtaSeconds = totalSeconds;

        etaCountdownRunnable = new Runnable() {
            @Override
            public void run() {
                if (binding == null || currentState != TripState.WAITING) return;
                if (currentEtaSeconds <= 0) return;

                currentEtaSeconds--;
                int minutes = currentEtaSeconds / 60;
                int secs = currentEtaSeconds % 60;

                String countdown;
                if (minutes > 0) {
                    countdown = String.format(Locale.US, "~%d min away", minutes);
                } else {
                    countdown = String.format(Locale.US, "Arriving in %ds", secs);
                }
                binding.driverStatusText.setText(countdown);

                if (currentEtaSeconds > 0) {
                    etaCountdownHandler.postDelayed(this, 1000);
                }
            }
        };
        etaCountdownHandler.postDelayed(etaCountdownRunnable, 1000);
    }

    private void stopEtaCountdown() {
        currentEtaSeconds = -1;
        if (etaCountdownRunnable != null) {
            etaCountdownHandler.removeCallbacks(etaCountdownRunnable);
        }
    }

    // ============================================================
    // Driver Proximity Polling
    // ============================================================

    private void startDriverPolling() {
        if (route == null || route.getId() == null) return;
        if (isPolling) return;
        isPolling = true;

        pollRunnable = () -> {
            if (binding != null && isPolling) {
                checkDriverProximity();
                pollHandler.postDelayed(pollRunnable, Constants.COMMUTER_DETAILS_POLL_INTERVAL);
            }
        };

        pollHandler.postDelayed(pollRunnable, Constants.COMMUTER_DETAILS_POLL_INTERVAL);
    }

    private void stopDriverPolling() {
        isPolling = false;
        pollHandler.removeCallbacksAndMessages(null);
        stopEtaCountdown();
    }

    private void checkDriverProximity() {
        if (!NetworkUtils.isNetworkAvailable(requireContext())) return;

        ApiClient.getAuthenticatedApiService(requireContext())
                .getActiveTrips(route.getId())
                .enqueue(new Callback<ActiveTripsResponse>() {
                    @Override
                    public void onResponse(Call<ActiveTripsResponse> call,
                                           Response<ActiveTripsResponse> response) {
                        if (binding == null) return;

                        if (response.isSuccessful() && response.body() != null
                                && response.body().getTotal() > 0) {
                            ActiveTripsResponse.ActiveTrip trip =
                                    response.body().getActiveTrips().get(0);

                            activeDriverName = trip.getDriverName();
                            activeDriverId = trip.getDriverId();
                            driverLat = trip.getLastLat();
                            driverLon = trip.getLastLon();

                            if (driverLat != null && driverLon != null) {
                                updateDriverOnMap(driverLat, driverLon, activeDriverName);

                                // Update timeline: highlight nearest stop to driver
                                if (timelineAdapter != null) {
                                    int nearestIdx = findNearestStopIndex(driverLat, driverLon);
                                    if (nearestIdx >= 0) {
                                        timelineAdapter.setCurrentStopIndex(nearestIdx);
                                        // Auto-scroll timeline to current stop
                                        if (isTimelineVisible) {
                                            binding.timelineRecycler.smoothScrollToPosition(nearestIdx);
                                        }
                                    }
                                }
                            }

                            if (currentState == TripState.WAITING) {
                                binding.driverInfoCard.setVisibility(View.VISIBLE);
                                binding.driverNameText.setText("\uD83D\uDE90 " + activeDriverName);
                                binding.waitingTitle.setText(getString(R.string.trip_waiting_for_driver));

                                if (driverLat != null && driverLon != null) {
                                    double distKm = CairoLocations.haversineKm(
                                            userLat, userLon, driverLat, driverLon);
                                    int etaMin = (int) Math.ceil((distKm / 25.0) * 60);

                                    String status;
                                    if (trip.isMoving()) {
                                        status = String.format(Locale.US, "%d min away \u2022 %.0f km/h",
                                                etaMin, trip.getSpeedKph());
                                    } else {
                                        status = String.format(Locale.US, "%.1f km away \u2022 stopped", distKm);
                                    }
                                    binding.driverStatusText.setText(status);

                                    // C5: Start live ETA countdown between polls
                                    if (trip.isMoving() && etaMin > 0) {
                                        startEtaCountdown(etaMin * 60);
                                    }

                                    if (distKm <= BOARDING_PROXIMITY_KM) {
                                        stopEtaCountdown();
                                        showBoardingPrompt(activeDriverName);
                                    }
                                }
                            }
                        } else {
                            if (currentState == TripState.WAITING) {
                                binding.driverInfoCard.setVisibility(View.GONE);
                                binding.waitingTitle.setText(getString(R.string.trip_waiting_no_driver));
                            }
                        }
                    }

                    @Override
                    public void onFailure(Call<ActiveTripsResponse> call, Throwable t) {}
                });
    }

    // ============================================================
    // Backend Trip Recording
    // ============================================================

    private void recordTripStart() {
        if (!NetworkUtils.isNetworkAvailable(requireContext())) return;

        int routeNumber = extractRouteNumber(route.getId());
        if (routeNumber < 0) return;

        RecordTripRequest request = new RecordTripRequest()
                .setRouteId(routeNumber)
                .setDriverId(activeDriverId)
                .setBoardingStop(pickupStopName != null ? pickupStopName : route.getOrigin())
                .setBoardingLatitude(userLat)
                .setBoardingLongitude(userLon);

        ApiClient.getAuthenticatedApiService(requireContext())
                .recordTrip(request)
                .enqueue(new Callback<RecordTripResponse>() {
                    @Override
                    public void onResponse(Call<RecordTripResponse> call,
                                           Response<RecordTripResponse> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            tripHistoryId = response.body().getTripHistoryId();
                        }
                    }

                    @Override
                    public void onFailure(Call<RecordTripResponse> call, Throwable t) {}
                });
    }

    private void endTrip() {
        stopTripTimer();
        stopDriverPolling();

        if (tripHistoryId > 0 && NetworkUtils.isNetworkAvailable(requireContext())) {
            ApiClient.getAuthenticatedApiService(requireContext())
                    .completeTrip(tripHistoryId,
                            route.getDestination(),
                            userLat, userLon)
                    .enqueue(new Callback<ApiResponse>() {
                        @Override
                        public void onResponse(Call<ApiResponse> call, Response<ApiResponse> response) {}

                        @Override
                        public void onFailure(Call<ApiResponse> call, Throwable t) {}
                    });
        }

        Snackbar.make(binding.getRoot(), getString(R.string.trip_ended), Snackbar.LENGTH_SHORT).show();
        showRatingDialog();
    }

    private void cancelTrip() {
        stopTripTimer();
        stopDriverPolling();
        Snackbar.make(binding.getRoot(), getString(R.string.trip_cancelled), Snackbar.LENGTH_SHORT).show();
    }

    // ============================================================
    // Navigation
    // ============================================================

    private void openWalkingDirections() {
        if (route == null || binding == null) return;

        double distKm = CairoLocations.haversineKm(userLat, userLon, pickupLat, pickupLon);

        if (distKm <= BOARDING_PROXIMITY_KM) {
            updateWalkingHint(distKm);
        } else {
            updateWalkingHint(distKm);

            try {
                String uri = String.format(Locale.US,
                        "google.navigation:q=%f,%f&mode=w", pickupLat, pickupLon);
                Intent mapIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(uri));
                mapIntent.setPackage("com.google.android.apps.maps");
                if (mapIntent.resolveActivity(requireContext().getPackageManager()) != null) {
                    startActivity(mapIntent);
                } else {
                    String url = String.format(Locale.US,
                            "https://www.google.com/maps/dir/?api=1&destination=%f,%f&travelmode=walking",
                            pickupLat, pickupLon);
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                }
            } catch (Exception e) {
                Snackbar.make(binding.getRoot(), "Could not open maps", Snackbar.LENGTH_SHORT).show();
            }
        }
    }

    private void openDestinationDirections() {
        if (route == null || binding == null) return;
        
        List<Stop> stops = route.getStops();
        if (stops == null || stops.isEmpty()) {
            Snackbar.make(binding.getRoot(), "Destination coordinates unavailable", Snackbar.LENGTH_SHORT).show();
            return;
        }
        
        Stop dest = stops.get(stops.size() - 1);
        try {
            String uri = String.format(Locale.US, "google.navigation:q=%f,%f&mode=d", dest.getLatitude(), dest.getLongitude());
            Intent mapIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(uri));
            mapIntent.setPackage("com.google.android.apps.maps");
            if (mapIntent.resolveActivity(requireContext().getPackageManager()) != null) {
                startActivity(mapIntent);
            } else {
                String url = String.format(Locale.US,
                        "https://www.google.com/maps/dir/?api=1&destination=%f,%f&travelmode=driving",
                        dest.getLatitude(), dest.getLongitude());
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
            }
        } catch (Exception e) {
            Snackbar.make(binding.getRoot(), "Could not open maps", Snackbar.LENGTH_SHORT).show();
        }
    }

    // ============================================================
    // Rating Dialog
    // ============================================================

    private void showRatingDialog() {
        RateDriverDialogFragment dialog = RateDriverDialogFragment.newInstance(
                tripHistoryId,
                activeDriverName != null ? activeDriverName : "Driver"
        );

        dialog.setOnRatingCompleteListener(() -> goBack());

        dialog.show(getParentFragmentManager(), "rate_driver");
    }

    // ============================================================
    // Helpers
    // ============================================================

    private int extractRouteNumber(String routeId) {
        if (routeId == null) return -1;
        String digits = routeId.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) return -1;
        return Integer.parseInt(digits);
    }

    private void goBack() {
        stopDriverPolling();
        stopTripTimer();
        if (getParentFragmentManager().getBackStackEntryCount() > 0) {
            getParentFragmentManager().popBackStack();
        }
    }

    // ============================================================
    // Lifecycle
    // ============================================================

    @Override
    public void onResume() {
        super.onResume();
        if (binding != null && binding.mapView != null) binding.mapView.onResume();
        if (!isPolling && currentState != TripState.ONGOING) startDriverPolling();
    }

    @Override
    public void onPause() {
        super.onPause();
        if (binding != null && binding.mapView != null) binding.mapView.onPause();
    }

    @Override
    public void onDestroyView() {
        stopDriverPolling();
        stopTripTimer();
        if (binding != null && binding.mapView != null) binding.mapView.onDestroy();
        binding = null;
        super.onDestroyView();
    }

    @Override
    public void onLowMemory() {
        super.onLowMemory();
        if (binding != null && binding.mapView != null) binding.mapView.onLowMemory();
    }
}
