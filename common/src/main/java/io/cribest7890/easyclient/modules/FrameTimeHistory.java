package io.cribest7890.easyclient.modules;

/** Fixed-size frame durations in nanoseconds, indexed by age (zero is newest). */
final class FrameTimeHistory {
    static final int CAPACITY = 120;
    private final long[] nanos = new long[CAPACITY];
    private int next;
    private int size;

    void add(long durationNs) {
        if (durationNs <= 0) return;
        nanos[next] = durationNs;
        next = (next + 1) % CAPACITY;
        if (size < CAPACITY) size++;
    }

    long atAge(int age) {
        if (age < 0 || age >= size) throw new IndexOutOfBoundsException(age);
        return nanos[(next + CAPACITY - 1 - age) % CAPACITY];
    }

    int size() {
        return size;
    }

    void clear() {
        next = size = 0;
    }
}
