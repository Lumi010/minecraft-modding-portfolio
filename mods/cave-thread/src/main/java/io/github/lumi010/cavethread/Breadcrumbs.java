package io.github.lumi010.cavethread;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

final class Breadcrumbs {
    private static final int LIMIT = 12;
    private static final double MIN_SPACING_SQUARED = 16;
    private static final double PULSE_RANGE_SQUARED = 32 * 32;
    record Point(double x, double y, double z) {
        double distanceSquared(Point other) {
            double dx = x - other.x;
            double dy = y - other.y;
            double dz = z - other.z;
            return dx * dx + dy * dy + dz * dz;
        }
    }
    private final ArrayDeque<Point> points = new ArrayDeque<>();

    boolean mark(Point point) {
        if (!points.isEmpty() && point.distanceSquared(points.getLast()) < MIN_SPACING_SQUARED) {
            return false;
        }
        if (points.size() == LIMIT) {
            points.removeFirst();
        }
        points.addLast(point);
        return true;
    }

    List<Point> nearby(Point origin) {
        var visible = new ArrayList<Point>();
        for (Point point : points) {
            if (point.distanceSquared(origin) <= PULSE_RANGE_SQUARED) {
                visible.add(point);
            }
        }
        return visible;
    }

    int size() {
        return points.size();
    }
}
