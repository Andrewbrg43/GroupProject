package com.example.groupproject;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

public class LevelView extends View {

    private TiltLevel level;

    private final int viewportHeight = 200;
    private final int viewportWidth = 200;

    float offsetX;
    float offsetY;
    float scaleX;

    float scaleY;


    private final Paint ballPaint = new Paint();
    private final Paint wallPaint = new Paint();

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

        drawBall(canvas);

        for (RectF wall : level.walls) {
            drawWall(canvas, wall);
        }
    }

    private void drawBall(Canvas canvas) {
        canvas.drawCircle(offsetX , offsetY, TiltLevel.BALL_RADIUS*((scaleX+scaleY)/2), ballPaint);

        canvas.drawOval(offsetX - TiltLevel.BALL_RADIUS*scaleX, offsetY - TiltLevel.BALL_RADIUS*scaleY,
                offsetX + TiltLevel.BALL_RADIUS*scaleX, offsetY + TiltLevel.BALL_RADIUS*scaleY,
                ballPaint);
    }

    private void drawWall(Canvas canvas, RectF wall) {
        RectF camera = new RectF((float) (level.ball.x - viewportWidth/2.0),
                (float) (level.ball.y - viewportHeight/2.0), (float) (level.ball.x + viewportWidth/2.0),
                (float) (level.ball.y + viewportHeight/2.0));
        if(RectF.intersects(camera, wall)) {
            canvas.drawRect(offsetX - (level.ball.x - wall.left)*scaleX,
                    offsetY - (level.ball.y - wall.top)*scaleY,
                    offsetX - (level.ball.x - wall.right)*scaleX,
                    offsetY - (level.ball.y - wall.bottom)*scaleY,
                    wallPaint);
        }
    }


    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        super.onSizeChanged(w, h, oldW, oldH);
        setScale();
    }

    private void setScale(){
        offsetX = getWidth()/2;
        offsetY = getHeight()/2;
        scaleX = getWidth()/viewportWidth;
        scaleY = getHeight()/viewportHeight;
    }
}
