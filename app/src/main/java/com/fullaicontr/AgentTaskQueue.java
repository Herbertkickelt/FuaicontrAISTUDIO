package com.fullaicontr;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Persistent ordered background task queue with priorities, retry tracking, and pause/resume (g18). */
public final class AgentTaskQueue {
    public static final String STATUS_QUEUED = "queued";
    public static final String STATUS_RUNNING = "running";
    public static final String STATUS_COMPLETED = "completed";
    public static final String STATUS_FAILED = "failed";
    public static final String STATUS_PAUSED = "paused";

    public static final class TaskItem {
        public final String id;
        public final String prompt;
        public final int priority; // higher runs first (e.g. 10 normal, 100 urgent)
        public final String status;
        public final int retries;
        public final long timestamp;
        public final String lastError;

        public TaskItem(String id, String prompt, int priority, String status, int retries, long timestamp, String lastError) {
            this.id = id == null || id.isEmpty() ? String.valueOf(System.currentTimeMillis()) : id;
            this.prompt = prompt == null ? "" : prompt;
            this.priority = priority;
            this.status = status == null || status.isEmpty() ? STATUS_QUEUED : status;
            this.retries = Math.max(0, retries);
            this.timestamp = timestamp <= 0 ? System.currentTimeMillis() : timestamp;
            this.lastError = lastError == null ? "" : lastError;
        }

        public TaskItem withStatus(String newStatus) {
            return new TaskItem(id, prompt, priority, newStatus, retries, timestamp, lastError);
        }

        public TaskItem withError(String err) {
            return new TaskItem(id, prompt, priority, STATUS_FAILED, retries + 1, timestamp, err == null ? "" : err);
        }

        public JSONObject toJson() {
            try {
                return new JSONObject()
                        .put("id", id)
                        .put("prompt", prompt)
                        .put("priority", priority)
                        .put("status", status)
                        .put("retries", retries)
                        .put("timestamp", timestamp)
                        .put("lastError", lastError);
            } catch (JSONException e) {
                return new JSONObject();
            }
        }

        public static TaskItem fromJson(JSONObject o) {
            if (o == null) return null;
            return new TaskItem(
                    o.optString("id", ""),
                    o.optString("prompt", ""),
                    o.optInt("priority", 10),
                    o.optString("status", STATUS_QUEUED),
                    o.optInt("retries", 0),
                    o.optLong("timestamp", System.currentTimeMillis()),
                    o.optString("lastError", "")
            );
        }
    }

    private AgentTaskQueue() { }

    public static List<TaskItem> parseList(String json) {
        List<TaskItem> result = new ArrayList<>();
        if (json == null || json.trim().isEmpty()) return result;
        try {
            JSONArray arr = new JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                TaskItem item = TaskItem.fromJson(arr.optJSONObject(i));
                if (item != null) result.add(item);
            }
        } catch (Exception ignored) { }
        return result;
    }

    public static String serializeList(List<TaskItem> items) {
        JSONArray arr = new JSONArray();
        if (items != null) {
            for (TaskItem item : items) {
                if (item != null) arr.put(item.toJson());
            }
        }
        return arr.toString();
    }

    public static List<TaskItem> enqueue(List<TaskItem> existing, String prompt, int priority) {
        List<TaskItem> list = new ArrayList<>();
        if (existing != null) list.addAll(existing);
        String p = prompt == null ? "" : prompt.trim();
        if (p.isEmpty()) return list;
        String id = "task-" + System.currentTimeMillis() + "-" + (int)(Math.random() * 1000);
        list.add(new TaskItem(id, p, priority, STATUS_QUEUED, 0, System.currentTimeMillis(), ""));
        sortQueue(list);
        return list;
    }

    public static List<TaskItem> sortQueue(List<TaskItem> items) {
        if (items == null) return new ArrayList<>();
        Collections.sort(items, (a, b) -> {
            int cmp = Integer.compare(b.priority, a.priority); // higher priority first
            if (cmp != 0) return cmp;
            return Long.compare(a.timestamp, b.timestamp); // older first
        });
        return items;
    }
}
