package com.aarah.backend.debug;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Debug-mode NDJSON logger for session cad332 (remove after verification).
 */
public final class DebugSessionLog {

    private static final Path LOG_PATH = resolveLogPath();

    private static Path resolveLogPath() {
        Path cwd = Paths.get("").toAbsolutePath().normalize();
        if ("backend".equalsIgnoreCase(String.valueOf(cwd.getFileName()))) {
            Path parent = cwd.getParent();
            if (parent != null) {
                return parent.resolve("debug-cad332.log");
            }
        }
        return cwd.resolve("debug-cad332.log");
    }
    private static final String SESSION_ID = "cad332";

    private DebugSessionLog() {
    }

    public static void log(String hypothesisId, String location, String message, Map<String, Object> data) {
        try {
            long ts = System.currentTimeMillis();
            StringBuilder json = new StringBuilder(256);
            json.append("{\"sessionId\":\"").append(SESSION_ID).append("\",");
            json.append("\"hypothesisId\":\"").append(escape(hypothesisId)).append("\",");
            json.append("\"location\":\"").append(escape(location)).append("\",");
            json.append("\"message\":\"").append(escape(message)).append("\",");
            json.append("\"timestamp\":").append(ts).append(",\"data\":{");
            if (data != null && !data.isEmpty()) {
                boolean first = true;
                for (Map.Entry<String, Object> entry : data.entrySet()) {
                    if (!first) {
                        json.append(',');
                    }
                    first = false;
                    json.append('"').append(escape(entry.getKey())).append("\":");
                    appendValue(json, entry.getValue());
                }
            }
            json.append("}}\n");
            Files.writeString(LOG_PATH, json.toString(), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (Exception ignored) {
            // debug-only
        }
    }

    public static Map<String, Object> data(Object... kv) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2) {
            map.put(String.valueOf(kv[i]), kv[i + 1]);
        }
        return map;
    }

    private static void appendValue(StringBuilder json, Object value) {
        if (value == null) {
            json.append("null");
            return;
        }
        if (value instanceof Number || value instanceof Boolean) {
            json.append(value);
            return;
        }
        json.append('"').append(escape(String.valueOf(value))).append('"');
    }

    private static String escape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
