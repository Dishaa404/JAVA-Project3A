package com.hotel.model;

import java.io.Serializable;

public class StaffMember implements Serializable {
    private static final long serialVersionUID = 1L;

    public enum Role { RECEPTIONIST, HOUSEKEEPING, MAINTENANCE, MANAGER, CONCIERGE }

    private final String staffId;
    private final String name;
    private final Role role;
    private String shift;
    private boolean active;

    public StaffMember(String staffId, String name, Role role, String shift) {
        this.staffId = staffId;
        this.name = name;
        this.role = role;
        this.shift = shift;
        this.active = true;
    }

    public String getStaffId() {
        return staffId;
    }

    public String getName() {
        return name;
    }

    public Role getRole() {
        return role;
    }

    public String getShift() {
        return shift;
    }

    public void setShift(String shift) {
        this.shift = shift;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    @Override
    public String toString() {
        return String.format("%s | %s (%s, %s shift)", staffId, name, role, shift);
    }
}
