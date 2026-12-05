package com.smartlibrary.model;

import java.util.Objects;

/**
 * Kütüphanedeki bir çalışma masasını temsil eder.
 */
public class Desk {
    private String deskId;
    private int floor;
    private boolean hasPowerOutlet;
    private boolean isOccupied;

    public Desk() {
    }

    public Desk(String deskId, int floor, boolean hasPowerOutlet) {
        this(deskId, floor, hasPowerOutlet, false);
    }

    public Desk(String deskId, int floor, boolean hasPowerOutlet, boolean isOccupied) {
        this.deskId = deskId;
        this.floor = floor;
        this.hasPowerOutlet = hasPowerOutlet;
        this.isOccupied = isOccupied;
    }

    public String getDeskId() {
        return deskId;
    }

    public void setDeskId(String deskId) {
        this.deskId = deskId;
    }

    public int getFloor() {
        return floor;
    }

    public void setFloor(int floor) {
        this.floor = floor;
    }

    public boolean hasPowerOutlet() {
        return hasPowerOutlet;
    }

    public void setHasPowerOutlet(boolean hasPowerOutlet) {
        this.hasPowerOutlet = hasPowerOutlet;
    }

    public boolean isOccupied() {
        return isOccupied;
    }

    public void setOccupied(boolean occupied) {
        isOccupied = occupied;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Desk other)) {
            return false;
        }
        return Objects.equals(deskId, other.deskId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(deskId);
    }

    @Override
    public String toString() {
        return "Desk{"
                + "deskId='" + deskId + '\''
                + ", floor=" + floor
                + ", hasPowerOutlet=" + hasPowerOutlet
                + ", isOccupied=" + isOccupied
                + '}';
    }
}
