package edu.oakland.roadconditiondetector;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import edu.oakland.roadconditiondetector.accelerometer.AccelerometerDataEvent;
import edu.oakland.roadconditiondetector.roadeventdetector.RecordingSession;
import edu.oakland.roadconditiondetector.roadeventdetector.RoadEvent;
import edu.oakland.roadconditiondetector.roadeventdetector.RoadEventDetector;
import edu.oakland.roadconditiondetector.roadeventdetector.RoadEventRepository;

public class RoadEventDetectorTest {

    private RoadEventDetector detector;
    private List<Object> postedEvents;
    private EventBus.EventListener spyListener;

    @Before
    public void setUp() throws Exception {
        EventBus.getInstance().clear();
        RoadEventRepository.getInstance().clear();
        resetRecordingSessionState();
        resetDetectorState();

        detector = RoadEventDetector.getInstance();
        postedEvents = new ArrayList<>();
        spyListener = postedEvents::add;
        EventBus.getInstance().register(spyListener);
    }

    @After
    public void tearDown() throws Exception {
        EventBus.getInstance().unregister(spyListener);
        EventBus.getInstance().clear();
        RoadEventRepository.getInstance().clear();
        resetRecordingSessionState();
        resetDetectorState();
    }

    @Test
    public void normalReadings_doNotTriggerRoadEvent() {
        detector.onEvent(accel(0.0, 0.0, 9.81));

        detector.onEvent(accel(0.2, -0.1, 9.95));
        detector.onEvent(accel(-0.3, 0.2, 9.70));

        assertEquals(RoadEvent.Classification.NORMAL, detector.getCurrentClassification());
        assertEquals(0, postedEvents.size());
        assertTrue(RoadEventRepository.getInstance().getAll().isEmpty());
    }

    @Test
    public void abnormalAcceleration_updatesClassificationAndPostsEvent() throws Exception {
        setSessionState(RecordingSession.State.RUNNING);
        detector.onEvent(accel(0.0, 0.0, 9.81));

        detector.onEvent(accel(0.0, 0.0, 17.81));

        assertEquals(RoadEvent.Classification.ROAD_EVENT, detector.getCurrentClassification());
        RoadEvent postedRoadEvent = findLastRoadEvent(postedEvents);
        assertNotNull(postedRoadEvent);
        assertEquals(RoadEvent.Classification.ROAD_EVENT, postedRoadEvent.getClassification());
        assertEquals(RoadEvent.Severity.MEDIUM, postedRoadEvent.getSeverity());
        assertEquals(8.0, postedRoadEvent.getMagnitude(), 1e-4);
        assertEquals(1, RoadEventRepository.getInstance().getAll().size());
    }

    @Test
    public void belowTriggerThreshold_staysNormal() throws Exception {
        setSessionState(RecordingSession.State.RUNNING);
        detector.onEvent(accel(0.0, 0.0, 10.0));

        detector.onEvent(accel(0.0, 0.0, 15.99));

        assertEquals(RoadEvent.Classification.NORMAL, detector.getCurrentClassification());
        assertTrue(RoadEventRepository.getInstance().getAll().isEmpty());
    }

    @Test
    public void atTriggerThreshold_triggersEventAndEnforcesCooldown() throws Exception {
        setSessionState(RecordingSession.State.RUNNING);
        detector.onEvent(accel(0.0, 0.0, 10.0));

        detector.onEvent(accel(0.0, 0.0, 16.0));
        int countAfterFirstTrigger = countRoadEvents(postedEvents);
        detector.onEvent(accel(0.0, 0.0, 22.0));

        assertEquals(RoadEvent.Classification.ROAD_EVENT, detector.getCurrentClassification());
        assertEquals(1, countAfterFirstTrigger);
        assertEquals(1, countRoadEvents(postedEvents));
    }

    @Test
    public void afterCooldownWithHighDeviation_triggersHighSeverityEvent() throws Exception {
        setSessionState(RecordingSession.State.RUNNING);
        detector.onEvent(accel(0.0, 0.0, 10.0));
        detector.onEvent(accel(0.0, 0.0, 16.0));
        setLastEventTime(System.currentTimeMillis() - 1500L);

        detector.onEvent(accel(0.0, 0.0, 20.0));

        RoadEvent highEvent = findLastRoadEvent(postedEvents);
        assertNotNull(highEvent);
        assertEquals(RoadEvent.Severity.HIGH, highEvent.getSeverity());
    }

    @Test
    public void nonRunningSession_doesNotPersistEventsToRepository() {
        detector.onEvent(accel(0.0, 0.0, 9.81));

        detector.onEvent(accel(0.0, 0.0, 18.0));

        assertEquals(RoadEvent.Classification.ROAD_EVENT, detector.getCurrentClassification());
        assertTrue(RoadEventRepository.getInstance().getAll().isEmpty());
    }

    @Test
    public void unrecognizedOrGyroEvent_isSafelyIgnoredByDetector() {
        detector.onEvent(accel(0.0, 0.0, 9.81));

        detector.onEvent("unhandled_gyro_or_sensor_payload");

        assertEquals(RoadEvent.Classification.NORMAL, detector.getCurrentClassification());
        assertEquals(0, postedEvents.size());
    }

    @Test
    public void formatElapsed_formatsHoursMinutesSecondsAndTenths() {
        long zeroMs = 0L;
        long oneMinMs = 65_340L;
        long oneHourMs = 3_723_410L;

        String formattedZero = RecordingSession.formatElapsed(zeroMs);
        String formattedMin = RecordingSession.formatElapsed(oneMinMs);
        String formattedHour = RecordingSession.formatElapsed(oneHourMs);

        assertEquals("00:00.0", formattedZero);
        assertEquals("01:05.3", formattedMin);
        assertEquals("1:02:03.4", formattedHour);
    }

    private static AccelerometerDataEvent accel(double x, double y, double z) {
        return new AccelerometerDataEvent((float) x, (float) y, (float) z);
    }

    private static int countRoadEvents(List<Object> events) {
        int count = 0;
        for (Object o : events) {
            if (o instanceof RoadEvent) {
                count++;
            }
        }
        return count;
    }

    private static RoadEvent findLastRoadEvent(List<Object> events) {
        for (int i = events.size() - 1; i >= 0; i--) {
            if (events.get(i) instanceof RoadEvent) {
                return (RoadEvent) events.get(i);
            }
        }
        return null;
    }

    private static void setLastEventTime(long timeMs) throws Exception {
        Field field = RoadEventDetector.class.getDeclaredField("lastEventTime");
        field.setAccessible(true);
        field.setLong(RoadEventDetector.getInstance(), timeMs);
    }

    private static void setSessionState(RecordingSession.State state) throws Exception {
        Field stateField = RecordingSession.class.getDeclaredField("state");
        stateField.setAccessible(true);
        stateField.set(RecordingSession.getInstance(), state);
    }

    private static void resetRecordingSessionState() throws Exception {
        RecordingSession session = RecordingSession.getInstance();
        setField(session, "state", RecordingSession.State.IDLE);
        setField(session, "accumulatedMs", 0L);
        setField(session, "runningSince", 0L);
        setField(session, "distanceMeters", 0.0);
        setField(session, "lastLatitude", Double.NaN);
        setField(session, "lastLongitude", Double.NaN);
        setField(session, "roughnessSumSq", 0.0);
        setField(session, "roughnessCount", 0L);
    }

    private static void resetDetectorState() throws Exception {
        RoadEventDetector inst = RoadEventDetector.getInstance();
        setField(inst, "started", false);
        setField(inst, "baseline", Double.NaN);
        setField(inst, "lastLatitude", Double.NaN);
        setField(inst, "lastLongitude", Double.NaN);
        setField(inst, "lastEventTime", 0L);
        setField(inst, "current", RoadEvent.Classification.NORMAL);
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Field f = target.getClass().getDeclaredField(name);
        f.setAccessible(true);
        f.set(target, value);
    }
}