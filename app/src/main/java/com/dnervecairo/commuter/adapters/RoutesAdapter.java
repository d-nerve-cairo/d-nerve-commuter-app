package com.dnervecairo.commuter.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AnimationUtils;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.dnervecairo.commuter.R;
import com.dnervecairo.commuter.databinding.ItemRouteBinding;
import com.dnervecairo.commuter.models.Route;

import java.util.ArrayList;
import java.util.List;

/**
 * Adapter for displaying route cards in RecyclerView.
 * Used in HomeFragment and SearchFragment.
 */
public class RoutesAdapter extends RecyclerView.Adapter<RoutesAdapter.RouteViewHolder> {

    private final Context context;
    private final List<Route> routes;
    private final OnRouteClickListener listener;
    private int lastAnimatedPosition = -1;

    public interface OnRouteClickListener {
        void onRouteClick(Route route);
        void onFavoriteClick(Route route, int position);
    }

    public RoutesAdapter(Context context, OnRouteClickListener listener) {
        this.context = context;
        this.routes = new ArrayList<>();
        this.listener = listener;
    }

    public void setRoutes(List<Route> newRoutes) {
        this.routes.clear();
        if (newRoutes != null) {
            this.routes.addAll(newRoutes);
        }
        lastAnimatedPosition = -1;
        notifyDataSetChanged();
    }

    public void addRoutes(List<Route> newRoutes) {
        if (newRoutes != null) {
            int startPosition = routes.size();
            routes.addAll(newRoutes);
            notifyItemRangeInserted(startPosition, newRoutes.size());
        }
    }

    public void clearRoutes() {
        routes.clear();
        lastAnimatedPosition = -1;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public RouteViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemRouteBinding binding = ItemRouteBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new RouteViewHolder(binding);
    }

    @SuppressWarnings("RecyclerView")
    @Override
    public void onBindViewHolder(@NonNull RouteViewHolder holder, int position) {
        Route route = routes.get(position);
        holder.bind(route);

        // Animate item
        if (position > lastAnimatedPosition) {
            holder.itemView.startAnimation(
                    AnimationUtils.loadAnimation(context, R.anim.item_fade_in));
            lastAnimatedPosition = position;
        }
    }

    @Override
    public int getItemCount() {
        return routes.size();
    }

    @SuppressWarnings("RecyclerView")
    class RouteViewHolder extends RecyclerView.ViewHolder {
        private final ItemRouteBinding binding;

        RouteViewHolder(ItemRouteBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Route route) {
            // Route name
            binding.routeName.setText(route.getDisplayName());

            // Origin → Destination
            binding.routeDescription.setText(route.getRouteDescription());

            // ETA
            binding.etaValue.setText(String.valueOf(route.getEstimatedTimeMinutes()));

            // Distance
            binding.distanceValue.setText(route.getFormattedDistance());

            // Fare
            binding.fareValue.setText(route.getFormattedFare());

            // Stops count
            if (route.getStopCount() > 0) {
                binding.stopsCount.setText(context.getString(R.string.route_stops, route.getStopCount()));
                binding.stopsCount.setVisibility(View.VISIBLE);
            } else {
                binding.stopsCount.setVisibility(View.GONE);
            }

            // Route color indicator
            if (binding.routeColorIndicator != null) {
                binding.routeColorIndicator.setBackgroundColor(route.getColorInt());
            }

            // Favorite button
            updateFavoriteIcon(route.isFavorite());

            // Click listeners — getAdapterPosition() called at click time, not stored
            binding.getRoot().setOnClickListener(v -> {
                if (listener != null) {
                    int pos = getAdapterPosition();
                    if (pos != RecyclerView.NO_POSITION) {
                        listener.onRouteClick(routes.get(pos));
                    }
                }
            });

            binding.favoriteButton.setOnClickListener(v -> {
                if (listener != null) {
                    int pos = getAdapterPosition();
                    if (pos != RecyclerView.NO_POSITION) {
                        listener.onFavoriteClick(routes.get(pos), pos);
                    }
                }
            });
        }

        private void updateFavoriteIcon(boolean isFavorite) {
            binding.favoriteButton.setImageResource(
                    isFavorite ? R.drawable.ic_favorite_filled : R.drawable.ic_favorite_outline);
        }
    }
}
