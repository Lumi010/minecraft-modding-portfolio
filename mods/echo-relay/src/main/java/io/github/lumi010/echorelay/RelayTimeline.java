package io.github.lumi010.echorelay;

import java.util.ArrayList;
import java.util.List;

/** Owns one run. Each recorded frame represents one server tick. */
final class RelayTimeline {
    static final int RECORDING_TICKS = 160;
    static final int HOLD_TICKS = 8;

    enum Phase { READY, RECORDING, RECORDED, PLAYING, SOLVED }

    record Frame(double x, double y, double z, boolean onBlue) {}
    record Playback(Frame frame, int overlapTicks, boolean unlocked) {}

    private final List<Frame> recording = new ArrayList<>(RECORDING_TICKS);
    private Phase phase = Phase.READY;
    private int cursor;
    private int overlapTicks;

    Phase phase() {
        return phase;
    }

    boolean startRecording() {
        if (phase == Phase.RECORDING || phase == Phase.PLAYING) {
            return false;
        }
        reset();
        phase = Phase.RECORDING;
        return true;
    }

    int remainingRecordingTicks() {
        return RECORDING_TICKS - recording.size();
    }

    void capture(Frame frame) {
        if (phase == Phase.RECORDING) {
            recording.add(frame);
            if (recording.size() == RECORDING_TICKS) {
                phase = Phase.RECORDED;
            }
        }
    }

    boolean startPlayback() {
        if (phase != Phase.RECORDED) {
            return false;
        }
        cursor = 0;
        overlapTicks = 0;
        phase = Phase.PLAYING;
        return true;
    }

    Playback advance(boolean playerOnGold) {
        if (phase != Phase.PLAYING) {
            throw new IllegalStateException("Playback is not active");
        }
        Frame frame = recording.get(cursor++);
        overlapTicks = frame.onBlue() && playerOnGold ? overlapTicks + 1 : 0;
        boolean unlocked = overlapTicks == HOLD_TICKS;
        if (unlocked) {
            phase = Phase.SOLVED;
        } else if (cursor == recording.size()) {
            phase = Phase.RECORDED;
        }
        return new Playback(frame, overlapTicks, unlocked);
    }

    void reset() {
        recording.clear();
        cursor = 0;
        overlapTicks = 0;
        phase = Phase.READY;
    }
}
