package com.hopebridge.model.volunteer.command;

import java.util.ArrayDeque;
import java.util.Deque;

public class CommandManager {
    private static final int MAX_HISTORY = 20;

    private final Deque<Command> history = new ArrayDeque<>();

    public void run(Command command) {
        if (command == null) {
            throw new IllegalArgumentException("Command must not be null");
        }
        command.execute();
        history.push(command);
        if (history.size() > MAX_HISTORY) {
            history.removeLast();
        }
    }

    public boolean undoLast() {
        Command command = history.peek();
        if (command == null) {
            return false;
        }
        command.undo();
        history.pop();
        return true;
    }

    public boolean canUndo() {
        return !history.isEmpty();
    }
}
