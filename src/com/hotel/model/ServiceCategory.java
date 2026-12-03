package com.hotel.model;

public enum ServiceCategory {
    ROOM_SERVICE("Room Service / Dining"),
    LAUNDRY("Laundry & Dry Cleaning"),
    SPA("Spa & Wellness"),
    MINIBAR("Minibar"),
    AIRPORT_SHUTTLE("Airport Shuttle"),
    CONFERENCE("Conference / Business Center");

    private final String label;

    ServiceCategory(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
