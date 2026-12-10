package io.github.lumi010.echorelay;

import static io.github.lumi010.echorelay.RelayTimeline.Phase;

public final class RelayTimelineChecks {
    private static final RelayTimeline.Frame BLUE = new RelayTimeline.Frame(-4.5, 72, 0.5, true);
    private static final RelayTimeline.Frame HALL = new RelayTimeline.Frame(0.5, 72, 5.5, false);

    public static void main(String[] args) {
        recordingClosesAtEightSeconds();
        goldAloneDoesNotUnlock();
        blueAloneDoesNotUnlock();
        gapClearsTheOverlap();
        simultaneousHoldUnlocksOnce();
        replayAndResetClearProgress();
        System.out.println("Echo Relay timeline checks passed: 6");
    }

    private static void recordingClosesAtEightSeconds() {
        RelayTimeline timeline = new RelayTimeline();
        check(!timeline.startPlayback(), "empty recording cannot play");
        check(timeline.startRecording(), "recording starts");
        check(!timeline.startRecording(), "second press does not restart a live recording");
        check(!timeline.startPlayback(), "partial recording cannot play");
        for (int i = 0; i < RelayTimeline.RECORDING_TICKS - 1; i++) {
            timeline.capture(HALL);
        }
        check(timeline.phase() == Phase.RECORDING, "159 frames do not finish a recording");
        timeline.capture(BLUE);
        timeline.capture(HALL);
        check(timeline.phase() == Phase.RECORDED && timeline.remainingRecordingTicks() == 0,
                "recording stops at exactly 160 frames");
    }

    private static void goldAloneDoesNotUnlock() {
        RelayTimeline timeline = recording(HALL);
        for (int i = 0; i < RelayTimeline.RECORDING_TICKS; i++) {
            check(!timeline.advance(true).unlocked(), "gold alone cannot unlock");
        }
        check(timeline.phase() == Phase.RECORDED, "failed playback is retained");
    }

    private static void blueAloneDoesNotUnlock() {
        RelayTimeline timeline = recording(BLUE);
        for (int i = 0; i < RelayTimeline.RECORDING_TICKS; i++) {
            check(!timeline.advance(false).unlocked(), "blue alone cannot unlock");
        }
    }

    private static void gapClearsTheOverlap() {
        RelayTimeline timeline = recording(BLUE);
        for (int i = 0; i < RelayTimeline.HOLD_TICKS - 1; i++) {
            check(!timeline.advance(true).unlocked(), "partial sync keeps the gate closed");
        }
        check(timeline.advance(false).overlapTicks() == 0, "leaving gold breaks the streak");
        check(timeline.advance(true).overlapTicks() == 1, "overlap restarts at one");
    }

    private static void simultaneousHoldUnlocksOnce() {
        RelayTimeline timeline = recording(BLUE);
        for (int i = 1; i <= RelayTimeline.HOLD_TICKS; i++) {
            check(timeline.advance(true).unlocked() == (i == RelayTimeline.HOLD_TICKS),
                    "gate opens precisely at the hold threshold");
        }
        check(timeline.phase() == Phase.SOLVED && !timeline.startPlayback(), "solved run does not restart");
    }

    private static void replayAndResetClearProgress() {
        RelayTimeline timeline = recording(BLUE);
        for (int i = 0; i < RelayTimeline.RECORDING_TICKS - 1; i++) {
            timeline.advance(false);
        }
        check(timeline.advance(true).overlapTicks() == 1 && timeline.startPlayback(), "expired echo can replay");
        check(timeline.advance(true).overlapTicks() == 1, "new replay starts with no accumulated overlap");
        timeline.reset();
        check(timeline.phase() == Phase.READY && !timeline.startPlayback(), "reset discards the old echo");
    }

    private static RelayTimeline recording(RelayTimeline.Frame frame) {
        RelayTimeline timeline = new RelayTimeline();
        timeline.startRecording();
        for (int i = 0; i < RelayTimeline.RECORDING_TICKS; i++) {
            timeline.capture(frame);
        }
        check(timeline.startPlayback(), "full recording can play");
        return timeline;
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
