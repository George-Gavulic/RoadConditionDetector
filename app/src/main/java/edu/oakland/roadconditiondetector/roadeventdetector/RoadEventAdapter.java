package edu.oakland.roadconditiondetector.roadeventdetector;

import android.annotation.SuppressLint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import edu.oakland.roadconditiondetector.R;

public class RoadEventAdapter extends RecyclerView.Adapter<RoadEventAdapter.ViewHolder> {
    private final List<RoadEvent> events = new ArrayList<>();
    private final DateFormat timeFormat =
            DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.MEDIUM);

    @SuppressLint("NotifyDataSetChanged")
    public void setEvents(List<RoadEvent> newEvents) {
        events.clear();
        events.addAll(newEvents);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_road_event, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        RoadEvent event = events.get(position);
        View item = holder.itemView;

        holder.title.setText(event.getSeverity() == RoadEvent.Severity.HIGH
                ? R.string.report_event_title_high : R.string.report_event_title);
        holder.time.setText(timeFormat.format(new Date(event.getTimestamp())));

        if (event.hasLocation()) {
            holder.location.setText(String.format(Locale.US,
                    item.getContext().getString(R.string.report_location),
                    event.getLatitude(), event.getLongitude()));
        } else {
            holder.location.setText(R.string.report_no_gps);
        }

        holder.accel.setText(String.format(Locale.US,
                item.getContext().getString(R.string.report_accel),
                event.getX(), event.getY(), event.getZ(), event.getMagnitude()));

        holder.severityBar.setBackgroundColor(
                ContextCompat.getColor(item.getContext(), colorFor(event.getSeverity())));
    }

    @Override
    public int getItemCount() {
        return events.size();
    }

    private static int colorFor(RoadEvent.Severity severity) {
        return severity == RoadEvent.Severity.HIGH ? R.color.road_event_high : R.color.road_event_medium;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final View severityBar;
        final TextView title, time, location, accel;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            severityBar = itemView.findViewById(R.id.severityBar);
            title = itemView.findViewById(R.id.eventTitle);
            time = itemView.findViewById(R.id.eventTime);
            location = itemView.findViewById(R.id.eventLocation);
            accel = itemView.findViewById(R.id.eventAccel);
        }
    }
}
