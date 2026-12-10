package edu.oakland.roadconditiondetector.roadeventdetector;

import android.location.Location;
import android.os.SystemClock;

public class RecordingSession {
    public enum State { IDLE, RUNNING, PAUSED, ENDED }

    private static RecordingSession instance;

    private State state = State.IDLE;
    private long accumulatedMs = 0;
    private long runningSince = 0;

    private double distanceMeters = 0;
    private double lastLatitude = Double.NaN;
    private double lastLongitude = Double.NaN;

    private double roughnessSumSq = 0;
    private long roughnessCount = 0;

    public static synchronized RecordingSession getInstance() {
        if (instance == null) instance = new RecordingSession();
        return instance;
    }


    public synchronized void start() {
        if (state != State.IDLE) return;
        state = State.RUNNING;
        runningSince = SystemClock.elapsedRealtime();
    }

    public synchronized void pause() {
        if (state != State.RUNNING) return;
        accumulatedMs += SystemClock.elapsedRealtime() - runningSince;
        state = State.PAUSED;
        clearLastLocation();
    }

    public synchronized void resume() {
        if (state != State.PAUSED) return;
        state = State.RUNNING;
        runningSince = SystemClock.elapsedRealtime();
    }

    public synchronized void end() {
        if (state == State.RUNNING) {
            accumulatedMs += SystemClock.elapsedRealtime() - runningSince;
        }
        if (state == State.RUNNING || state == State.PAUSED) {
            state = State.ENDED;
            clearLastLocation();
        }
    }

    public synchronized void reset() {
        state = State.IDLE;
        accumulatedMs = 0;
        distanceMeters = 0;
        roughnessSumSq = 0;
        roughnessCount = 0;
        clearLastLocation();
        RoadEventRepository.getInstance().clear();
    }


    synchronized void onLocation(double latitude, double longitude) {
        if (state != State.RUNNING) return;
        if (!Double.isNaN(lastLatitude)) {
            float[] result = new float[1];
            Location.distanceBetween(lastLatitude, lastLongitude, latitude, longitude, result);
            distanceMeters += result[0];
        }
        lastLatitude = latitude;
        lastLongitude = longitude;
    }

    synchronized void onSample(double deviation) {
        if (state != State.RUNNING) return;
        roughnessSumSq += deviation * deviation;
        roughnessCount++;
    }


    public synchronized State getState() { return state; }

    public synchronized boolean isRunning() { return state == State.RUNNING; }

    public synchronized long getElapsedMs() {
        long running = state == State.RUNNING ? SystemClock.elapsedRealtime() - runningSince : 0;
        return accumulatedMs + running;
    }

    public synchronized double getDistanceMeters() { return distanceMeters; }

    public synchronized double getRmsRoughness() {
        return roughnessCount == 0 ? Double.NaN : Math.sqrt(roughnessSumSq / roughnessCount);
    }

    private void clearLastLocation() {
        lastLatitude = Double.NaN;
        lastLongitude = Double.NaN;
    }

    public static String formatElapsed(long ms) {
        long tenths = (ms / 100) % 10;
        long seconds = (ms / 1000) % 60;
        long minutes = (ms / 60000) % 60;
        long hours = ms / 3600000;
        if (hours > 0) {
            return String.format(java.util.Locale.US, "%d:%02d:%02d.%d", hours, minutes, seconds, tenths);
        }
        return String.format(java.util.Locale.US, "%02d:%02d.%d", minutes, seconds, tenths);
    }
}
