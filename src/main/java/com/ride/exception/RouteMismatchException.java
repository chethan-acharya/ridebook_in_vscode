package com.ride.exception;

/**
 * Thrown when a route input string is malformed, references unknown campus stops,
 * or has an invalid origin/destination/time specification.
 */
public class RouteMismatchException extends Exception {
    private final String invalidRouteInput;

    public RouteMismatchException(String message) {
        super(message);
        this.invalidRouteInput = "";
    }

    public RouteMismatchException(String invalidRouteInput, String message) {
        super(message);
        this.invalidRouteInput = invalidRouteInput;
    }

    public String getInvalidRouteInput() {
        return invalidRouteInput;
    }
}
