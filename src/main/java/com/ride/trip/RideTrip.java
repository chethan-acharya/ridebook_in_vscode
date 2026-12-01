package com.ride.trip;

import com.ride.exception.NoSeatsLeftException;
import com.ride.exception.RouteMismatchException;
import com.ride.vehicle.CampusVehicle;
import com.ride.vehicle.ElectricScooter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Represents an active campus ride-share trip backed by a CampusVehicle,
 * thread-safe pillion seat synchronization (wait/notify), and an inner FareReceipt class.
 */
public class RideTrip {
    public static final double CO2_SAVED_GRAMS_PER_SHARED_KM = 42.0;
    public static final double SOLO_AUTO_COST_PER_KM = 15.0;

    private static int totalTripsCreated = 0;

    private final String tripId;
    private final CampusVehicle vehicle;
    private final int[] stopIndices;
    private final String departureTime;
    private final List<String> passengers;
    private RideStatus status;
    private String appliedCoupon;
    private boolean queueClosed;

    /**
     * Overloaded constructor #1: builds a trip from a route string like "UDUPI_BUS_STAND->COLLEGE@08:30".
     */
    public RideTrip(CampusVehicle vehicle, String routeExpression) throws RouteMismatchException {
        this(vehicle, RouteNetwork.parseRouteInput(routeExpression));
    }

    private RideTrip(CampusVehicle vehicle, RouteNetwork.ParsedRoute parsed) throws RouteMismatchException {
        this(vehicle, parsed.getStopIndices(), parsed.getDepartureTime());
    }

    /**
     * Overloaded constructor #2: builds a trip directly from stop indices and departure time.
     */
    public RideTrip(CampusVehicle vehicle, int[] stopIndices, String departureTime) throws RouteMismatchException {
        if (vehicle == null) {
            throw new IllegalArgumentException("CampusVehicle cannot be null.");
        }
        if (stopIndices == null || stopIndices.length < 2) {
            throw new RouteMismatchException("A ride requires at least an origin and destination stop.");
        }
        for (int idx : stopIndices) {
            if (idx < 0 || idx >= RouteNetwork.STOPS.length) {
                throw new RouteMismatchException("Stop index out of bounds: " + idx);
            }
        }
        totalTripsCreated++;
        this.tripId = String.format("RIDE-%03d", totalTripsCreated);
        this.vehicle = vehicle;
        this.stopIndices = stopIndices.clone();
        this.departureTime = departureTime;
        this.passengers = new ArrayList<>();
        this.appliedCoupon = "NONE";
        this.queueClosed = false;
        this.status = vehicle.getAvailableSeats() > 0 ? RideStatus.OPEN : RideStatus.FULL;
    }

    public static int getTotalTripsCreated() {
        return totalTripsCreated;
    }

    public String getTripId() {
        return tripId;
    }

    public CampusVehicle getVehicle() {
        return vehicle;
    }

    public int[] getStopIndices() {
        return stopIndices.clone();
    }

    public String getDepartureTime() {
        return departureTime;
    }

    public synchronized RideStatus getStatus() {
        return status;
    }

    public synchronized void setStatus(RideStatus newStatus) {
        this.status = newStatus;
        if (newStatus == RideStatus.COMPLETED) {
            this.queueClosed = true;
            notifyAll();
        }
    }

    public synchronized List<String> getPassengers() {
        return Collections.unmodifiableList(new ArrayList<>(passengers));
    }

    public synchronized int getTotalRidersOnBoard() {
        return 1 + passengers.size(); // 1 owner/driver + booked pillion riders
    }

    public double getTotalDistanceKm() {
        return RouteNetwork.calculateRecursiveDistance(stopIndices, 0);
    }

    /**
     * Non-blocking synchronized booking attempt; throws NoSeatsLeftException when full.
     */
    public synchronized boolean bookSeat(String riderName) throws NoSeatsLeftException {
        if (status == RideStatus.COMPLETED || status == RideStatus.ON_THE_WAY) {
            throw new NoSeatsLeftException(tripId, "Trip " + tripId + " is already " + status + ".");
        }
        if (passengers.contains(riderName)) {
            return true;
        }
        vehicle.reserveSeat(riderName);
        passengers.add(riderName);
        if (vehicle.getAvailableSeats() == 0) {
            status = RideStatus.FULL;
        }
        return true;
    }

    /**
     * Blocking synchronized booking: waits via wait() until a pillion seat is released via notify().
     */
    public synchronized boolean waitAndBookSeat(String riderName)
            throws NoSeatsLeftException, InterruptedException {
        while (vehicle.getAvailableSeats() <= 0 && !queueClosed && status != RideStatus.COMPLETED) {
            wait();
        }
        if (queueClosed || status == RideStatus.COMPLETED) {
            throw new NoSeatsLeftException(tripId, "Queue closed before a seat opened on " + tripId);
        }
        return bookSeat(riderName);
    }

    /**
     * Releases a pillion rider's seat and notifies a waiting thread via notify().
     */
    public synchronized boolean vacateSeat(String riderName) {
        boolean removed = passengers.remove(riderName);
        if (removed || vehicle.getAvailableSeats() < vehicle.getTotalPillionSeats()) {
            vehicle.releaseSeat(riderName);
            if (status == RideStatus.FULL && vehicle.getAvailableSeats() > 0) {
                status = RideStatus.OPEN;
            }
            notify();
            return true;
        }
        return false;
    }

    public synchronized void closeWaitingQueue() {
        this.queueClosed = true;
        notifyAll();
    }

    public synchronized String getAppliedCoupon() {
        return appliedCoupon;
    }

    public synchronized boolean applyCoupon(String couponCode) {
        if (couponCode == null || couponCode.isBlank()) {
            return false;
        }
        String normalized = couponCode.trim().toUpperCase();
        if ("SMVITM20".equals(normalized) || "GREENEV".equals(normalized) || "FIRSTHOP".equals(normalized)) {
            this.appliedCoupon = normalized;
            return true;
        }
        return false;
    }

    public synchronized double calculatePerRiderSplitFare() {
        double rawSplit = RouteNetwork.calculateRecursiveMultiStopFare(
                stopIndices, 0, vehicle.calculateCostPerKm(), getTotalRidersOnBoard());
        return Math.round(rawSplit * 100.0) / 100.0;
    }

    public synchronized double calculateCo2SavedGrams() {
        if (passengers.isEmpty()) {
            return 0.0;
        }
        double evBonus = (vehicle instanceof ElectricScooter) ? 1.5 : 1.0;
        return Math.round(getTotalDistanceKm() * passengers.size() * CO2_SAVED_GRAMS_PER_SHARED_KM * evBonus * 10.0) / 10.0;
    }

    public synchronized FareReceipt generateReceipt(String riderName) {
        return new FareReceipt(riderName);
    }

    @Override
    public synchronized String toString() {
        return String.format("%s | %s @ %s | %.1f km | %s | %s | Split: Rs.%.2f/person",
                tripId,
                RouteNetwork.formatRoutePath(stopIndices),
                departureTime,
                getTotalDistanceKm(),
                status.name(),
                vehicle.toString(),
                calculatePerRiderSplitFare());
    }

    /**
     * Non-static inner class: accesses enclosing RideTrip state to compute discounts,
     * wrapper-typed savings metrics, and formatted split-fare receipts.
     */
    public class FareReceipt {
        private final String riderName;

        public FareReceipt(String riderName) {
            this.riderName = riderName;
        }

        public Double getBaseSplitFare() {
            return Double.valueOf(calculatePerRiderSplitFare());
        }

        public Double getCouponDiscountAmount() {
            double base = getBaseSplitFare();
            switch (appliedCoupon) {
                case "SMVITM20":
                    return Math.round(base * 0.20 * 100.0) / 100.0;
                case "GREENEV":
                    return (vehicle instanceof ElectricScooter) ? Math.min(base, 5.0) : 0.0;
                case "FIRSTHOP":
                    return Math.min(base, 10.0);
                default:
                    return 0.0;
            }
        }

        public Double getFinalPayableFare() {
            double net = Math.max(0.0, getBaseSplitFare() - getCouponDiscountAmount());
            return Math.round(net * 100.0) / 100.0;
        }

        public Double getSavingsVsSoloAuto() {
            double soloAuto = getTotalDistanceKm() * SOLO_AUTO_COST_PER_KM;
            return Math.max(0.0, Math.round((soloAuto - getFinalPayableFare()) * 100.0) / 100.0);
        }

        public String renderFormattedReceipt() {
            StringBuilder sb = new StringBuilder();
            sb.append("================ RAPIDOCAMPUS FARE RECEIPT ================\n");
            sb.append(String.format("Trip ID      : %s (%s)\n", tripId, status.name()));
            sb.append(String.format("Rider        : %s  |  Pilot: %s (%s)\n",
                    riderName, vehicle.getOwnerName(), vehicle.getRegistrationNumber()));
            sb.append(String.format("Vehicle      : %s (Rs.%.2f/km)\n",
                    vehicle.getVehicleCategory(), vehicle.calculateCostPerKm()));
            sb.append(String.format("Route        : %s @ %s (%.1f km)\n",
                    RouteNetwork.formatRoutePath(stopIndices), departureTime, getTotalDistanceKm()));
            sb.append(String.format("Riders Split : %d person(s) %s\n",
                    getTotalRidersOnBoard(), passengers));
            sb.append(String.format("Base Split   : Rs.%.2f\n", getBaseSplitFare()));
            sb.append(String.format("Coupon (%s): -Rs.%.2f\n", appliedCoupon, getCouponDiscountAmount()));
            sb.append(String.format("Final Payable: Rs.%.2f  (Saved Rs.%.2f vs solo auto!)\n",
                    getFinalPayableFare(), getSavingsVsSoloAuto()));
            sb.append(String.format("Eco Impact   : %.1f g CO2 saved\n", calculateCo2SavedGrams()));
            sb.append("===========================================================\n");
            return sb.toString();
        }
    }
}
