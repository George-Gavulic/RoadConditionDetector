package edu.oakland.roadconditiondetector.ui;

import android.graphics.Color;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.Description;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import java.util.ArrayList;
import edu.oakland.roadconditiondetector.EventBus;
import edu.oakland.roadconditiondetector.accelerometer.AccelerometerDataEvent;
import edu.oakland.roadconditiondetector.gyroscope.GyroscopeDataEvent;
import edu.oakland.roadconditiondetector.gps.LocationEvent;

public class SensorGraphManager implements EventBus.EventListener {

    private final LineChart chartAccelerometer;
    private final LineChart chartGyroscope;
    private final LineChart chartGps;

    private LineData accelerometerData, gyroscopeData, gpsRouteData;
    private LineDataSet gpsPathSet, gpsCurrentPosSet;
    private int accelerometerEntryCount = 0, gyroscopeEntryCount = 0;

    public SensorGraphManager(LineChart chartAccelerometer, LineChart chartGyroscope, LineChart chartGps) {
        this.chartAccelerometer = chartAccelerometer;
        this.chartGyroscope = chartGyroscope;
        this.chartGps = chartGps;

        setupCharts();
        EventBus.getInstance().register(this);
    }

    private void setupCharts() {
        // Accelerometer Chart Datasets (X, Y, Z)
        LineDataSet accX = createLineDataSet("Accelerometer X", Color.RED);
        LineDataSet accY = createLineDataSet("Accelerometer Y", Color.GREEN);
        LineDataSet accZ = createLineDataSet("Accelerometer Z", Color.BLUE);
        accelerometerData = new LineData(accX, accY, accZ);
        chartAccelerometer.setData(accelerometerData);

        // Gyroscope Chart Datasets (X, Y, Z)
        LineDataSet gyroX = createLineDataSet("Gyroscope X", Color.MAGENTA);
        LineDataSet gyroY = createLineDataSet("Gyroscope Y", Color.CYAN);
        LineDataSet gyroZ = createLineDataSet("Gyroscope Z", Color.YELLOW);
        gyroscopeData = new LineData(gyroX, gyroY, gyroZ);
        chartGyroscope.setData(gyroscopeData);

        // 2D GPS Route Plot: X = Longitude, Y = Latitude
        gpsPathSet = new LineDataSet(new ArrayList<>(), "GPS Path (Lon, Lat)");
        gpsPathSet.setColor(Color.parseColor("#1565C0"));
        gpsPathSet.setLineWidth(3f);
        gpsPathSet.setDrawCircles(false);
        gpsPathSet.setDrawValues(false);

        gpsCurrentPosSet = new LineDataSet(new ArrayList<>(), "Current Pos");
        gpsCurrentPosSet.setColor(Color.parseColor("#C62828"));
        gpsCurrentPosSet.setCircleColor(Color.parseColor("#C62828"));
        gpsCurrentPosSet.setCircleRadius(6f);
        gpsCurrentPosSet.setDrawCircleHole(true);
        gpsCurrentPosSet.setCircleHoleRadius(3f);
        gpsCurrentPosSet.setDrawValues(false);

        gpsRouteData = new LineData(gpsPathSet, gpsCurrentPosSet);
        chartGps.setData(gpsRouteData);
        styleGpsMapChart(chartGps);
    }

    private void styleGpsMapChart(LineChart chart) {
        Description desc = new Description();
        desc.setText("");
        chart.setDescription(desc);

        chart.getAxisRight().setEnabled(false);
        chart.setTouchEnabled(true);
        chart.setDragEnabled(true);
        chart.setScaleEnabled(true);
        chart.setPinchZoom(true);

        XAxis xAxis = chart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(true);

        chart.getAxisLeft().setDrawGridLines(true);
    }

    private LineDataSet createLineDataSet(String label, int color) {
        LineDataSet dataSet = new LineDataSet(new ArrayList<>(), label);
        dataSet.setColor(color);
        dataSet.setDrawValues(false);
        dataSet.setDrawCircles(false);
        return dataSet;
    }

    @Override
    public void onEvent(Object event) {
        if (event instanceof AccelerometerDataEvent) {
            AccelerometerDataEvent d = (AccelerometerDataEvent) event;
            addAccelerometerEntry(d.getX(), d.getY(), d.getZ());
        } else if (event instanceof GyroscopeDataEvent) {
            GyroscopeDataEvent d = (GyroscopeDataEvent) event;
            addGyroscopeEntry(d.getX(), d.getY(), d.getZ());
        }else if (event instanceof LocationEvent) {
        LocationEvent d = (LocationEvent) event;
        addGpsRouteEntry(d.getLongitude(), d.getLatitude());
        //update Speed TextView here maybe using d.getSpeed()
        }
    }

    private void addGpsRouteEntry(double longitude, double latitude) {
        float x = (float) longitude;
        float y = (float) latitude;

        gpsPathSet.addEntry(new Entry(x, y));

        // Keep only the latest position marker in the second dataset
        gpsCurrentPosSet.clear();
        gpsCurrentPosSet.addEntry(new Entry(x, y));

        if (gpsPathSet.getEntryCount() > 1000) {
            gpsPathSet.removeFirst();
        }

        gpsRouteData.notifyDataChanged();
        chartGps.notifyDataSetChanged();
        chartGps.invalidate();
    }

    private void addAccelerometerEntry(float x, float y, float z) {
        accelerometerData.addEntry(new Entry(accelerometerEntryCount, x), 0);
        accelerometerData.addEntry(new Entry(accelerometerEntryCount, y), 1);
        accelerometerData.addEntry(new Entry(accelerometerEntryCount, z), 2);
        accelerometerEntryCount++;

//        if (accelerometerData.getDataSetByIndex(0).getEntryCount() > 2500) {
//            for (int i = 0; i < 3; i++) accelerometerData.getDataSetByIndex(i).removeFirst();
//        }
        chartAccelerometer.notifyDataSetChanged();
        chartAccelerometer.invalidate();
    }

    private void addGyroscopeEntry(float x, float y, float z) {
        gyroscopeData.addEntry(new Entry(gyroscopeEntryCount, x), 0);
        gyroscopeData.addEntry(new Entry(gyroscopeEntryCount, y), 1);
        gyroscopeData.addEntry(new Entry(gyroscopeEntryCount, z), 2);
        gyroscopeEntryCount++;

//        if (gyroscopeData.getDataSetByIndex(0).getEntryCount() > 500) {
//            for (int i = 0; i < 3; i++) gyroscopeData.getDataSetByIndex(i).removeFirst();
//        }
        chartGyroscope.notifyDataSetChanged();
        chartGyroscope.invalidate();
    }

    public void unregister() {
        EventBus.getInstance().unregister(this);
    }
}