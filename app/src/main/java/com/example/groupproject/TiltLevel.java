package com.example.groupproject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.text.ParseException;
import java.util.ArrayList;

import android.content.Context;
import android.graphics.PointF;
import android.graphics.Point;
import android.graphics.Rect;
import android.graphics.RectF;

public class TiltLevel {

    static final float BALL_RADIUS = 5F;
    static final float END_RADIUS = 0.2F;

    // Current position of centre of ball
    PointF ball;

    // Overall height and width of level
    int levelHeight;
    int levelWidth;

    Point spawn;
    Point end;

    // Array of all spikes on map
    ArrayList<RectF> spikes = new ArrayList<>();

    // Array of all walls on map
    ArrayList<RectF> walls = new ArrayList<>();

    public TiltLevel(Context context, int levelResource) throws IOException, ParseException {
        InputStream levelTxt = context.getResources().openRawResource(levelResource);
        BufferedReader lineReader = new BufferedReader(new InputStreamReader(levelTxt));

        String line;
        int linesRead = 0;
        line = lineReader.readLine();
        linesRead++;
        if(line != null) {
            levelWidth = Integer.parseInt(line);
        } else {
            throw new ParseException("Missing level width", linesRead);
        }

        line = lineReader.readLine();
        linesRead++;
        if(line != null) {
            levelHeight = Integer.parseInt(line);
        } else {
            throw new ParseException("Missing level height", linesRead);
        }

        line = lineReader.readLine();
        linesRead++;
        if(line != null) {
            String[] position = line.split(",");
            int x = Integer.parseInt(position[0]);
            int y = Integer.parseInt(position[1]);
            spawn = new Point(x, y);
        } else {
            throw new ParseException("Missing spawn point", linesRead);
        }

        line = lineReader.readLine();
        linesRead++;
        if(line != null) {
            String[] position = line.split(",");
            int x = Integer.parseInt(position[0]);
            int y = Integer.parseInt(position[1]);
            end = new Point(x, y);
        } else {
            throw new ParseException("Missing end point", linesRead);
        }

        line = lineReader.readLine();
        linesRead++;
        if(line != null) {
            String[] spikeEntries = line.split(";");
            for(String spikeString : spikeEntries) {
                String[] rectString = spikeString.split(",");
                int x1 = Integer.parseInt(rectString[0]);
                int y1 = Integer.parseInt(rectString[1]);
                int x2 = Integer.parseInt(rectString[2]);
                int y2 = Integer.parseInt(rectString[3]);
                RectF spikeRect = new RectF(x1, y1, x2, y2);

                // Ensure that x1 < x2 and y1 < y2
                spikeRect.sort();

                spikes.add(spikeRect);
            }
        } else {
            throw new ParseException("Missing walls", linesRead);
        }

        line = lineReader.readLine();
        linesRead++;
        if(line != null) {
            String[] wallEntries = line.split(";");
            for(String wallString : wallEntries) {
                String[] rectString = wallString.split(",");
                int x1 = Integer.parseInt(rectString[0]);
                int y1 = Integer.parseInt(rectString[1]);
                int x2 = Integer.parseInt(rectString[2]);
                int y2 = Integer.parseInt(rectString[3]);
                RectF wallRect = new RectF(x1, y1, x2, y2);

                // Ensure that x1 < x2 and y1 < y2
                wallRect.sort();

                walls.add(wallRect);
            }
        } else {
            throw new ParseException("Missing walls", linesRead);
        }

        ball = new PointF(spawn.x, spawn.y);
    }
}
