package org.example.app.quartz.exception;

public class QuartzOperation extends RuntimeException {
    public QuartzOperation(String message, Throwable cause) {
        super(message, cause);
    }
}
