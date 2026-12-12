package com.example.groupproject;

import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.util.Log;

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

    private final float[] rotationMatrix = new float[9];
    private final float[] orientationRad = new float[3];

    private volatile Angles latestAngles = new Angles(0f, 0f, 0f);

    public GyroInputSystem(SensorManager sensorManager) {
        this.sensorManager = sensorManager;
        this.rotationVectorSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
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
        return new float[]{
                Math.clamp(latestAngles.rollDeg/30, -1, 1),
                Math.clamp(latestAngles.pitchDeg/30, -1, 1),
        };
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
//        Log.d("SENSOR", "testing");
        switch(event.sensor.getType()) {
            case Sensor.TYPE_ROTATION_VECTOR:
                Log.d("SENSOR", "Rotating");
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values);
                SensorManager.getOrientation(rotationMatrix, orientationRad);

                float yawDeg = (float) Math.toDegrees(orientationRad[0]);
                float pitchDeg = (float) Math.toDegrees(orientationRad[1]);
                float rollDeg = (float) Math.toDegrees(orientationRad[2]);

                latestAngles = new Angles(yawDeg, pitchDeg, rollDeg);
                return;
            default:
                return;
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // I don't care about accuracy
    }
}
