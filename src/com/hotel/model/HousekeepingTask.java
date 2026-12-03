package com.hotel.model;

import java.io.Serializable;
import java.time.LocalDateTime;

public class HousekeepingTask implements Serializable {
    private static final long serialVersionUID = 1L;

    public enum TaskStatus { PENDING, IN_PROGRESS, COMPLETED }
    public enum Priority { LOW, NORMAL, HIGH, URGENT }

    private final String taskId;
    private final int roomNumber;
    private final String taskType;
    private Priority priority;
    private TaskStatus status;
    private String assignedStaffId;
    private String notes;
    private final LocalDateTime createdAt;
    private LocalDateTime completedAt;

    public HousekeepingTask(String taskId, int roomNumber, String taskType, Priority priority, String notes) {
        this.taskId = taskId;
        this.roomNumber = roomNumber;
        this.taskType = taskType;
        this.priority = priority;
        this.status = TaskStatus.PENDING;
        this.notes = notes != null ? notes : "";
        this.createdAt = LocalDateTime.now();
    }

    public String getTaskId() {
        return taskId;
    }

    public int getRoomNumber() {
        return roomNumber;
    }

    public String getTaskType() {
        return taskType;
    }

    public Priority getPriority() {
        return priority;
    }

    public void setPriority(Priority priority) {
        this.priority = priority;
    }

    public TaskStatus getStatus() {
        return status;
    }

    public void setStatus(TaskStatus status) {
        this.status = status;
    }

    public String getAssignedStaffId() {
        return assignedStaffId;
    }

    public void setAssignedStaffId(String assignedStaffId) {
        this.assignedStaffId = assignedStaffId;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
    }

    @Override
    public String toString() {
        return String.format("%s | Room %d | %-18s | %-6s | %-11s | Staff: %s",
                taskId, roomNumber, taskType, priority, status,
                assignedStaffId != null ? assignedStaffId : "Unassigned");
    }
}
