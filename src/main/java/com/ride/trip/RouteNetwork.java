package com.ride.trip;

import com.ride.exception.RouteMismatchException;

/**
 * Campus route corridor graph represented by a 2D distance matrix (in km)
 * along with route string parsing and recursive multi-stop fare splitting.
 */
public final class RouteNetwork {
    public static final String[] STOPS = {
            "UDUPI_BUS_STAND",
            "KINNIMULKY",
            "KATAPADI",
            "BANTAKAL_CROSS",
            "COLLEGE"
    };

    /**
     * 2D array Distances[stop][stop] in kilometers along the Udupi -> SMVITM Bantakal corridor.
     */
    public static final double[][] DISTANCES = {
            // UDUPI  KINNI  KATA   BANTA  COLLEGE
            {  0.0,   2.5,   7.5,   12.0,  15.0 }, // UDUPI_BUS_STAND
            {  2.5,   0.0,   5.0,    9.5,  12.5 }, // KINNIMULKY
            {  7.5,   5.0,   0.0,    4.5,   7.5 }, // KATAPADI
            { 12.0,   9.5,   4.5,    0.0,   3.0 }, // BANTAKAL_CROSS
            { 15.0,  12.5,   7.5,    3.0,   0.0 }  // COLLEGE (SMVITM)
    };

    private RouteNetwork() {
    }

    /**
     * Holds parsed stop indices and validated departure time.
     */
    public static final class ParsedRoute {
        private final int[] stopIndices;
        private final String departureTime;

        public ParsedRoute(int[] stopIndices, String departureTime) {
            this.stopIndices = stopIndices;
            this.departureTime = departureTime;
        }

        public int[] getStopIndices() {
            return stopIndices.clone();
        }

        public String getDepartureTime() {
            return departureTime;
        }
    }

    public static int findStopIndex(String stopName) throws RouteMismatchException {
        if (stopName == null || stopName.isBlank()) {
            throw new RouteMismatchException("", "Stop name cannot be empty.");
        }
        String normalized = stopName.trim().toUpperCase();
        for (int i = 0; i < STOPS.length; i++) {
            if (STOPS[i].equals(normalized)) {
                return i;
            }
        }
        throw new RouteMismatchException(stopName,
                "Unknown campus stop '" + stopName + "'. Valid stops: " + String.join(", ", STOPS));
    }

    /**
     * Parses route inputs such as "UDUPI_BUS_STAND->COLLEGE@08:30"
     * or multi-stop routes such as "UDUPI_BUS_STAND->KATAPADI->COLLEGE@08:30".
     */
    public static ParsedRoute parseRouteInput(String input) throws RouteMismatchException {
        if (input == null || input.isBlank()) {
            throw new RouteMismatchException("", "Route input cannot be blank.");
        }
        String trimmed = input.trim();
        String[] routeAndTime = trimmed.split("@");
        if (routeAndTime.length != 2) {
            throw new RouteMismatchException(input,
                    "Expected format STOP_A->STOP_B@HH:mm (e.g. UDUPI_BUS_STAND->COLLEGE@08:30).");
        }

        String routePart = routeAndTime[0].trim();
        String timePart = routeAndTime[1].trim();
        validateTimeFormat(input, timePart);

        String[] stopTokens = routePart.split("->");
        if (stopTokens.length < 2) {
            throw new RouteMismatchException(input,
                    "Route must include at least an origin and destination separated by '->'.");
        }

        int[] indices = new int[stopTokens.length];
        for (int i = 0; i < stopTokens.length; i++) {
            indices[i] = findStopIndex(stopTokens[i]);
            if (i > 0 && indices[i] == indices[i - 1]) {
                throw new RouteMismatchException(input,
                        "Consecutive stops cannot be identical: " + STOPS[indices[i]]);
            }
        }

        if (indices[0] == indices[indices.length - 1]) {
            throw new RouteMismatchException(input,
                    "Origin and final destination cannot be the same stop.");
        }

        return new ParsedRoute(indices, timePart);
    }

    private static void validateTimeFormat(String rawInput, String timePart) throws RouteMismatchException {
        String[] hhmm = timePart.split(":");
        if (hhmm.length != 2 || hhmm[0].length() != 2 || hhmm[1].length() != 2) {
            throw new RouteMismatchException(rawInput, "Invalid departure time '" + timePart + "'. Use HH:mm (24h).");
        }
        try {
            Integer hour = Integer.valueOf(hhmm[0]);
            Integer minute = Integer.valueOf(hhmm[1]);
            if (hour < 0 || hour > 23 || minute < 0 || minute > 59) {
                throw new RouteMismatchException(rawInput,
                        "Time out of range '" + timePart + "'. Hours 00-23, Minutes 00-59.");
            }
        } catch (NumberFormatException ex) {
            throw new RouteMismatchException(rawInput,
                    "Non-numeric departure time '" + timePart + "'. Use HH:mm.");
        }
    }

    /**
     * Recursive method: computes multi-stop fare split across consecutive segments.
     * Base case: reached final stop index.
     * Recursive step: current segment split + recursive call on remaining stops.
     */
    public static double calculateRecursiveMultiStopFare(
            int[] stopIndices, int segmentIndex, double costPerKm, int totalRiders) {
        if (stopIndices == null || stopIndices.length < 2 || totalRiders <= 0) {
            return 0.0;
        }
        if (segmentIndex >= stopIndices.length - 1) {
            return 0.0;
        }
        double segmentDistance = DISTANCES[stopIndices[segmentIndex]][stopIndices[segmentIndex + 1]];
        double segmentSplitFare = (segmentDistance * costPerKm) / totalRiders;
        return segmentSplitFare + calculateRecursiveMultiStopFare(stopIndices, segmentIndex + 1, costPerKm, totalRiders);
    }

    /**
     * Recursive helper to compute total multi-stop distance in km.
     */
    public static double calculateRecursiveDistance(int[] stopIndices, int segmentIndex) {
        if (stopIndices == null || stopIndices.length < 2 || segmentIndex >= stopIndices.length - 1) {
            return 0.0;
        }
        return DISTANCES[stopIndices[segmentIndex]][stopIndices[segmentIndex + 1]]
                + calculateRecursiveDistance(stopIndices, segmentIndex + 1);
    }

    public static String formatRoutePath(int[] stopIndices) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < stopIndices.length; i++) {
            sb.append(STOPS[stopIndices[i]]);
            if (i < stopIndices.length - 1) {
                sb.append(" -> ");
            }
        }
        return sb.toString();
    }

    public static String formatDistanceMatrix() {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("%-17s", "STOP \\ TO"));
        for (String stop : STOPS) {
            sb.append(String.format("%15s", stop));
        }
        sb.append(System.lineSeparator());
        sb.append("-".repeat(17 + STOPS.length * 15)).append(System.lineSeparator());

        for (int r = 0; r < STOPS.length; r++) {
            sb.append(String.format("%-17s", STOPS[r]));
            for (int c = 0; c < STOPS.length; c++) {
                sb.append(String.format("%12.1f km", DISTANCES[r][c]));
            }
            sb.append(System.lineSeparator());
        }
        return sb.toString();
    }
}
