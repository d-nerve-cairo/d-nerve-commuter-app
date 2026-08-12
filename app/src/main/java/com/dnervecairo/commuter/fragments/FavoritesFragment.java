package com.dnervecairo.commuter.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.dnervecairo.commuter.R;
import com.dnervecairo.commuter.adapters.FavoritesAdapter;
import com.dnervecairo.commuter.api.ApiClient;
import com.dnervecairo.commuter.api.responses.AddFavoriteResponse;
import com.dnervecairo.commuter.api.responses.FavoritesListResponse;
import com.dnervecairo.commuter.api.responses.RemoveFavoriteResponse;
import com.dnervecairo.commuter.databinding.FragmentFavoritesBinding;
import com.dnervecairo.commuter.models.Route;
import com.dnervecairo.commuter.utils.NetworkUtils;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class FavoritesFragment extends Fragment implements FavoritesAdapter.OnFavoriteClickListener {

    private FragmentFavoritesBinding binding;
    private FavoritesAdapter favoritesAdapter;
    private final List<Route> favoriteRoutes = new ArrayList<>();

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentFavoritesBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        setupRecyclerView();
        setupListeners();
        loadFavorites();
        startEntryAnimations();
    }

    private void setupRecyclerView() {
        favoritesAdapter = new FavoritesAdapter(requireContext(), favoriteRoutes, this);
        binding.favoritesRecyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.favoritesRecyclerView.setAdapter(favoritesAdapter);
    }

    private void setupListeners() {
        binding.swipeRefresh.setOnRefreshListener(this::loadFavorites);
        binding.swipeRefresh.setColorSchemeResources(R.color.primary, R.color.secondary);

        binding.addFavoriteButton.setOnClickListener(v -> {
            if (getActivity() != null) {
                BottomNavigationView bottomNav = getActivity().findViewById(R.id.bottom_nav);
                if (bottomNav != null) {
                    bottomNav.setSelectedItemId(R.id.nav_search);
                }
            }
        });
    }

    private void startEntryAnimations() {
        binding.headerTitle.setAlpha(0f);
        binding.headerTitle.setTranslationY(-20);
        binding.headerTitle.animate()
                .alpha(1f).translationY(0)
                .setDuration(300).start();
    }

    private void loadFavorites() {
        setLoading(true);

        if (!NetworkUtils.isNetworkAvailable(requireContext())) {
            setLoading(false);
            showError(getString(R.string.error_network));
            showEmptyState();
            return;
        }

        ApiClient.getAuthenticatedApiService(requireContext())
                .getFavoriteRoutes()
                .enqueue(new Callback<FavoritesListResponse>() {
                    @Override
                    public void onResponse(Call<FavoritesListResponse> call, Response<FavoritesListResponse> response) {
                        setLoading(false);
                        if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                            List<Route> routes = new ArrayList<>();
                            for (FavoritesListResponse.FavoriteRouteItem item : response.body().getFavorites()) {
                                Route route = new Route();
                                route.setId(String.valueOf(item.getRouteId()));
                                route.setName(item.getRouteName());
                                route.setOrigin(item.getOrigin());
                                route.setDestination(item.getDestination());
                                route.setFareAmount(item.getEstimatedFare());
                                route.setEstimatedTimeMinutes(item.getAvgDurationMinutes());
                                route.setFavorite(true);
                                routes.add(route);
                            }
                            displayFavorites(routes);
                        } else {
                            showEmptyState();
                        }
                    }

                    @Override
                    public void onFailure(Call<FavoritesListResponse> call, Throwable t) {
                        setLoading(false);
                        showEmptyState();
                    }
                });
    }

    private void displayFavorites(List<Route> routes) {
        favoriteRoutes.clear();
        favoriteRoutes.addAll(routes);

        if (favoriteRoutes.isEmpty()) {
            showEmptyState();
        } else {
            hideEmptyState();
            binding.favoritesCount.setText(String.valueOf(favoriteRoutes.size()));
            favoritesAdapter.notifyDataSetChanged();
        }
    }

    private void setLoading(boolean loading) {
        binding.swipeRefresh.setRefreshing(loading);
        binding.loadingIndicator.setVisibility(loading ? View.VISIBLE : View.GONE);
    }

    private void showEmptyState() {
        binding.emptyState.setVisibility(View.VISIBLE);
        binding.swipeRefresh.setVisibility(View.GONE);
        binding.favoritesCount.setText("0");
    }

    private void hideEmptyState() {
        binding.emptyState.setVisibility(View.GONE);
        binding.swipeRefresh.setVisibility(View.VISIBLE);
    }

    private void showError(String message) {
        Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
    }

    /**
     * Extract numeric part from route ID string.
     * "route_012" → 12, "route_001" → 1, "12" → 12, "abc" → -1
     */
    private int extractRouteNumber(String routeId) {
        if (routeId == null) return -1;
        String digits = routeId.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) return -1;
        return Integer.parseInt(digits);
    }

    @Override
    public void onFavoriteClick(Route route) {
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
    public void onRemoveFavorite(Route route, int position) {
        favoriteRoutes.remove(position);
        favoritesAdapter.notifyItemRemoved(position);
        favoritesAdapter.notifyItemRangeChanged(position, favoriteRoutes.size());
        binding.favoritesCount.setText(String.valueOf(favoriteRoutes.size()));

        if (favoriteRoutes.isEmpty()) showEmptyState();

        int routeNumber = extractRouteNumber(route.getId());
        if (routeNumber < 0) {
            showUndoSnackbar(route, position);
            return;
        }

        ApiClient.getAuthenticatedApiService(requireContext())
                .removeFavorite(routeNumber)
                .enqueue(new Callback<RemoveFavoriteResponse>() {
                    @Override
                    public void onResponse(Call<RemoveFavoriteResponse> call, Response<RemoveFavoriteResponse> response) {
                        showUndoSnackbar(route, position);
                    }

                    @Override
                    public void onFailure(Call<RemoveFavoriteResponse> call, Throwable t) {
                        restoreFavorite(route, position);
                        Snackbar.make(binding.getRoot(),
                                getString(R.string.error_generic), Snackbar.LENGTH_SHORT).show();
                    }
                });
    }

    private void showUndoSnackbar(Route route, int position) {
        Snackbar.make(binding.getRoot(), getString(R.string.favorites_removed), Snackbar.LENGTH_LONG)
                .setAction(R.string.action_retry, v -> {
                    int routeNumber = extractRouteNumber(route.getId());
                    if (routeNumber < 0) {
                        restoreFavorite(route, position);
                        return;
                    }

                    Map<String, Integer> body = new HashMap<>();
                    body.put("route_id", routeNumber);

                    ApiClient.getAuthenticatedApiService(requireContext())
                            .addFavorite(body)
                            .enqueue(new Callback<AddFavoriteResponse>() {
                                @Override
                                public void onResponse(Call<AddFavoriteResponse> call, Response<AddFavoriteResponse> response) {
                                    restoreFavorite(route, position);
                                }

                                @Override
                                public void onFailure(Call<AddFavoriteResponse> call, Throwable t) {
                                    restoreFavorite(route, position);
                                }
                            });
                })
                .show();
    }

    private void restoreFavorite(Route route, int position) {
        int insertPos = Math.min(position, favoriteRoutes.size());
        favoriteRoutes.add(insertPos, route);
        favoritesAdapter.notifyItemInserted(insertPos);
        binding.favoritesCount.setText(String.valueOf(favoriteRoutes.size()));
        hideEmptyState();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
