package net.azisaba.buildtoolplus;

import org.bukkit.Location;
import org.bukkit.block.data.BlockData;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class HistoryManager {

    private final Map<UUID, Deque<EditSession>> undoHistory = new HashMap<>();
    private final Map<UUID, Deque<EditSession>> redoHistory = new HashMap<>();
    private static final int MAX_HISTORY_SIZE = 30;

    public static class EditSession {
        public Map<Location, BlockData> oldStates = new HashMap<>();
        public Map<Location, BlockData> newStates = new HashMap<>();
    }

    public void saveHistory(UUID uuid, EditSession session) {
        if (!undoHistory.containsKey(uuid)) {
            undoHistory.put(uuid, new ArrayDeque<>());
            redoHistory.put(uuid, new ArrayDeque<>());
        }
        Deque<EditSession> history = undoHistory.get(uuid);
        if (history.size() >= MAX_HISTORY_SIZE) {
            history.removeLast();
        }
        history.push(session);
        redoHistory.get(uuid).clear();
    }

    public EditSession undo(UUID uuid) {
        if (!undoHistory.containsKey(uuid) || undoHistory.get(uuid).isEmpty()) {
            return null;
        }
        EditSession session = undoHistory.get(uuid).pop();
        redoHistory.get(uuid).push(session);
        return session;
    }

    public EditSession redo(UUID uuid) {
        if (!redoHistory.containsKey(uuid) || redoHistory.get(uuid).isEmpty()) {
            return null;
        }
        EditSession session = redoHistory.get(uuid).pop();
        undoHistory.get(uuid).push(session);
        return session;
    }

    public void clearHistory(UUID uuid) {
        if (undoHistory.containsKey(uuid)) {
            undoHistory.get(uuid).clear();
        }
        if (redoHistory.containsKey(uuid)) {
            redoHistory.get(uuid).clear();
        }
    }
}