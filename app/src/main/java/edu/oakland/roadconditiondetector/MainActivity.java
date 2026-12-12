package edu.oakland.roadconditiondetector;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.util.Log;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import edu.oakland.roadconditiondetector.gps.GPSDeniedEvent;
import edu.oakland.roadconditiondetector.roadeventdetector.RoadEventDetector;
import edu.oakland.roadconditiondetector.ui.RawDataFragment;
import edu.oakland.roadconditiondetector.ui.RecordFragment;
import edu.oakland.roadconditiondetector.ui.ReportFragment;
import edu.oakland.roadconditiondetector.accelerometer.AccelerometerService;
import edu.oakland.roadconditiondetector.gps.GPSService;
import edu.oakland.roadconditiondetector.gyroscope.GyroscopeService;

public class MainActivity extends AppCompatActivity {
    private static final String TAG_REPORT = "report";
    private static final String TAG_RECORD = "record";
    private static final String TAG_DATA = "data";

    private Fragment reportFragment;
    private Fragment recordFragment;
    private Fragment rawDataFragment;
    private Fragment activeFragment;

    private final ActivityResultLauncher<String> locationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    startGpsService();
                } else {
                    GPSDeniedEvent deniedEvent = new GPSDeniedEvent();
                    EventBus.getInstance().post(deniedEvent);
                    Log.d("GPS Controller", "Location permission not granted");
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        Log.d("MainAct", "onCreate");
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        setUpFragments(savedInstanceState);
        setUpBottomNav(savedInstanceState);

        startService(new Intent(this, AccelerometerService.class));
        startService(new Intent(this, GyroscopeService.class));
        startGpsWithPermissionCheck();

        RoadEventDetector.getInstance().start();
    }

    private void setUpFragments(Bundle savedInstanceState) {
        FragmentManager fm = getSupportFragmentManager();

        if (savedInstanceState == null) {
            reportFragment = new ReportFragment();
            recordFragment = new RecordFragment();
            rawDataFragment = new RawDataFragment();

            fm.beginTransaction()
                    .add(R.id.fragmentContainer, reportFragment, TAG_REPORT)
                    .add(R.id.fragmentContainer, recordFragment, TAG_RECORD)
                    .hide(recordFragment)
                    .add(R.id.fragmentContainer, rawDataFragment, TAG_DATA)
                    .hide(rawDataFragment)
                    .commit();
            activeFragment = reportFragment;
        } else {
            reportFragment = fm.findFragmentByTag(TAG_REPORT);
            recordFragment = fm.findFragmentByTag(TAG_RECORD);
            rawDataFragment = fm.findFragmentByTag(TAG_DATA);
            activeFragment = reportFragment;
            for (Fragment f : new Fragment[]{reportFragment, recordFragment, rawDataFragment}) {
                if (f != null && !f.isHidden()) activeFragment = f;
            }
        }
    }

    private void setUpBottomNav(Bundle savedInstanceState) {
        BottomNavigationView bottomNav = findViewById(R.id.bottomNav);

        if (savedInstanceState == null) {
            bottomNav.setSelectedItemId(R.id.nav_report);
        }

        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_report) {
                showFragment(reportFragment);
            } else if (id == R.id.nav_record) {
                showFragment(recordFragment);
            } else if (id == R.id.nav_data) {
                showFragment(rawDataFragment);
            } else {
                return false;
            }
            return true;
        });
    }

    private void showFragment(Fragment target) {
        if (target == null || target == activeFragment) return;
        getSupportFragmentManager().beginTransaction()
                .hide(activeFragment)
                .show(target)
                .commit();
        activeFragment = target;
    }

    private void startGpsWithPermissionCheck() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {
            startGpsService();
        } else {
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION);
        }
    }

    private void startGpsService() {
        startService(new Intent(this, GPSService.class));
    }
}
