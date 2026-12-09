package com.example.groupproject;

import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.view.Choreographer;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Button playButton = (Button) findViewById(R.id.play_button);
        Button settingsButton = (Button) findViewById(R.id.settings_button);

        anglesDisplay = (TextView) findViewById(R.id.angles_display);
        SensorManager sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        gyroInput = new GyroInputSystem(sensorManager);
        manualInput = new ManualInputSystem();

        playButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showDifficultyDialog();
            }
        });

        settingsButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Toast.makeText(MainActivity.this, R.string.settings_soon,
                        Toast.LENGTH_SHORT).show();
            }
        });
    }


    //choose difficulty
    private void showDifficultyDialog() {
        String[] items = {
                getString(R.string.easy),
                getString(R.string.medium),
                getString(R.string.hard)
        };

        AlertDialog.Builder dialog = new AlertDialog.Builder(this);
        dialog.setTitle(R.string.select_difficulty);
        dialog.setItems(items, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialogInterface, int which) {
                Intent intent = new Intent(MainActivity.this, MinesweeperActivity.class);
                intent.putExtra(MinesweeperActivity.EXTRA_DIFFICULTY, which);
                startActivity(intent);
            }
        });
        dialog.show();
    }


    private boolean isRendering = false;
    private GyroInputSystem gyroInput;
    private ManualInputSystem manualInput;
    private TextView anglesDisplay;

    private final Choreographer.FrameCallback frameCallback = new Choreographer.FrameCallback() {
        @Override
        public void doFrame(long frameTimeNanos) {
            if (!isRendering) {
                return;
            }
//            Log.d("FRAME", "frame rendering");

            GyroInputSystem.Angles angles = gyroInput.getLatestAngles();
            float[] inputs = gyroInput.getInput();
            anglesDisplay.setText(String.format(Locale.US,
                    "Roll (L/R): %.1f°\nPitch (U/D): %.1f°\nInput X: %.2f\nInput Y: %.2f",
                    angles.rollDeg, angles.pitchDeg, inputs[0], inputs[1]
            ));

            // Schedule callback for the next frame
            Choreographer.getInstance().postFrameCallback(this);
        }
    };

    @Override
    protected void onResume() {
        super.onResume();
        gyroInput.start();
        isRendering = true;
        Choreographer.getInstance().removeFrameCallback(frameCallback);
        Choreographer.getInstance().postFrameCallback(frameCallback);
    }

    @Override
    protected void onPause() {
        isRendering = false;
        Choreographer.getInstance().removeFrameCallback(frameCallback);
        gyroInput.stop();
        super.onPause();
    }


}
