package com.dnervecairo.commuter.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.dnervecairo.commuter.R;
import com.dnervecairo.commuter.models.Stop;

import java.util.List;

/**
 * Adapter for displaying stops in a timeline format.
 * First and last stops get special styling (origin/destination dots).
 */
public class StopTimelineAdapter extends RecyclerView.Adapter<StopTimelineAdapter.StopViewHolder> {

    private final Context context;
    private final List<Stop> stops;

    public StopTimelineAdapter(Context context, List<Stop> stops) {
        this.context = context;
        this.stops = stops;
    }

    @NonNull
    @Override
    public StopViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_stop_timeline, parent, false);
        return new StopViewHolder(view);
    }

    @SuppressWarnings("RecyclerView")
    @Override
    public void onBindViewHolder(@NonNull StopViewHolder holder, int position) {
        Stop stop = stops.get(position);
        boolean isFirst = position == 0;
        boolean isLast = position == stops.size() - 1;

        // Stop name (use localized name if available)
        holder.stopName.setText(stop.getName());

        // Landmark
        if (stop.getLandmark() != null && !stop.getLandmark().isEmpty()) {
            holder.stopLandmark.setText(stop.getLandmark());
            holder.stopLandmark.setVisibility(View.VISIBLE);
        } else {
            holder.stopLandmark.setVisibility(View.GONE);
        }

        // Stop order
        holder.stopOrder.setText("#" + (position + 1));

        // Timeline styling
        // Hide top line for first item, bottom line for last item
        holder.timelineLineTop.setVisibility(isFirst ? View.INVISIBLE : View.VISIBLE);
        holder.timelineLineBottom.setVisibility(isLast ? View.INVISIBLE : View.VISIBLE);

        // Origin = green dot, destination = red dot, middle = primary
        if (isFirst) {
            holder.timelineDot.setBackgroundResource(R.drawable.bg_timeline_dot_passed);
            holder.stopName.setTextColor(ContextCompat.getColor(context, R.color.success));
        } else if (isLast) {
            holder.timelineDot.setBackgroundResource(R.drawable.bg_timeline_dot);
            holder.timelineDot.getBackground().setTint(ContextCompat.getColor(context, R.color.error));
            holder.stopName.setTextColor(ContextCompat.getColor(context, R.color.error));
        } else {
            holder.timelineDot.setBackgroundResource(R.drawable.bg_timeline_dot);
            holder.timelineDot.getBackground().setTint(ContextCompat.getColor(context, R.color.primary));
            holder.stopName.setTextColor(ContextCompat.getColor(context, R.color.text_primary));
        }
    }

    @Override
    public int getItemCount() {
        return stops != null ? stops.size() : 0;
    }

    static class StopViewHolder extends RecyclerView.ViewHolder {
        final TextView stopName;
        final TextView stopLandmark;
        final TextView stopOrder;
        final View timelineDot;
        final View timelineLineTop;
        final View timelineLineBottom;

        StopViewHolder(@NonNull View itemView) {
            super(itemView);
            stopName = itemView.findViewById(R.id.stop_name);
            stopLandmark = itemView.findViewById(R.id.stop_landmark);
            stopOrder = itemView.findViewById(R.id.stop_order);
            timelineDot = itemView.findViewById(R.id.timeline_dot);
            timelineLineTop = itemView.findViewById(R.id.timeline_line_top);
            timelineLineBottom = itemView.findViewById(R.id.timeline_line_bottom);
        }
    }
}
