package edu.oakland.roadconditiondetector.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.github.mikephil.charting.charts.LineChart;

import java.util.Locale;

import edu.oakland.roadconditiondetector.EventBus;
import edu.oakland.roadconditiondetector.R;
import edu.oakland.roadconditiondetector.accelerometer.AccelerometerDataEvent;
import edu.oakland.roadconditiondetector.gps.GPSDeniedEvent;
import edu.oakland.roadconditiondetector.gps.LocationEvent;
import edu.oakland.roadconditiondetector.gyroscope.GyroscopeDataEvent;

public class RawDataFragment extends Fragment implements EventBus.EventListener {
    private TextView accelerometerXTextView;
    private TextView accelerometerYTextView;
    private TextView accelerometerZTextView;

    private TextView latitudeTextView;
    private TextView longitudeTextView;
    private TextView speedTextView;

    private TextView gyroscopeXTextView;
    private TextView gyroscopeYTextView;
    private TextView gyroscopeZTextView;

    private SensorGraphManager graphManager;

    public RawDataFragment() {
        super(R.layout.fragment_raw_data);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        accelerometerXTextView = view.findViewById(R.id.accelerometerXTextView);
        accelerometerYTextView = view.findViewById(R.id.accelerometerYTextView);
        accelerometerZTextView = view.findViewById(R.id.accelerometerZTextView);
        latitudeTextView = view.findViewById(R.id.latitudeTextView);
        longitudeTextView = view.findViewById(R.id.longitudeTextView);
        speedTextView = view.findViewById(R.id.speedTextView);
        gyroscopeXTextView = view.findViewById(R.id.gyroscopeXTextView);
        gyroscopeYTextView = view.findViewById(R.id.gyroscopeYTextView);
        gyroscopeZTextView = view.findViewById(R.id.gyroscopeZTextView);

        // Graph manager listens to the EventBus itself
        LineChart chartAccel = view.findViewById(R.id.chartAccel);
        LineChart chartGyro = view.findViewById(R.id.chartGyro);
        LineChart chartGps = view.findViewById(R.id.chartGps);
        graphManager = new SensorGraphManager(chartAccel, chartGyro, chartGps);
    }

    @Override
    public void onStart() {
        super.onStart();
        EventBus.getInstance().register(this);
    }

    @Override
    public void onStop() {
        super.onStop();
        EventBus.getInstance().unregister(this);
    }

    @Override
    public void onDestroyView() {
        if (graphManager != null) {
            graphManager.unregister();
            graphManager = null;
        }
        super.onDestroyView();
    }

    @Override
    public void onEvent(Object event) {
        if (!isAdded() || getView() == null) return;

        if (event instanceof AccelerometerDataEvent) {
            AccelerometerDataEvent data = (AccelerometerDataEvent) event;
            String fmt = getString(R.string.accelerometer_value);
            accelerometerXTextView.setText(String.format(Locale.US, fmt, "X", data.getX()));
            accelerometerYTextView.setText(String.format(Locale.US, fmt, "Y", data.getY()));
            accelerometerZTextView.setText(String.format(Locale.US, fmt, "Z", data.getZ()));
        } else if (event instanceof GyroscopeDataEvent) {
            GyroscopeDataEvent data = (GyroscopeDataEvent) event;
            String fmt = getString(R.string.gyroscope_value);
            gyroscopeXTextView.setText(String.format(Locale.US, fmt, "X", data.getX()));
            gyroscopeYTextView.setText(String.format(Locale.US, fmt, "Y", data.getY()));
            gyroscopeZTextView.setText(String.format(Locale.US, fmt, "Z", data.getZ()));
        } else if (event instanceof LocationEvent) {
            LocationEvent location = (LocationEvent) event;
            String fmt = getString(R.string.gps_value);
            latitudeTextView.setText(String.format(Locale.US, fmt, "Latitude:", location.getLatitude()));
            longitudeTextView.setText(String.format(Locale.US, fmt, "Longitude:", location.getLongitude()));
            speedTextView.setText(String.format(Locale.US, fmt, "Speed:", location.getSpeed()));
        } else if (event instanceof GPSDeniedEvent) {
            latitudeTextView.setText("Location Permissions");
            longitudeTextView.setText("Not Granted");
            speedTextView.setText("GPS Unavailable");
        }
    }
}
