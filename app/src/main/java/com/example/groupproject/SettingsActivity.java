package com.example.groupproject;

import android.content.Context;
import android.media.AudioManager;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.SeekBar;

import androidx.appcompat.app.AppCompatActivity;


public class SettingsActivity extends AppCompatActivity {

    private SoundManager sounds;
    private AudioManager audioManager;
    private SeekBar volumeBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        // allow phone volume buttons to work
        setVolumeControlStream(AudioManager.STREAM_MUSIC);

        sounds = SoundManager.getInstance(this);
        audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);

        CheckBox soundBox = (CheckBox) findViewById(R.id.sound_checkbox);
        CheckBox musicBox = (CheckBox) findViewById(R.id.music_checkbox);
        volumeBar = (SeekBar) findViewById(R.id.volume_bar);
        Button backButton = (Button) findViewById(R.id.back_button);

        soundBox.setChecked(sounds.isSoundOn());
        musicBox.setChecked(sounds.isMusicOn());


        soundBox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                sounds.setSoundOn(isChecked);
                if (isChecked) {
                    sounds.playReveal();   // a little preview
                }
            }
        });

        musicBox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                sounds.setMusicOn(isChecked);
            }
        });


        volumeBar.setMax(audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
        volumeBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, progress, 0);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                sounds.playReveal();   // hear the new volume
            }
        });

        backButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        // volume buttons may have changed while away
        volumeBar.setProgress(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC));
        sounds.startMusic();
    }

    @Override
    protected void onPause() {
        super.onPause();
        sounds.pauseMusic();
    }
}
