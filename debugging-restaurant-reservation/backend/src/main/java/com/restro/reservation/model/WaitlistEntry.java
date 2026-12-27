package com.restro.reservation.model;

import java.time.Instant;

public class WaitlistEntry {

    private final long id;
    private String partyName;
    private int partySize;
    private boolean vip;
    private int priorityBoost;
    private final Instant joinedAt;
    private String status; // WAITING, PROMOTED, SEATED

    public WaitlistEntry(long id, String partyName, int partySize, boolean vip, int priorityBoost, Instant joinedAt, String status) {
        this.id = id;
        this.partyName = partyName;
        this.partySize = partySize;
        this.vip = vip;
        this.priorityBoost = priorityBoost;
        this.joinedAt = joinedAt;
        this.status = status;
    }

    public long getId() {
        return id;
    }

    public String getPartyName() {
        return partyName;
    }

    public void setPartyName(String partyName) {
        this.partyName = partyName;
    }

    public int getPartySize() {
        return partySize;
    }

    public void setPartySize(int partySize) {
        this.partySize = partySize;
    }

    public boolean isVip() {
        return vip;
    }

    public void setVip(boolean vip) {
        this.vip = vip;
    }

    public int getPriorityBoost() {
        return priorityBoost;
    }

    public void setPriorityBoost(int priorityBoost) {
        this.priorityBoost = priorityBoost;
    }

    public Instant getJoinedAt() {
        return joinedAt;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
