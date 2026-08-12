package com.dnervecairo.commuter.fragments;

import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.RatingBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

import com.dnervecairo.commuter.R;
import com.dnervecairo.commuter.api.ApiClient;
import com.dnervecairo.commuter.api.requests.RateTripRequest;
import com.dnervecairo.commuter.api.responses.RateTripResponse;
import com.google.android.material.snackbar.Snackbar;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Dialog for rating a driver after trip ends.
 * Shows 1-5 stars + optional comment.
 */
public class RateDriverDialogFragment extends DialogFragment {

    private static final String ARG_TRIP_ID = "trip_id";
    private static final String ARG_DRIVER_NAME = "driver_name";

    private int tripHistoryId;
    private String driverName;
    private OnRatingCompleteListener listener;

    public interface OnRatingCompleteListener {
        void onRatingComplete();
    }

    public static RateDriverDialogFragment newInstance(int tripHistoryId, String driverName) {
        RateDriverDialogFragment frag = new RateDriverDialogFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_TRIP_ID, tripHistoryId);
        args.putString(ARG_DRIVER_NAME, driverName);
        frag.setArguments(args);
        return frag;
    }

    public void setOnRatingCompleteListener(OnRatingCompleteListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        if (getArguments() != null) {
            tripHistoryId = getArguments().getInt(ARG_TRIP_ID, -1);
            driverName = getArguments().getString(ARG_DRIVER_NAME, "Driver");
        }

        View view = LayoutInflater.from(requireContext())
                .inflate(R.layout.dialog_rate_driver, null);

        TextView driverNameView = view.findViewById(R.id.rate_driver_name);
        RatingBar ratingBar = view.findViewById(R.id.rating_bar);
        EditText commentInput = view.findViewById(R.id.comment_input);

        driverNameView.setText(getString(R.string.rate_driver_prompt, driverName));

        return new AlertDialog.Builder(requireContext())
                .setView(view)
                .setPositiveButton(R.string.rate_submit, (dialog, which) -> {
                    int rating = (int) ratingBar.getRating();
                    String comment = commentInput.getText().toString().trim();

                    if (rating <= 0) {
                        if (getView() != null) {
                            Snackbar.make(getView(), getString(R.string.rate_select_stars),
                                    Snackbar.LENGTH_SHORT).show();
                        }
                        return;
                    }

                    submitRating(rating, comment);
                })
                .setNegativeButton(R.string.rate_skip, (dialog, which) -> {
                    if (listener != null) listener.onRatingComplete();
                })
                .setCancelable(false)
                .create();
    }

    private void submitRating(int rating, String comment) {
        if (tripHistoryId <= 0) {
            if (listener != null) listener.onRatingComplete();
            return;
        }

        RateTripRequest request = new RateTripRequest(rating, comment.isEmpty() ? null : comment);

        ApiClient.getAuthenticatedApiService(requireContext())
                .rateTrip(tripHistoryId, request)
                .enqueue(new Callback<RateTripResponse>() {
                    @Override
                    public void onResponse(Call<RateTripResponse> call,
                                           Response<RateTripResponse> response) {
                        if (getActivity() != null) {
                            Snackbar.make(getActivity().findViewById(android.R.id.content),
                                    getString(R.string.rate_thanks),
                                    Snackbar.LENGTH_SHORT).show();
                        }
                        if (listener != null) listener.onRatingComplete();
                    }

                    @Override
                    public void onFailure(Call<RateTripResponse> call, Throwable t) {
                        if (listener != null) listener.onRatingComplete();
                    }
                });
    }
}
