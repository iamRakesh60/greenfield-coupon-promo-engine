package com.restro.reservation.model;

public class Table {

    private final long id;
    private final int capacity;
    private volatile boolean seatingInProgress;

    public Table(long id, int capacity) {
        this.id = id;
        this.capacity = capacity;
        this.seatingInProgress = false;
    }

    public long getId() {
        return id;
    }

    public int getCapacity() {
        return capacity;
    }

    public boolean isSeatingInProgress() {
        return seatingInProgress;
    }

    public void setSeatingInProgress(boolean seatingInProgress) {
        this.seatingInProgress = seatingInProgress;
    }
}
