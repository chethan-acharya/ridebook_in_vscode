package com.ride.trip;

/**
 * Lifecycle status of a campus ride-share trip.
 * Demonstrates enum usage with values() and valueOf().
 */
public enum RideStatus {
    OPEN("Accepting pillion riders"),
    FULL("All pillion seats booked"),
    ON_THE_WAY("Ride in progress toward campus"),
    COMPLETED("Ride reached destination");

    private final String description;

    RideStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }

    /**
     * Parses a user-entered status string using Enum.valueOf().
     */
    public static RideStatus parseStatus(String rawStatus) {
        if (rawStatus == null || rawStatus.isBlank()) {
            throw new IllegalArgumentException("Ride status cannot be blank.");
        }
        return RideStatus.valueOf(rawStatus.trim().toUpperCase().replace(' ', '_'));
    }

    /**
     * Returns a formatted list of all statuses using Enum.values().
     */
    public static String listAllStatuses() {
        StringBuilder sb = new StringBuilder();
        RideStatus[] allStatuses = RideStatus.values();
        for (int i = 0; i < allStatuses.length; i++) {
            sb.append(String.format("%d) %-10s - %s", i + 1, allStatuses[i].name(), allStatuses[i].getDescription()));
            if (i < allStatuses.length - 1) {
                sb.append(System.lineSeparator());
            }
        }
        return sb.toString();
    }
}
