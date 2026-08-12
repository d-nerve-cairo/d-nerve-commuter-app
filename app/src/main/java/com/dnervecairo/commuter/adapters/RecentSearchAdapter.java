package com.dnervecairo.commuter.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.dnervecairo.commuter.R;

import java.util.List;

/**
 * Adapter for displaying recent search history items.
 */
public class RecentSearchAdapter extends RecyclerView.Adapter<RecentSearchAdapter.ViewHolder> {

    private final List<String> searches;
    private final OnRecentSearchClickListener listener;

    public interface OnRecentSearchClickListener {
        void onRecentSearchClick(String query);
    }

    public RecentSearchAdapter(List<String> searches, OnRecentSearchClickListener listener) {
        this.searches = searches;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_recent_search, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        String query = searches.get(position);
        holder.searchText.setText(query);
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onRecentSearchClick(query);
            }
        });
    }

    @Override
    public int getItemCount() {
        return searches != null ? searches.size() : 0;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView searchText;
        final ImageView searchIcon;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            searchText = itemView.findViewById(R.id.search_text);
            searchIcon = itemView.findViewById(R.id.search_icon);
        }
    }
}
