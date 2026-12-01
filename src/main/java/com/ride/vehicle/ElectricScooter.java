package com.ride.vehicle;

/**
 * Level 3 of the 3-level hierarchy: Electric scooter extending Scooter.
 * Overrides calculateCostPerKm() to compute charging cost + zero-emission eco subsidy.
 */
public class ElectricScooter extends Scooter {
    public static final double DEFAULT_KWH_PER_KM = 0.035;
    public static final double ELECTRICITY_RATE_PER_KWH = 8.00;
    public static final double ECO_SUBSIDY_DISCOUNT = 0.15; // 15% lower wear/subsidy factor

    private final double kwhPerKm;
    private final int batteryPercent;

    /**
     * Overloaded constructor #1: default battery 90% and standard EV efficiency.
     */
    public ElectricScooter(String registrationNumber, String ownerName) {
        this(registrationNumber, ownerName, MAX_PILLION_CAPACITY, DEFAULT_KWH_PER_KM, 90);
    }

    /**
     * Overloaded constructor #2: custom battery percentage.
     */
    public ElectricScooter(String registrationNumber, String ownerName, int batteryPercent) {
        this(registrationNumber, ownerName, MAX_PILLION_CAPACITY, DEFAULT_KWH_PER_KM, batteryPercent);
    }

    /**
     * Overloaded constructor #3: full EV specification.
     */
    public ElectricScooter(String registrationNumber, String ownerName, int pillionCapacity,
                           double kwhPerKm, int batteryPercent) {
        super(registrationNumber, ownerName, pillionCapacity, 100.0, 0.0);
        this.kwhPerKm = kwhPerKm > 0 ? kwhPerKm : DEFAULT_KWH_PER_KM;
        this.batteryPercent = Math.max(5, Math.min(100, batteryPercent));
    }

    public int getBatteryPercent() {
        return batteryPercent;
    }

    public double getKwhPerKm() {
        return kwhPerKm;
    }

    @Override
    public double calculateCostPerKm() {
        double electricityCost = kwhPerKm * ELECTRICITY_RATE_PER_KWH;
        double effectiveCost = (electricityCost + (MINIMUM_MAINTENANCE_PER_KM * 0.6)) * (1.0 - ECO_SUBSIDY_DISCOUNT);
        return Math.round(effectiveCost * 100.0) / 100.0;
    }

    @Override
    public String getVehicleCategory() {
        return "Electric Scooter (" + batteryPercent + "% SOC)";
    }
}
