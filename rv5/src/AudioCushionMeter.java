package com.shilapi.xcertplay.media;

public final class AudioCushionMeter {
    private long min = Long.MAX_VALUE;
    private boolean dry;
    private int starves;

    public final int getStarves() { return starves; }
    public final void idle() {}
    public final long minMs() { return min == Long.MAX_VALUE ? -1 : min; }

    public final void roll() {
        min = Long.MAX_VALUE;
        starves = 0;
    }

    public final void sample(long queuedMs) {
        record(queuedMs, queuedMs <= 0);
    }

    public final void sampleBytes(long bytes, int bytesPerSecond) {
        record(bytes * 1000L / bytesPerSecond, bytes <= 0);
    }

    private void record(long queuedMs, boolean empty) {
        if (queuedMs < min) min = queuedMs;
        if (empty && !dry) starves++;
        dry = empty;
    }
}
