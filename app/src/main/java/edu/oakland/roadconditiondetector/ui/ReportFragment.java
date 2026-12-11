package edu.oakland.roadconditiondetector.ui;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import java.util.List;
import java.util.Locale;

import edu.oakland.roadconditiondetector.R;
import edu.oakland.roadconditiondetector.roadeventdetector.*;

public class ReportFragment extends Fragment {
    private static final long REFRESH_MS = 1000;

    private static final double GOOD_MAX_EVENTS_PER_KM = 0.5;
    private static final double FAIR_MAX_EVENTS_PER_KM = 2.0;
    private static final double MIN_KM_FOR_RATING = 0.2;

    private TextView conditionTextView;
    private TextView conditionDetailTextView;
    private TextView timeValue, distanceValue, speedValue, eventsValue, highValue,
            perKmValue, roughnessValue, avgBumpValue, worstBumpValue;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable refresh = new Runnable() {
        @Override
        public void run() {
            refreshStats();
            handler.postDelayed(this, REFRESH_MS);
        }
    };

    public ReportFragment() {
        super(R.layout.fragment_report);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        conditionTextView = view.findViewById(R.id.conditionTextView);
        conditionDetailTextView = view.findViewById(R.id.conditionDetailTextView);

        LinearLayout statsContainer = view.findViewById(R.id.statsContainer);
        timeValue = addRow(statsContainer, R.string.stat_time);
        distanceValue = addRow(statsContainer, R.string.stat_distance);
        speedValue = addRow(statsContainer, R.string.stat_speed);
        eventsValue = addRow(statsContainer, R.string.stat_events);
        if (RoadEventDetector.USE_HIGH_SEVERITY) {
            highValue = addRow(statsContainer, R.string.stat_high_events);
        }
        perKmValue = addRow(statsContainer, R.string.stat_events_per_km);
        roughnessValue = addRow(statsContainer, R.string.stat_roughness);
        avgBumpValue = addRow(statsContainer, R.string.stat_avg_bump);
        worstBumpValue = addRow(statsContainer, R.string.stat_worst_bump);
    }

    private TextView addRow(LinearLayout container, @StringRes int label) {
        View row = LayoutInflater.from(requireContext()).inflate(R.layout.item_stat, container, false);
        ((TextView) row.findViewById(R.id.statLabel)).setText(label);
        container.addView(row);
        return row.findViewById(R.id.statValue);
    }

    @Override
    public void onStart() {
        super.onStart();
        handler.post(refresh);
    }

    @Override
    public void onStop() {
        super.onStop();
        handler.removeCallbacks(refresh);
    }

    private void refreshStats() {
        RecordingSession session = RecordingSession.getInstance();
        List<RoadEvent> events = RoadEventRepository.getInstance().getAll();

        long elapsedMs = session.getElapsedMs();
        double km = session.getDistanceMeters() / 1000.0;
        double hours = elapsedMs / 3_600_000.0;
        int count = events.size();

        int highCount = 0;
        double magnitudeSum = 0;
        double worst = 0;
        for (RoadEvent e : events) {
            if (e.getSeverity() == RoadEvent.Severity.HIGH) highCount++;
            magnitudeSum += e.getMagnitude();
            worst = Math.max(worst, e.getMagnitude());
        }

        String dash = getString(R.string.stat_none);
        timeValue.setText(RecordingSession.formatElapsed(elapsedMs));
        distanceValue.setText(String.format(Locale.US, "%.2f km", km));
        speedValue.setText(hours > 0 && km > 0
                ? String.format(Locale.US, "%.1f km/h", km / hours) : dash);
        eventsValue.setText(String.valueOf(count));
        if (highValue != null) highValue.setText(String.valueOf(highCount));
        perKmValue.setText(km >= MIN_KM_FOR_RATING
                ? String.format(Locale.US, "%.2f", count / km) : dash);

        double rms = session.getRmsRoughness();
        roughnessValue.setText(Double.isNaN(rms) ? dash : String.format(Locale.US, "%.2f m/s²", rms));
        avgBumpValue.setText(count > 0
                ? String.format(Locale.US, "%.2f m/s²", magnitudeSum / count) : dash);
        worstBumpValue.setText(count > 0 ? String.format(Locale.US, "%.2f m/s²", worst) : dash);

        showCondition(count, km);
    }

    private void showCondition(int count, double km) {
        int labelRes;
        int colorRes;
        if (km < MIN_KM_FOR_RATING) {
            labelRes = R.string.condition_unknown;
            colorRes = R.color.road_condition_unknown;
            conditionDetailTextView.setText(getString(R.string.condition_need_distance, MIN_KM_FOR_RATING));
        } else {
            double perKm = count / km;
            if (perKm <= GOOD_MAX_EVENTS_PER_KM) {
                labelRes = R.string.condition_good;
                colorRes = R.color.road_event_normal;
            } else if (perKm <= FAIR_MAX_EVENTS_PER_KM) {
                labelRes = R.string.condition_fair;
                colorRes = R.color.road_event_medium;
            } else {
                labelRes = R.string.condition_poor;
                colorRes = R.color.road_event_high;
            }
            conditionDetailTextView.setText(getResources().getQuantityString(
                    R.plurals.condition_detail, count, count, km));
        }
        conditionTextView.setText(labelRes);
        conditionTextView.setTextColor(ContextCompat.getColor(requireContext(), colorRes));
    }
}