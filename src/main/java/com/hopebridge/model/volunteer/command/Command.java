package com.hopebridge.model.volunteer.command;

public interface Command {
    void execute();

    void undo();
}
