package edu.oakland.roadconditiondetector.roadeventdetector;

public class RoadEvent {
    public enum Classification { NORMAL, ROAD_EVENT }

    public enum Severity { MEDIUM, HIGH }

    private final long timestamp;
    private final double latitude;
    private final double longitude;
    private final double x, y, z;
    private final double magnitude;
    private final Classification classification;
    private final Severity severity;

    public RoadEvent(long timestamp, double latitude, double longitude,
                     double x, double y, double z, double magnitude,
                     Classification classification, Severity severity) {
        this.timestamp = timestamp;
        this.latitude = latitude;
        this.longitude = longitude;
        this.x = x;
        this.y = y;
        this.z = z;
        this.magnitude = magnitude;
        this.classification = classification;
        this.severity = severity;
    }

    public long getTimestamp() { return timestamp; }
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }
    public boolean hasLocation() { return !Double.isNaN(latitude) && !Double.isNaN(longitude); }
    public double getX() { return x; }
    public double getY() { return y; }
    public double getZ() { return z; }
    public double getMagnitude() { return magnitude; }
    public Classification getClassification() { return classification; }
    public Severity getSeverity() { return severity; }
}
