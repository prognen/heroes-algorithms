import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.*;
import com.battle.heroes.army.programs.computer.*;
import com.battle.heroes.army.programs.user.*;
import com.battle.heroes.loader.ClassLoader;
import com.battle.heroes.util.GameSpeedUtil;

import java.util.List;
import java.util.Map;

public class GameCheck {
    private static Unit type(String name, int hp, int attack, int price) {
        return new Unit(name, name, hp, attack, price,
                name.equals("Archer") ? "Ranged combat" : "Close combat",
                Map.of(), Map.of(), 0, 0);
    }

    private static void prepare(Army own, Army other, boolean left,
                                SuitableForAttackUnitsFinder targets, UnitTargetPathFinder paths) {
        GameSpeedUtil speed = new GameSpeedUtil(0);
        for (Unit u : own.getUnits()) {
            if (!left) u.setxCoordinate(26 - u.getxCoordinate());
            Program program = switch (u.getUnitType()) {
                case "Archer" -> left ? new ComputerArcherProgram(u, own, other, speed)
                        : new UserArcherProgram(u, own, other, speed);
                case "Knight" -> left ? new ComputerKnightProgram(u, own, other, speed, targets, paths)
                        : new UserKnightProgram(u, own, other, speed, targets, paths);
                case "Pikeman" -> left ? new ComputerPikemanProgram(u, own, other, speed, targets, paths)
                        : new UserPikemanProgram(u, own, other, speed, targets, paths);
                case "Swordsman" -> left ? new ComputerSwordsmanProgram(u, own, other, speed, targets, paths)
                        : new UserSwordsmanProgram(u, own, other, speed, targets, paths);
                default -> throw new AssertionError(u.getUnitType());
            };
            u.setProgram(program);
        }
    }

    public static void main(String[] args) throws Exception {
        var generator = ClassLoader.getGeneratePreset();
        var battle = ClassLoader.getSimulateBattle();
        var targets = ClassLoader.getSuitableForAttackUnitsFinder();
        var paths = ClassLoader.getUnitTargetPathFinder();
        for (Object impl : List.of(generator, battle, targets, paths)) {
            String name = impl.getClass().getName();
            if (!name.startsWith("programs.")) throw new AssertionError(name);
            System.out.println("Loaded " + name);
        }
        var types = List.of(type("Knight", 30, 5, 50), type("Swordsman", 20, 4, 40),
                type("Pikeman", 15, 3, 30), type("Archer", 10, 2, 20));
        int[] calls = new int[3];
        SuitableForAttackUnitsFinder select = (rows, left) -> {
            calls[0]++;
            return targets.getSuitableUnits(rows, left);
        };
        UnitTargetPathFinder route = (from, to, units) -> {
            calls[1]++;
            return paths.getTargetPath(from, to, units);
        };
        var field = battle.getClass().getDeclaredField("printBattleLog");
        field.setAccessible(true);
        field.set(battle, (PrintBattleLog) (actor, target) -> {
            if (++calls[2] > 10000) throw new AssertionError("Battle did not finish");
        });

        for (int points : new int[]{1500, 750, 1500}) {
            Army player = generator.generate(types, points);
            Army computer = generator.generate(types, 1500);
            prepare(player, computer, false, select, route);
            prepare(computer, player, true, select, route);
            battle.simulate(player, computer);
            long right = player.getUnits().stream().filter(Unit::isAlive).count();
            long left = computer.getUnits().stream().filter(Unit::isAlive).count();
            if ((right == 0) == (left == 0)) throw new AssertionError("No winner");
            System.out.printf("Budget %d vs 1500, survivors %d vs %d%n", points, right, left);
        }
        for (int count : calls) if (count == 0) throw new AssertionError("Unused interface");
        System.out.printf("PASS: %d selections, %d paths, %d log entries%n", calls[0], calls[1], calls[2]);
    }
}
