package com.shilapi.xcertplay.media;

import java.util.BitSet;

public final class RtpSequenceGaps {
    private final BitSet missing = new BitSet(65536);
    private int last = -1;
    private volatile int lost;

    public final int getLost() { return lost; }

    public final synchronized void onSequence(int sequence) {
        int current = sequence & 0xffff;
        if (last < 0) {
            last = current;
            return;
        }
        int advance = (current - last) & 0xffff;
        if (advance == 0) return;
        if (advance > 32768) {
            if (missing.get(current)) {
                missing.clear(current);
                lost--;
            }
            return;
        }
        if (advance > 1) {
            if (current < last) {
                missing.set(last + 1, 65536);
                missing.set(0, current);
            } else {
                missing.set(last + 1, current);
            }
            lost += advance - 1;
        }
        missing.clear(current);
        last = current;
    }

    public final synchronized void roll() {
        missing.clear();
        lost = 0;
    }
}
