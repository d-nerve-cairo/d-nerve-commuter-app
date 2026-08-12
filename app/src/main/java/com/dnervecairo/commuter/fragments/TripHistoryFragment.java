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
import com.dnervecairo.commuter.adapters.TripHistoryAdapter;
import com.dnervecairo.commuter.api.ApiClient;
import com.dnervecairo.commuter.api.responses.TripHistoryResponse;
import com.dnervecairo.commuter.databinding.FragmentTripHistoryBinding;
import com.dnervecairo.commuter.utils.NetworkUtils;
import com.google.android.material.snackbar.Snackbar;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Trip history screen — shows past commuter trips.
 * Opened from Profile → Trip History.
 */
public class TripHistoryFragment extends Fragment {

    private FragmentTripHistoryBinding binding;
    private TripHistoryAdapter adapter;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentTripHistoryBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        setupRecyclerView();
        setupListeners();
        loadTripHistory();
    }

    private void setupRecyclerView() {
        adapter = new TripHistoryAdapter();
        binding.tripsRecyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.tripsRecyclerView.setAdapter(adapter);
    }

    private void setupListeners() {
        binding.backButton.setOnClickListener(v -> goBack());

        binding.swipeRefresh.setOnRefreshListener(this::loadTripHistory);
        binding.swipeRefresh.setColorSchemeResources(R.color.primary, R.color.secondary);
    }

    private void loadTripHistory() {
        setLoading(true);

        if (!NetworkUtils.isNetworkAvailable(requireContext())) {
            setLoading(false);
            showEmptyState();
            Snackbar.make(binding.getRoot(), getString(R.string.error_network),
                    Snackbar.LENGTH_LONG).show();
            return;
        }

        ApiClient.getAuthenticatedApiService(requireContext())
                .getTripHistory(1, 50, null)
                .enqueue(new Callback<TripHistoryResponse>() {
                    @Override
                    public void onResponse(Call<TripHistoryResponse> call,
                                           Response<TripHistoryResponse> response) {
                        setLoading(false);
                        if (response.isSuccessful() && response.body() != null
                                && response.body().getTrips() != null
                                && !response.body().getTrips().isEmpty()) {
                            adapter.setTrips(response.body().getTrips());
                            hideEmptyState();
                        } else {
                            showEmptyState();
                        }
                    }

                    @Override
                    public void onFailure(Call<TripHistoryResponse> call, Throwable t) {
                        setLoading(false);
                        showEmptyState();
                    }
                });
    }

    private void setLoading(boolean loading) {
        binding.swipeRefresh.setRefreshing(loading);
        binding.loadingIndicator.setVisibility(loading ? View.VISIBLE : View.GONE);
    }

    private void showEmptyState() {
        binding.emptyState.setVisibility(View.VISIBLE);
        binding.swipeRefresh.setVisibility(View.GONE);
    }

    private void hideEmptyState() {
        binding.emptyState.setVisibility(View.GONE);
        binding.swipeRefresh.setVisibility(View.VISIBLE);
    }

    private void goBack() {
        if (getParentFragmentManager().getBackStackEntryCount() > 0) {
            getParentFragmentManager().popBackStack();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
