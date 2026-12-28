package org.hsh.games.aoe.console;

import org.hsh.games.aoe.engine.Achievement;
import org.hsh.games.aoe.engine.BuildingType;
import org.hsh.games.aoe.engine.Command;
import org.hsh.games.aoe.engine.Rules;
import org.hsh.games.aoe.engine.SkillType;

import java.util.Arrays;
import java.util.Comparator;

/** Skills and achievements. */
final class SkillsTab extends Tab {
    SkillsTab(MatchScene match) {
        super(match);
    }

    @Override
    String title() {
        return "Skills";
    }

    @Override
    String hints() {
        return "[↑↓] Skill  [Enter] Learn";
    }

    @Override
    void draw(Canvas canvas, Area area) {
        Area table = canvas.panel(area.top(9), "SKILLS", Tone.VIOLET);
        for (SkillType skill : SkillType.values()) {
            int line = skill.ordinal();
            int level = me().skill(skill);
            canvas.cell(table, line, 0, skill.label, Tone.TEXT, 20);
            canvas.cell(table, line, 20, "●".repeat(level) + "○".repeat(SkillType.MAX_LEVEL - level), Tone.VIOLET, 6);
            canvas.cell(table, line, 27, skill.effect, Tone.DIM, 18);
            status(canvas, table, line, skill, level);
            if (line == row) canvas.highlight(table, line);
        }
        if (me().level(BuildingType.TACTICAL_CENTER) == 0) canvas.line(table, 6, "Build a Tactical Center to learn skills.", Tone.YELLOW);
        achievements(canvas, canvas.panel(area.below(9), "ACHIEVEMENTS " + me().achievements().size() + "/" + Achievement.values().length, Tone.YELLOW));
    }

    private void status(Canvas canvas, Area table, int line, SkillType skill, int level) {
        var research = me().research();
        if (research != null && research.skill() == skill) {
            canvas.bar(table, line, 46, 14, research.progress(), Tone.VIOLET);
            canvas.cell(table, line, 62, clock(research.remaining()), Tone.DIM, 6);
        } else if (level >= SkillType.MAX_LEVEL) {
            canvas.cell(table, line, 46, "maximum level", Tone.DIM, 20);
        } else if (me().level(BuildingType.TACTICAL_CENTER) > 0 && level >= Rules.skillCap(me())) {
            canvas.cell(table, line, 46, "needs Tactical Center L" + (level + 1), Tone.DIM, 28);
        } else {
            int next = cost(canvas, table, line, 46, Rules.skillCost(me(), skill));
            canvas.cell(table, line, next, clock(Rules.skillTicks(me(), skill)), Tone.DIM, 6);
        }
    }

    private void achievements(Canvas canvas, Area area) {
        Achievement[] all = Achievement.values();
        boolean two = area.width() >= 110;
        int perColumn = two ? (all.length + 1) / 2 : all.length;
        // On a small screen, show what is still open first.
        var order = Arrays.stream(all).sorted(Comparator.comparing(a -> me().achievements().contains(a))).toList();
        for (int i = 0; i < order.size(); i++) {
            Achievement a = order.get(i);
            boolean done = me().achievements().contains(a);
            int x = two && i >= perColumn ? area.width() / 2 : 0;
            int line = i % perColumn;
            canvas.cell(area, line, x, (done ? "■ " : "□ ") + a.label, done ? Tone.GREEN : Tone.TEXT, 20);
            canvas.cell(area, line, x + 21, a.goal, Tone.DIM, 40);
            canvas.cellRight(area, line, x + 48, "+" + a.amount + " " + a.reward.code, Tone.of(a.reward), 22);
        }
    }

    @Override
    void onKey(Key key) {
        if (moved(key, SkillType.values().length)) return;
        if (key.is(Key.Kind.ENTER)) send(new Command.Learn(SkillType.values()[row]));
    }
}
