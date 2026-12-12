package com.example.groupproject;

import static java.lang.Math.min;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.util.Log;
import android.view.GestureDetector;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

public class LevelView extends View {

    private TiltLevel level;

    private final float viewportHeight = 250;
    private final float viewportWidth = 250;

    private final float END_RADIUS_GFX = 8.0F;

    float offsetX;
    float offsetY;
    float scaleX;

    float scaleY;


    private final Paint ballPaint = new Paint();
    private final Paint wallPaint = new Paint();
    private final Paint spikePaint = new Paint();

    private final Paint endPaint = new Paint();

    public LevelView(Context context) {
        super(context);
        init(context);
    }

    public LevelView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    private void init(Context context) {
        ballPaint.setColor(Color.parseColor("#FFFFFF"));
        ballPaint.setStyle(Paint.Style.FILL);
        wallPaint.setColor(Color.parseColor("#895129"));
        wallPaint.setStyle(Paint.Style.FILL);
        spikePaint.setColor(Color.parseColor("#000000"));
        spikePaint.setStyle(Paint.Style.FILL);
        endPaint.setColor(Color.parseColor("#008000"));
        endPaint.setStyle(Paint.Style.FILL);

        setScale();
    }

    public void setLevel(TiltLevel newLevel) {
        level = newLevel;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (level == null)
            return;

        for (RectF wall : level.walls)
            drawWall(canvas, wall);

        for (RectF spike : level.spikes)
            drawSpike(canvas, spike);

        drawEnd(canvas);

        drawBall(canvas);
    }

    private void drawBall(Canvas canvas) {

        canvas.drawOval(offsetX - TiltLevel.BALL_RADIUS*scaleX, offsetY - TiltLevel.BALL_RADIUS*scaleY,
                offsetX + TiltLevel.BALL_RADIUS*scaleX, offsetY + TiltLevel.BALL_RADIUS*scaleY,
                ballPaint);
    }

    private void drawEnd(Canvas canvas) {
        RectF camera = new RectF((float) (level.ball.x - offsetX/scaleX),
                (float) (level.ball.y - offsetY/scaleY), (float) (level.ball.x + offsetX/scaleX),
                (float) (level.ball.y + offsetY/scaleY));
       if(Collision.rectFCircleIntersect(camera, level.end.x, level.end.y, END_RADIUS_GFX)) {
            canvas.drawOval(offsetX - (level.ball.x - (level.end.x - END_RADIUS_GFX))*scaleX,
                    offsetY - (level.ball.y - (level.end.y - END_RADIUS_GFX))*scaleY,
                    offsetX - (level.ball.x - (level.end.x + END_RADIUS_GFX))*scaleX,
                    offsetY - (level.ball.y - (level.end.y + END_RADIUS_GFX))*scaleY,
                    endPaint);
        }
    }


    private void drawObject(Canvas canvas, RectF object, Paint objectPaint) {
        RectF camera = new RectF((float) (level.ball.x - offsetX/scaleX),
                (float) (level.ball.y - offsetY/scaleY), (float) (level.ball.x + offsetX/scaleX),
                (float) (level.ball.y + offsetY/scaleY));
        if(RectF.intersects(camera, object)) {
            canvas.drawRect( offsetX - (level.ball.x - object.left)*scaleX,
                    offsetY - (level.ball.y - object.top)*scaleY,
                    offsetX - (level.ball.x - object.right)*scaleX,
                    offsetY - (level.ball.y - object.bottom)*scaleY,
                    objectPaint);
        }
    }

    private void drawWall(Canvas canvas, RectF wall) {
        drawObject(canvas, wall, wallPaint);
    }

    private  void drawSpike(Canvas canvas, RectF spike) {
        drawObject(canvas, spike, spikePaint);
    }


    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        super.onSizeChanged(w, h, oldW, oldH);
        setScale();
    }

    private void setScale(){
        offsetX = (float) (getWidth()/2.0);
        offsetY = (float) (getHeight()/2.0);
        scaleX = getWidth()/viewportWidth;
        scaleY = getHeight()/viewportHeight;
        float minScale = min(scaleX, scaleY);
        scaleX = minScale;
        scaleY = minScale;
    }
}
