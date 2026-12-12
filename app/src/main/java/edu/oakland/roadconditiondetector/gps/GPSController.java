package edu.oakland.roadconditiondetector.gps;

import edu.oakland.roadconditiondetector.EventBus;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Looper;
import android.util.Log;

import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

public class GPSController {

    private final Context context;
    private final FusedLocationProviderClient client;
    private final LocationRequest request;
    private final LocationCallback callback;
    private boolean listening = false;

    public GPSController(Context context) {
        this.context = context.getApplicationContext();
        client = LocationServices.getFusedLocationProviderClient(this.context);

        request = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1000)
                .setMinUpdateIntervalMillis(500)
                .build();

        callback = new LocationCallback() {
            @Override
            public void onLocationResult(LocationResult result) {
                Location location = result.getLastLocation();
                if (location != null) {
                    float speed = location.hasSpeed() ? location.getSpeed() : 0f;
                    LocationEvent dataEvent = new LocationEvent(
                            location.getLatitude(),
                            location.getLongitude(),
                            (speed * 2.237)); // speed in m/s, multiplied for mph
                    EventBus.getInstance().post(dataEvent);
                }
            }
        };
    }

    public void startListening() {
        Log.d("GPS Controller", "startListening called");

        if (listening) {
            Log.d("GPS Controller", "already listening");
            return;
        }

        boolean hasPermission = ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        if (!hasPermission) {
            GPSDeniedEvent deniedEvent = new GPSDeniedEvent();
            EventBus.getInstance().post(deniedEvent);
            Log.d("GPS Controller", "Location permission not granted");
            return;
        }

        client.requestLocationUpdates(request, callback, Looper.getMainLooper());
        listening = true;
        Log.d("GPS Controller", "GPS started");
    }

    public void stopListening() {
        if (!listening) return;
        client.removeLocationUpdates(callback);
        listening = false;
    }
}
