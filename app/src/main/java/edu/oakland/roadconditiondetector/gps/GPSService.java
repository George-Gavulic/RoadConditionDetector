package edu.oakland.roadconditiondetector.gps;

import android.app.Service;
import android.content.Intent;
import android.os.Binder;
import android.os.IBinder;
import android.util.Log;

import edu.oakland.roadconditiondetector.EventBus;

public class GPSService extends Service implements EventBus.EventListener {

    private GPSController controller;
    private final IBinder binder = new LocalBinder();

    public class LocalBinder extends Binder {
        public GPSService getService() {
            return GPSService.this;
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        return binder;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        Log.d("started gps service", "1");
        EventBus.getInstance().register(this);

        // Initialize the controller with the service context
        controller = new GPSController(this);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        // Delegate starting the sensor listener to the controller
        if (controller != null) {
            controller.startListening();
        }
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        EventBus.getInstance().unregister(this);

        // Delegate stopping the sensor listener to the controller
        if (controller != null) {
            controller.stopListening();
        }
    }

    @Override
    public void onEvent(Object event) {
    }
}