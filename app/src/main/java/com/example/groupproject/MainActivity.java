package com.example.groupproject;

import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.media.AudioManager;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {
    //private SoundManager sounds;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        //sounds = SoundManager.getInstance(this);

        Button playButton = (Button) findViewById(R.id.play_button);
        Button settingsButton = (Button) findViewById(R.id.settings_button);

        playButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showDifficultyDialog();
            }
        });

       /* settingsButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, SettingsActivity.class));
            }
        }); */
    }

    @Override
    protected void onResume() {
        super.onResume();
        //sounds.startMusic();
    }

    @Override
    protected void onPause() {
        super.onPause();
       // sounds.pauseMusic();
    }


    //choose difficulty
    private void showDifficultyDialog() {
        String[] items = {
                getString(R.string.easy),
                getString(R.string.medium),
                getString(R.string.hard),
                "Ball Game"
        };

        AlertDialog.Builder dialog = new AlertDialog.Builder(this);
        dialog.setTitle(R.string.select_difficulty);
        dialog.setItems(items, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialogInterface, int which) {
                if (which < 3) {
                    Intent intent = new Intent(MainActivity.this, MinesweeperActivity.class);
                    intent.putExtra(MinesweeperActivity.EXTRA_DIFFICULTY, which);
                    startActivity(intent);
                } else {
                    Intent intent = new Intent(MainActivity.this, TiltGame.class);
                    startActivity(intent);
                }
            }
        });
        dialog.show();
    }
}
