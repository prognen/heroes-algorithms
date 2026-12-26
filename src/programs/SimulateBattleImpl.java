package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.PrintBattleLog;
import com.battle.heroes.army.programs.SimulateBattle;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class SimulateBattleImpl implements SimulateBattle {
    // Игра подставляет свой журнал по имени поля.
    private PrintBattleLog printBattleLog = (attacker, target) -> {};

    private static final Comparator<Unit> STRONGEST_FIRST =
            Comparator.comparingInt(Unit::getBaseAttack).reversed();

    @Override
    public void simulate(Army playerArmy, Army computerArmy) throws InterruptedException {
        List<Unit> player = new ArrayList<>(playerArmy.getUnits());
        List<Unit> computer = new ArrayList<>(computerArmy.getUnits());
        long previous = -1;
        while (true) {
            player.removeIf(u -> !u.isAlive());
            computer.removeIf(u -> !u.isAlive());
            if (player.isEmpty() || computer.isEmpty()) return;

            // В игре нет лечения. Без потерь здоровья повторять раунд бессмысленно.
            long health = totalHealth(player) + totalHealth(computer);
            if (health == previous) return;
            previous = health;
            player.sort(STRONGEST_FIRST);
            computer.sort(STRONGEST_FIRST);
            int i = 0, j = 0;
            int playersLeft = player.size(), computersLeft = computer.size();
            while (i < player.size() || j < computer.size()) {
                while (i < player.size() && !player.get(i).isAlive()) i++;
                if (i < player.size()) {
                    Unit actor = player.get(i++);
                    if (attack(actor)) computersLeft--;
                    if (!actor.isAlive()) playersLeft--;
                    if (playersLeft == 0 || computersLeft == 0) return;
                }
                while (j < computer.size() && !computer.get(j).isAlive()) j++;
                if (j < computer.size()) {
                    Unit actor = computer.get(j++);
                    if (attack(actor)) playersLeft--;
                    if (!actor.isAlive()) computersLeft--;
                    if (playersLeft == 0 || computersLeft == 0) return;
                }
            }
        }
    }

    private boolean attack(Unit actor) throws InterruptedException {
        Unit target = actor.getProgram().attack();
        printBattleLog.printBattleLog(actor, target);
        return target != null && target != actor && !target.isAlive();
    }

    private static long totalHealth(List<Unit> army) {
        long sum = 0;
        for (Unit unit : army) sum += unit.getHealth();
        return sum;
    }
}
