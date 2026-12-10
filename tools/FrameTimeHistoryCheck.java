package io.cribest7890.easyclient.modules;

/** Run with java -ea after compiling alongside FrameTimeHistory.java. */
public final class FrameTimeHistoryCheck {
    public static void main(String[] args) {
        FrameTimeHistory history = new FrameTimeHistory();
        history.add(0);
        history.add(-1);
        assert history.size() == 0;

        int frames = 3 * FrameTimeHistory.CAPACITY + 7;
        for (int frame = 1; frame <= frames; frame++) history.add(frame * 100_000L);
        assert history.size() == FrameTimeHistory.CAPACITY;
        for (int age = 0; age < history.size(); age++) {
            assert history.atAge(age) == (frames - age) * 100_000L;
        }

        history.clear();
        assert history.size() == 0;
        history.add(400_000_000L);
        history.add(8_300_000L);
        history.add(8_300_000L);
        assert history.size() == 3;
        assert history.atAge(2) == 400_000_000L;
        System.out.println("Frame time history checks passed");
    }
}
