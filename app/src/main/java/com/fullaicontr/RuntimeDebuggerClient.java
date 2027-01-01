package com.fullaicontr;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

/** Debug Adapter Protocol (DAP) client wrapper for breakpoints, stack traces, and stepping (g02). */
public final class RuntimeDebuggerClient {
    private RuntimeDebuggerClient() { }

    public static final class StackFrame {
        public final int id;
        public final String name;
        public final String sourcePath;
        public final int line;

        public StackFrame(int id, String name, String sourcePath, int line) {
            this.id = id;
            this.name = name == null ? "" : name;
            this.sourcePath = sourcePath == null ? "" : sourcePath;
            this.line = Math.max(1, line);
        }
    }

    public static String buildInitializeRequest(long seq) {
        try {
            return new JSONObject()
                    .put("seq", seq)
                    .put("type", "request")
                    .put("command", "initialize")
                    .put("arguments", new JSONObject().put("adapterID", "fullaicontr-debug"))
                    .toString();
        } catch (JSONException e) {
            return "";
        }
    }

    public static String buildSetBreakpointsRequest(long seq, String path, int line) {
        try {
            JSONArray bps = new JSONArray().put(new JSONObject().put("line", line));
            return new JSONObject()
                    .put("seq", seq)
                    .put("type", "request")
                    .put("command", "setBreakpoints")
                    .put("arguments", new JSONObject()
                            .put("source", new JSONObject().put("path", path == null ? "" : path))
                            .put("breakpoints", bps))
                    .toString();
        } catch (JSONException e) {
            return "";
        }
    }

    public static List<StackFrame> parseStackTraceResponse(String dapResponse) {
        List<StackFrame> frames = new ArrayList<>();
        if (dapResponse == null || dapResponse.trim().isEmpty()) return frames;
        try {
            JSONObject resp = new JSONObject(dapResponse);
            JSONObject body = resp.optJSONObject("body");
            if (body == null) return frames;
            JSONArray arr = body.optJSONArray("stackFrames");
            if (arr == null) return frames;
            for (int i = 0; i < arr.length(); i++) {
                JSONObject f = arr.optJSONObject(i);
                if (f == null) continue;
                int id = f.optInt("id", 0);
                String name = f.optString("name", "frame");
                JSONObject source = f.optJSONObject("source");
                String path = source != null ? source.optString("path", "") : "";
                int line = f.optInt("line", 1);
                frames.add(new StackFrame(id, name, path, line));
            }
        } catch (Exception ignored) { }
        return frames;
    }
}
