package com.dnervecairo.commuter.fragments;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.dnervecairo.commuter.R;
import com.dnervecairo.commuter.adapters.RecentSearchAdapter;
import com.dnervecairo.commuter.adapters.RoutesAdapter;
import com.dnervecairo.commuter.api.ApiClient;
import com.dnervecairo.commuter.api.responses.ActiveTripsResponse;
import com.dnervecairo.commuter.api.responses.AddFavoriteResponse;
import com.dnervecairo.commuter.api.responses.NearbyRoutesResponse;
import com.dnervecairo.commuter.api.responses.RemoveFavoriteResponse;
import com.dnervecairo.commuter.databinding.FragmentSearchBinding;
import com.dnervecairo.commuter.models.Route;
import com.dnervecairo.commuter.utils.CairoLocations;
import com.dnervecairo.commuter.utils.Constants;
import com.dnervecairo.commuter.utils.NetworkUtils;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Smart search with live driver tracking.
 *
 * After search results display, polls GET /trips/active every 30 seconds
 * to show which routes have active drivers with 🟢 badge.
 */
public class SearchFragment extends Fragment implements RoutesAdapter.OnRouteClickListener {

    private FragmentSearchBinding binding;
    private RoutesAdapter routesAdapter;
    private RecentSearchAdapter recentSearchAdapter;
    private List<String> recentSearches = new ArrayList<>();

    private List<NearbyRoutesResponse.NearbyRouteItem> cachedAllRoutes = new ArrayList<>();

    private FusedLocationProviderClient fusedLocationClient;
    private double userLat = Constants.DEFAULT_LATITUDE;
    private double userLon = Constants.DEFAULT_LONGITUDE;

    /** Current search results for live badge updates */
    private List<Route> currentResults = new ArrayList<>();

    /** Handler for periodic active trip polling */
    private final Handler pollHandler = new Handler(Looper.getMainLooper());
    private Runnable pollRunnable;
    private boolean isPolling = false;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentSearchBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity());

        setupRecyclerViews();
        setupListeners();
        loadRecentSearches();
        startEntryAnimations();
        getUserLocation();
        prefetchRoutes();
    }

    private void getUserLocation() {
        if (ActivityCompat.checkSelfPermission(requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        fusedLocationClient.getLastLocation()
                .addOnSuccessListener(requireActivity(), location -> {
                    if (location != null) {
                        userLat = location.getLatitude();
                        userLon = location.getLongitude();
                    }
                });
    }

    private void setupRecyclerViews() {
        routesAdapter = new RoutesAdapter(requireContext(), this);
        binding.resultsRecyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.resultsRecyclerView.setAdapter(routesAdapter);

        recentSearchAdapter = new RecentSearchAdapter(recentSearches, query -> {
            binding.destinationInput.setText(query);
            performSearch();
        });
        binding.recentSearchesRecyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recentSearchesRecyclerView.setAdapter(recentSearchAdapter);
    }

    private void setupListeners() {
        binding.backButton.setOnClickListener(v -> {
            if (getActivity() != null) {
                BottomNavigationView bottomNav = getActivity().findViewById(R.id.bottom_nav);
                if (bottomNav != null) {
                    bottomNav.setSelectedItemId(R.id.nav_home);
                }
            }
        });

        binding.originInput.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void afterTextChanged(Editable s) { updateSearchButtonState(); }
        });

        binding.destinationInput.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void afterTextChanged(Editable s) { updateSearchButtonState(); }
        });

        binding.destinationInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                performSearch();
                return true;
            }
            return false;
        });

        binding.swapButton.setOnClickListener(v -> {
            v.animate().rotationBy(180).setDuration(200).start();
            String origin = binding.originInput.getText().toString();
            String destination = binding.destinationInput.getText().toString();
            binding.originInput.setText(destination);
            binding.destinationInput.setText(origin);
        });

        binding.searchButton.setOnClickListener(v -> {
            v.animate().scaleX(0.95f).scaleY(0.95f).setDuration(80)
                    .withEndAction(() -> v.animate().scaleX(1f).scaleY(1f).setDuration(80).start())
                    .start();
            performSearch();
        });

        binding.clearRecentButton.setOnClickListener(v -> {
            recentSearches.clear();
            recentSearchAdapter.notifyDataSetChanged();
            binding.recentSearchesSection.setVisibility(View.GONE);
        });

        binding.myLocationButton.setOnClickListener(v ->
                binding.originInput.setText(getString(R.string.map_my_location)));
    }

    private void prefetchRoutes() {
        if (!NetworkUtils.isNetworkAvailable(requireContext())) return;

        ApiClient.getAuthenticatedApiService(requireContext())
                .getAllRoutes()
                .enqueue(new Callback<List<NearbyRoutesResponse.NearbyRouteItem>>() {
                    @Override
                    public void onResponse(Call<List<NearbyRoutesResponse.NearbyRouteItem>> call,
                                           Response<List<NearbyRoutesResponse.NearbyRouteItem>> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            cachedAllRoutes.clear();
                            cachedAllRoutes.addAll(response.body());
                        }
                    }

                    @Override
                    public void onFailure(Call<List<NearbyRoutesResponse.NearbyRouteItem>> call, Throwable t) {}
                });
    }

    private void startEntryAnimations() {
        binding.searchCard.setTranslationY(-50);
        binding.searchCard.setAlpha(0f);
        binding.searchCard.animate().translationY(0).alpha(1f).setDuration(300).start();

        binding.recentSearchesSection.setTranslationY(30);
        binding.recentSearchesSection.setAlpha(0f);
        binding.recentSearchesSection.animate()
                .translationY(0).alpha(1f).setDuration(300).setStartDelay(100).start();
    }

    private void updateSearchButtonState() {
        String destination = binding.destinationInput.getText().toString().trim();
        binding.searchButton.setEnabled(!destination.isEmpty());
    }

    private void performSearch() {
        String origin = binding.originInput.getText().toString().trim();
        String destination = binding.destinationInput.getText().toString().trim();

        if (destination.isEmpty()) {
            binding.destinationInputLayout.setError(getString(R.string.search_destination_placeholder));
            return;
        }

        if (!recentSearches.contains(destination)) {
            recentSearches.add(0, destination);
            if (recentSearches.size() > 10) recentSearches.remove(10);
            recentSearchAdapter.notifyDataSetChanged();
        }

        showResultsSection();
        stopActiveTripsPolling();

        if (!cachedAllRoutes.isEmpty()) {
            currentResults = smartFilterRoutes(cachedAllRoutes, origin, destination);
            displayResults(currentResults);
            checkActiveDrivers();
            startActiveTripsPolling();
            return;
        }

        setLoading(true);
        if (!NetworkUtils.isNetworkAvailable(requireContext())) {
            setLoading(false);
            showError(getString(R.string.error_network));
            showEmptyResults();
            return;
        }

        ApiClient.getAuthenticatedApiService(requireContext())
                .getAllRoutes()
                .enqueue(new Callback<List<NearbyRoutesResponse.NearbyRouteItem>>() {
                    @Override
                    public void onResponse(Call<List<NearbyRoutesResponse.NearbyRouteItem>> call,
                                           Response<List<NearbyRoutesResponse.NearbyRouteItem>> response) {
                        setLoading(false);
                        if (response.isSuccessful() && response.body() != null) {
                            cachedAllRoutes.clear();
                            cachedAllRoutes.addAll(response.body());
                            currentResults = smartFilterRoutes(cachedAllRoutes, origin, destination);
                            displayResults(currentResults);
                            checkActiveDrivers();
                            startActiveTripsPolling();
                        } else {
                            showEmptyResults();
                        }
                    }

                    @Override
                    public void onFailure(Call<List<NearbyRoutesResponse.NearbyRouteItem>> call, Throwable t) {
                        setLoading(false);
                        showEmptyResults();
                    }
                });
    }

    // ============================================================
    // Live Driver Tracking — Polling
    // ============================================================

    /**
     * Check for active drivers on the routes in current search results.
     * Updates route names with 🟢 Live Driver badge.
     */
    private void checkActiveDrivers() {
        if (currentResults.isEmpty() || !NetworkUtils.isNetworkAvailable(requireContext())) return;

        // Get unique route IDs from results
        Set<String> routeIds = new HashSet<>();
        for (Route route : currentResults) {
            if (route.getId() != null) routeIds.add(route.getId());
        }

        // Poll each route for active trips
        for (String routeId : routeIds) {
            ApiClient.getAuthenticatedApiService(requireContext())
                    .getActiveTrips(routeId)
                    .enqueue(new Callback<ActiveTripsResponse>() {
                        @Override
                        public void onResponse(Call<ActiveTripsResponse> call,
                                               Response<ActiveTripsResponse> response) {
                            if (binding == null) return;
                            if (response.isSuccessful() && response.body() != null
                                    && response.body().getTotal() > 0) {
                                updateRoutesWithLiveDriver(routeId, response.body());
                            }
                        }

                        @Override
                        public void onFailure(Call<ActiveTripsResponse> call, Throwable t) {
                            // Silent fail — no live data is fine
                        }
                    });
        }
    }

    /**
     * Update route cards that have active drivers.
     * Prepends "🟢 Live Driver" info to the route name.
     */
    private void updateRoutesWithLiveDriver(String routeId, ActiveTripsResponse response) {
        boolean updated = false;

        for (int i = 0; i < currentResults.size(); i++) {
            Route route = currentResults.get(i);
            if (routeId.equals(route.getId())) {
                String currentName = route.getName();

                // Don't double-add the badge
                if (currentName != null && !currentName.startsWith("🟢")) {
                    ActiveTripsResponse.ActiveTrip activeTrip = response.getActiveTrips().get(0);
                    String driverInfo = String.format("🟢 %s driving • %d min ago",
                            activeTrip.getDriverName(),
                            activeTrip.getMinutesActive());

                    route.setName(driverInfo + "\n" + currentName);
                    updated = true;
                }
            }
        }

        if (updated) {
            routesAdapter.notifyDataSetChanged();
        }
    }

    /** Start polling for active trips every 30 seconds */
    private void startActiveTripsPolling() {
        if (isPolling) return;
        isPolling = true;

        pollRunnable = () -> {
            if (binding != null && isPolling) {
                checkActiveDrivers();
                pollHandler.postDelayed(pollRunnable, Constants.COMMUTER_SEARCH_POLL_INTERVAL);
            }
        };

        pollHandler.postDelayed(pollRunnable, Constants.COMMUTER_SEARCH_POLL_INTERVAL);
    }

    /** Stop polling when leaving search or destroying view */
    private void stopActiveTripsPolling() {
        isPolling = false;
        pollHandler.removeCallbacksAndMessages(null);
    }

    // ============================================================
    // Smart Search Logic
    // ============================================================

    private List<Route> smartFilterRoutes(List<NearbyRoutesResponse.NearbyRouteItem> allRoutes,
                                          String originQuery, String destQuery) {
        String destLower = destQuery.toLowerCase(Locale.ROOT);
        String originLower = originQuery.isEmpty() ? "" : originQuery.toLowerCase(Locale.ROOT);

        double searchLat = userLat;
        double searchLon = userLon;

        if (!originLower.isEmpty()
                && !originLower.equals(getString(R.string.map_my_location).toLowerCase(Locale.ROOT))) {
            double[] originCoords = CairoLocations.getCoordinates(originQuery);
            if (originCoords != null) {
                searchLat = originCoords[0];
                searchLon = originCoords[1];
            }
        }

        List<RouteWithWalking> candidates = new ArrayList<>();

        for (NearbyRoutesResponse.NearbyRouteItem item : allRoutes) {
            String startName = item.getStartName().toLowerCase(Locale.ROOT);
            String endName = item.getEndName().toLowerCase(Locale.ROOT);

            boolean destMatch = endName.contains(destLower);
            if (!destMatch) continue;

            if (!originLower.isEmpty()
                    && !originLower.equals(getString(R.string.map_my_location).toLowerCase(Locale.ROOT))) {
                boolean originMatch = startName.contains(originLower) || endName.contains(originLower);
                if (!originMatch) continue;
            }

            double walkStraight = 0;
            if (item.getOriginLat() != null && item.getOriginLon() != null) {
                walkStraight = CairoLocations.haversineKm(
                        searchLat, searchLon, item.getOriginLat(), item.getOriginLon());
            }

            double walkRoad = CairoLocations.roadDistanceKm(walkStraight);
            int walkMinutes = CairoLocations.walkingTimeMinutes(walkRoad);

            Route route = new Route();
            route.setId(item.getRouteId());
            route.setOrigin(item.getStartName());
            route.setDestination(item.getEndName());
            route.setEstimatedTimeMinutes(item.getEstimatedDuration());
            route.setDistanceKm(item.getDistanceKm());
            if (item.getFareEgp() != null) route.setFareAmount(item.getFareEgp());

            if (walkMinutes <= 1) {
                route.setName(item.getStartName() + " → " + item.getEndName());
            } else {
                route.setName(String.format("🚶 %d min walk • %s → %s",
                        walkMinutes, item.getStartName(), item.getEndName()));
            }

            candidates.add(new RouteWithWalking(route, walkRoad));
        }

        Collections.sort(candidates, (a, b) -> Double.compare(a.walkingDistanceKm, b.walkingDistanceKm));

        List<Route> results = new ArrayList<>();
        for (RouteWithWalking rw : candidates) {
            results.add(rw.route);
        }
        return results;
    }

    private static class RouteWithWalking {
        final Route route;
        final double walkingDistanceKm;
        RouteWithWalking(Route route, double walkingDistanceKm) {
            this.route = route;
            this.walkingDistanceKm = walkingDistanceKm;
        }
    }

    // ============================================================
    // UI Helpers
    // ============================================================

    private void displayResults(List<Route> routes) {
        if (routes.isEmpty()) {
            showEmptyResults();
        } else {
            hideEmptyResults();
            binding.resultsCount.setText(routes.size() == 1
                    ? getString(R.string.search_results_single)
                    : getString(R.string.search_results, routes.size()));
            routesAdapter.setRoutes(routes);
        }
    }

    private void loadRecentSearches() {
        recentSearches.add("Maadi");
        recentSearches.add("Helwan");
        recentSearches.add("Nasr City");
        recentSearchAdapter.notifyDataSetChanged();
        if (!recentSearches.isEmpty()) {
            binding.recentSearchesSection.setVisibility(View.VISIBLE);
        }
    }

    private void setLoading(boolean loading) {
        binding.loadingIndicator.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.searchButton.setEnabled(!loading);
    }

    private void showResultsSection() {
        binding.recentSearchesSection.setVisibility(View.GONE);
        binding.resultsSection.setVisibility(View.VISIBLE);
    }

    private void showEmptyResults() {
        binding.emptyResultsView.setVisibility(View.VISIBLE);
        binding.resultsRecyclerView.setVisibility(View.GONE);
    }

    private void hideEmptyResults() {
        binding.emptyResultsView.setVisibility(View.GONE);
        binding.resultsRecyclerView.setVisibility(View.VISIBLE);
    }

    private void showError(String message) {
        Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
    }

    // ============================================================
    // Favorites
    // ============================================================

    private int extractRouteNumber(String routeId) {
        if (routeId == null) return -1;
        String digits = routeId.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) return -1;
        return Integer.parseInt(digits);
    }

    @Override
    public void onRouteClick(Route route) {
        stopActiveTripsPolling();
        RouteDetailsFragment detailsFragment = new RouteDetailsFragment();
        Bundle args = new Bundle();
        args.putParcelable("route", route);
        detailsFragment.setArguments(args);
        getParentFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, detailsFragment)
                .addToBackStack("route_details")
                .commit();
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
                            if (binding != null) Snackbar.make(binding.getRoot(),
                                    getString(R.string.favorites_added), Snackbar.LENGTH_SHORT).show();
                        }

                        @Override
                        public void onFailure(Call<AddFavoriteResponse> call, Throwable t) {
                            route.setFavorite(false);
                            routesAdapter.notifyItemChanged(position);
                        }
                    });
        } else {
            ApiClient.getAuthenticatedApiService(requireContext())
                    .removeFavorite(routeNumber)
                    .enqueue(new Callback<RemoveFavoriteResponse>() {
                        @Override
                        public void onResponse(Call<RemoveFavoriteResponse> call, Response<RemoveFavoriteResponse> response) {
                            if (binding != null) Snackbar.make(binding.getRoot(),
                                    getString(R.string.favorites_removed), Snackbar.LENGTH_SHORT).show();
                        }

                        @Override
                        public void onFailure(Call<RemoveFavoriteResponse> call, Throwable t) {
                            route.setFavorite(true);
                            routesAdapter.notifyItemChanged(position);
                        }
                    });
        }
    }

    @Override
    public void onDestroyView() {
        stopActiveTripsPolling();
        super.onDestroyView();
        binding = null;
    }

    private abstract static class SimpleTextWatcher implements TextWatcher {
        @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
        @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
    }
}
