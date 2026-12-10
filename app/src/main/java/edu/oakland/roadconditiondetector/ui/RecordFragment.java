package edu.oakland.roadconditiondetector.ui;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.Collections;
import java.util.List;

import edu.oakland.roadconditiondetector.EventBus;
import edu.oakland.roadconditiondetector.R;
import edu.oakland.roadconditiondetector.roadeventdetector.*;

public class RecordFragment extends Fragment implements EventBus.EventListener {
    private static final long TICK_MS = 100;

    private TextView stopwatchTextView;
    private TextView statusTextView;
    private TextView countTextView;
    private TextView emptyTextView;
    private Button primaryButton;
    private Button endButton;
    private RecyclerView eventList;
    private RoadEventAdapter adapter;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            stopwatchTextView.setText(RecordingSession.formatElapsed(
                    RecordingSession.getInstance().getElapsedMs()));
            handler.postDelayed(this, TICK_MS);
        }
    };

    public RecordFragment() {
        super(R.layout.fragment_record);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        stopwatchTextView = view.findViewById(R.id.stopwatchTextView);
        statusTextView = view.findViewById(R.id.statusTextView);
        countTextView = view.findViewById(R.id.countTextView);
        emptyTextView = view.findViewById(R.id.emptyTextView);
        primaryButton = view.findViewById(R.id.primaryButton);
        endButton = view.findViewById(R.id.endButton);
        eventList = view.findViewById(R.id.eventList);

        adapter = new RoadEventAdapter();
        eventList.setLayoutManager(new LinearLayoutManager(requireContext()));
        eventList.setAdapter(adapter);

        primaryButton.setOnClickListener(v -> onPrimaryClicked());
        endButton.setOnClickListener(v -> {
            RecordingSession.getInstance().end();
            updateControls();
        });
    }

    @Override
    public void onStart() {
        super.onStart();
        EventBus.getInstance().register(this);
        refreshList();
        updateControls();
        showStatus(RoadEventDetector.getInstance().getCurrentClassification());
        handler.post(tick);
    }

    @Override
    public void onStop() {
        super.onStop();
        handler.removeCallbacks(tick);
        EventBus.getInstance().unregister(this);
    }

    private void onPrimaryClicked() {
        RecordingSession session = RecordingSession.getInstance();
        switch (session.getState()) {
            case IDLE:
                session.start();
                break;
            case RUNNING:
                session.pause();
                break;
            case PAUSED:
                session.resume();
                break;
            case ENDED:
                confirmReset();
                return;
        }
        updateControls();
    }

    private void confirmReset() {
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.record_reset_title)
                .setMessage(R.string.record_reset_message)
                .setPositiveButton(R.string.record_reset, (d, w) -> {
                    RecordingSession.getInstance().reset();
                    refreshList();
                    updateControls();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void updateControls() {
        RecordingSession.State state = RecordingSession.getInstance().getState();
        switch (state) {
            case IDLE:
                primaryButton.setText(R.string.record_start);
                break;
            case RUNNING:
                primaryButton.setText(R.string.record_pause);
                break;
            case PAUSED:
                primaryButton.setText(R.string.record_resume);
                break;
            case ENDED:
                primaryButton.setText(R.string.record_reset);
                break;
        }
        boolean active = state == RecordingSession.State.RUNNING || state == RecordingSession.State.PAUSED;
        endButton.setVisibility(active ? View.VISIBLE : View.GONE);
        emptyTextView.setText(state == RecordingSession.State.IDLE
                ? R.string.record_empty_idle : R.string.record_empty_recording);
    }

    @Override
    public void onEvent(Object event) {
        if (!(event instanceof RoadEvent) && !(event instanceof RoadEvent.Classification)) return;
        View root = getView();
        if (root == null) return;

        root.post(() -> {
            if (getView() == null) return;
            if (event instanceof RoadEvent) {
                refreshList();
                eventList.scrollToPosition(0);
            } else {
                showStatus((RoadEvent.Classification) event);
            }
        });
    }

    private void refreshList() {
        List<RoadEvent> events = RoadEventRepository.getInstance().getAll();
        Collections.reverse(events); // newest first
        adapter.setEvents(events);

        countTextView.setText(getResources().getQuantityString(
                R.plurals.report_event_count, events.size(), events.size()));
        emptyTextView.setVisibility(events.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void showStatus(RoadEvent.Classification classification) {
        boolean isEvent = classification == RoadEvent.Classification.ROAD_EVENT;
        statusTextView.setText(isEvent ? R.string.report_status_road_event : R.string.report_status_normal);
        int color = ContextCompat.getColor(requireContext(),
                isEvent ? R.color.road_event_high : R.color.road_event_normal);
        ViewCompat.setBackgroundTintList(statusTextView, ColorStateList.valueOf(color));
    }
}