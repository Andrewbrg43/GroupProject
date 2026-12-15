package com.example.groupproject;

import android.content.Context;
import android.content.DialogInterface;
import android.graphics.PointF;
import android.graphics.RectF;
import android.hardware.SensorManager;
import android.media.AudioManager;
import android.os.Bundle;
import android.os.Handler;
import android.view.WindowManager;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.io.IOException;
import java.text.ParseException;

public class TiltGame extends AppCompatActivity {

    private BallPhysics physics;
    private TiltLevel level;
    private LevelView levelView;

    private final int[] levelResList = {R.raw.level1, R.raw.level2};

    private int currLevel;
    private final Handler handler = new Handler();

    private boolean timerRunning = false;

    private final float maxDist = 5.0F;

    private SensorManager sensorManager;
    private WindowManager windowManager;
    private GyroInputSystem ballInput;
    private SoundManager sounds;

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
        currLevel = 0;
        setContentView(R.layout.activity_tiltgame);
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        windowManager = (WindowManager) getSystemService(Context.WINDOW_SERVICE);

        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        sounds = SoundManager.getInstance(this);

        try {
            ballInput = new GyroInputSystem(sensorManager, windowManager);
            ballInput.start();
        } catch (Exception e) {
            Toast.makeText(this, "This game requires a gyroscope to play", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        setLevel(levelResList[currLevel]);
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
        physics = new BallPhysics(level);
        startTimer();
    }

    // Update ball position based on gyroscope
    private void updateBall() {
        float[] inputs = ballInput.getInput();
        physics.step(inputs[0], inputs[1]);
        //level.ball.x += maxDist*inputs[0];
        //level.ball.y += maxDist*inputs[1];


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
        String positiveString = (currLevel != (levelResList.length - 1)) ? "Next Level" : "Play Again";

        dialog.setPositiveButton(positiveString,
                new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialogInterface, int buttonId) {
                        currLevel += 1;
                        currLevel %= levelResList.length;
                        setLevel(levelResList[currLevel]);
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
        sounds.playShatter();

        stopTimer();
        AlertDialog.Builder dialog = new AlertDialog.Builder(this);
        dialog.setTitle("You lost!");
        dialog.setCancelable(false);
        dialog.setPositiveButton(R.string.play_again,
                new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialogInterface, int buttonId) {
                        currLevel = 0;
                        setLevel(levelResList[currLevel]);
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
            handler.removeCallbacks(tick);
            physics.resume();
            handler.postDelayed(tick, 1000/60);
        }
    }

    private void startTimer() {
        if (!timerRunning) {
            timerRunning = true;
            physics.resume();
            handler.postDelayed(tick, 1000);
        }
    }

    private void stopTimer() {
        timerRunning = false;
        handler.removeCallbacks(tick);
    }
}
