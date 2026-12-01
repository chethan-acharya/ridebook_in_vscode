package com.ride.exception;

/**
 * Thrown when a rider attempts to book a pillion seat on a ride
 * that has no remaining seats or is no longer accepting riders.
 */
public class NoSeatsLeftException extends Exception {
    private final String tripId;

    public NoSeatsLeftException(String message) {
        super(message);
        this.tripId = "UNKNOWN";
    }

    public NoSeatsLeftException(String tripId, String message) {
        super(message);
        this.tripId = tripId;
    }

    public String getTripId() {
        return tripId;
    }
}
