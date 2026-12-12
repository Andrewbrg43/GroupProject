package com.example.groupproject;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.SoundPool;


public class SoundManager {

    private static final String PREFS_NAME = "arcade_settings";
    private static final String KEY_SOUND_ON = "sound_on";
    private static final String KEY_MUSIC_ON = "music_on";

    private static SoundManager instance;


    public static SoundManager getInstance(Context context) {
        if (instance == null) {
            instance = new SoundManager(context.getApplicationContext());
        }
        return instance;
    }

    private final Context context;
    private final SharedPreferences prefs;
    private final SoundPool soundPool;
    private MediaPlayer music;

    private final int revealId;
    private final int flagId;
    private final int explosionId;
    private final int winId;

    private final int shatterId;

    private boolean soundOn;
    private boolean musicOn;

    private SoundManager(Context context) {
        this.context = context;
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        this.soundOn = prefs.getBoolean(KEY_SOUND_ON, true);
        this.musicOn = prefs.getBoolean(KEY_MUSIC_ON, true);

        // have to tell android these sounds are game sounds
        AudioAttributes attributes = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        soundPool = new SoundPool.Builder()
                .setMaxStreams(4)               // up to 4 effects at once
                .setAudioAttributes(attributes)
                .build();


        shatterId = soundPool.load(context, R.raw.ballshatter, 1);
        revealId = soundPool.load(context, R.raw.reveal, 1);
        flagId = soundPool.load(context, R.raw.flag, 1);
        explosionId = soundPool.load(context, R.raw.explosion, 1);
        winId = soundPool.load(context, R.raw.win, 1);
    }

    public void playShatter() { play(shatterId); }


    public void playReveal() { play(revealId); }
    public void playFlag() { play(flagId); }
    public void playExplosion() { play(explosionId); }
    public void playWin() { play(winId); }

    private void play(int soundId) {
        if (soundOn) {
            // id, left volume, right volume, priority, loop, speed
            soundPool.play(soundId, 1f, 1f, 1, 0, 1f);
        }
    }


    public void startMusic() {
        if (!musicOn) {
            return;
        }
        if (music == null) {
            music = MediaPlayer.create(context, R.raw.music);
            if (music != null) {
                music.setLooping(true);
            }
        }
        if (music != null && !music.isPlaying()) {
            music.start();
        }
    }

    public void pauseMusic() {
        if (music != null && music.isPlaying()) {
            music.pause();
        }
    }


    public boolean isSoundOn() { return soundOn; }
    public boolean isMusicOn() { return musicOn; }

    public void setSoundOn(boolean on) {
        soundOn = on;
        prefs.edit().putBoolean(KEY_SOUND_ON, on).apply();
    }

    public void setMusicOn(boolean on) {
        musicOn = on;
        prefs.edit().putBoolean(KEY_MUSIC_ON, on).apply();
        if (on) {
            startMusic();
        } else {
            pauseMusic();
        }
    }
}
