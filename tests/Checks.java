import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Edge;
import com.battle.heroes.army.programs.PrintBattleLog;
import com.battle.heroes.army.programs.Program;
import programs.GeneratePresetImpl;
import programs.SimulateBattleImpl;
import programs.SuitableForAttackUnitsFinderImpl;
import programs.UnitTargetPathFinderImpl;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Random;
import java.util.Set;
import java.util.function.Supplier;

public class Checks {
    private static final UnitTargetPathFinderImpl paths = new UnitTargetPathFinderImpl();

    private static void check(boolean condition, String reason) {
        if (!condition) throw new AssertionError(reason);
    }

    private static Unit type(String name, int hp, int damage, int cost) {
        return new Unit(name, name, hp, damage, cost, name.equals("Archer") ? "Ranged combat" : "Close combat",
                Map.of(), Map.of(), 0, 0);
    }

    private static Unit at(int x, int y) {
        Unit u = type("Unit", 10, 2, 20);
        u.setxCoordinate(x);
        u.setyCoordinate(y);
        return u;
    }

    private static void generation() {
        var generator = new GeneratePresetImpl();
        var types = List.of(type("Knight", 30, 5, 50), type("Swordsman", 20, 4, 40),
                type("Pikeman", 15, 3, 30), type("Archer", 10, 2, 20));
        for (int budget = 0; budget <= 1600; budget++) {
            Army army = generator.generate(types, budget);
            int total = 0;
            Set<String> names = new HashSet<>();
            Set<Integer> cells = new HashSet<>();
            Map<String, Integer> counts = new HashMap<>();
            for (Unit u : army.getUnits()) {
                total += u.getCost();
                check(!types.contains(u) && u.isAlive(), "Fresh unit");
                check(names.add(u.getName()), "Duplicate name");
                check(counts.merge(u.getUnitType(), 1, Integer::sum) <= 11, "Type limit");
                int x = u.getxCoordinate(), y = u.getyCoordinate();
                check(x >= 0 && x < 3 && y >= 0 && y < 21 && cells.add(x * 21 + y), "Placement");
            }
            check(total <= budget && army.getPoints() == total, "Budget " + budget);
            if (budget == 1500) {
                check(total == 1500 && army.getUnits().size() == 43, "Standard army");
                check(army.getUnits().stream().mapToInt(Unit::getBaseAttack).sum() == 150, "Damage");
                check(army.getUnits().stream().mapToInt(Unit::getHealth).sum() == 805, "Health");
            }
        }
        // Полный перебор здесь служит только эталоном для одного бюджета.
        int bestAttack = 0, bestHealth = 0;
        for (int k = 0; k <= 11; k++) {
            for (int s = 0; s <= 11; s++) {
                for (int p = 0; p <= 11; p++) {
                    for (int a = 0; a <= 11; a++) {
                        if (50 * k + 40 * s + 30 * p + 20 * a > 1500) continue;
                        int damage = 5 * k + 4 * s + 3 * p + 2 * a;
                        int health = 30 * k + 20 * s + 15 * p + 10 * a;
                        if (damage > bestAttack || (damage == bestAttack && health > bestHealth)) {
                            bestAttack = damage;
                            bestHealth = health;
                        }
                    }
                }
            }
        }
        check(bestAttack == 150 && bestHealth == 805, "Exhaustive optimum");
        check(generator.generate(List.of(), 1500).getUnits().isEmpty(), "Empty input");
        var custom = List.of(type("Tank", 100, 4, 10), type("A", 10, 5, 10), type("B", 15, 5, 10));
        check(generator.generate(custom, 10).getUnits().get(0).getUnitType().equals("B"), "Efficiency");
        System.out.println("PASS: 1601 budgets, placement, limits, efficiency");
    }

    private static void targets() {
        var finder = new SuitableForAttackUnitsFinderImpl();
        Unit first = at(0, 3), second = at(1, 3), dead = at(2, 3), lone = at(0, 4);
        dead.setAlive(false);
        var columns = List.of(List.of(dead), List.of(second), List.of(lone, first));
        check(finder.getSuitableUnits(columns, true).equals(List.of(second, lone)), "Left army");
        first.setxCoordinate(26);
        second.setxCoordinate(24);
        lone.setxCoordinate(26);
        check(finder.getSuitableUnits(columns, false).equals(List.of(second, lone)), "Right army");
        check(finder.getSuitableUnits(List.of(List.of(), List.of(dead)), true).isEmpty(), "No targets");
        check(finder.getSuitableUnits(List.of(), false).isEmpty(), "No columns");
        System.out.println("PASS: both directions, dead cover, gaps and empty rows");
    }

    private static void action(Unit u, Supplier<Unit> turn) {
        u.setProgram(new Program(u, new Army(), new Army(), null) {
            public Unit attack() {
                return turn.get();
            }
        });
    }

    private static Unit kill(Unit target) {
        target.setAlive(false);
        return target;
    }

    private static void battle() throws Exception {
        var simulation = new SimulateBattleImpl();
        var field = SimulateBattleImpl.class.getDeclaredField("printBattleLog");
        field.setAccessible(true);
        List<Unit> order = new ArrayList<>();
        field.set(simulation, (PrintBattleLog) (actor, target) -> order.add(actor));
        Unit fast = type("Fast", 1, 9, 1), slow = at(1, 1), extra = at(2, 0);
        Unit victim = type("Dead", 1, 8, 1), enemy = at(3, 0);
        action(fast, () -> kill(victim));
        action(enemy, () -> null);
        action(slow, () -> null);
        action(extra, () -> kill(enemy));
        simulation.simulate(new Army(List.of(slow, fast, extra)), new Army(List.of(enemy, victim)));
        check(order.equals(List.of(fast, enemy, slow, extra)), "Order and death before turn");

        order.clear();
        simulation.simulate(new Army(List.of(slow)), new Army());
        check(order.isEmpty(), "Empty side");
        Unit other = at(0, 0);
        action(other, () -> null);
        simulation.simulate(new Army(List.of(slow)), new Army(List.of(other)));
        check(order.equals(List.of(slow, other)), "No reachable target");
        order.clear();
        action(slow, () -> {
            other.setHealth(other.getHealth() - 3);
            return other.getHealth() <= 0 ? kill(other) : other;
        });
        simulation.simulate(new Army(List.of(slow)), new Army(List.of(other)));
        check(order.size() == 7 && !other.isAlive(), "Four rounds");
        order.clear();
        Unit weak = at(0, 0), strong = type("Strong", 10, 5, 50), survivor = at(1, 0);
        action(strong, () -> {
            strong.setBaseAttack(1);
            survivor.setHealth(9);
            return survivor;
        });
        action(weak, () -> strong.getBaseAttack() == 1 && order.size() >= 3 ? kill(survivor) : null);
        action(survivor, () -> null);
        simulation.simulate(new Army(List.of(weak, strong)), new Army(List.of(survivor)));
        check(order.equals(List.of(strong, survivor, weak, weak)), "Sort each round");
        order.clear();
        Unit rival = at(0, 0);
        action(slow, () -> { kill(slow); return kill(rival); });
        simulation.simulate(new Army(List.of(slow)), new Army(List.of(rival)));
        check(order.equals(List.of(slow)) && !rival.isAlive() && !slow.isAlive(), "Mutual death");

        order.clear();
        List<Unit> left = new ArrayList<>(), right = new ArrayList<>();
        for (int i = 0; i < 10000; i++) {
            Unit a = type("A", 1, i % 53, 1), b = type("B", 1, i % 53, 1);
            action(a, () -> kill(b));
            action(b, () -> null);
            left.add(a);
            right.add(b);
        }
        simulation.simulate(new Army(left), new Army(right));
        check(right.stream().noneMatch(Unit::isAlive) && order.size() == 19999, "Large battle");
        System.out.println("PASS: order, logging, no target, multiple rounds, deaths, 20000 units");
    }

    // Независимая проверка длины пути через алгоритм Дейкстры.
    private static int distance(int start, int end, boolean[] blocked) {
        int[] dist = new int[567];
        Arrays.fill(dist, Integer.MAX_VALUE);
        PriorityQueue<Integer> q = new PriorityQueue<>();
        dist[start] = 0;
        q.add(start);
        while (!q.isEmpty()) {
            int item = q.remove();
            int pos = item % 567, steps = item / 567;
            if (pos == end) return steps;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    int x = pos % 27 + dx, y = pos / 27 + dy;
                    if (x < 0 || x >= 27 || y < 0 || y >= 21) continue;
                    int next = y * 27 + x;
                    if (!blocked[next] && steps + 1 < dist[next]) {
                        dist[next] = steps + 1;
                        q.add(dist[next] * 567 + next);
                    }
                }
            }
        }
        return -1;
    }

    private static void routes() {
        var sample = paths.getTargetPath(at(1, 2), at(0, 0), List.of());
        check(sample.size() == 3 && sample.get(1).getX() == 0 && sample.get(1).getY() == 1, "Example");
        check(paths.getTargetPath(at(26, 20), at(26, 20), List.of()).size() == 1, "Same cell");
        List<Unit> wall = new ArrayList<>();
        for (int y = 0; y < 21; y++) wall.add(at(13, y));
        check(paths.getTargetPath(at(0, 0), at(26, 0), wall).isEmpty(), "Wall");
        wall.get(20).setAlive(false);
        check(paths.getTargetPath(at(0, 0), at(26, 0), wall).size() == 41, "Gap at bottom");
        Random random = new Random(42);
        for (int trial = 0; trial < 1000; trial++) {
            int from = random.nextInt(567), to = random.nextInt(567);
            Unit start = at(from % 27, from / 27), end = at(to % 27, to / 27);
            List<Unit> units = new ArrayList<>(List.of(start, end));
            boolean[] blocked = new boolean[567];
            for (int p = 0; p < 567; p++) {
                if (p != from && p != to && random.nextInt(100) < trial % 80) {
                    units.add(at(p % 27, p / 27));
                    blocked[p] = true;
                }
            }
            List<Edge> path = paths.getTargetPath(start, end, units);
            int expected = distance(from, to, blocked);
            check(path.size() == expected + 1, "Distance on board " + trial);
            if (path.isEmpty()) continue;
            int prev = from;
            for (int i = 0; i < path.size(); i++) {
                int x = path.get(i).getX(), y = path.get(i).getY();
                check(x >= 0 && x < 27 && y >= 0 && y < 21 && !blocked[y * 27 + x], "Blocked cell");
                int step = Math.max(Math.abs(prev % 27 - x), Math.abs(prev / 27 - y));
                check(step == (i == 0 ? 0 : 1), "Invalid step");
                prev = y * 27 + x;
            }
            check(prev == to, "Endpoint");
        }
        System.out.println("PASS: sample, wall, detour and 1000 boards vs Dijkstra");
    }

    public static void main(String[] args) throws Exception {
        generation();
        targets();
        battle();
        routes();
    }
}
