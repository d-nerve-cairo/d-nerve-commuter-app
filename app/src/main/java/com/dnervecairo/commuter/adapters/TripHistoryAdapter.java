package com.dnervecairo.commuter.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RatingBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.dnervecairo.commuter.R;
import com.dnervecairo.commuter.api.responses.TripHistoryResponse;

import java.util.ArrayList;
import java.util.List;

/**
 * Adapter for trip history list.
 */
public class TripHistoryAdapter extends RecyclerView.Adapter<TripHistoryAdapter.ViewHolder> {

    private final List<TripHistoryResponse.TripHistoryItem> trips = new ArrayList<>();

    public void setTrips(List<TripHistoryResponse.TripHistoryItem> newTrips) {
        trips.clear();
        if (newTrips != null) trips.addAll(newTrips);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_trip_history, parent, false);
        return new ViewHolder(view);
    }

    @Override
    @SuppressWarnings("RecyclerView")
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        TripHistoryResponse.TripHistoryItem trip = trips.get(position);

        holder.routeText.setText(trip.getDisplayRoute());
        holder.dateText.setText(trip.getDisplayDate());
        holder.driverText.setText("Driver: " + trip.getDriverName());

        // Status
        String status = trip.getStatus();
        holder.statusText.setText(status.substring(0, 1).toUpperCase() + status.substring(1));

        // Fare
        String fare = trip.getDisplayFare();
        if (!fare.isEmpty()) {
            holder.fareText.setText(fare);
            holder.fareText.setVisibility(View.VISIBLE);
        } else {
            holder.fareText.setVisibility(View.GONE);
        }

        // Rating
        if (trip.isRated()) {
            holder.ratingBar.setRating(trip.getRatingGiven());
            holder.ratingBar.setVisibility(View.VISIBLE);
        } else {
            holder.ratingBar.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return trips.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView routeText;
        final TextView dateText;
        final TextView driverText;
        final TextView statusText;
        final TextView fareText;
        final RatingBar ratingBar;

        ViewHolder(View view) {
            super(view);
            routeText = view.findViewById(R.id.trip_route);
            dateText = view.findViewById(R.id.trip_date);
            driverText = view.findViewById(R.id.trip_driver);
            statusText = view.findViewById(R.id.trip_status);
            fareText = view.findViewById(R.id.trip_fare);
            ratingBar = view.findViewById(R.id.trip_rating);
        }
    }
}
