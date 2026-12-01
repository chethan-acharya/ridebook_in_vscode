package com.ride.vehicle;

import com.ride.exception.NoSeatsLeftException;

/**
 * Level 1 (Abstract Base Class) of the 3-level vehicle hierarchy.
 * Maintains vehicle identity, pillion seat state, static counter, and final constants.
 */
public abstract class CampusVehicle implements Shareable {
    public static final int MAX_PILLION_CAPACITY = 1;
    public static final double MINIMUM_MAINTENANCE_PER_KM = 0.50;

    private static int totalVehiclesRegistered = 0;

    private final String registrationNumber;
    private final String ownerName;
    private final int totalPillionSeats;
    private int availablePillionSeats;

    /**
     * Overloaded constructor #1: defaults to 1 pillion seat (standard two-wheeler).
     */
    public CampusVehicle(String registrationNumber, String ownerName) {
        this(registrationNumber, ownerName, MAX_PILLION_CAPACITY);
    }

    /**
     * Overloaded constructor #2: allows specifying custom pillion capacity.
     */
    public CampusVehicle(String registrationNumber, String ownerName, int pillionCapacity) {
        this.registrationNumber = registrationNumber;
        this.ownerName = ownerName;
        this.totalPillionSeats = Math.max(1, Math.min(pillionCapacity, 2));
        this.availablePillionSeats = this.totalPillionSeats;
        totalVehiclesRegistered++;
    }

    /**
     * Computes operating cost per kilometer; overridden by subclasses for dynamic dispatch.
     */
    public abstract double calculateCostPerKm();

    public abstract String getVehicleCategory();

    public static int getTotalVehiclesRegistered() {
        return totalVehiclesRegistered;
    }

    public String getRegistrationNumber() {
        return registrationNumber;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public int getTotalPillionSeats() {
        return totalPillionSeats;
    }

    @Override
    public synchronized int getAvailableSeats() {
        return availablePillionSeats;
    }

    public synchronized void setAvailableSeats(int seats) {
        this.availablePillionSeats = Math.max(0, Math.min(seats, totalPillionSeats));
    }

    @Override
    public synchronized boolean reserveSeat(String riderName) throws NoSeatsLeftException {
        if (availablePillionSeats <= 0) {
            throw new NoSeatsLeftException("No pillion seats left on " + registrationNumber + " (" + ownerName + ")");
        }
        availablePillionSeats--;
        return true;
    }

    @Override
    public synchronized void releaseSeat(String riderName) {
        if (availablePillionSeats < totalPillionSeats) {
            availablePillionSeats++;
        }
    }

    @Override
    public String toString() {
        return String.format("%s [%s] | Owner: %s | Cost/km: Rs.%.2f | %s",
                getVehicleCategory(), registrationNumber, ownerName,
                calculateCostPerKm(), getSeatAvailabilityBadge());
    }
}
