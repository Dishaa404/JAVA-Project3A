package com.hotel.service;

import com.hotel.exception.EntityNotFoundException;
import com.hotel.exception.InvalidOperationException;
import com.hotel.model.HousekeepingTask;
import com.hotel.model.Room;
import com.hotel.model.RoomStatus;
import com.hotel.model.StaffMember;
import com.hotel.repository.DataStore;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class HousekeepingService {
    private static final String MAINTENANCE_TASK = "Maintenance Repair";

    private final DataStore store;
    private final RoomService roomService;

    public HousekeepingService(DataStore store, RoomService roomService) {
        this.store = store;
        this.roomService = roomService;
    }

    public HousekeepingTask createTask(int roomNumber, String taskType,
                                       HousekeepingTask.Priority priority, String notes) {
        roomService.getRoom(roomNumber); // validate room exists
        String id = store.nextTaskId();
        HousekeepingTask task = new HousekeepingTask(id, roomNumber, taskType, priority, notes);
        store.getHousekeepingTasks().put(id, task);
        return task;
    }

    public HousekeepingTask getTask(String taskId) {
        HousekeepingTask task = store.getHousekeepingTasks().get(taskId);
        if (task == null) {
            throw new EntityNotFoundException("Housekeeping task " + taskId + " not found.");
        }
        return task;
    }

    public List<HousekeepingTask> getAllTasks() {
        return store.getHousekeepingTasks().values().stream()
                .sorted(Comparator.comparing(HousekeepingTask::getStatus)
                        .thenComparing(HousekeepingTask::getPriority, Comparator.reverseOrder())
                        .thenComparing(HousekeepingTask::getTaskId))
                .collect(Collectors.toList());
    }

    public List<HousekeepingTask> getPendingTasks() {
        return getAllTasks().stream()
                .filter(t -> t.getStatus() != HousekeepingTask.TaskStatus.COMPLETED)
                .collect(Collectors.toList());
    }

    public void assignTask(String taskId, String staffId) {
        HousekeepingTask task = getTask(taskId);
        StaffMember staff = store.getStaffMembers().get(staffId);
        if (staff == null) {
            throw new EntityNotFoundException("Staff member " + staffId + " not found.");
        }
        task.setAssignedStaffId(staffId);
        if (task.getStatus() == HousekeepingTask.TaskStatus.PENDING) {
            task.setStatus(HousekeepingTask.TaskStatus.IN_PROGRESS);
        }
    }

    public void completeTask(String taskId) {
        HousekeepingTask task = getTask(taskId);
        if (task.getStatus() == HousekeepingTask.TaskStatus.COMPLETED) {
            throw new InvalidOperationException("Task " + taskId + " is already completed.");
        }
        task.setStatus(HousekeepingTask.TaskStatus.COMPLETED);
        task.setCompletedAt(LocalDateTime.now());

        Room room = roomService.getRoom(task.getRoomNumber());
        if (room.getStatus() == RoomStatus.CLEANING || room.getStatus() == RoomStatus.MAINTENANCE) {
            List<HousekeepingTask> open = getPendingTasks().stream()
                    .filter(t -> t.getRoomNumber() == room.getRoomNumber())
                    .collect(Collectors.toList());
            if (open.stream().anyMatch(t -> t.getTaskType().equals(MAINTENANCE_TASK))) {
                room.setStatus(RoomStatus.MAINTENANCE);
                return;
            }
            room.setMaintenanceNotes("");
            if (open.isEmpty()) {
                room.setStatus(RoomStatus.AVAILABLE);
                roomService.refreshReservedStatus(room.getRoomNumber());
            } else {
                room.setStatus(RoomStatus.CLEANING);
            }
        }
    }

    public HousekeepingTask reportMaintenance(int roomNumber, String issueDescription) {
        Room room = roomService.getRoom(roomNumber);
        if (room.getStatus() == RoomStatus.OCCUPIED) {
            throw new InvalidOperationException("Cannot place an occupied room into maintenance.");
        }
        room.setStatus(RoomStatus.MAINTENANCE);
        room.setMaintenanceNotes(issueDescription);
        return createTask(roomNumber, MAINTENANCE_TASK, HousekeepingTask.Priority.URGENT, issueDescription);
    }
}
