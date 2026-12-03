package edu.oakland.roadconditiondetector.gps;

public class LocationEvent {
    private final double latitude;
    private final double longitude;
    public final double speed;

    public LocationEvent(double latitude, double longitude, double speed) {
        this.latitude = latitude;
        this.longitude = longitude;
        this.speed = speed;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public double getSpeed() {
        return speed;
    }
}