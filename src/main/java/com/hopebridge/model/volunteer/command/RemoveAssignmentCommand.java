package com.hopebridge.model.volunteer.command;

import com.hopebridge.model.volunteer.VolunteerAssignment;
import com.hopebridge.service.volunteer.VolunteerService;

public class RemoveAssignmentCommand implements Command {
    private final VolunteerService service;
    private final int assignmentId;
    private VolunteerAssignment removedAssignment;

    public RemoveAssignmentCommand(VolunteerService service, int assignmentId) {
        if (service == null) {
            throw new IllegalArgumentException("Volunteer service must not be null");
        }
        this.service = service;
        this.assignmentId = assignmentId;
    }

    @Override
    public void execute() {
        if (removedAssignment != null) {
            throw new IllegalStateException("This removal command has already been executed");
        }
        removedAssignment = service.removeAssignment(assignmentId);
    }

    @Override
    public void undo() {
        if (removedAssignment == null) {
            throw new IllegalStateException("This removal command has not been executed");
        }
        service.restoreAssignment(removedAssignment);
        removedAssignment = null;
    }
}
