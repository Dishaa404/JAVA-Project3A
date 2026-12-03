package com.hotel.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Room implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int roomNumber;
    private final int floor;
    private RoomType type;
    private RoomStatus status;
    private double nightlyRate;
    private final List<String> amenities;
    private String maintenanceNotes;

    public Room(int roomNumber, int floor, RoomType type, double nightlyRate, List<String> amenities) {
        this.roomNumber = roomNumber;
        this.floor = floor;
        this.type = type;
        this.status = RoomStatus.AVAILABLE;
        this.nightlyRate = nightlyRate > 0 ? nightlyRate : type.getDefaultRate();
        this.amenities = new ArrayList<>(amenities != null ? amenities : List.of());
        this.maintenanceNotes = "";
    }

    public int getRoomNumber() {
        return roomNumber;
    }

    public int getFloor() {
        return floor;
    }

    public RoomType getType() {
        return type;
    }

    public void setType(RoomType type) {
        this.type = type;
    }

    public RoomStatus getStatus() {
        return status;
    }

    public void setStatus(RoomStatus status) {
        this.status = status;
    }

    public double getNightlyRate() {
        return nightlyRate;
    }

    public void setNightlyRate(double nightlyRate) {
        this.nightlyRate = nightlyRate;
    }

    public List<String> getAmenities() {
        return Collections.unmodifiableList(amenities);
    }

    public String getMaintenanceNotes() {
        return maintenanceNotes;
    }

    public void setMaintenanceNotes(String maintenanceNotes) {
        this.maintenanceNotes = maintenanceNotes != null ? maintenanceNotes : "";
    }

    @Override
    public String toString() {
        return String.format("Room %d (Floor %d) | %-15s | $%.2f/night | %s",
                roomNumber, floor, type.getDisplayName(), nightlyRate, status);
    }
}
