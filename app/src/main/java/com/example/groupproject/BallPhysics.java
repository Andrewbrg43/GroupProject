package com.example.groupproject;

import android.graphics.PointF;
import android.graphics.RectF;

/**
 * Physics for the tilt ball game
 * Tilt input is treated as acceleration so the ball keeps a velocity.
 * Ball slows down with friction and collides with the walls.
 *
 * Usage:
 *   physics = new BallPhysics(level)
 *   physics.resume()
 *   physics.step(input[0], input[1])
 */
public class BallPhysics {

    // ---- Tuning values (adjust on a real device) ----
    private static final float ACCELERATION = 600f;     // units/s^2 at full tilt
    private static final float FRICTION = 2f;           // slows the ball, 1/s (top speed is approx acceleration / friction)
    private static final float MAX_SPEED = 250f;        // units/s
    private static final float BOUNCE_LEVEL = 0.3f;     // 0 is no bounce, 1 is perfect bounce
    private static final float MAX_TIME_STEP = 0.05f;   // cap on one frame's time step

    private final TiltLevel level;
    private final PointF velocity = new PointF(0f, 0f);
    private long lastTimeNanos = 0;

    public BallPhysics(TiltLevel level) {
        this.level = level;
    }

    public void reset() {
        velocity.set(0f, 0f);
        lastTimeNanos = 0;
    }

    // Call whenever the game loop starts or resumes so a pause isn't counted as time
    public void resume() {
        lastTimeNanos = System.nanoTime();
    }

    public PointF getVelocity() {
        return velocity;
    }

    // tiltX in [-1, 1] (right is positive)
    // tiltY in [-1, 1] (down is positive)
    public void step(float tiltX, float tiltY) {
        long currentTimeNanos = System.nanoTime();
        if (lastTimeNanos == 0) {
            lastTimeNanos = currentTimeNanos;
            return;
        }
        float timeStep = Math.min((currentTimeNanos - lastTimeNanos) / 1e9f, MAX_TIME_STEP);
        lastTimeNanos = currentTimeNanos;

        PointF position = level.ball;

        // Tilt -> acceleration
        velocity.x += tiltX * ACCELERATION * timeStep;
        velocity.y += tiltY * ACCELERATION * timeStep;

        // Friction
        float frictionFactor = Math.max(0f, 1f - FRICTION * timeStep);
        velocity.x *= frictionFactor;
        velocity.y *= frictionFactor;

        // Speed limit
        float speed = (float) Math.hypot(velocity.x, velocity.y);
        if (speed > MAX_SPEED) {
            float speedScale = MAX_SPEED / speed;
            velocity.x *= speedScale;
            velocity.y *= speedScale;
            speed = MAX_SPEED;
        }

        // Ball never moves more than half a radius at once (stops tunneling through walls)
        int subStepCount = Math.max(1, (int) Math.ceil(speed * timeStep / (TiltLevel.BALL_RADIUS * 0.5f)));
        float subStepTime = timeStep / subStepCount;
        for (int subStep = 0; subStep < subStepCount; subStep++) {
            position.x += velocity.x * subStepTime;
            position.y += velocity.y * subStepTime;

            for (RectF wall : level.walls) {
                resolveCircleRect(wall, position, velocity, TiltLevel.BALL_RADIUS, BOUNCE_LEVEL);
            }
            keepInBounds(position);
        }
    }

    // Stop the ball leaving the level
    private void keepInBounds(PointF position) {
        float radius = TiltLevel.BALL_RADIUS;
        if (position.x < radius) {
            position.x = radius;
            if (velocity.x < 0) velocity.x = -velocity.x * BOUNCE_LEVEL;
        }
        if (position.y < radius) {
            position.y = radius;
            if (velocity.y < 0) velocity.y = -velocity.y * BOUNCE_LEVEL;
        }
        if (position.x > level.levelWidth - radius) {
            position.x = level.levelWidth - radius;
            if (velocity.x > 0) velocity.x = -velocity.x * BOUNCE_LEVEL;
        }
        if (position.y > level.levelHeight - radius) {
            position.y = level.levelHeight - radius;
            if (velocity.y > 0) velocity.y = -velocity.y * BOUNCE_LEVEL;
        }
    }

    // Pushes the ball out of the wall and bounces its velocity off the wall's surface
    private static boolean resolveCircleRect(RectF wall, PointF position, PointF velocity,
                                             float radius, float bounceLevel) {
        // Closest point on the wall to the ball's centre
        float closestX = Math.max(wall.left, Math.min(position.x, wall.right));
        float closestY = Math.max(wall.top, Math.min(position.y, wall.bottom));
        float offsetX = position.x - closestX;
        float offsetY = position.y - closestY;
        float distanceSquared = offsetX * offsetX + offsetY * offsetY;
        if (distanceSquared > radius * radius) {
            return false;   // not touching
        }

        // normal = direction pointing out of the wall, pushDistance = how far to move the ball out
        float normalX, normalY, pushDistance;
        if (distanceSquared > 1e-6f) {
            float distance = (float) Math.sqrt(distanceSquared);
            normalX = offsetX / distance;
            normalY = offsetY / distance;
            pushDistance = radius - distance;
        } else {
            // Center is inside the wall, so leave through the nearest side
            float distToLeft = position.x - wall.left;
            float distToRight = wall.right - position.x;
            float distToTop = position.y - wall.top;
            float distToBottom = wall.bottom - position.y;
            float nearestSide = Math.min(Math.min(distToLeft, distToRight), Math.min(distToTop, distToBottom));
            if (nearestSide == distToLeft) {
                normalX = -1; normalY = 0;
            } else if (nearestSide == distToRight) {
                normalX = 1; normalY = 0;
            } else if (nearestSide == distToTop) {
                normalX = 0; normalY = -1;
            } else {
                normalX = 0; normalY = 1;
            }
            pushDistance = nearestSide + radius;
        }

        position.x += normalX * pushDistance;
        position.y += normalY * pushDistance;

        // Only bounce if moving into the wall
        float speedIntoWall = velocity.x * normalX + velocity.y * normalY;
        if (speedIntoWall < 0) {
            velocity.x -= (1f + bounceLevel) * speedIntoWall * normalX;
            velocity.y -= (1f + bounceLevel) * speedIntoWall * normalY;
        }
        return true;
    }
}
