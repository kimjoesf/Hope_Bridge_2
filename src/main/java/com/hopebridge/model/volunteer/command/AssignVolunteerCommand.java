package com.hopebridge.model.volunteer.command;

import com.hopebridge.model.volunteer.VolunteerAssignment;
import com.hopebridge.service.volunteer.VolunteerService;

public class AssignVolunteerCommand implements Command {
    private final VolunteerService service;
    private final int volunteerId;
    private final int eventId;
    private final String task;
    private VolunteerAssignment createdAssignment;

    public AssignVolunteerCommand(VolunteerService service, int volunteerId, int eventId, String task) {
        if (service == null) {
            throw new IllegalArgumentException("Volunteer service must not be null");
        }
        this.service = service;
        this.volunteerId = volunteerId;
        this.eventId = eventId;
        this.task = task;
    }

    @Override
    public void execute() {
        if (createdAssignment != null) {
            throw new IllegalStateException("This assignment command has already been executed");
        }
        createdAssignment = service.assignVolunteer(eventId, volunteerId, task);
    }

    @Override
    public void undo() {
        if (createdAssignment == null) {
            throw new IllegalStateException("This assignment command has not been executed");
        }
        service.removeAssignment(createdAssignment.getId());
        createdAssignment = null;
    }

    public VolunteerAssignment getCreatedAssignment() {
        if (createdAssignment == null) {
            throw new IllegalStateException("This assignment command has not been executed");
        }
        return createdAssignment;
    }
}
