package com.ride.vehicle;

/**
 * Level 2 of the 3-level hierarchy: Petrol-powered campus scooter.
 */
public class Scooter extends CampusVehicle {
    public static final double DEFAULT_PETROL_PRICE_PER_LITER = 103.50;
    public static final double DEFAULT_MILEAGE_KM_PER_LITER = 45.0;

    private final double mileageKmPerLiter;
    private final double petrolPricePerLiter;

    /**
     * Overloaded constructor #1: uses standard campus scooter mileage and local Udupi petrol rate.
     */
    public Scooter(String registrationNumber, String ownerName) {
        this(registrationNumber, ownerName, MAX_PILLION_CAPACITY,
                DEFAULT_MILEAGE_KM_PER_LITER, DEFAULT_PETROL_PRICE_PER_LITER);
    }

    /**
     * Overloaded constructor #2: accepts custom mileage while using default petrol price.
     */
    public Scooter(String registrationNumber, String ownerName, double mileageKmPerLiter) {
        this(registrationNumber, ownerName, MAX_PILLION_CAPACITY,
                mileageKmPerLiter, DEFAULT_PETROL_PRICE_PER_LITER);
    }

    /**
     * Overloaded constructor #3: full configuration.
     */
    public Scooter(String registrationNumber, String ownerName, int pillionCapacity,
                   double mileageKmPerLiter, double petrolPricePerLiter) {
        super(registrationNumber, ownerName, pillionCapacity);
        this.mileageKmPerLiter = mileageKmPerLiter > 0 ? mileageKmPerLiter : DEFAULT_MILEAGE_KM_PER_LITER;
        this.petrolPricePerLiter = petrolPricePerLiter > 0 ? petrolPricePerLiter : DEFAULT_PETROL_PRICE_PER_LITER;
    }

    public double getMileageKmPerLiter() {
        return mileageKmPerLiter;
    }

    public double getPetrolPricePerLiter() {
        return petrolPricePerLiter;
    }

    @Override
    public double calculateCostPerKm() {
        double fuelCost = petrolPricePerLiter / mileageKmPerLiter;
        return Math.round((fuelCost + MINIMUM_MAINTENANCE_PER_KM) * 100.0) / 100.0;
    }

    @Override
    public String getVehicleCategory() {
        return "Petrol Scooter";
    }
}
