package com.example.groupproject;

import android.content.Context;
import android.content.DialogInterface;
import android.graphics.PointF;
import android.graphics.RectF;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.graphics.shapes.PointTransformer;

import java.io.IOException;
import java.text.ParseException;
import java.util.Locale;


public class TiltGame extends AppCompatActivity {

    private TiltLevel level;
    private LevelView levelView;
    private final Handler handler = new Handler();

    private boolean timerRunning = false;

    private final float maxDist = 5.0F;

    private SensorManager sensorManager;
    private WindowManager windowManager;
    private GyroInputSystem ballInput;

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            updateBall();
            // 60 ticks per second
            if(timerRunning)
                handler.postDelayed(this, 1000/60);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tiltgame);
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        WindowManager wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);

        ballInput = new GyroInputSystem(sensorManager, wm);
        ballInput.start();
        setLevel(R.raw.level1);
    }

    private void setLevel(int levelResource) {
        levelView = (LevelView) findViewById(R.id.level_view);
        levelView.setLevel(null);
        try {
            level = new TiltLevel(TiltGame.this, levelResource);
        } catch (IOException e) {
            throw new RuntimeException(e);
        } catch (ParseException e) {
            throw new RuntimeException(e);
        }

        levelView.setLevel(level);
        startTimer();
    }

    // Update ball position based on gyroscope
    private void updateBall() {
        float[] inputs = ballInput.getInput();
        level.ball.x += maxDist*inputs[0];
        level.ball.y += maxDist*inputs[1];


        // Check if end circles intersect
        if(Collision.circlesIntersect(new PointF(level.ball.x, level.ball.y), TiltLevel.BALL_RADIUS,
                new PointF(level.end.x, level.end.y), TiltLevel.END_RADIUS)) {
            levelWon();
            return;
        }
        for(RectF spike : level.spikes)
            if(Collision.rectFCircleIntersect(spike, level.ball.x, level.ball.y, TiltLevel.BALL_RADIUS)) {
                levelDeath();
                return;
            }

        // Update canvas
        levelView.invalidate();
    }

    private void levelWon() {
        stopTimer();
        AlertDialog.Builder dialog = new AlertDialog.Builder(this);
        dialog.setTitle(R.string.win_title);
        dialog.setCancelable(false);
        dialog.setPositiveButton(R.string.play_again,
                new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialogInterface, int buttonId) {
                        setLevel(R.raw.level1);
                    }
                });
        dialog.setNegativeButton(R.string.menu,
                new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialogInterface, int buttonId) {
                        finish();   // return to menu
                    }
                });
        dialog.show();
    }
    private void levelDeath() {
        stopTimer();
        AlertDialog.Builder dialog = new AlertDialog.Builder(this);
        dialog.setTitle("You lost!");
        dialog.setCancelable(false);
        dialog.setPositiveButton(R.string.play_again,
                new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialogInterface, int buttonId) {
                        setLevel(R.raw.level1);
                    }
                });
        dialog.setNegativeButton(R.string.menu,
                new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialogInterface, int buttonId) {
                        finish();   // return to menu
                    }
                });
        dialog.show();
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(tick);   // stop the timer when not on game
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (timerRunning) {
            handler.postDelayed(tick, 1000/60);
        }
    }

    private void startTimer() {
        if (!timerRunning) {
            timerRunning = true;
            handler.postDelayed(tick, 1000);
        }
    }

    private void stopTimer() {
        timerRunning = false;
        handler.removeCallbacks(tick);
    }
}
