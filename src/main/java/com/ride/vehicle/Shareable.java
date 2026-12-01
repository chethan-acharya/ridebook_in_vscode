package com.ride.vehicle;

import com.ride.exception.NoSeatsLeftException;

/**
 * Contract for campus vehicles that support pillion seat sharing.
 * Demonstrates JDK 9+ interface features: abstract, default, static, and private methods.
 */
public interface Shareable {
    int getAvailableSeats();

    boolean reserveSeat(String riderName) throws NoSeatsLeftException;

    void releaseSeat(String riderName);

    /**
     * Estimates an equal split fare per rider using private rounding logic.
     */
    default double estimateSplitFare(double distanceKm, double costPerKm, int totalRiders) {
        if (totalRiders <= 0 || distanceKm < 0 || costPerKm < 0) {
            return 0.0;
        }
        double rawShare = (distanceKm * costPerKm) / totalRiders;
        return roundToTwoDecimals(rawShare);
    }

    /**
     * Formats a concise availability badge for console display.
     */
    default String getSeatAvailabilityBadge() {
        return buildSeatBadge(getAvailableSeats());
    }

    /**
     * Campus safety and ride-share rules shared across all vehicles.
     */
    static String getCampusSafetyGuidelines() {
        return "SMVITM Safety Rules: 1) Carry College ID  2) Pillion helmet mandatory  3) Split fuel fairly via UPI";
    }

    private double roundToTwoDecimals(double amount) {
        return Math.round(amount * 100.0) / 100.0;
    }

    private String buildSeatBadge(int seats) {
        if (seats <= 0) {
            return "[0 seats left - FULL]";
        }
        return "[" + seats + (seats == 1 ? " pillion seat open]" : " pillion seats open]");
    }
}
