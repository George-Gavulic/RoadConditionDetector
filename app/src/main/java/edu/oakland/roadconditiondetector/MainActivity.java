package edu.oakland.roadconditiondetector;

import static android.content.ContentValues.TAG;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorEvent;

import android.hardware.SensorManager;
import android.os.Bundle;
import android.util.Log;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.github.mikephil.charting.charts.LineChart;

import java.util.Locale;

import edu.oakland.roadconditiondetector.R;
import edu.oakland.roadconditiondetector.UI.SensorGraphManager;
import edu.oakland.roadconditiondetector.accelerometer.*;
import edu.oakland.roadconditiondetector.gps.*;
import edu.oakland.roadconditiondetector.gyroscope.*;

public class MainActivity extends AppCompatActivity implements EventBus.EventListener{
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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        Log.d("MainAct", "onCreate");
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        this.accelerometerXTextView = findViewById(R.id.accelerometerXTextView);
        this.accelerometerYTextView = findViewById(R.id.accelerometerYTextView);
        this.accelerometerZTextView = findViewById(R.id.accelerometerZTextView);
        this.latitudeTextView = findViewById(R.id.latitudeTextView);
        this.longitudeTextView = findViewById(R.id.longitudeTextView);
        this.speedTextView = findViewById(R.id.speedTextView);
        this.gyroscopeXTextView = findViewById(R.id.gyroscopeXTextView);
        this.gyroscopeYTextView = findViewById(R.id.gyroscopeYTextView);
        this.gyroscopeZTextView = findViewById(R.id.gyroscopeZTextView);

        // Initialize UI graph manager; it automatically listens to the EventBus
        LineChart chartAccel = findViewById(R.id.chartAccel);
        LineChart chartGyro = findViewById(R.id.chartGyro);
        LineChart chartGps = findViewById(R.id.chartGps);
        graphManager = new SensorGraphManager(chartAccel, chartGyro, chartGps);

        //Start the background service so it begins collecting sensor data
        Intent accelerometerServiceIntent = new Intent(this, AccelerometerService.class);
        Intent gyroscopeServiceIntent = new Intent(this, GyroscopeService.class);
        startService(accelerometerServiceIntent);
        startService(gyroscopeServiceIntent);
        startGpsWithPermissionCheck();
    }

    @Override
    protected void onStart() {
        super.onStart();
        // Register to listen to the EventBus when the Activity is active
        EventBus.getInstance().register(this);

    }

    @Override
    protected void onStop() {
        super.onStop();
        // Unregister when the Activity goes to the background to prevent memory leaks
        EventBus.getInstance().unregister(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
    }

    @Override
    protected void onPause() {
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        graphManager.unregister();
        super.onDestroy();
    }
    @Override
    public void onEvent(Object event) {
        if (event instanceof AccelerometerDataEvent) {
            AccelerometerDataEvent data = (AccelerometerDataEvent) event;
            accelerometerXTextView.setText(String.format(Locale.US, getString(R.string.accelerometer_value), "X", data.getX()));
            accelerometerYTextView.setText(String.format(Locale.US, getString(R.string.accelerometer_value), "Y", data.getY()));
            accelerometerZTextView.setText(String.format(Locale.US, getString(R.string.accelerometer_value), "Z", data.getZ()));
        } else if (event instanceof GyroscopeDataEvent) {
            GyroscopeDataEvent data = (GyroscopeDataEvent) event;
            gyroscopeXTextView.setText(String.format(Locale.US, getString(R.string.gyroscope_value), "X", data.getX()));
            gyroscopeYTextView.setText(String.format(Locale.US, getString(R.string.gyroscope_value), "Y", data.getY()));
            gyroscopeZTextView.setText(String.format(Locale.US, getString(R.string.gyroscope_value), "Z", data.getZ()));
        } else if (event instanceof LocationEvent) {
            LocationEvent location = (LocationEvent) event;
            latitudeTextView.setText(String.format(Locale.US, getString(R.string.gps_value), "Latitude:", location.getLatitude()));
            longitudeTextView.setText(String.format(Locale.US, getString(R.string.gps_value), "Longitude:", location.getLongitude()));
            speedTextView.setText(String.format(Locale.US, getString(R.string.gps_value), "Speed:", location.getSpeed()));
        }

    }

    private final ActivityResultLauncher<String> locationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    startGpsService();
                } else {
                    // TODO: handle perm not granted
                    Log.d("GPS Controller", "user denied location permission");
                }
            });

    private void startGpsWithPermissionCheck() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {
            startGpsService();
        } else {
            // TODO: handle perm not granted
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION);
        }
    }

    private void startGpsService() {
        Intent gpsServiceIntent = new Intent(this, GPSService.class);
        startService(gpsServiceIntent);
    }

}
