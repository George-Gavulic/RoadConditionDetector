package edu.oakland.roadconditiondetector.gps;

public class LocationEvent {
    private final double latitude;
    private final double longitude;

    public LocationEvent(double latitude, double longitude) {
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

}