package edu.oakland.roadconditiondetector.roadeventdetector;

import java.util.ArrayList;
import java.util.List;

/** In-memory store of detected events. Swap for Room/CSV later if they must survive app restarts. */
public class RoadEventRepository {
    private static RoadEventRepository instance;
    private final List<RoadEvent> events = new ArrayList<>();

    public static synchronized RoadEventRepository getInstance() {
        if (instance == null) instance = new RoadEventRepository();
        return instance;
    }

    public synchronized void add(RoadEvent event) { events.add(event); }

    /** Returns a copy, oldest first. */
    public synchronized List<RoadEvent> getAll() { return new ArrayList<>(events); }

    public synchronized void clear() { events.clear(); }
}
