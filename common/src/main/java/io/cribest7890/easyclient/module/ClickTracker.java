package io.cribest7890.easyclient.module;

import com.mojang.blaze3d.platform.InputConstants;

import java.util.ArrayDeque;
import java.util.Deque;

public final class ClickTracker {
    private static final long WINDOW_MILLIS = 1000L;

    private static final Deque<Long> LEFT_CLICKS = new ArrayDeque<>();
    private static final Deque<Long> RIGHT_CLICKS = new ArrayDeque<>();

    private ClickTracker() {
    }

    public static synchronized void record(int button, int action) {
        if (action != 1) {
            return;
        }

        long now = System.currentTimeMillis();
        if (button == InputConstants.MOUSE_BUTTON_LEFT) {
            LEFT_CLICKS.addLast(now);
            prune(LEFT_CLICKS, now);
        } else if (button == InputConstants.MOUSE_BUTTON_RIGHT) {
            RIGHT_CLICKS.addLast(now);
            prune(RIGHT_CLICKS, now);
        }
    }

    public static synchronized int leftCps() {
        long now = System.currentTimeMillis();
        prune(LEFT_CLICKS, now);
        return LEFT_CLICKS.size();
    }

    public static synchronized int rightCps() {
        long now = System.currentTimeMillis();
        prune(RIGHT_CLICKS, now);
        return RIGHT_CLICKS.size();
    }

    public static synchronized void reset() {
        LEFT_CLICKS.clear();
        RIGHT_CLICKS.clear();
    }

    private static void prune(Deque<Long> clicks, long now) {
        while (!clicks.isEmpty() && now - clicks.peekFirst() > WINDOW_MILLIS) {
            clicks.removeFirst();
        }
    }
}
