package kr.cityawakening.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Selects well-separated safe positions without changing world state. */
final class PlayerSpawnAllocator {
    record Point(int x, int y, int z) { }

    private PlayerSpawnAllocator() { }

    static List<Point> select(Collection<Point> candidates, int requested,
                              int preferredDistance, Random random) {
        if (requested <= 0 || candidates.isEmpty()) return List.of();

        int minimumFloor = preferredDistance < 24 ? 6 : 24;
        int startDistance = Math.max(minimumFloor, preferredDistance);
        for (int minimumDistance = startDistance; minimumDistance >= minimumFloor; minimumDistance -= 8) {
            List<Point> selected = farthestFirst(candidates, requested, minimumDistance, random);
            if (selected.size() == requested) return selected;
        }
        return List.of();
    }

    private static List<Point> farthestFirst(Collection<Point> candidates, int requested,
                                              int minimumDistance, Random random) {
        List<Point> remaining = new ArrayList<>(candidates);
        Collections.shuffle(remaining, random);
        if (remaining.isEmpty()) return List.of();

        List<Point> selected = new ArrayList<>(requested);
        selected.add(remaining.remove(0));
        long requiredDistanceSquared = (long) minimumDistance * minimumDistance;

        while (selected.size() < requested && !remaining.isEmpty()) {
            Point best = null;
            long bestSeparation = -1L;
            for (Point candidate : remaining) {
                long nearest = Long.MAX_VALUE;
                for (Point placed : selected) {
                    long dx = (long) candidate.x() - placed.x();
                    long dz = (long) candidate.z() - placed.z();
                    long distanceSquared = dx * dx + dz * dz;
                    if (distanceSquared < nearest) nearest = distanceSquared;
                }
                if (nearest > bestSeparation) {
                    bestSeparation = nearest;
                    best = candidate;
                }
            }
            if (best == null || bestSeparation < requiredDistanceSquared) break;
            selected.add(best);
            remaining.remove(best);
        }
        return selected;
    }
}
