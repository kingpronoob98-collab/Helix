package com.helix.chatcontext;

import java.util.ArrayList;
import java.util.List;

/** In-memory only: capture disappears when the process is killed. */
final class CaptureStore {
    static final int MAX_LINES = 5000;
    static final int MAX_CHARS = 200000;
    private static final List<String> lines = new ArrayList<>();
    static boolean truncated;
    static synchronized void clear() { lines.clear(); truncated = false; }
    static synchronized void appendScreen(List<String> screen) {
        if (screen.isEmpty() || truncated) return;
        int overlap = 0;
        for (int n = Math.min(lines.size(), screen.size()); n > 0; n--) {
            if (lines.subList(lines.size() - n, lines.size()).equals(screen.subList(0, n))) { overlap = n; break; }
        }
        int size = text().length();
        for (int i = overlap; i < screen.size(); i++) {
            String line = screen.get(i);
            if (lines.size() >= MAX_LINES || size + line.length() + 1 > MAX_CHARS) { truncated = true; break; }
            lines.add(line); size += line.length() + 1;
        }
    }
    static synchronized String text() { return String.join("\n", lines); }
}
