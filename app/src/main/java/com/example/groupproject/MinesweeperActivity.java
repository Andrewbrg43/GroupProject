package com.example.groupproject;

import android.content.DialogInterface;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.media.AudioManager;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.Locale;


public class MinesweeperActivity extends AppCompatActivity {

    //getting the difficulty
    public static final String EXTRA_DIFFICULTY = "difficulty";

    // how many rows/colums/mines on each difficulty
    private static final int[][] LEVELS = {
            {9, 9, 10},
            {16, 12, 30},
            {20, 12, 50}
    };

    private Game game;
    private BoardView boardView;
    private TextView minesText;
    private TextView timerText;
    private SoundManager sounds;

    private int difficulty;
    private int seconds;
    private boolean timerRunning = false;
    private boolean endPending = false;

    // keep running the runnable every second
    private final Handler handler = new Handler();
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            seconds++;
            updateDisplays();
            handler.postDelayed(this, 1000);
        }
    };

    // shows things after win/lose animation has time to play
    private final Runnable showEndDialog = new Runnable() {
        @Override
        public void run() {
            if (!isFinishing()) {
                showEndDialog();
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_minesweeper);
        // phone volume buttons have control here
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        sounds = SoundManager.getInstance(this);

        boardView = (BoardView) findViewById(R.id.board_view);
        minesText = (TextView) findViewById(R.id.mines_text);
        timerText = (TextView) findViewById(R.id.timer_text);
        Button restartButton = (Button) findViewById(R.id.restart_button);

        difficulty = getIntent().getIntExtra(EXTRA_DIFFICULTY, 0);
        if (difficulty < 0 || difficulty >= LEVELS.length) {
            difficulty = 0;
        }

        restartButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startNewGame();
            }
        });

        boardView.setOnCellActionListener(new BoardView.OnCellActionListener() {
            @Override
            public void onReveal(int row, int col) {
                if (!game.isPlaying()) {
                    return;
                }
                int openedBefore = game.getRevealedCount();
                game.reveal(row, col);

                // picking sound
                if (game.isLost()) {
                    sounds.playExplosion();
                } else if (game.isWon()) {
                    sounds.playWin();
                } else if (game.getRevealedCount() > openedBefore) {
                    sounds.playReveal();
                }
                afterMove(row, col);
            }

            @Override
            public void onFlag(int row, int col) {
                if (!game.isPlaying()) {
                    return;
                }
                int minesLeftBefore = game.getMinesLeft();
                game.toggleFlag(row, col);
                if (game.getMinesLeft() != minesLeftBefore) {
                    sounds.playFlag();   // only if a flag was added/removed
                }
                afterMove(row, col);
            }
        });

        startNewGame();
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(tick);   // stop the timer when not on game
        sounds.pauseMusic();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (timerRunning) {
            handler.postDelayed(tick, 1000);
        }
        sounds.startMusic();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(tick);
        handler.removeCallbacks(showEndDialog);
    }

    // making new game
    private void startNewGame() {
        stopTimer();
        seconds = 0;
        int[] level = LEVELS[difficulty];
        game = new Game(level[0], level[1], level[2]);
        boardView.setGame(game);
        updateDisplays();
    }

    //called whenever the player does something
    /** Called after every tap or flag. */
    private void afterMove(int row, int col) {
        if (game.isStarted()) {
            startTimer();   // does nothing if already running
        }
        boardView.onGameChanged(row, col);   // redraw and start animations
        updateDisplays();

        if ((game.isWon() || game.isLost()) && !endPending) {
            endPending = true;
            stopTimer();
            // wait for animation before ending
            int delay = game.isWon() ? BoardView.WIN_ANIM_MS : BoardView.LOSS_ANIM_MS;
            handler.postDelayed(showEndDialog, delay);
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
        handler.removeCallbacks(showEndDialog);
        endPending = false;
    }


    private void updateDisplays() {
        minesText.setText(String.format(Locale.getDefault(), "%03d", game.getMinesLeft()));
        timerText.setText(String.format(Locale.getDefault(), "%03d", seconds));
    }

    //win/lose with quit or start again
    private void showEndDialog() {
        AlertDialog.Builder dialog = new AlertDialog.Builder(this);
        if (game.isWon()) {
            dialog.setTitle(R.string.win_title);
            dialog.setMessage(getString(R.string.win_message, seconds));
        } else {
            dialog.setTitle(R.string.lose_title);
            dialog.setMessage(getString(R.string.lose_message));
        }
        dialog.setCancelable(false);
        dialog.setPositiveButton(R.string.play_again,
                new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialogInterface, int buttonId) {
                        startNewGame();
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
}
