package org.hsh.games.aoe.console;

import org.hsh.games.aoe.engine.Command;
import org.hsh.games.aoe.engine.Job;
import org.hsh.games.aoe.engine.Operative;
import org.hsh.games.aoe.engine.ResourceType;
import org.hsh.games.aoe.engine.Rules;

import java.util.List;

/** Orders for the operatives. */
final class CrewTab extends Tab {
    private ResourceType choice = ResourceType.ENERGY;

    CrewTab(MatchScene match) {
        super(match);
    }

    @Override
    String title() {
        return "Crew";
    }

    @Override
    String hints() {
        return "[↑↓] Operative [←→] Resource [Enter] Gather [X] Recall [R]ecruit";
    }

    @Override
    void draw(Canvas canvas, Area area) {
        List<Operative> crew = me().operatives();
        Area table = canvas.panel(area.top(area.height() - 9), "OPERATIVES " + crew.size() + "/" + Rules.operativeSlots(me()), Tone.CYAN);
        selected(crew.size());
        int first = firstRow(row, table.height() - 1);
        canvas.cell(table, 0, 0, "NAME", Tone.DIM, 10);
        canvas.cell(table, 0, 11, "STANDING ORDER", Tone.DIM, 18);
        canvas.cell(table, 0, 30, "NOW", Tone.DIM, 28);
        for (int i = first; i < crew.size(); i++) {
            int line = i - first + 1;
            Operative operative = crew.get(i);
            ResourceType order = operative.standingOrder();
            canvas.cell(table, line, 0, operative.name(), Tone.TEXT, 10);
            canvas.cell(table, line, 11, order == null ? "none" : order.label, order == null ? Tone.YELLOW : Tone.of(order), 18);
            Job job = operative.job();
            canvas.cell(table, line, 30, job == null ? "idle" : describe(job), job == null ? Tone.YELLOW : Tone.TEXT, 27);
            if (job != null) {
                canvas.bar(table, line, 58, Math.max(4, table.width() - 65), job.progress(), Tone.GREEN);
                canvas.cellRight(table, line, table.width() - 6, clock(job.remaining()), Tone.DIM, 6);
            }
            if (i == row) canvas.highlight(table, line);
        }
        resources(canvas, canvas.panel(area.below(area.height() - 9), "GATHER, AVERAGE FOR ONE OPERATIVE", Tone.YELLOW));
    }

    private String describe(Job job) {
        return switch (job.kind) {
            case GATHER -> "gathers " + job.resource.label;
            case BUILD -> "builds " + job.building.label;
            case PROJECT -> "builds " + job.project.label;
            case SPY -> "spies on " + view().nameOf(job.target);
            case SABOTAGE -> "sabotages " + view().nameOf(job.target);
        };
    }

    private void resources(Canvas canvas, Area area) {
        for (ResourceType type : ResourceType.values()) {
            int line = type.ordinal();
            boolean open = isUnlocked(me(), type);
            canvas.cell(area, line, 0, type.label, open ? Tone.of(type) : Tone.DIM, 17);
            if (!open) {
                canvas.cell(area, line, 18, "unlocks in phase " + type.unlockPhase, Tone.DIM, 24);
                continue;
            }
            double perMinute = 60.0 * (type.minYield + type.maxYield) / 2 * Rules.gatherFactor(me()) / type.gatherTicks;
            canvas.cellRight(area, line, 18, Math.round(perMinute) + "/min", Tone.TEXT, 9);
            String danger = type.risk.lossChance == 0 ? "no danger"
                    : String.format("%.1f%% loss of the operative", 100 * type.risk.lossChance);
            canvas.cell(area, line, 30, danger, type.risk.lossChance == 0 ? Tone.GREEN : Tone.ORANGE, 32);
            if (type == choice) canvas.highlight(area, line);
        }
        canvas.cell(area, 0, 64, "RECRUIT", Tone.DIM, 12);
        int line = 1;
        for (var e : Rules.recruitCost(me()).amounts().entrySet()) {
            boolean enough = me().amount(e.getKey()) >= e.getValue();
            canvas.cell(area, line++, 64, e.getValue() + " " + e.getKey().code, enough ? Tone.of(e.getKey()) : Tone.RED, 12);
        }
    }

    @Override
    void onKey(Key key) {
        List<Operative> crew = me().operatives();
        if (moved(key, crew.size())) return;
        Operative operative = crew.get(selected(crew.size()));
        if (key.is(Key.Kind.LEFT)) choose(-1);
        else if (key.is(Key.Kind.RIGHT)) choose(1);
        else if (key.is(Key.Kind.ENTER)) send(new Command.Gather(operative.id(), choice));
        else if (key.is('x')) send(new Command.Recall(operative.id()));
        else if (key.is('r')) send(new Command.Recruit());
    }

    private void choose(int step) {
        int open = (int) List.of(ResourceType.values()).stream().filter(t -> isUnlocked(me(), t)).count();
        choice = ResourceType.values()[Math.floorMod(choice.ordinal() + step, open)];
    }
}
