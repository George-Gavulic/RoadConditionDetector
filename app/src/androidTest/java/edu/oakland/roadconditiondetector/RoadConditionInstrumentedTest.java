package edu.oakland.roadconditiondetector;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.containsString;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.fragment.app.Fragment;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;

import edu.oakland.roadconditiondetector.roadeventdetector.RoadEvent;
import edu.oakland.roadconditiondetector.roadeventdetector.RoadEventRepository;
import edu.oakland.roadconditiondetector.ui.MainActivity;
import edu.oakland.roadconditiondetector.ui.RecordFragment;

@RunWith(AndroidJUnit4.class)
public class RoadConditionInstrumentedTest {

    @Before
    public void setUp() {
        RoadEventRepository.getInstance().clear();
    }

    @After
    public void tearDown() {
        RoadEventRepository.getInstance().clear();
    }

    @Test
    public void mainInterface_initializesCoreViewsOnLaunch() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            onView(withId(R.id.bottomNav)).check(matches(isDisplayed()));
            onView(withId(R.id.fragmentContainer)).check(matches(isDisplayed()));
            onView(withId(R.id.conditionTextView)).check(matches(isDisplayed()));
            onView(withId(R.id.statsContainer)).check(matches(isDisplayed()));
        }
    }

    @Test
    public void detectedRoadEvents_areDisplayedInRecordScreen() {
        Context appContext = InstrumentationRegistry.getInstrumentation().getTargetContext();
        RoadEventRepository repo = RoadEventRepository.getInstance();
        RoadEvent highEvent = new RoadEvent(
                1_700_000_000_000L,
                42.6726,
                -83.2151,
                1.2,
                -0.8,
                21.5,
                11.7,
                RoadEvent.Classification.ROAD_EVENT,
                RoadEvent.Severity.HIGH
        );
        repo.add(highEvent);

        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            onView(withId(R.id.nav_record)).perform(click());
            scenario.onActivity(activity -> {
                Fragment f = activity.getSupportFragmentManager().findFragmentByTag("record");
                if (f instanceof RecordFragment) {
                    f.onStart();
                }
            });

            String expectedHighTitle = appContext.getString(R.string.report_event_title_high);
            onView(withId(R.id.eventList)).check(matches(isDisplayed()));
            onView(withText(containsString(expectedHighTitle))).check(matches(isDisplayed()));
        }
    }

    @Test
    public void repository_recordsAndRetrievesRoadEvents() {
        RoadEventRepository repo = RoadEventRepository.getInstance();
        RoadEvent event = new RoadEvent(
                1_700_000_005_000L,
                Double.NaN,
                Double.NaN,
                0.1,
                0.2,
                16.4,
                6.6,
                RoadEvent.Classification.ROAD_EVENT,
                RoadEvent.Severity.MEDIUM
        );

        repo.add(event);
        List<RoadEvent> stored = repo.getAll();

        assertEquals(1, stored.size());
        assertEquals(RoadEvent.Severity.MEDIUM, stored.get(0).getSeverity());
        assertEquals(6.6, stored.get(0).getMagnitude(), 1e-6);

        repo.clear();
        assertTrue(repo.getAll().isEmpty());
    }

    @Test
    public void bottomNavigation_switchesTabsCleanly() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            onView(withId(R.id.nav_record)).perform(click());
            onView(withId(R.id.primaryButton)).check(matches(isDisplayed()));
            onView(withId(R.id.nav_data)).perform(click());
            onView(withId(R.id.nav_report)).perform(click());
            onView(withId(R.id.conditionTextView)).check(matches(isDisplayed()));
        }
    }
}