package com.dnervecairo.commuter.adapters;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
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
 * Live route timeline adapter for TripStateFragment.
 *
 * Shows all stops vertically connected by a line.
 * Supports three stop states:
 *   - PASSED: greyed out (driver already went through)
 *   - CURRENT: highlighted with heartbeat pulse animation
 *   - UPCOMING: normal styling, shows as future stops
 *
 * Also highlights the commuter's selected pickup stop.
 */
public class LiveTimelineAdapter extends RecyclerView.Adapter<LiveTimelineAdapter.ViewHolder> {

    public interface OnStopClickListener {
        void onStopClicked(Stop stop, int position);
    }

    private final List<Stop> stops;
    private int currentStopIndex = -1;       // Driver's nearest stop (heartbeat)
    private int selectedPickupIndex = -1;    // Commuter's chosen pickup
    private OnStopClickListener listener;

    // Keep reference to animated views so we can stop animations
    private ViewHolder currentAnimatedHolder;

    public LiveTimelineAdapter(List<Stop> stops) {
        this.stops = stops;
    }

    public void setOnStopClickListener(OnStopClickListener listener) {
        this.listener = listener;
    }

    /**
     * Update which stop the driver is currently nearest to.
     * Triggers heartbeat on that stop and greys out passed stops.
     */
    public void setCurrentStopIndex(int index) {
        int oldIndex = currentStopIndex;
        currentStopIndex = index;

        if (oldIndex != index) {
            // Refresh old and new positions, plus all passed stops
            notifyDataSetChanged();
        }
    }

    /**
     * Set the commuter's selected pickup stop.
     */
    public void setSelectedPickupIndex(int index) {
        int oldIndex = selectedPickupIndex;
        selectedPickupIndex = index;
        if (oldIndex >= 0) notifyItemChanged(oldIndex);
        if (index >= 0) notifyItemChanged(index);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_live_timeline_stop, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Stop stop = stops.get(position);
        boolean isFirst = position == 0;
        boolean isLast = position == stops.size() - 1;
        boolean isPassed = currentStopIndex >= 0 && position < currentStopIndex;
        boolean isCurrent = position == currentStopIndex;
        boolean isPickup = position == selectedPickupIndex;

        // ── Stop name ──
        holder.stopName.setText(stop.getName());

        // ── Subtitle: pickup indicator or landmark ──
        if (isPickup) {
            holder.stopSubtitle.setText("✓ Your pickup point");
            holder.stopSubtitle.setTextColor(
                    ContextCompat.getColor(holder.itemView.getContext(), R.color.success));
            holder.stopSubtitle.setVisibility(View.VISIBLE);
        } else if (stop.hasLandmark()) {
            holder.stopSubtitle.setText(stop.getLandmark());
            holder.stopSubtitle.setTextColor(
                    ContextCompat.getColor(holder.itemView.getContext(), R.color.text_tertiary));
            holder.stopSubtitle.setVisibility(View.VISIBLE);
        } else {
            holder.stopSubtitle.setVisibility(View.GONE);
        }

        // ── Timeline connector lines ──
        holder.lineTop.setVisibility(isFirst ? View.INVISIBLE : View.VISIBLE);
        holder.lineBottom.setVisibility(isLast ? View.INVISIBLE : View.VISIBLE);

        // Color the lines: passed = green, upcoming = primary
        int passedColor = ContextCompat.getColor(holder.itemView.getContext(), R.color.success);
        int upcomingColor = ContextCompat.getColor(holder.itemView.getContext(), R.color.primary);
        int mutedColor = ContextCompat.getColor(holder.itemView.getContext(), R.color.text_tertiary);

        if (isPassed || isCurrent) {
            holder.lineTop.setBackgroundColor(passedColor);
        } else {
            holder.lineTop.setBackgroundColor(upcomingColor);
        }

        if (isPassed) {
            holder.lineBottom.setBackgroundColor(passedColor);
        } else {
            holder.lineBottom.setBackgroundColor(upcomingColor);
        }

        // ── Dot styling based on state ──
        stopPulseAnimation(holder);

        if (isCurrent) {
            // Current stop: large green dot + heartbeat pulse
            holder.dot.setBackgroundResource(R.drawable.bg_timeline_dot_passed);
            holder.dot.getLayoutParams().width = dpToPx(holder, 16);
            holder.dot.getLayoutParams().height = dpToPx(holder, 16);
            holder.dot.requestLayout();

            holder.stopName.setTextColor(
                    ContextCompat.getColor(holder.itemView.getContext(), R.color.success));
            holder.stopName.setTextSize(16);

            // Status badge
            holder.stopStatus.setText("● Now");
            holder.stopStatus.setTextColor(passedColor);
            holder.stopStatus.setVisibility(View.VISIBLE);

            // Start heartbeat pulse
            startPulseAnimation(holder);
            currentAnimatedHolder = holder;

        } else if (isPassed) {
            // Passed stop: small muted dot, greyed text
            holder.dot.setBackgroundResource(R.drawable.bg_timeline_dot);
            holder.dot.getBackground().setTint(mutedColor);
            holder.dot.getLayoutParams().width = dpToPx(holder, 10);
            holder.dot.getLayoutParams().height = dpToPx(holder, 10);
            holder.dot.requestLayout();

            holder.stopName.setTextColor(mutedColor);
            holder.stopName.setTextSize(14);
            holder.stopStatus.setText("✓");
            holder.stopStatus.setTextColor(mutedColor);
            holder.stopStatus.setVisibility(View.VISIBLE);

        } else if (isFirst) {
            // Origin: green dot
            holder.dot.setBackgroundResource(R.drawable.bg_timeline_dot_passed);
            holder.dot.getLayoutParams().width = dpToPx(holder, 14);
            holder.dot.getLayoutParams().height = dpToPx(holder, 14);
            holder.dot.requestLayout();

            holder.stopName.setTextColor(
                    ContextCompat.getColor(holder.itemView.getContext(), R.color.success));
            holder.stopName.setTextSize(15);
            holder.stopStatus.setVisibility(View.GONE);

        } else if (isLast) {
            // Destination: red dot
            holder.dot.setBackgroundResource(R.drawable.bg_timeline_dot);
            holder.dot.getBackground().setTint(
                    ContextCompat.getColor(holder.itemView.getContext(), R.color.error));
            holder.dot.getLayoutParams().width = dpToPx(holder, 14);
            holder.dot.getLayoutParams().height = dpToPx(holder, 14);
            holder.dot.requestLayout();

            holder.stopName.setTextColor(
                    ContextCompat.getColor(holder.itemView.getContext(), R.color.error));
            holder.stopName.setTextSize(15);
            holder.stopStatus.setVisibility(View.GONE);

        } else {
            // Regular upcoming stop
            holder.dot.setBackgroundResource(R.drawable.bg_timeline_dot_upcoming);
            holder.dot.getLayoutParams().width = dpToPx(holder, 12);
            holder.dot.getLayoutParams().height = dpToPx(holder, 12);
            holder.dot.requestLayout();

            holder.stopName.setTextColor(
                    ContextCompat.getColor(holder.itemView.getContext(), R.color.text_primary));
            holder.stopName.setTextSize(14);
            holder.stopStatus.setVisibility(View.GONE);
        }

        // ── Tap to select pickup ──
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onStopClicked(stop, position);
            }
        });
    }

    @Override
    public int getItemCount() {
        return stops != null ? stops.size() : 0;
    }

    // ================================================================
    // Heartbeat Pulse Animation
    // ================================================================

    private void startPulseAnimation(ViewHolder holder) {
        holder.pulseRing.setVisibility(View.VISIBLE);
        holder.pulseRing.setAlpha(0.6f);

        ObjectAnimator scaleX = ObjectAnimator.ofFloat(holder.pulseRing, "scaleX", 0.5f, 1.8f);
        ObjectAnimator scaleY = ObjectAnimator.ofFloat(holder.pulseRing, "scaleY", 0.5f, 1.8f);
        ObjectAnimator fadeOut = ObjectAnimator.ofFloat(holder.pulseRing, "alpha", 0.6f, 0f);

        AnimatorSet pulseSet = new AnimatorSet();
        pulseSet.playTogether(scaleX, scaleY, fadeOut);
        pulseSet.setDuration(1200);

        // Repeat forever
        scaleX.setRepeatCount(ValueAnimator.INFINITE);
        scaleY.setRepeatCount(ValueAnimator.INFINITE);
        fadeOut.setRepeatCount(ValueAnimator.INFINITE);

        pulseSet.start();
        holder.pulseAnimator = pulseSet;
    }

    private void stopPulseAnimation(ViewHolder holder) {
        if (holder.pulseAnimator != null) {
            holder.pulseAnimator.cancel();
            holder.pulseAnimator = null;
        }
        holder.pulseRing.setVisibility(View.GONE);
        holder.pulseRing.setAlpha(0f);
    }

    private int dpToPx(ViewHolder holder, int dp) {
        float density = holder.itemView.getContext().getResources().getDisplayMetrics().density;
        return Math.round(dp * density);
    }

    // ================================================================
    // ViewHolder
    // ================================================================

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView stopName;
        final TextView stopSubtitle;
        final TextView stopStatus;
        final View dot;
        final View pulseRing;
        final View lineTop;
        final View lineBottom;
        AnimatorSet pulseAnimator;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            stopName = itemView.findViewById(R.id.stop_name);
            stopSubtitle = itemView.findViewById(R.id.stop_subtitle);
            stopStatus = itemView.findViewById(R.id.stop_status);
            dot = itemView.findViewById(R.id.timeline_dot);
            pulseRing = itemView.findViewById(R.id.pulse_ring);
            lineTop = itemView.findViewById(R.id.timeline_line_top);
            lineBottom = itemView.findViewById(R.id.timeline_line_bottom);
        }
    }
}
