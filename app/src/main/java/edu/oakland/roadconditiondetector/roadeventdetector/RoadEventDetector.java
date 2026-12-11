package edu.oakland.roadconditiondetector.roadeventdetector;

import edu.oakland.roadconditiondetector.EventBus;
import edu.oakland.roadconditiondetector.accelerometer.AccelerometerDataEvent;
import edu.oakland.roadconditiondetector.gps.LocationEvent;

// TODO: go over in more detail for numbers n stuff

public class RoadEventDetector implements EventBus.EventListener {
    private static final double TRIGGER_THRESHOLD = 6.0;

    public static final boolean USE_HIGH_SEVERITY = true;
    private static final double HIGH_THRESHOLD = 10.0;

    private static final long COOLDOWN_MS = 1000;

    private static final double BASELINE_ALPHA = 0.98;

    private static RoadEventDetector instance;

    private boolean started = false;
    private double baseline = Double.NaN;
    private double lastLatitude = Double.NaN;
    private double lastLongitude = Double.NaN;
    private long lastEventTime = 0;
    private RoadEvent.Classification current = RoadEvent.Classification.NORMAL;

    public static synchronized RoadEventDetector getInstance() {
        if (instance == null) instance = new RoadEventDetector();
        return instance;
    }

    public synchronized void start() {
        if (started) return;
        started = true;
        EventBus.getInstance().register(this);
    }

    public synchronized RoadEvent.Classification getCurrentClassification() {
        return current;
    }

    @Override
    public synchronized void onEvent(Object event) {
        if (event instanceof LocationEvent) {
            LocationEvent location = (LocationEvent) event;
            lastLatitude = location.getLatitude();
            lastLongitude = location.getLongitude();
            RecordingSession.getInstance().onLocation(lastLatitude, lastLongitude);
        } else if (event instanceof AccelerometerDataEvent) {
            handleAccel((AccelerometerDataEvent) event);
        }
    }

    private void handleAccel(AccelerometerDataEvent data) {
        double x = data.getX();
        double y = data.getY();
        double z = data.getZ();
        double magnitude = Math.sqrt(x * x + y * y + z * z);

        if (Double.isNaN(baseline)) {
            baseline = magnitude;
            return;
        }

        double deviation = Math.abs(magnitude - baseline);
        long now = System.currentTimeMillis();
        boolean cooledDown = now - lastEventTime >= COOLDOWN_MS;
        RecordingSession session = RecordingSession.getInstance();

        session.onSample(deviation);

        if (deviation >= TRIGGER_THRESHOLD && cooledDown) {
            lastEventTime = now;
            setClassification(RoadEvent.Classification.ROAD_EVENT);

            if (session.isRunning()) {
                RoadEvent roadEvent = new RoadEvent(now, lastLatitude, lastLongitude,
                        x, y, z, deviation,
                        RoadEvent.Classification.ROAD_EVENT, severityFor(deviation));
                RoadEventRepository.getInstance().add(roadEvent);
                EventBus.getInstance().post(roadEvent);
            }
        } else if (current == RoadEvent.Classification.ROAD_EVENT && cooledDown) {
            setClassification(RoadEvent.Classification.NORMAL);
        }

        if (deviation < TRIGGER_THRESHOLD) {
            baseline = BASELINE_ALPHA * baseline + (1 - BASELINE_ALPHA) * magnitude;
        }
    }

    private void setClassification(RoadEvent.Classification next) {
        if (next == current) return;
        current = next;
        EventBus.getInstance().post(next);
    }

    private static RoadEvent.Severity severityFor(double deviation) {
        if (USE_HIGH_SEVERITY && deviation >= HIGH_THRESHOLD) return RoadEvent.Severity.HIGH;
        return RoadEvent.Severity.MEDIUM;
    }
}

