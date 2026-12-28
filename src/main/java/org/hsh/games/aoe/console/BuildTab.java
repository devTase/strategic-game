package org.hsh.games.aoe.console;

import org.hsh.games.aoe.engine.BuildingType;
import org.hsh.games.aoe.engine.Command;
import org.hsh.games.aoe.engine.Faction;
import org.hsh.games.aoe.engine.Rules;

/** Construction and upgrades. */
final class BuildTab extends Tab {
    BuildTab(MatchScene match) {
        super(match);
    }

    @Override
    String title() {
        return "Build";
    }

    @Override
    String hints() {
        return "[↑↓] Building  [Enter] Build or upgrade";
    }

    @Override
    void draw(Canvas canvas, Area area) {
        BuildingType[] all = BuildingType.values();
        Area table = canvas.panel(area, "BUILDINGS", Tone.CYAN);
        Area list = table.top(table.height() - 1);
        int first = firstRow(row, list.height() - 1);
        canvas.cell(list, 0, 2, "NAME", Tone.DIM, 24);
        canvas.cell(list, 0, 27, "LEVEL", Tone.DIM, 6);
        canvas.cell(list, 0, 34, "TIME", Tone.DIM, 6);
        canvas.cell(list, 0, 41, "NEXT LEVEL COSTS", Tone.DIM, 34);
        for (int i = first; i < all.length; i++) line(canvas, list, i - first + 1, all[i], i == row);
        canvas.line(table, table.height() - 1, all[row].effect, Tone.CYAN);
    }

    private void line(Canvas canvas, Area list, int line, BuildingType type, boolean isSelected) {
        Faction me = me();
        int level = me.level(type);
        boolean open = type.unlockPhase <= me.phase().level();
        Integer needed = me.phase().requirements().get(type);
        boolean goal = needed != null && level < needed;
        canvas.cell(list, line, 0, goal ? "► " : "  ", Tone.YELLOW, 2);
        canvas.cell(list, line, 2, type.label, open ? goal ? Tone.YELLOW : Tone.TEXT : Tone.DIM, 24);
        if (!open) {
            canvas.cell(list, line, 27, "unlocks in phase " + type.unlockPhase, Tone.DIM, 40);
        } else {
            canvas.cell(list, line, 27, level + "/" + type.maxLevel, level == 0 ? Tone.DIM : Tone.GREEN, 6);
            if (me.isBuilding(type)) canvas.cell(list, line, 34, "under construction", Tone.GREEN, 30);
            else if (me.offlineUntil(type) > view().tick()) {
                canvas.cell(list, line, 34, "offline for " + clock(me.offlineUntil(type) - view().tick()), Tone.RED, 30);
            } else if (level >= type.maxLevel) canvas.cell(list, line, 34, "maximum level", Tone.DIM, 30);
            else if (level >= Rules.levelCap(me, type)) canvas.cell(list, line, 34, "needs phase " + level, Tone.DIM, 30);
            else {
                canvas.cell(list, line, 34, clock(Rules.buildTicks(me, type)), Tone.TEXT, 6);
                cost(canvas, list, line, 41, Rules.buildCost(me, type));
            }
        }
        if (isSelected) canvas.highlight(list, line);
    }

    @Override
    void onKey(Key key) {
        if (moved(key, BuildingType.values().length)) return;
        if (key.is(Key.Kind.ENTER)) send(new Command.Build(BuildingType.values()[row]));
    }
}
