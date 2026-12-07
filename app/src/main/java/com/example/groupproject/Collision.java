package com.example.groupproject;

import android.graphics.PointF;
import android.graphics.RectF;

public class Collision {

    public static boolean circlesIntersect(PointF point1, float radius1, PointF point2, float radius2) {
        float dx = point2.x - point1.x;
        float dy = point2.y - point1.y;
        float radiusSum = radius1 + radius2;
        return (dx*dx) + (dy*dy) <= (radiusSum*radiusSum);
    }

    public static boolean rectFCircleIntersect(RectF rect, float posx, float posy, float radius) {
        float closestX = Math.max(rect.left, Math.min(posx, rect.right));
        float closestY = Math.max(rect.top,  Math.min(posy, rect.bottom));

        float dx = posx - closestX;
        float dy = posy - closestY;
        return dx * dx + dy * dy <= radius * radius;
    }
}
