package com.ride.matching;

import com.ride.exception.NoSeatsLeftException;
import com.ride.exception.RouteMismatchException;
import com.ride.trip.RideStatus;
import com.ride.trip.RideTrip;
import com.ride.trip.RouteNetwork;
import com.ride.vehicle.CampusVehicle;
import com.ride.vehicle.ElectricScooter;
import com.ride.vehicle.Scooter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Coordinates campus ride listings, route matching, concurrent pillion seat simulation,
 * dynamic method dispatch demos, and the Campus Eco-Leaderboard.
 */
public class RideMatcher {
    private final List<RideTrip> activeTrips = new ArrayList<>();
    private final Map<String, Double> ecoPointsByStudent = new HashMap<>();
    private final Map<String, Integer> sharedRidesCount = new HashMap<>();

    public void seedRealisticCampusData() {
        if (!activeTrips.isEmpty()) {
            return;
        }
        try {
            CampusVehicle v1 = new Scooter("KA-20-EV-4102", "Shreya Shetty", 48.0);
            RideTrip t1 = new RideTrip(v1, "UDUPI_BUS_STAND->COLLEGE@08:30");

            CampusVehicle v2 = new ElectricScooter("KA-20-AB-8891", "Pranav Rao", 94);
            RideTrip t2 = new RideTrip(v2, "UDUPI_BUS_STAND->KATAPADI->COLLEGE@08:45");

            CampusVehicle v3 = new Scooter("KA-20-MJ-2319", "Nikhil Kamath");
            RideTrip t3 = new RideTrip(v3, "KINNIMULKY->BANTAKAL_CROSS->COLLEGE@09:00");

            activeTrips.add(t1);
            activeTrips.add(t2);
            activeTrips.add(t3);

            recordEcoContribution("Shreya Shetty", 15.0);
            recordEcoContribution("Pranav Rao", 15.0);
            recordEcoContribution("Nikhil Kamath", 12.5);
        } catch (RouteMismatchException ex) {
            throw new IllegalStateException("Seed route failed validation: " + ex.getMessage(), ex);
        }
    }

    public List<RideTrip> getActiveTrips() {
        return Collections.unmodifiableList(activeTrips);
    }

    public RideTrip registerNewTrip(CampusVehicle vehicle, String routeExpression) throws RouteMismatchException {
        RideTrip trip = new RideTrip(vehicle, routeExpression);
        activeTrips.add(trip);
        recordEcoContribution(vehicle.getOwnerName(), trip.getTotalDistanceKm());
        return trip;
    }

    public RideTrip findTripById(String tripId) {
        if (tripId == null) {
            return null;
        }
        String target = tripId.trim().toUpperCase();
        for (RideTrip trip : activeTrips) {
            if (trip.getTripId().equalsIgnoreCase(target)) {
                return trip;
            }
        }
        return null;
    }

    public List<RideTrip> findTripsPassingThrough(String stopName) throws RouteMismatchException {
        int stopIndex = RouteNetwork.findStopIndex(stopName);
        List<RideTrip> matches = new ArrayList<>();
        for (RideTrip trip : activeTrips) {
            for (int idx : trip.getStopIndices()) {
                if (idx == stopIndex) {
                    matches.add(trip);
                    break;
                }
            }
        }
        return matches;
    }

    public void bookSeatWithAudit(RideTrip trip, String riderName, String couponCode) throws NoSeatsLeftException {
        try {
            trip.bookSeat(riderName);
            if (couponCode != null && !couponCode.isBlank()) {
                trip.applyCoupon(couponCode);
            }
            recordEcoContribution(riderName, trip.getTotalDistanceKm());
        } finally {
            // Guarantees leaderboard/audit consistency even if NoSeatsLeftException is thrown
            sharedRidesCount.putIfAbsent(riderName, Integer.valueOf(0));
        }
    }

    /**
     * Runs a deterministic concurrent simulation where multiple RiderRequestThreads compete
     * for pillion seats using synchronized, wait(), notify(), and join().
     */
    public String runConcurrencySimulation(RideTrip targetTrip) throws InterruptedException {
        StringBuilder log = new StringBuilder();
        RideTrip simTrip;
        if (targetTrip != null && targetTrip.getStatus() == RideStatus.OPEN) {
            simTrip = targetTrip;
        } else {
            try {
                CampusVehicle simScooter = new ElectricScooter("KA-20-SIM-005", "Demo-Pilot-Aditi", 92);
                simTrip = new RideTrip(simScooter, "UDUPI_BUS_STAND->KATAPADI->COLLEGE@08:30");
            } catch (RouteMismatchException ex) {
                return "Simulation setup error: " + ex.getMessage();
            }
        }

        // Pre-fill the single pillion seat so waiting + vacating threads reliably showcase wait/notify
        try {
            if (simTrip.getVehicle().getAvailableSeats() > 0) {
                simTrip.bookSeat("Ananya");
                log.append("Initial state: Ananya holds the only pillion seat on ")
                        .append(simTrip.getTripId()).append(" (Status: ").append(simTrip.getStatus()).append(")\n");
            }
        } catch (NoSeatsLeftException ignored) {
            // Already full
        }

        String occupant = simTrip.getPassengers().isEmpty() ? "Ananya" : simTrip.getPassengers().get(0);

        RiderRequestThread waitingRider = new RiderRequestThread(
                simTrip, "Karthik", RiderRequestThread.ActionMode.WAIT_AND_BOOK, 0L, log);
        RiderRequestThread impatientRider = new RiderRequestThread(
                simTrip, "Meera", RiderRequestThread.ActionMode.BOOK_IMMEDIATE, 40L, log);
        RiderRequestThread earlyDropOff = new RiderRequestThread(
                simTrip, occupant, RiderRequestThread.ActionMode.VACATE_AFTER_DELAY, 220L, log);

        waitingRider.start();
        impatientRider.start();
        earlyDropOff.start();

        waitingRider.join();
        impatientRider.join();
        earlyDropOff.join();

        log.append(String.format("Final Trip State -> %s | Passengers: %s | Available Seats: %d%n",
                simTrip.getStatus(), simTrip.getPassengers(), simTrip.getVehicle().getAvailableSeats()));
        return log.toString();
    }

    /**
     * Demonstrates runtime polymorphism (dynamic method dispatch) across the 3-level hierarchy.
     */
    public String buildDynamicDispatchReport(double distanceKm) {
        CampusVehicle[] fleet = {
                new Scooter("KA-20-EV-4102", "Shreya Shetty", 48.0),
                new ElectricScooter("KA-20-AB-8891", "Pranav Rao", 94)
        };
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("Comparing %.1f km commute cost using CampusVehicle references:%n", distanceKm));
        for (CampusVehicle vehicle : fleet) {
            double perKm = vehicle.calculateCostPerKm(); // Dynamic method dispatch!
            double splitTwo = vehicle.estimateSplitFare(distanceKm, perKm, 2); // Interface default + private method
            sb.append(String.format(" -> %-32s | Cost/km: Rs.%.2f | 2-Rider Split: Rs.%.2f%n",
                    vehicle.getVehicleCategory(), perKm, splitTwo));
        }
        return sb.toString();
    }

    public void recordEcoContribution(String studentName, double kmShared) {
        if (studentName == null || studentName.isBlank()) {
            return;
        }
        Double prevScore = ecoPointsByStudent.getOrDefault(studentName, Double.valueOf(0.0));
        ecoPointsByStudent.put(studentName, Double.valueOf(prevScore + kmShared * 10.0));
        Integer prevCount = sharedRidesCount.getOrDefault(studentName, Integer.valueOf(0));
        sharedRidesCount.put(studentName, Integer.valueOf(prevCount + 1));
    }

    /**
     * Returns formatted Campus Eco-Leaderboard sorted via Wrapper class Double.compare().
     */
    public String formatEcoLeaderboard() {
        List<Map.Entry<String, Double>> entries = new ArrayList<>(ecoPointsByStudent.entrySet());
        entries.sort(new Comparator<Map.Entry<String, Double>>() {
            @Override
            public int compare(Map.Entry<String, Double> a, Map.Entry<String, Double> b) {
                return Double.compare(b.getValue(), a.getValue());
            }
        });

        StringBuilder sb = new StringBuilder();
        sb.append(String.format("%-5s %-20s %-10s %-12s%n", "Rank", "Student", "Rides", "Eco Points"));
        sb.append("---------------------------------------------------\n");
        int rank = 1;
        for (Map.Entry<String, Double> entry : entries) {
            Integer rides = sharedRidesCount.getOrDefault(entry.getKey(), Integer.valueOf(0));
            sb.append(String.format("#%-4d %-20s %-10d %-12.1f%n",
                    rank++, entry.getKey(), rides, entry.getValue()));
        }
        return sb.toString();
    }
}
