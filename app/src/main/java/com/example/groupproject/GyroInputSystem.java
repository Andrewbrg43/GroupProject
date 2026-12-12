package com.example.groupproject;

import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.util.Log;
import android.view.Display;
import android.view.Surface;
import android.view.WindowManager;

public class GyroInputSystem implements SensorEventListener, IInputSource{

    public static final class Angles {
        public final float yawDeg;
        public final float pitchDeg;
        public final float rollDeg;

        public Angles(float yawDeg, float pitchDeg, float rollDeg) {
            this.yawDeg = yawDeg;
            this.pitchDeg = pitchDeg;
            this.rollDeg = rollDeg;
        }
    }

    private final SensorManager sensorManager;
    private final Sensor rotationVectorSensor;
    private WindowManager windowManager;
    private Display display;

    private final float[] rotationMatrix = new float[9];
    private final float[] orientationRad = new float[3];

    private volatile Angles latestAngles = new Angles(0f, 0f, 0f);

    public GyroInputSystem(SensorManager sensorManager, WindowManager windowManager) {
        this.windowManager = windowManager;
        this.display = windowManager.getDefaultDisplay();
        this.sensorManager = sensorManager;
        this.rotationVectorSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
        if(this.rotationVectorSensor == null)
            throw new UnsupportedOperationException(
                    "Missing gyroscope");
    }

    public boolean isAvailable() {
        return rotationVectorSensor != null;
    }

    public void start() {
        if (rotationVectorSensor != null) {
            sensorManager.registerListener(this, rotationVectorSensor, SensorManager.SENSOR_DELAY_GAME);
        }
    }

    public void stop() {
        sensorManager.unregisterListener(this);
    }

    public Angles getLatestAngles() {
        return latestAngles;
    }

    public float[] getInput(){
        float x, y;
        switch (display.getRotation()) {
            case Surface.ROTATION_90:
                x = -1*(latestAngles.pitchDeg/30);
                y = -1*latestAngles.rollDeg/30;
                break;
            case Surface.ROTATION_180:
                x = latestAngles.rollDeg/30*-1;
                y = (latestAngles.pitchDeg/30);
                break;
            case Surface.ROTATION_270:
                x = latestAngles.pitchDeg/30;
                y = (latestAngles.rollDeg/30);
                break;
            case Surface.ROTATION_0:
            default:
                x = latestAngles.rollDeg/30;
                y = -1*(latestAngles.pitchDeg/30);
                break;
        }

        return new float[]{
                Math.clamp(x, -1, 1),
                Math.clamp(y, -1, 1),
        };
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if(event.sensor.getType() != Sensor.TYPE_ROTATION_VECTOR) return;
        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values);
        SensorManager.getOrientation(rotationMatrix, orientationRad);

        float yawDeg = (float) Math.toDegrees(orientationRad[0]);
        float pitchDeg = (float) Math.toDegrees(orientationRad[1]);
        float rollDeg = (float) Math.toDegrees(orientationRad[2]);

        latestAngles = new Angles(yawDeg, pitchDeg, rollDeg);
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // I don't care about accuracy
    }
}
