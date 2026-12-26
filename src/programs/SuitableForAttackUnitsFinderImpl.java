package programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.SuitableForAttackUnitsFinder;

import java.util.ArrayList;
import java.util.List;

public class SuitableForAttackUnitsFinderImpl implements SuitableForAttackUnitsFinder {
    @Override
    public List<Unit> getSuitableUnits(List<List<Unit>> unitsByRow, boolean isLeftArmyTarget) {
        Unit[] visible = new Unit[21];
        for (List<Unit> column : unitsByRow) {
            if (column == null) continue;
            for (Unit unit : column) {
                if (unit == null || !unit.isAlive()) continue;
                int y = unit.getyCoordinate();
                Unit current = visible[y];
                if (current == null || (isLeftArmyTarget
                        ? unit.getxCoordinate() > current.getxCoordinate()
                        : unit.getxCoordinate() < current.getxCoordinate())) {
                    visible[y] = unit;
                }
            }
        }
        List<Unit> targets = new ArrayList<>();
        for (Unit unit : visible) {
            if (unit != null) targets.add(unit);
        }
        return targets;
    }
}
