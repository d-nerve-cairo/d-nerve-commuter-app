package com.dnervecairo.commuter.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.view.animation.AnimationUtils;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.dnervecairo.commuter.R;
import com.dnervecairo.commuter.databinding.ItemFavoriteBinding;
import com.dnervecairo.commuter.models.Route;

import java.util.List;

/**
 * Adapter for displaying favorite routes with enhanced styling.
 * Supports remove functionality.
 */
public class FavoritesAdapter extends RecyclerView.Adapter<FavoritesAdapter.FavoriteViewHolder> {

    private final Context context;
    private final List<Route> favorites;
    private final OnFavoriteClickListener listener;
    private int lastAnimatedPosition = -1;

    public interface OnFavoriteClickListener {
        void onFavoriteClick(Route route);
        void onRemoveFavorite(Route route, int position);
    }

    public FavoritesAdapter(Context context, List<Route> favorites, OnFavoriteClickListener listener) {
        this.context = context;
        this.favorites = favorites;
        this.listener = listener;
    }

    @NonNull
    @Override
    public FavoriteViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemFavoriteBinding binding = ItemFavoriteBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new FavoriteViewHolder(binding);
    }

    @SuppressWarnings("RecyclerView")
    @Override
    public void onBindViewHolder(@NonNull FavoriteViewHolder holder, int position) {
        Route route = favorites.get(position);
        holder.bind(route);

        if (position > lastAnimatedPosition) {
            holder.itemView.startAnimation(
                    AnimationUtils.loadAnimation(context, R.anim.item_fade_in));
            lastAnimatedPosition = position;
        }
    }

    @Override
    public int getItemCount() {
        return favorites.size();
    }

    public void removeItem(int position) {
        if (position >= 0 && position < favorites.size()) {
            favorites.remove(position);
            notifyItemRemoved(position);
            notifyItemRangeChanged(position, favorites.size());
        }
    }

    public void restoreItem(Route route, int position) {
        favorites.add(position, route);
        notifyItemInserted(position);
    }

    @SuppressWarnings("RecyclerView")
    class FavoriteViewHolder extends RecyclerView.ViewHolder {
        private final ItemFavoriteBinding binding;

        FavoriteViewHolder(ItemFavoriteBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Route route) {
            binding.routeName.setText(route.getDisplayName());
            binding.routeDescription.setText(route.getRouteDescription());
            binding.etaValue.setText(context.getString(R.string.route_eta_value, route.getEstimatedTimeMinutes()));
            binding.fareValue.setText(route.getFormattedFare());

            if (binding.routeColorIndicator != null) {
                binding.routeColorIndicator.setBackgroundColor(route.getColorInt());
            }

            binding.favoriteIcon.setImageResource(R.drawable.ic_favorite_filled);

            binding.getRoot().setOnClickListener(v -> {
                if (listener != null) {
                    int pos = getAdapterPosition();
                    if (pos != RecyclerView.NO_POSITION) {
                        listener.onFavoriteClick(favorites.get(pos));
                    }
                }
            });

            binding.removeButton.setOnClickListener(v -> {
                if (listener != null) {
                    int pos = getAdapterPosition();
                    if (pos != RecyclerView.NO_POSITION) {
                        listener.onRemoveFavorite(favorites.get(pos), pos);
                    }
                }
            });
        }
    }
}
