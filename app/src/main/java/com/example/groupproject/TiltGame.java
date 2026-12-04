package com.example.groupproject;

import android.content.DialogInterface;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.io.IOException;
import java.text.ParseException;
import java.util.Locale;


public class TiltGame extends AppCompatActivity {

    private TiltLevel level;
    private LevelView levelView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tiltgame);
        try {
            level = new TiltLevel(TiltGame.this, R.raw.level1);
        } catch (IOException e) {
            throw new RuntimeException(e);
        } catch (ParseException e) {
            throw new RuntimeException(e);
        }

        levelView = (LevelView) findViewById(R.id.level_view);
        levelView.setLevel(level);
    }
}
