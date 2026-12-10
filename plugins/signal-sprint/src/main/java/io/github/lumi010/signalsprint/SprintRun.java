package io.github.lumi010.signalsprint;

final class SprintRun {
    enum Result { IGNORED, STARTED, CHECKPOINT, FINISHED }

    private final int pointCount;
    private int next;
    private long startNanos;

    SprintRun(int pointCount) {
        if (pointCount < 3) {
            throw new IllegalArgumentException("A course needs a start, checkpoint and finish");
        }
        this.pointCount = pointCount;
    }

    Result arrive(int index, long now) {
        if (index != next || next == pointCount) {
            return Result.IGNORED;
        }
        if (next == 0) {
            startNanos = now;
            next++;
            return Result.STARTED;
        }
        next++;
        return next == pointCount ? Result.FINISHED : Result.CHECKPOINT;
    }

    int next() {
        return next;
    }

    long elapsed(long now) {
        return next == 0 ? 0 : Math.max(0, now - startNanos);
    }
}
