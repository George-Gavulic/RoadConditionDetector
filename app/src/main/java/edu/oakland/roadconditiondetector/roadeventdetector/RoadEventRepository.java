package edu.oakland.roadconditiondetector.roadeventdetector;

import java.util.ArrayList;
import java.util.List;

public class RoadEventRepository {
    private static RoadEventRepository instance;
    private final List<RoadEvent> events = new ArrayList<>();

    public static synchronized RoadEventRepository getInstance() {
        if (instance == null) instance = new RoadEventRepository();
        return instance;
    }

    public synchronized void add(RoadEvent event) { events.add(event); }

    public synchronized List<RoadEvent> getAll() { return new ArrayList<>(events); }

    public synchronized void clear() { events.clear(); }
}
