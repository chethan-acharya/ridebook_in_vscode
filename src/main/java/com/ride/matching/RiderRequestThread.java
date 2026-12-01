package com.ride.matching;

import com.ride.exception.NoSeatsLeftException;
import com.ride.trip.RideTrip;

/**
 * Thread representing a rider competing for pillion seats or vacating a seat at a stop.
 * Uses synchronized RideTrip methods with wait()/notify(), try-catch-finally, and join().
 */
public class RiderRequestThread extends Thread {
    public enum ActionMode {
        BOOK_IMMEDIATE,
        WAIT_AND_BOOK,
        VACATE_AFTER_DELAY
    }

    private final RideTrip trip;
    private final String riderName;
    private final ActionMode mode;
    private final long delayMs;
    private final StringBuilder eventLog;

    private boolean succeeded;
    private String outcomeMessage;

    public RiderRequestThread(RideTrip trip, String riderName, ActionMode mode, long delayMs, StringBuilder eventLog) {
        super("RiderThread-" + riderName);
        this.trip = trip;
        this.riderName = riderName;
        this.mode = mode;
        this.delayMs = delayMs;
        this.eventLog = eventLog;
        this.succeeded = false;
        this.outcomeMessage = "PENDING";
    }

    @Override
    public void run() {
        try {
            if (delayMs > 0) {
                Thread.sleep(delayMs);
            }
            switch (mode) {
                case BOOK_IMMEDIATE:
                    succeeded = trip.bookSeat(riderName);
                    outcomeMessage = riderName + " booked immediately on " + trip.getTripId();
                    break;
                case WAIT_AND_BOOK:
                    appendLog(riderName + " waiting for a free pillion seat on " + trip.getTripId() + "...");
                    succeeded = trip.waitAndBookSeat(riderName);
                    outcomeMessage = riderName + " woke up via notify() and claimed seat on " + trip.getTripId();
                    break;
                case VACATE_AFTER_DELAY:
                    succeeded = trip.vacateSeat(riderName);
                    outcomeMessage = riderName + " hopped off early, releasing seat & calling notify().";
                    break;
            }
        } catch (NoSeatsLeftException ex) {
            succeeded = false;
            outcomeMessage = "Blocked (" + ex.getClass().getSimpleName() + "): " + ex.getMessage();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            succeeded = false;
            outcomeMessage = riderName + " interrupted while waiting.";
        } finally {
            appendLog("[Thread " + getName() + "] " + outcomeMessage);
        }
    }

    private void appendLog(String msg) {
        if (eventLog != null) {
            synchronized (eventLog) {
                eventLog.append(msg).append(System.lineSeparator());
            }
        }
    }

    public boolean isSucceeded() {
        return succeeded;
    }

    public String getOutcomeMessage() {
        return outcomeMessage;
    }
}
