package com.restro.reservation.model;

import java.time.Instant;

public class Reservation {

    private final long id;
    private final long tableId;
    private String partyName;
    private Instant startTime;
    private Instant endTime;
    private String status; // CONFIRMED, CANCELLED

    public Reservation(long id, long tableId, String partyName, Instant startTime, Instant endTime, String status) {
        this.id = id;
        this.tableId = tableId;
        this.partyName = partyName;
        this.startTime = startTime;
        this.endTime = endTime;
        this.status = status;
    }

    public long getId() {
        return id;
    }

    public long getTableId() {
        return tableId;
    }

    public String getPartyName() {
        return partyName;
    }

    public void setPartyName(String partyName) {
        this.partyName = partyName;
    }

    public Instant getStartTime() {
        return startTime;
    }

    public void setStartTime(Instant startTime) {
        this.startTime = startTime;
    }

    public Instant getEndTime() {
        return endTime;
    }

    public void setEndTime(Instant endTime) {
        this.endTime = endTime;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
