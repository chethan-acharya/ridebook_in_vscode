package com.ride;

import com.ride.exception.NoSeatsLeftException;
import com.ride.exception.RouteMismatchException;
import com.ride.matching.RideMatcher;
import com.ride.trip.RideStatus;
import com.ride.trip.RideTrip;
import com.ride.trip.RouteNetwork;
import com.ride.vehicle.CampusVehicle;
import com.ride.vehicle.ElectricScooter;
import com.ride.vehicle.Scooter;
import com.ride.vehicle.Shareable;

import java.util.List;
import java.util.Scanner;

/**
 * RapidoCampus — SMVITM Bantakal Campus Ride-Share (Team 05)
 * Interactive console application demonstrating M1-M5 OOP concepts with Java.
 */
public class Main {
    private static final String RESET = "\u001B[0m";
    private static final String CYAN = "\u001B[36m";
    private static final String GREEN = "\u001B[32m";
    private static final String YELLOW = "\u001B[33m";
    private static final String RED = "\u001B[31m";
    private static final String BOLD = "\u001B[1m";

    private final RideMatcher matcher;
    private final Scanner scanner;

    public Main() {
        this.matcher = new RideMatcher();
        this.matcher.seedRealisticCampusData();
        this.scanner = new Scanner(System.in);
    }

    public static void main(String[] args) {
        Main app = new Main();
        if (args.length > 0 && "--demo".equalsIgnoreCase(args[0])) {
            app.runGuidedDemo();
            return;
        }
        app.runInteractiveMenu();
    }

    public void runInteractiveMenu() {
        printBanner();
        boolean running = true;
        while (running) {
            printMenuOptions();
            String rawChoice = scanner.nextLine().trim();
            Integer choice;
            try {
                choice = Integer.valueOf(rawChoice);
            } catch (NumberFormatException ex) {
                printlnColored(RED, "Please enter a valid menu number (0-8).");
                continue;
            }

            switch (choice) {
                case 1:
                    showDistanceMatrix();
                    break;
                case 2:
                    offerNewRide();
                    break;
                case 3:
                    browseAndBookRide();
                    break;
                case 4:
                    runConcurrentThreadDemo();
                    break;
                case 5:
                    updateRideStatusMenu();
                    break;
                case 6:
                    showDynamicDispatchAndInterface();
                    break;
                case 7:
                    showEcoLeaderboard();
                    break;
                case 8:
                    runGuidedDemo();
                    break;
                case 0:
                    running = false;
                    printlnColored(CYAN, "Thanks for riding with RapidoCampus! Ride safe & wear a helmet.");
                    break;
                default:
                    printlnColored(RED, "Invalid choice: " + choice + ". Select 0-8.");
                    break;
            }
        }
    }

    private void printBanner() {
        System.out.println(CYAN + BOLD + "==================================================================" + RESET);
        System.out.println(CYAN + BOLD + "   RAPIDOCAMPUS - SMVITM BANTAKAL PILLION RIDE-SHARE (TEAM 05)    " + RESET);
        System.out.println(CYAN + "   Share empty pillion seats & split petrol costs fairly!         " + RESET);
        System.out.println(YELLOW + "   " + Shareable.getCampusSafetyGuidelines() + RESET);
        System.out.println(CYAN + BOLD + "==================================================================" + RESET);
    }

    private void printMenuOptions() {
        System.out.println();
        System.out.println(BOLD + "--- MAIN MENU ---" + RESET);
        System.out.println("1. View Campus Stops & 2D Distance Matrix");
        System.out.println("2. Offer a New Ride (Parse Route String)");
        System.out.println("3. Browse Rides & Book Pillion Seat (Recursive Split + Coupon)");
        System.out.println("4. Simulate Concurrent Rider Threads (synchronized/wait/notify/join)");
        System.out.println("5. Update Ride Status (Enum values() & valueOf())");
        System.out.println("6. Dynamic Method Dispatch & Shareable Interface Demo");
        System.out.println("7. Campus Eco-Leaderboard & Stats");
        System.out.println("8. Run 1-Click Guided Class Demo (All Rubric Features)");
        System.out.println("0. Exit");
        System.out.print(BOLD + "Choose option: " + RESET);
    }

    private void showDistanceMatrix() {
        printlnColored(CYAN, "\n[Campus Corridor 2D Distance Matrix]");
        System.out.println(RouteNetwork.formatDistanceMatrix());
    }

    private void offerNewRide() {
        printlnColored(CYAN, "\n[Offer a New Pillion Ride]");
        System.out.println("Available Stops: " + String.join(", ", RouteNetwork.STOPS));
        System.out.print("Pilot Name: ");
        String owner = scanner.nextLine().trim();
        System.out.print("Vehicle Reg No (e.g. KA-20-AB-1234): ");
        String regNo = scanner.nextLine().trim();
        System.out.print("Vehicle Type (1 = Petrol Scooter, 2 = Electric Scooter): ");
        String typeStr = scanner.nextLine().trim();

        CampusVehicle vehicle;
        if ("2".equals(typeStr)) {
            System.out.print("Battery SOC % (e.g. 88): ");
            Integer soc = parseIntegerOrDefault(scanner.nextLine(), 90);
            vehicle = new ElectricScooter(regNo, owner, soc);
        } else {
            System.out.print("Mileage km/L (e.g. 45.0): ");
            Double mileage = parseDoubleOrDefault(scanner.nextLine(), Scooter.DEFAULT_MILEAGE_KM_PER_LITER);
            vehicle = new Scooter(regNo, owner, mileage);
        }

        System.out.print("Route (format STOP_A->STOP_B@HH:mm, e.g. UDUPI_BUS_STAND->COLLEGE@08:30): ");
        String routeExpr = scanner.nextLine().trim();

        try {
            RideTrip created = matcher.registerNewTrip(vehicle, routeExpr);
            printlnColored(GREEN, "Ride published successfully: " + created);
        } catch (RouteMismatchException ex) {
            printlnColored(RED, "Route Error: " + ex.getMessage());
        } finally {
            System.out.println("Total Vehicles: " + CampusVehicle.getTotalVehiclesRegistered()
                    + " | Total Trips: " + RideTrip.getTotalTripsCreated());
        }
    }

    private void browseAndBookRide() {
        printlnColored(CYAN, "\n[Active Campus Rides]");
        List<RideTrip> trips = matcher.getActiveTrips();
        for (RideTrip trip : trips) {
            System.out.println(" -> " + trip);
        }
        System.out.print("Enter Trip ID to book (e.g. RIDE-001): ");
        String tripId = scanner.nextLine().trim();
        RideTrip selected = matcher.findTripById(tripId);
        if (selected == null) {
            printlnColored(RED, "Trip not found: " + tripId);
            return;
        }

        System.out.print("Your Name: ");
        String riderName = scanner.nextLine().trim();
        System.out.print("Promo Coupon (SMVITM20 / GREENEV / FIRSTHOP or Enter to skip): ");
        String coupon = scanner.nextLine().trim();

        try {
            matcher.bookSeatWithAudit(selected, riderName, coupon);
            RideTrip.FareReceipt receipt = selected.generateReceipt(riderName);
            printlnColored(GREEN, "Seat confirmed!");
            System.out.print(receipt.renderFormattedReceipt());
        } catch (NoSeatsLeftException ex) {
            printlnColored(RED, "Booking Failed: " + ex.getMessage());
        } finally {
            printlnColored(YELLOW, "Booking attempt completed for " + riderName + " on " + selected.getTripId());
        }
    }

    private void runConcurrentThreadDemo() {
        printlnColored(CYAN, "\n[Concurrent RiderRequestThread Simulation]");
        try {
            String output = matcher.runConcurrencySimulation(null);
            System.out.println(output);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            printlnColored(RED, "Simulation interrupted.");
        }
    }

    private void updateRideStatusMenu() {
        printlnColored(CYAN, "\n[Update Ride Status]");
        for (RideTrip trip : matcher.getActiveTrips()) {
            System.out.println(" -> " + trip.getTripId() + " [" + trip.getStatus() + "]");
        }
        System.out.print("Enter Trip ID: ");
        RideTrip trip = matcher.findTripById(scanner.nextLine());
        if (trip == null) {
            printlnColored(RED, "Trip not found.");
            return;
        }
        System.out.println("Valid Statuses (via RideStatus.values()):");
        System.out.println(RideStatus.listAllStatuses());
        System.out.print("Enter new status name (e.g. ON_THE_WAY): ");
        try {
            RideStatus updated = RideStatus.parseStatus(scanner.nextLine());
            trip.setStatus(updated);
            printlnColored(GREEN, trip.getTripId() + " updated to " + updated.name()
                    + " (" + updated.getDescription() + ")");
        } catch (IllegalArgumentException ex) {
            printlnColored(RED, "Invalid status name: " + ex.getMessage());
        }
    }

    private void showDynamicDispatchAndInterface() {
        printlnColored(CYAN, "\n[3-Level Hierarchy, Dynamic Dispatch & Shareable Interface]");
        System.out.println(Shareable.getCampusSafetyGuidelines());
        System.out.println(matcher.buildDynamicDispatchReport(15.0));
    }

    private void showEcoLeaderboard() {
        printlnColored(CYAN, "\n[SMVITM Campus Eco-Leaderboard]");
        System.out.println(matcher.formatEcoLeaderboard());
    }

    public void runGuidedDemo() {
        printBanner();
        showDistanceMatrix();
        showDynamicDispatchAndInterface();

        printlnColored(CYAN, "[Demo: String Parsing, Recursive Multi-Stop Split, Inner Class Receipt & Coupon]");
        try {
            CampusVehicle ev = new ElectricScooter("KA-20-DEMO-05", "Chethan Acharya", 95);
            RideTrip demoTrip = matcher.registerNewTrip(ev, "UDUPI_BUS_STAND->KATAPADI->COLLEGE@08:30");
            matcher.bookSeatWithAudit(demoTrip, "Divya Pai", "SMVITM20");
            RideTrip.FareReceipt receipt = demoTrip.generateReceipt("Divya Pai");
            System.out.print(receipt.renderFormattedReceipt());
        } catch (RouteMismatchException | NoSeatsLeftException ex) {
            printlnColored(RED, "Unexpected demo error: " + ex.getMessage());
        }

        printlnColored(CYAN, "[Demo: RouteMismatchException Handling with try-catch-finally]");
        try {
            RouteNetwork.parseRouteInput("UDUPI_BUS_STAND->UNKNOWN_STOP@08:30");
        } catch (RouteMismatchException ex) {
            printlnColored(YELLOW, "Caught expected RouteMismatchException: " + ex.getMessage());
        } finally {
            System.out.println("Route validation cleanup finished in finally block.\n");
        }

        printlnColored(CYAN, "[Demo: Enum values() and valueOf()]");
        System.out.println(RideStatus.listAllStatuses());
        RideStatus parsed = RideStatus.valueOf("ON_THE_WAY");
        System.out.println("Parsed via valueOf(\"ON_THE_WAY\"): " + parsed + " -> " + parsed.getDescription());

        runConcurrentThreadDemo();
        showEcoLeaderboard();
    }

    private Integer parseIntegerOrDefault(String raw, int fallback) {
        try {
            return Integer.valueOf(raw.trim());
        } catch (NumberFormatException ex) {
            return Integer.valueOf(fallback);
        }
    }

    private Double parseDoubleOrDefault(String raw, double fallback) {
        try {
            return Double.valueOf(raw.trim());
        } catch (NumberFormatException ex) {
            return Double.valueOf(fallback);
        }
    }

    private void printlnColored(String color, String text) {
        System.out.println(color + text + RESET);
    }
}
