package com.dnervecairo.commuter.fragments;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.dnervecairo.commuter.R;
import com.dnervecairo.commuter.adapters.RoutesAdapter;
import com.dnervecairo.commuter.api.ApiClient;
import com.dnervecairo.commuter.api.responses.AddFavoriteResponse;
import com.dnervecairo.commuter.api.responses.NearbyRoutesResponse;
import com.dnervecairo.commuter.api.responses.RemoveFavoriteResponse;
import com.dnervecairo.commuter.databinding.FragmentHomeBinding;
import com.dnervecairo.commuter.models.Route;
import com.dnervecairo.commuter.utils.Constants;
import com.dnervecairo.commuter.utils.NetworkUtils;
import com.dnervecairo.commuter.utils.SessionManager;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import android.os.Handler;
import android.os.Looper;

import com.dnervecairo.commuter.api.responses.ActiveTripsResponse;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class HomeFragment extends Fragment implements OnMapReadyCallback, RoutesAdapter.OnRouteClickListener {

    private static final int LOCATION_PERMISSION_REQUEST = 1001;

    private FragmentHomeBinding binding;
    private GoogleMap googleMap;
    private FusedLocationProviderClient fusedLocationClient;
    private BottomSheetBehavior<View> bottomSheetBehavior;
    private RoutesAdapter routesAdapter;
    private SessionManager sessionManager;

    private double currentLat = Constants.DEFAULT_LATITUDE;
    private double currentLon = Constants.DEFAULT_LONGITUDE;

    // C4: Nearby driver markers
    private final List<Marker> driverMarkers = new ArrayList<>();
    private final Handler driverPollHandler = new Handler(Looper.getMainLooper());
    private Runnable driverPollRunnable;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        sessionManager = SessionManager.getInstance(requireContext());
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity());

        setupUI();
        setupMap();
        setupBottomSheet();
        setupRecyclerView();
        setupListeners();
        startEntryAnimations();
        startNearbyDriverPolling();
    }

    private void setupUI() {
        String firstName = sessionManager.getFirstName();
        if (firstName != null && !firstName.isEmpty()) {
            binding.greetingText.setText(getString(R.string.home_greeting, firstName));
        } else {
            binding.greetingText.setText(getString(R.string.home_greeting_default));
        }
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
        bottomSheetBehavior.setPeekHeight((int) getResources().getDimension(R.dimen.bottom_sheet_peek_height));
        bottomSheetBehavior.setHideable(false);

        bottomSheetBehavior.addBottomSheetCallback(new BottomSheetBehavior.BottomSheetCallback() {
            @Override
            public void onStateChanged(@NonNull View bottomSheet, int newState) {}

            @Override
            public void onSlide(@NonNull View bottomSheet, float slideOffset) {
                if (binding.myLocationFab != null) {
                    binding.myLocationFab.setAlpha(1 - slideOffset);
                }
            }
        });
    }

    private void setupRecyclerView() {
        routesAdapter = new RoutesAdapter(requireContext(), this);
        binding.routesRecyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.routesRecyclerView.setAdapter(routesAdapter);
        binding.routesRecyclerView.setNestedScrollingEnabled(true);
    }

    private void setupListeners() {
        binding.searchCard.setOnClickListener(v -> {
            if (getActivity() != null) {
                BottomNavigationView bottomNav = getActivity().findViewById(R.id.bottom_nav);
                if (bottomNav != null) {
                    bottomNav.setSelectedItemId(R.id.nav_search);
                }
            }
        });

        if (binding.myLocationFab != null) {
            binding.myLocationFab.setOnClickListener(v -> {
                v.animate().scaleX(0.9f).scaleY(0.9f).setDuration(100)
                        .withEndAction(() -> v.animate().scaleX(1f).scaleY(1f).setDuration(100).start())
                        .start();
                centerOnMyLocation();
            });
        }

        if (binding.swipeRefresh != null) {
            binding.swipeRefresh.setOnRefreshListener(this::loadNearbyRoutes);
            binding.swipeRefresh.setColorSchemeResources(R.color.primary, R.color.secondary);
        }
    }

    private void startEntryAnimations() {
        binding.greetingText.setAlpha(0f);
        binding.greetingText.animate().alpha(1f).setDuration(300).start();

        binding.searchCard.setTranslationY(50);
        binding.searchCard.setAlpha(0f);
        binding.searchCard.animate()
                .translationY(0).alpha(1f)
                .setDuration(400).setStartDelay(100).start();

        binding.bottomSheet.setTranslationY(100);
        binding.bottomSheet.animate()
                .translationY(0).setDuration(500).setStartDelay(200).start();
    }

    @Override
    public void onMapReady(@NonNull GoogleMap map) {
        googleMap = map;
        googleMap.getUiSettings().setZoomControlsEnabled(false);
        googleMap.getUiSettings().setMapToolbarEnabled(false);
        googleMap.getUiSettings().setCompassEnabled(true);

        if (checkLocationPermission()) {
            enableMyLocation();
            getCurrentLocation();
        } else {
            requestLocationPermission();
            moveCameraToLocation(currentLat, currentLon, Constants.DEFAULT_ZOOM);
            loadNearbyRoutes();
        }
    }

    private boolean checkLocationPermission() {
        return ActivityCompat.checkSelfPermission(requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    private void requestLocationPermission() {
        requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, LOCATION_PERMISSION_REQUEST);
    }

    private void enableMyLocation() {
        if (googleMap != null && checkLocationPermission()) {
            googleMap.setMyLocationEnabled(true);
            googleMap.getUiSettings().setMyLocationButtonEnabled(false);
        }
    }

    private void getCurrentLocation() {
        if (!checkLocationPermission()) return;
        fusedLocationClient.getLastLocation()
                .addOnSuccessListener(requireActivity(), location -> {
                    if (location != null) {
                        currentLat = location.getLatitude();
                        currentLon = location.getLongitude();
                        moveCameraToLocation(currentLat, currentLon, Constants.DEFAULT_ZOOM);
                    }
                    loadNearbyRoutes();
                })
                .addOnFailureListener(e -> loadNearbyRoutes());
    }

    private void centerOnMyLocation() {
        if (!checkLocationPermission()) {
            requestLocationPermission();
            return;
        }
        fusedLocationClient.getLastLocation()
                .addOnSuccessListener(requireActivity(), location -> {
                    if (location != null) {
                        currentLat = location.getLatitude();
                        currentLon = location.getLongitude();
                        moveCameraToLocation(currentLat, currentLon, Constants.MAX_ZOOM);
                    }
                });
    }

    private void moveCameraToLocation(double lat, double lon, float zoom) {
        if (googleMap != null) {
            googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(new LatLng(lat, lon), zoom));
        }
    }

    private void loadNearbyRoutes() {
        setLoading(true);
        if (!NetworkUtils.isNetworkAvailable(requireContext())) {
            setLoading(false);
            showError(getString(R.string.error_network));
            showEmptyState();
            return;
        }

        ApiClient.getAuthenticatedApiService(requireContext())
                .getNearbyRoutes(currentLat, currentLon, Constants.DEFAULT_SEARCH_RADIUS_KM)
                .enqueue(new Callback<NearbyRoutesResponse>() {
                    @Override
                    public void onResponse(Call<NearbyRoutesResponse> call, Response<NearbyRoutesResponse> response) {
                        setLoading(false);
                        if (response.isSuccessful() && response.body() != null
                                && response.body().getRoutes() != null) {
                            List<Route> routes = mapNearbyToRoutes(response.body().getRoutes());
                            displayRoutes(routes);
                        } else {
                            showEmptyState();
                        }
                    }

                    @Override
                    public void onFailure(Call<NearbyRoutesResponse> call, Throwable t) {
                        setLoading(false);
                        showEmptyState();
                    }
                });
    }

    private List<Route> mapNearbyToRoutes(List<NearbyRoutesResponse.NearbyRouteItem> items) {
        List<Route> routes = new ArrayList<>();
        for (NearbyRoutesResponse.NearbyRouteItem item : items) {
            Route route = new Route();
            route.setId(item.getRouteId());
            route.setName(item.getStartName() + " → " + item.getEndName());
            route.setOrigin(item.getStartName());
            route.setDestination(item.getEndName());
            route.setEstimatedTimeMinutes(item.getEstimatedDuration());
            route.setDistanceKm(item.getDistanceKm());
            if (item.getFareEgp() != null) {
                route.setFareAmount(item.getFareEgp());
            }
            routes.add(route);
        }
        return routes;
    }

    private void displayRoutes(List<Route> routes) {
        if (routes.isEmpty()) {
            showEmptyState();
        } else {
            hideEmptyState();
            routesAdapter.setRoutes(routes);
        }
    }

    private void setLoading(boolean loading) {
        if (binding.swipeRefresh != null) binding.swipeRefresh.setRefreshing(loading);
        binding.loadingIndicator.setVisibility(loading ? View.VISIBLE : View.GONE);
    }

    private void showEmptyState() {
        binding.emptyState.setVisibility(View.VISIBLE);
        binding.routesRecyclerView.setVisibility(View.GONE);
    }

    private void hideEmptyState() {
        binding.emptyState.setVisibility(View.GONE);
        binding.routesRecyclerView.setVisibility(View.VISIBLE);
    }

    private void showError(String message) {
        Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
    }

    private void openRouteDetails(Route route) {
        RouteDetailsFragment detailsFragment = new RouteDetailsFragment();
        Bundle args = new Bundle();
        args.putParcelable("route", route);
        detailsFragment.setArguments(args);

        getParentFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, detailsFragment)
                .addToBackStack("route_details")
                .commit();
    }

    /**
     * Extract numeric part from route ID string.
     * "route_012" → 12, "route_001" → 1, "abc" → -1
     */
    private int extractRouteNumber(String routeId) {
        if (routeId == null) return -1;
        String digits = routeId.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) return -1;
        return Integer.parseInt(digits);
    }

    @Override
    public void onRouteClick(Route route) {
        openRouteDetails(route);
    }

    @Override
    public void onFavoriteClick(Route route, int position) {
        boolean newState = !route.isFavorite();
        route.setFavorite(newState);
        routesAdapter.notifyItemChanged(position);

        int routeNumber = extractRouteNumber(route.getId());
        if (routeNumber < 0) return;

        if (newState) {
            Map<String, Integer> body = new HashMap<>();
            body.put("route_id", routeNumber);
            ApiClient.getAuthenticatedApiService(requireContext())
                    .addFavorite(body)
                    .enqueue(new Callback<AddFavoriteResponse>() {
                        @Override
                        public void onResponse(Call<AddFavoriteResponse> call, Response<AddFavoriteResponse> response) {
                            Snackbar.make(binding.getRoot(),
                                    getString(R.string.favorites_added), Snackbar.LENGTH_SHORT).show();
                        }

                        @Override
                        public void onFailure(Call<AddFavoriteResponse> call, Throwable t) {
                            route.setFavorite(false);
                            routesAdapter.notifyItemChanged(position);
                            Snackbar.make(binding.getRoot(),
                                    getString(R.string.error_generic), Snackbar.LENGTH_SHORT).show();
                        }
                    });
        } else {
            ApiClient.getAuthenticatedApiService(requireContext())
                    .removeFavorite(routeNumber)
                    .enqueue(new Callback<RemoveFavoriteResponse>() {
                        @Override
                        public void onResponse(Call<RemoveFavoriteResponse> call, Response<RemoveFavoriteResponse> response) {
                            Snackbar.make(binding.getRoot(),
                                    getString(R.string.favorites_removed), Snackbar.LENGTH_SHORT).show();
                        }

                        @Override
                        public void onFailure(Call<RemoveFavoriteResponse> call, Throwable t) {
                            route.setFavorite(true);
                            routesAdapter.notifyItemChanged(position);
                            Snackbar.make(binding.getRoot(),
                                    getString(R.string.error_generic), Snackbar.LENGTH_SHORT).show();
                        }
                    });
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        if (requestCode == LOCATION_PERMISSION_REQUEST && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            enableMyLocation();
            getCurrentLocation();
        }
    }

    @Override public void onResume() { super.onResume(); if (binding != null && binding.mapView != null) binding.mapView.onResume(); }
    @Override public void onPause() { super.onPause(); if (binding != null && binding.mapView != null) binding.mapView.onPause(); }
    @Override public void onLowMemory() { super.onLowMemory(); if (binding != null && binding.mapView != null) binding.mapView.onLowMemory(); }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        driverPollHandler.removeCallbacks(driverPollRunnable);
        for (Marker m : driverMarkers) m.remove();
        driverMarkers.clear();
        if (binding != null && binding.mapView != null) binding.mapView.onDestroy();
        binding = null;
    }

    // ============================================================
    // C4 — Nearby Driver Markers on Home Map
    // ============================================================

    private void startNearbyDriverPolling() {
        driverPollRunnable = new Runnable() {
            @Override
            public void run() {
                if (binding == null) return;
                fetchNearbyDrivers();
                driverPollHandler.postDelayed(this, 30_000);
            }
        };
        fetchNearbyDrivers(); // Immediate fetch on load
        driverPollHandler.postDelayed(driverPollRunnable, 30_000);
    }

    private void fetchNearbyDrivers() {
        if (googleMap == null || !NetworkUtils.isNetworkAvailable(requireContext())) return;

        ApiClient.getAuthenticatedApiService(requireContext())
                .getActiveTrips(null)
                .enqueue(new Callback<ActiveTripsResponse>() {
                    @Override
                    public void onResponse(Call<ActiveTripsResponse> call,
                                           Response<ActiveTripsResponse> response) {
                        if (binding == null || googleMap == null) return;
                        if (response.isSuccessful() && response.body() != null) {
                            showNearbyDrivers(response.body().getActiveTrips());
                        }
                    }

                    @Override
                    public void onFailure(Call<ActiveTripsResponse> call, Throwable t) {}
                });
    }

    private void showNearbyDrivers(List<ActiveTripsResponse.ActiveTrip> trips) {
        for (Marker m : driverMarkers) m.remove();
        driverMarkers.clear();

        if (trips == null || googleMap == null) return;

        for (ActiveTripsResponse.ActiveTrip trip : trips) {
            if (trip.getLastLat() == null || trip.getLastLon() == null) continue;

            LatLng pos = new LatLng(trip.getLastLat(), trip.getLastLon());
            String title = "\uD83D\uDE90 " + trip.getDriverName();
            String snippet = trip.isMoving()
                    ? String.format(Locale.getDefault(), "%.0f km/h", trip.getSpeedKph())
                    : "Stopped";

            Marker marker = googleMap.addMarker(new MarkerOptions()
                    .position(pos)
                    .title(title)
                    .snippet(snippet)
                    .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)));

            if (marker != null) driverMarkers.add(marker);
        }
    }
}
