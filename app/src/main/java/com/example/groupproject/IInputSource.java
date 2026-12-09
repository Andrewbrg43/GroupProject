package com.example.groupproject;

public interface IInputSource {
    void stop();
    void start();
    float[] getInput(); // returns input as [X,Y] 0-1. Positive is up & right
}
