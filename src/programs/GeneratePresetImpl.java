package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.GeneratePreset;

import java.util.ArrayList;
import java.util.List;

public class GeneratePresetImpl implements GeneratePreset {
    private static final int LIMIT = 11;
    private static final int HEIGHT = 21;
    private static final int CAPACITY = 3 * HEIGHT;

    @Override
    public Army generate(List<Unit> unitList, int maxPoints) {
        Army army = new Army();
        List<Unit> types = new ArrayList<>();
        for (Unit unit : unitList) {
            if (unit.getCost() > 0 && unit.getCost() <= maxPoints) {
                types.add(unit);
            }
        }
        types.sort(GeneratePresetImpl::compareEfficiency);

        int front = 0;
        int rear = CAPACITY - 1;
        for (Unit type : types) {
            int remaining = maxPoints - army.getPoints();
            int count = Math.min(LIMIT, remaining / type.getCost());
            count = Math.min(count, rear - front + 1);
            boolean ranged = "Ranged combat".equals(type.getAttackType());
            for (int i = 1; i <= count; i++) {
                int slot = ranged ? rear-- : front++;
                int x = 2 - slot / HEIGHT;
                // Заполняем колонну от середины к краям.
                int offset = slot % HEIGHT;
                int y = HEIGHT / 2 + (offset % 2 == 0 ? offset / 2 : -(offset + 1) / 2);
                army.getUnits().add(new Unit(type.getUnitType() + " " + i, type.getUnitType(),
                        type.getHealth(), type.getBaseAttack(), type.getCost(), type.getAttackType(),
                        type.getAttackBonuses(), type.getDefenceBonuses(), x, y));
            }
            army.setPoints(army.getPoints() + count * type.getCost());
            if (front > rear || army.getPoints() == maxPoints) break;
        }
        return army;
    }

    private static int compareEfficiency(Unit a, Unit b) {
        // Сравниваем дроби без округления и без переполнения int.
        int attack = Long.compare((long) b.getBaseAttack() * a.getCost(),
                                  (long) a.getBaseAttack() * b.getCost());
        if (attack != 0) return attack;
        int health = Long.compare((long) b.getHealth() * a.getCost(),
                                  (long) a.getHealth() * b.getCost());
        return health != 0 ? health : Integer.compare(a.getCost(), b.getCost());
    }
}
