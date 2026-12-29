package org.hsh.games.aoe.console;

import org.hsh.games.aoe.engine.Command;
import org.hsh.games.aoe.engine.Faction;
import org.hsh.games.aoe.engine.Rules;
import org.hsh.games.aoe.engine.UnitType;

/** Training, the strike force and the moves of the army. */
final class ArmyTab extends Tab {
    private static final int MAX_COUNT = 20;
    private int count = 1;

    ArmyTab(MatchScene match) {
        super(match);
    }

    @Override
    String title() {
        return "Army";
    }

    @Override
    String hints() {
        return "[↑↓] Unit  [←→] Number  [Enter] Train  [F] Share of the strike force";
    }

    @Override
    void draw(Canvas canvas, Area area) {
        Faction me = me();
        UnitType[] units = UnitType.values();
        Area table = canvas.panel(area.top(units.length + 3), "UNITS  room " + Rules.armyRoomUsed(me) + "/" + Rules.armyRoom(me), Tone.ORANGE);
        String[] titles = {"UNIT", "HOME", "AWAY", "ATK", "DEF", "LOAD", "STRIKE", "COST OF " + count};
        int[] columns = {0, 15, 20, 25, 29, 33, 38, 46};
        for (int i = 0; i < titles.length; i++) canvas.cell(table, 0, columns[i], titles[i], Tone.DIM, 14);
        for (int i = 0; i < units.length; i++) {
            UnitType unit = units[i];
            int line = i + 1;
            boolean open = me.level(unit.facility) >= unit.facilityLevel;
            canvas.cell(table, line, 0, unit.label, open ? Tone.TEXT : Tone.DIM, 14);
            String[] values = {"" + me.unitsHome(unit), "" + me.unitsAway(unit), "" + unit.attack, "" + unit.defence,
                    "" + unit.carry, match.strike.percent(unit) + "%"};
            for (int v = 0; v < values.length; v++) canvas.cell(table, line, columns[v + 1], values[v], open ? Tone.TEXT : Tone.DIM, 6);
            if (open) cost(canvas, table, line, 46, unit.cost.times(count));
            else canvas.cell(table, line, 46, "needs " + unit.facility.label + " L" + unit.facilityLevel, Tone.DIM, 40);
            if (i == row) canvas.highlight(table, line);
        }
        Area bottom = area.below(units.length + 3);
        int half = area.width() / 2;
        power(canvas, canvas.panel(bottom.left(half), "POWER", Tone.ORANGE));
        moves(canvas, canvas.panel(bottom.right(area.width() - half), "ON THE MOVE", Tone.RED));
    }

    private void power(Canvas canvas, Area area) {
        Faction me = me();
        canvas.line(area, 0, "Strike force attack   " + match.strike.power(me), Tone.TEXT);
        canvas.line(area, 1, "Home defence          " + view().defence(), Tone.TEXT);
        canvas.line(area, 2, "Safe from raids       " + Rules.safeStock(me) + " of each", Tone.TEXT);
        canvas.line(area, 3, "Raids won / lost      " + me.stats().raidsWon() + " / " + me.stats().raidsLost(), Tone.TEXT);
        canvas.line(area, 4, "Raids repelled        " + me.stats().raidsRepelled(), Tone.TEXT);
        if (me.training() == null) return;
        canvas.line(area, 5, "Training " + me.training().count() + "x " + me.training().unit().label, Tone.ORANGE);
        canvas.bar(area, 6, 0, area.width() - 7, me.training().progress(), Tone.ORANGE);
        canvas.cellRight(area, 6, area.width() - 6, clock(me.training().remaining()), Tone.DIM, 6);
    }

    private void moves(Canvas canvas, Area area) {
        int line = 0;
        for (var threat : view().threats()) {
            canvas.line(area, line++, "! " + threat.attacker() + " -> " + threat.place() + "  " + clock(threat.ticks()), Tone.RED);
        }
        for (var raid : view().myRaids()) {
            String target = raid.targetFaction() >= 0 ? view().nameOf(raid.targetFaction())
                    : view().places().get(raid.targetDistrict()).district().name();
            int units = raid.survivors().values().stream().mapToInt(Integer::intValue).sum();
            String text = units + (raid.isReturning() ? " units home from " : " units to ") + target + "  " + clock(raid.remaining());
            canvas.line(area, line++, text, raid.isReturning() ? Tone.GREEN : Tone.ORANGE);
        }
        if (line == 0) canvas.line(area, 0, "All quiet.", Tone.DIM);
    }

    @Override
    void onKey(Key key) {
        if (moved(key, UnitType.values().length)) return;
        UnitType unit = UnitType.values()[row];
        if (key.is(Key.Kind.LEFT)) count = Math.max(1, count - 1);
        else if (key.is(Key.Kind.RIGHT)) count = Math.min(MAX_COUNT, count + 1);
        else if (key.is(Key.Kind.ENTER)) send(new Command.Train(unit, count));
        else if (key.is('f')) match.strike.cycle(unit);
    }
}
