package com.example.groupproject;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ValueAnimator;
import android.view.animation.LinearInterpolator;
import android.view.animation.OvershootInterpolator;
import java.util.Arrays;

public class BoardView extends View {

    //this is just to see what the player did
    public interface OnCellActionListener {
        void onReveal(int row, int col);
        void onFlag(int row, int col);
    }

    //waiting for animations timer
    public static final int LOSS_ANIM_MS = 900;
    public static final int WIN_ANIM_MS = 800;

    private static final float POP_MS = 160f;   // time for ONE cell to pop open
    // just to have consistent colours
    private static final int[] NUMBER_COLORS = {
            Color.BLACK,
            Color.parseColor("#1976D2"),   // blue
            Color.parseColor("#388E3C"),   // green
            Color.parseColor("#D32F2F"),   // red
            Color.parseColor("#1A237E"),   // darker blue
            Color.parseColor("#880E4F"),   // darker red maroon
            Color.parseColor("#00838F"),   // light blue
            Color.BLACK,                   // black
            Color.GRAY                     // gray
    };

    private Game game;
    private OnCellActionListener listener;
    private GestureDetector gestureDetector;

    // layout of the board
    private float cellSize;
    private float offsetX;
    private float offsetY;

    // the paint objects are created here not on ondraw()
    private final Paint hiddenPaint = new Paint();
    private final Paint revealedPaint = new Paint();
    private final Paint explodedPaint = new Paint();
    private final Paint linePaint = new Paint();
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint minePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint flagPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint polePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint crossPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint winPaint = new Paint();
    private final Path flagPath = new Path();


    // what the board looked like after the last move
    private boolean[][] prevRevealed;
    private boolean[][] prevFlagged;


    private float[][] revealDist;        // distance from tap,
    private float revealValue;           // progress of the animator
    private float revealDuration;        // length
    private float revealStagger;         // delay per distance
    private ValueAnimator revealAnimator;
    private final OvershootInterpolator popCurve = new OvershootInterpolator(1.5f);

    // flag place animation
    private int flagRow = -1;
    private int flagCol = -1;
    private float flagValue = 1f;
    private ValueAnimator flagAnimator;

    // after loss
    private float shakeOffset;
    private float mineProgress;
    private float[][] mineAppear;        // when each mine appears
    private AnimatorSet lossAnimator;
    private boolean lossStarted;

    // win
    private float winValue = -1f;
    private ValueAnimator winAnimator;
    private boolean winStarted;


    public BoardView(Context context) {
        super(context);
        init(context);
    }

    public BoardView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    private void init(Context context) {
        hiddenPaint.setColor(Color.parseColor("#90A4AE"));
        hiddenPaint.setStyle(Paint.Style.FILL);

        revealedPaint.setColor(Color.parseColor("#ECEFF1"));
        revealedPaint.setStyle(Paint.Style.FILL);

        explodedPaint.setColor(Color.parseColor("#E53935"));
        explodedPaint.setStyle(Paint.Style.FILL);

        linePaint.setColor(Color.parseColor("#546E7A"));
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(2f);

        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setFakeBoldText(true);

        minePaint.setColor(Color.BLACK);
        minePaint.setStyle(Paint.Style.FILL);

        flagPaint.setColor(Color.parseColor("#D32F2F"));
        flagPaint.setStyle(Paint.Style.FILL);

        polePaint.setColor(Color.BLACK);
        polePaint.setStyle(Paint.Style.STROKE);
        polePaint.setStrokeWidth(4f);

        crossPaint.setColor(Color.parseColor("#D32F2F"));
        crossPaint.setStyle(Paint.Style.STROKE);
        crossPaint.setStrokeWidth(5f);

        winPaint.setColor(Color.parseColor("#FFD54F"));
        winPaint.setStyle(Paint.Style.FILL);

        // to recognise taps and holds, just did tap for select, hold for mine, not sure what else to do
        gestureDetector = new GestureDetector(context,
                new GestureDetector.SimpleOnGestureListener() {

                    @Override
                    public boolean onDown(MotionEvent e) {
                        // needs to return true
                        return true;
                    }

                    @Override
                    public boolean onSingleTapUp(MotionEvent e) {
                        int[] cell = cellAt(e.getX(), e.getY());
                        if (cell != null && listener != null) {
                            listener.onReveal(cell[0], cell[1]);
                        }
                        return true;
                    }

                    @Override
                    public void onLongPress(MotionEvent e) {
                        int[] cell = cellAt(e.getX(), e.getY());
                        if (cell != null && listener != null) {
                            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                            listener.onFlag(cell[0], cell[1]);
                        }
                    }
                });
    }



    //new game without overlapping animations
    public void setGame(Game game) {
        cancelAnimations();   // while the old arrays still exist

        this.game = game;
        int rows = game.getRows();
        int cols = game.getCols();
        prevRevealed = new boolean[rows][cols];
        prevFlagged = new boolean[rows][cols];
        revealDist = new float[rows][cols];
        mineAppear = new float[rows][cols];
        clearRevealAnimation();

        flagRow = -1;
        flagCol = -1;
        flagValue = 1f;
        shakeOffset = 0f;
        mineProgress = 0f;
        winValue = -1f;
        lossStarted = false;
        winStarted = false;

        computeLayout();
        invalidate();
    }

    public void setOnCellActionListener(OnCellActionListener listener) {
        this.listener = listener;
    }


    //compare board with last move to start animations and redraw
    public void onGameChanged(int originRow, int originCol) {
        if (game == null) {
            return;
        }
        startRevealAnimation(originRow, originCol);
        startFlagAnimation();
        if (game.isLost() && !lossStarted) {
            startLossAnimation();
        }
        if (game.isWon() && !winStarted) {
            startWinAnimation();
        }
        invalidate();
    }



    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        super.onSizeChanged(w, h, oldW, oldH);
        computeLayout();
    }


    // generate the layout and make sure its centered, since phone size means different resolutions, its calculates the size of squares
    private void computeLayout() {
        if (game == null || getWidth() == 0 || getHeight() == 0) {
            return;
        }
        cellSize = Math.min((float) getWidth() / game.getCols(),
                (float) getHeight() / game.getRows());
        offsetX = (getWidth() - cellSize * game.getCols()) / 2f;
        offsetY = (getHeight() - cellSize * game.getRows()) / 2f;
        textPaint.setTextSize(cellSize * 0.6f);
        polePaint.setStrokeWidth(Math.max(2f, cellSize * 0.08f));
        crossPaint.setStrokeWidth(Math.max(2f, cellSize * 0.1f));
    }

    //ripple for reveal
    private void startRevealAnimation(int originRow, int originCol) {
        // Pass 1: did anything new open?
        boolean any = false;
        for (int r = 0; r < game.getRows() && !any; r++) {
            for (int c = 0; c < game.getCols(); c++) {
                if (game.getCell(r, c).isRevealed() && !prevRevealed[r][c]) {
                    any = true;
                    break;
                }
            }
        }
        if (!any) {
            return;
        }

        // finish ripple before starting new one
        if (revealAnimator != null && revealAnimator.isRunning()) {
            revealAnimator.cancel();
        }

        // mark cell distance from tap
        float maxDist = 0f;
        for (int r = 0; r < game.getRows(); r++) {
            for (int c = 0; c < game.getCols(); c++) {
                boolean open = game.getCell(r, c).isRevealed();
                if (open && !prevRevealed[r][c]) {
                    float d = (float) Math.hypot(r - originRow, c - originCol);
                    revealDist[r][c] = d;
                    maxDist = Math.max(maxDist, d);
                }
                prevRevealed[r][c] = open;
            }
        }

        //keep ripple short always
        revealStagger = Math.min(45f, 500f / (maxDist + 1f));
        revealDuration = POP_MS + maxDist * revealStagger;
        revealValue = 0f;

        revealAnimator = ValueAnimator.ofFloat(0f, 1f);
        revealAnimator.setDuration((long) revealDuration);
        revealAnimator.setInterpolator(new LinearInterpolator());
        revealAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                revealValue = (Float) animation.getAnimatedValue();
                invalidate();
            }
        });
        revealAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                clearRevealAnimation();
                invalidate();
            }
        });
        revealAnimator.start();
    }

    //clear animations
    private void clearRevealAnimation() {
        if (revealDist != null) {
            for (int r = 0; r < revealDist.length; r++) {
                Arrays.fill(revealDist[r], -1f);
            }
        }
    }


    private float popProgress(int row, int col) {
        if (revealDist == null || revealDist[row][col] < 0f) {
            return 1f;
        }
        float elapsed = revealValue * revealDuration;
        float local = (elapsed - revealDist[row][col] * revealStagger) / POP_MS;
        return Math.max(0f, Math.min(1f, local));
    }

    //flag animations
    private void startFlagAnimation() {
        int newRow = -1;
        int newCol = -1;
        for (int r = 0; r < game.getRows(); r++) {
            for (int c = 0; c < game.getCols(); c++) {
                boolean flagged = game.getCell(r, c).isFlagged();
                // (when the player wins, all mines get flagged at once: don't animate that)
                if (flagged && !prevFlagged[r][c] && !game.isWon()) {
                    newRow = r;
                    newCol = c;
                }
                prevFlagged[r][c] = flagged;
            }
        }
        if (newRow < 0) {
            return;
        }

        if (flagAnimator != null && flagAnimator.isRunning()) {
            flagAnimator.cancel();
        }
        flagRow = newRow;
        flagCol = newCol;
        flagValue = 0f;

        flagAnimator = ValueAnimator.ofFloat(0f, 1f);
        flagAnimator.setDuration(280);
        flagAnimator.setInterpolator(new OvershootInterpolator());
        flagAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                flagValue = (Float) animation.getAnimatedValue();
                invalidate();
            }
        });
        flagAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                flagRow = -1;
                flagCol = -1;
                invalidate();
            }
        });
        flagAnimator.start();
    }

    //lose, show mines and ripple outwards
    private void startLossAnimation() {
        lossStarted = true;

        // Find the mine that was hit
        int hitRow = 0;
        int hitCol = 0;
        for (int r = 0; r < game.getRows(); r++) {
            for (int c = 0; c < game.getCols(); c++) {
                if (game.getCell(r, c).isExploded()) {
                    hitRow = r;
                    hitCol = c;
                }
            }
        }

        // further away mines appear later
        float maxDist = 0f;
        for (int r = 0; r < game.getRows(); r++) {
            for (int c = 0; c < game.getCols(); c++) {
                if (game.getCell(r, c).isMine()) {
                    float d = (float) Math.hypot(r - hitRow, c - hitCol);
                    mineAppear[r][c] = d;
                    maxDist = Math.max(maxDist, d);
                }
            }
        }
        for (int r = 0; r < game.getRows(); r++) {
            for (int c = 0; c < game.getCols(); c++) {
                mineAppear[r][c] = (maxDist > 0f) ? 0.85f * mineAppear[r][c] / maxDist : 0f;
            }
        }
        mineProgress = 0f;

        ValueAnimator mines = ValueAnimator.ofFloat(0f, 1f);
        mines.setDuration(LOSS_ANIM_MS - 100);
        mines.setInterpolator(new LinearInterpolator());
        mines.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                mineProgress = (Float) animation.getAnimatedValue();
                invalidate();
            }
        });

        ValueAnimator shake = ValueAnimator.ofFloat(0f, 1f);
        shake.setDuration(500);
        shake.setInterpolator(new LinearInterpolator());
        shake.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                float v = (Float) animation.getAnimatedValue();
                shakeOffset = (float) (Math.sin(v * Math.PI * 8) * (1f - v) * cellSize * 0.25f);
                invalidate();
            }
        });

        lossAnimator = new AnimatorSet();
        lossAnimator.playTogether(mines, shake);
        lossAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                shakeOffset = 0f;
                mineProgress = 1f;
                invalidate();
            }
        });
        lossAnimator.start();
    }

    //win animation
    private void startWinAnimation() {
        winStarted = true;
        winValue = 0f;

        winAnimator = ValueAnimator.ofFloat(0f, 1f);
        winAnimator.setDuration(WIN_ANIM_MS - 100);
        winAnimator.setInterpolator(new LinearInterpolator());
        winAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                winValue = (Float) animation.getAnimatedValue();
                invalidate();
            }
        });
        winAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                winValue = -1f;
                invalidate();
            }
        });
        winAnimator.start();
    }

    private void cancelAnimations() {
        if (revealAnimator != null) {
            revealAnimator.cancel();
        }
        if (flagAnimator != null) {
            flagAnimator.cancel();
        }
        if (lossAnimator != null) {
            lossAnimator.cancel();
        }
        if (winAnimator != null) {
            winAnimator.cancel();
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        cancelAnimations();   // close animators on dead view
    }

    //just for drawing the board
    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (game == null || cellSize == 0) {
            return;
        }

        canvas.save();
        canvas.translate(shakeOffset, 0);
        for (int r = 0; r < game.getRows(); r++) {
            for (int c = 0; c < game.getCols(); c++) {
                drawCell(canvas, game.getCell(r, c), r, c);
            }
        }
        canvas.restore();
    }

    private float cellLeft(int col) {
        return offsetX + col * cellSize;
    }

    private float cellTop(int row) {
        return offsetY + row * cellSize;
    }

    private void drawCell(Canvas canvas, Cell cell, int row, int col) {
        float left = cellLeft(col);
        float top = cellTop(row);
        float cx = left + cellSize / 2f;
        float cy = top + cellSize / 2f;

        float pop = popProgress(row, col);
        if (cell.isRevealed() && pop < 1f) {
            canvas.drawRect(left, top, left + cellSize, top + cellSize, hiddenPaint);
            canvas.drawRect(left, top, left + cellSize, top + cellSize, linePaint);
            if (pop > 0f) {
                float scale = popCurve.getInterpolation(pop);
                canvas.save();
                canvas.scale(scale, scale, cx, cy);
                drawCellFace(canvas, cell, row, col);
                canvas.restore();
            }
        } else {
            drawCellFace(canvas, cell, row, col);
        }

        if (winValue >= 0f) {
            float wavePosition = winValue * (game.getRows() + game.getCols() + 6) - 3f;
            float diff = Math.abs((row + col) - wavePosition);
            if (diff < 3f) {
                winPaint.setAlpha((int) (170 * (1f - diff / 3f)));
                canvas.drawRect(left, top, left + cellSize, top + cellSize, winPaint);
            }
        }
    }
    private void drawCellFace(Canvas canvas, Cell cell, int row, int col) {
        float left = offsetX + col * cellSize;
        float top = offsetY + row * cellSize;
        float right = left + cellSize;
        float bottom = top + cellSize;
        float cx = left + cellSize / 2f;
        float cy = top + cellSize / 2f;

        boolean lost = game.isLost();
        boolean showMine = lost && cell.isMine() && !cell.isFlagged()
                && (cell.isExploded() || mineProgress >= mineAppear[row][col]);
        boolean wrongFlag = lost && cell.isFlagged() && !cell.isMine();

        // painting the background
        Paint background;
        if (cell.isExploded()) {
            background = explodedPaint;
        } else if (cell.isRevealed() || showMine) {
            background = revealedPaint;
        } else {
            background = hiddenPaint;
        }
        canvas.drawRect(left, top, right, bottom, background);

        //creating a border
        canvas.drawRect(left, top, right, bottom, linePaint);

        // contents of cell
        if (cell.isRevealed()) {
            int n = cell.getAdjacentMines();
            if (n > 0) {
                textPaint.setColor(NUMBER_COLORS[n]);
                // have to center the text
                float baseline = cy - (textPaint.descent() + textPaint.ascent()) / 2f;
                canvas.drawText(String.valueOf(n), cx, baseline, textPaint);
            }
        } else if (showMine || cell.isExploded()) {
            canvas.drawCircle(cx, cy, cellSize * 0.25f, minePaint);
        } else if (cell.isFlagged()) {
            // the newest flag uses the animated size
            float flagScale = (row == flagRow && col == flagCol) ? flagValue : 1f;
            drawFlag(canvas, left, top, flagScale);
            if (wrongFlag) {
                // when you put mine on a safe cell, it does an X
                canvas.drawLine(left + cellSize * 0.2f, top + cellSize * 0.2f,
                        right - cellSize * 0.2f, bottom - cellSize * 0.2f, crossPaint);
                canvas.drawLine(right - cellSize * 0.2f, top + cellSize * 0.2f,
                        left + cellSize * 0.2f, bottom - cellSize * 0.2f, crossPaint);
            }
        }
    }

    //creating a little flag
    private void drawFlag(Canvas canvas, float left, float top, float scale) {
        float poleX = left + cellSize * 0.4f;
        canvas.save();
        canvas.scale(scale, scale, poleX, top + cellSize * 0.8f);
        flagPath.reset();
        flagPath.moveTo(poleX, top + cellSize * 0.2f);
        flagPath.lineTo(poleX + cellSize * 0.35f, top + cellSize * 0.35f);
        flagPath.lineTo(poleX, top + cellSize * 0.5f);
        flagPath.close();
        canvas.drawPath(flagPath, flagPaint);
        canvas.drawLine(poleX, top + cellSize * 0.2f, poleX, top + cellSize * 0.8f, polePaint);
        canvas.restore();
    }


    //when you touch it, makes gesturedetector check if its a tap or hold
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        return gestureDetector.onTouchEvent(event);
    }


    // takes coordinates of touch into the board position, returns (row, column)
    private int[] cellAt(float x, float y) {
        if (game == null || cellSize == 0) {
            return null;
        }
        int col = (int) Math.floor((x - offsetX) / cellSize);
        int row = (int) Math.floor((y - offsetY) / cellSize);
        if (row < 0 || row >= game.getRows() || col < 0 || col >= game.getCols()) {
            return null;
        }
        return new int[]{row, col};
    }
}
