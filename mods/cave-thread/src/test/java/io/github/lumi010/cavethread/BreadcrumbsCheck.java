package io.github.lumi010.cavethread;

public final class BreadcrumbsCheck {
    public static void main(String[] args) {
        var trail = new Breadcrumbs();
        check(trail.mark(point(0)), "first mark accepted");
        check(!trail.mark(point(3)), "close duplicate rejected");
        for (int i = 1; i <= 12; i++) {
            check(trail.mark(point(i * 4)), "correctly spaced mark accepted");
        }
        check(trail.size() == 12, "capacity is bounded");
        var visible = trail.nearby(point(0));
        check(visible.getFirst().equals(point(4)), "oldest mark evicted");
        check(visible.getLast().equals(point(32)) && visible.size() == 8, "pulse includes the 32-block boundary");
        check(trail.nearby(point(-100)).isEmpty(), "distant pulse is empty");
        System.out.println("Cave Thread breadcrumb checks passed.");
    }

    private static Breadcrumbs.Point point(double x) {
        return new Breadcrumbs.Point(x, 0, 0);
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
