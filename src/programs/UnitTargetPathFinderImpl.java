package programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Edge;
import com.battle.heroes.army.programs.UnitTargetPathFinder;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class UnitTargetPathFinderImpl implements UnitTargetPathFinder {
    private static final int WIDTH = 27;
    private static final int HEIGHT = 21;
    private static final int CELLS = WIDTH * HEIGHT;
    private static final int BLOCKED = -1;

    @Override
    public List<Edge> getTargetPath(Unit attackUnit, Unit targetUnit, List<Unit> existingUnitList) {
        int start = index(attackUnit);
        int goal = index(targetUnit);
        if (start < 0 || goal < 0) return List.of();

        // Ноль означает непосещённую клетку. Индекс родителя храним со сдвигом на 1.
        int[] parent = new int[CELLS];
        for (Unit unit : existingUnitList) {
            if (unit == null || !unit.isAlive()) continue;
            int cell = index(unit);
            if (cell >= 0) parent[cell] = BLOCKED;
        }
        parent[start] = 0;
        parent[goal] = 0;
        List<Edge> direct = straightPath(start, goal, parent);
        if (!direct.isEmpty()) return direct;

        int[] queue = new int[CELLS];
        int head = 0, tail = 0;
        queue[tail++] = start;
        parent[start] = start + 1;
        while (head < tail) {
            int cell = queue[head++];
            int x = cell % WIDTH, y = cell / WIDTH;
            for (int ny = Math.max(0, y - 1); ny <= Math.min(HEIGHT - 1, y + 1); ny++) {
                for (int nx = Math.max(0, x - 1); nx <= Math.min(WIDTH - 1, x + 1); nx++) {
                    int next = ny * WIDTH + nx;
                    if (parent[next] != 0) continue;
                    parent[next] = cell + 1;
                    if (next == goal) return restore(start, goal, parent);
                    queue[tail++] = next;
                }
            }
        }
        return List.of();
    }

    private static int index(Unit unit) {
        int x = unit.getxCoordinate(), y = unit.getyCoordinate();
        return x >= 0 && x < WIDTH && y >= 0 && y < HEIGHT ? y * WIDTH + x : -1;
    }

    private static List<Edge> straightPath(int start, int goal, int[] parent) {
        int x = start % WIDTH, y = start / WIDTH;
        int tx = goal % WIDTH, ty = goal / WIDTH;
        List<Edge> path = new ArrayList<>();
        path.add(new Edge(x, y));
        while (x != tx || y != ty) {
            x += Integer.compare(tx, x);
            y += Integer.compare(ty, y);
            if (parent[y * WIDTH + x] == BLOCKED) return List.of();
            path.add(new Edge(x, y));
        }
        return path;
    }

    private static List<Edge> restore(int start, int goal, int[] parent) {
        List<Edge> path = new ArrayList<>();
        for (int cell = goal; cell != start; cell = parent[cell] - 1) {
            path.add(new Edge(cell % WIDTH, cell / WIDTH));
        }
        path.add(new Edge(start % WIDTH, start / WIDTH));
        Collections.reverse(path);
        return path;
    }
}
