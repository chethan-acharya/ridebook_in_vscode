package com.ride;

import com.ride.exception.NoSeatsLeftException;
import com.ride.exception.RouteMismatchException;
import com.ride.matching.RideMatcher;
import com.ride.matching.RiderRequestThread;
import com.ride.trip.RideStatus;
import com.ride.trip.RideTrip;
import com.ride.trip.RouteNetwork;
import com.ride.vehicle.CampusVehicle;
import com.ride.vehicle.ElectricScooter;
import com.ride.vehicle.Scooter;
import com.ride.vehicle.Shareable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * JUnit 5 test suite covering M1-M5 OOP requirements for Team 05 Campus Ride-Share.
 */
class CampusRideShareTest {

    @Test
    @DisplayName("1. 3-level hierarchy dynamic dispatch and Shareable interface methods")
    void testThreeLevelHierarchyDynamicDispatchAndInterface() {
        CampusVehicle petrol = new Scooter("KA-20-AA-1001", "Asha", 45.0);
        CampusVehicle ev = new ElectricScooter("KA-20-EE-2002", "Pranav", 90);

        double petrolCost = petrol.calculateCostPerKm();
        double evCost = ev.calculateCostPerKm();

        assertTrue(petrolCost > evCost, "ElectricScooter should cost less per km than petrol Scooter");
        assertEquals(1, petrol.getAvailableSeats());
        assertTrue(Shareable.getCampusSafetyGuidelines().contains("helmet"));

        double split = ev.estimateSplitFare(15.0, evCost, 2);
        assertEquals(Math.round(((15.0 * evCost) / 2.0) * 100.0) / 100.0, split);
    }

    @Test
    @DisplayName("2. 2D distance matrix and recursive multi-stop fare split")
    void testRecursiveMultiStopFareSplitAnd2DMatrix() throws RouteMismatchException {
        RouteNetwork.ParsedRoute parsed = RouteNetwork.parseRouteInput("UDUPI_BUS_STAND->KATAPADI->COLLEGE@08:30");
        int[] stops = parsed.getStopIndices();

        double recursiveDist = RouteNetwork.calculateRecursiveDistance(stops, 0);
        assertEquals(15.0, recursiveDist, 0.001);

        double costPerKm = 2.80;
        double splitFare = RouteNetwork.calculateRecursiveMultiStopFare(stops, 0, costPerKm, 2);
        assertEquals(21.0, splitFare, 0.001);
    }

    @Test
    @DisplayName("3. String parsing, RideStatus enum values()/valueOf(), and wrapper classes")
    void testRouteStringParsingAndEnumValuesAndValueOf() throws RouteMismatchException {
        RouteNetwork.ParsedRoute singleLeg = RouteNetwork.parseRouteInput("UDUPI_BUS_STAND->COLLEGE@08:30");
        assertEquals(2, singleLeg.getStopIndices().length);
        assertEquals("08:30", singleLeg.getDepartureTime());

        assertEquals(4, RideStatus.values().length);
        assertEquals(RideStatus.ON_THE_WAY, RideStatus.parseStatus("on_the_way"));
        assertEquals(RideStatus.COMPLETED, RideStatus.valueOf("COMPLETED"));
    }

    @Test
    @DisplayName("4. Custom exceptions: RouteMismatchException and NoSeatsLeftException")
    void testCustomExceptionsThrownProperly() throws RouteMismatchException, NoSeatsLeftException {
        assertThrows(RouteMismatchException.class,
                () -> RouteNetwork.parseRouteInput("UDUPI_BUS_STAND->UNKNOWN_STOP@08:30"));

        assertThrows(RouteMismatchException.class,
                () -> RouteNetwork.parseRouteInput("COLLEGE->COLLEGE@08:30"));

        CampusVehicle scooter = new Scooter("KA-20-XX-9999", "Rohan");
        RideTrip trip = new RideTrip(scooter, "UDUPI_BUS_STAND->COLLEGE@08:30");
        assertTrue(trip.bookSeat("Kavya"));
        assertEquals(RideStatus.FULL, trip.getStatus());

        assertThrows(NoSeatsLeftException.class, () -> trip.bookSeat("Vikram"));
    }

    @Test
    @DisplayName("5. Concurrent RiderRequestThread coordination with synchronized, wait/notify, and join")
    void testConcurrentRiderThreadsWaitNotifyAndJoin() throws RouteMismatchException, NoSeatsLeftException, InterruptedException {
        CampusVehicle ev = new ElectricScooter("KA-20-TT-0005", "Aditi", 85);
        RideTrip trip = new RideTrip(ev, "UDUPI_BUS_STAND->KATAPADI->COLLEGE@08:30");
        trip.bookSeat("Ananya");

        StringBuilder log = new StringBuilder();
        RiderRequestThread waiting = new RiderRequestThread(
                trip, "Karthik", RiderRequestThread.ActionMode.WAIT_AND_BOOK, 0L, log);
        RiderRequestThread immediate = new RiderRequestThread(
                trip, "Meera", RiderRequestThread.ActionMode.BOOK_IMMEDIATE, 30L, log);
        RiderRequestThread vacate = new RiderRequestThread(
                trip, "Ananya", RiderRequestThread.ActionMode.VACATE_AFTER_DELAY, 150L, log);

        waiting.start();
        immediate.start();
        vacate.start();

        waiting.join();
        immediate.join();
        vacate.join();

        assertTrue(waiting.isSucceeded(), "Waiting thread should claim seat after notify()");
        assertFalse(immediate.isSucceeded(), "Immediate thread should fail when seat is occupied");
        assertTrue(trip.getPassengers().contains("Karthik"));
    }

    @Test
    @DisplayName("6. Inner class FareReceipt and promo coupon discounts")
    void testInnerClassFareReceiptAndCouponDiscount() throws RouteMismatchException, NoSeatsLeftException {
        RideMatcher matcher = new RideMatcher();
        CampusVehicle scooter = new Scooter("KA-20-CC-7777", "Suresh", 50.0);
        RideTrip trip = matcher.registerNewTrip(scooter, "UDUPI_BUS_STAND->COLLEGE@08:30");

        matcher.bookSeatWithAudit(trip, "Neha", "SMVITM20");
        RideTrip.FareReceipt receipt = trip.generateReceipt("Neha");

        assertTrue(receipt.getCouponDiscountAmount() > 0.0);
        assertTrue(receipt.getFinalPayableFare() < receipt.getBaseSplitFare());
        assertTrue(receipt.renderFormattedReceipt().contains("SMVITM20"));
    }
}
