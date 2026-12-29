package org.hsh.games.aoe.console;

import org.hsh.games.aoe.engine.BuildingType;
import org.hsh.games.aoe.engine.Faction;
import org.hsh.games.aoe.engine.Job;
import org.hsh.games.aoe.engine.Operative;
import org.hsh.games.aoe.engine.PlayerView;
import org.hsh.games.aoe.engine.ResourceType;
import org.hsh.games.aoe.engine.Rules;

/** The main dashboard. It adds a third column on a wide terminal. */
final class OverviewTab extends Tab {
    private static final int WIDE = 118;

    OverviewTab(MatchScene match) {
        super(match);
    }

    @Override
    String title() {
        return "Home";
    }

    @Override
    String hints() {
        return "[1-9,0,O] Tabs  [D]aily drop  [S]ave";
    }

    @Override
    void onKey(Key key) {
    }

    @Override
    void draw(Canvas canvas, Area area) {
        boolean wide = area.width() >= WIDE;
        int side = wide ? 38 : 0;
        Area main = area.left(area.width() - side);
        int half = main.width() / 2;
        Area top = main.top(9);
        Area bottom = main.below(9);
        resources(canvas, canvas.panel(top.left(half), "RESOURCES", Tone.CYAN));
        work(canvas, canvas.panel(top.right(main.width() - half), "WORK", Tone.CYAN));
        goals(canvas, canvas.panel(bottom.left(half), goalTitle(), Tone.YELLOW));
        JobsTab.news(canvas, canvas.panel(bottom.right(main.width() - half), "NEWS", Tone.VIOLET), view(), 0);
        if (!wide) return;
        Area right = area.right(side);
        ranking(canvas, canvas.panel(right.top(9), "RANKING", Tone.PINK));
        scores(canvas, canvas.panel(right.below(9), "SCORE HISTORY", Tone.PINK));
    }

    private void resources(Canvas canvas, Area area) {
        int cap = Rules.storageCap(me());
        int bar = Math.max(4, area.width() - 28);
        for (ResourceType type : ResourceType.values()) {
            int line = type.ordinal();
            if (!isUnlocked(me(), type)) {
                canvas.cell(area, line, 0, type.code + "  unlocks in phase " + type.unlockPhase, Tone.DIM, area.width());
                continue;
            }
            int amount = me().amount(type);
            double perMinute = 60 * (view().netPerTick(type) + view().gatherPerTick(type));
            canvas.cell(area, line, 0, type.code, Tone.of(type), 3);
            canvas.bar(area, line, 4, bar, (double) amount / cap, Tone.of(type));
            canvas.cellRight(area, line, 5 + bar, compact(amount) + "/" + compact(cap), Tone.TEXT, 11);
            canvas.cellRight(area, line, 17 + bar, String.format("%+d/m", Math.round(perMinute)), perMinute < 0 ? Tone.RED : Tone.GREEN, 9);
        }
    }

    private void work(Canvas canvas, Area area) {
        Faction me = me();
        int line = 0;
        var contract = me.contracts().active();
        if (contract != null) {
            int done = me.contracts().progress(me);
            job(canvas, area, line++, contract.goal(), (double) done / contract.amount(), me.contracts().deadline() - view().tick(), Tone.YELLOW);
        }
        if (me.training() != null) {
            job(canvas, area, line++, me.training().count() + "x " + me.training().unit().label, me.training().progress(), me.training().remaining(), Tone.ORANGE);
        }
        if (me.research() != null) {
            job(canvas, area, line++, me.research().skill().label, me.research().progress(), me.research().remaining(), Tone.VIOLET);
        }
        for (var raid : view().myRaids()) {
            job(canvas, area, line++, raid.isReturning() ? "Army comes home" : "Army on its way", raid.progress(), raid.remaining(), Tone.RED);
        }
        // Constructions and missions first: the gathering repeats, so it is less important.
        for (Operative operative : me.operatives()) if (!operative.isAvailable()) line = work(canvas, area, line, operative);
        for (Operative operative : me.operatives()) if (operative.isAvailable()) line = work(canvas, area, line, operative);
    }

    private int work(Canvas canvas, Area area, int line, Operative operative) {
        Job job = operative.job();
        if (job == null) {
            canvas.cell(area, line, 0, operative.name() + " is idle", Tone.YELLOW, area.width());
            return line + 1;
        }
        Tone tone = switch (job.kind) {
            case GATHER -> Tone.of(job.resource);
            case BUILD, PROJECT -> Tone.GREEN;
            case SPY, SABOTAGE -> Tone.PINK;
        };
        job(canvas, area, line, operative.name() + ": " + describe(job), job.progress(), job.remaining(), tone);
        return line + 1;
    }

    private String describe(Job job) {
        return switch (job.kind) {
            case GATHER -> job.resource.label;
            case BUILD -> job.building.label;
            case PROJECT -> job.project.label;
            case SPY -> "spy on " + view().nameOf(job.target);
            case SABOTAGE -> "sabotage " + view().nameOf(job.target);
        };
    }

    private static void job(Canvas canvas, Area area, int line, String text, double progress, int remaining, Tone tone) {
        int bar = 6;
        int label = area.width() - bar - 7;
        canvas.cell(area, line, 0, text, Tone.TEXT, label - 1);
        canvas.bar(area, line, label, bar, progress, tone);
        canvas.cellRight(area, line, area.width() - 6, clock(remaining), Tone.DIM, 6);
    }

    private String goalTitle() {
        return "GOALS FOR " + me().phase().next().label.toUpperCase();
    }

    private void goals(Canvas canvas, Area area) {
        int line = 0;
        for (var goal : me().phase().requirements().entrySet()) {
            BuildingType type = goal.getKey();
            int level = me().level(type);
            boolean done = level >= goal.getValue();
            canvas.cell(area, line, 0, (done ? "■ " : "□ ") + type.label, done ? Tone.GREEN : Tone.TEXT, area.width() - 13);
            canvas.cellRight(area, line, area.width() - 13, done ? "done" : me().isBuilding(type) ? "building" : "L" + level + " of " + goal.getValue(),
                    done ? Tone.GREEN : Tone.YELLOW, 13);
            line++;
        }
    }

    private void ranking(Canvas canvas, Area area) {
        int line = 0;
        for (PlayerView.Rival player : view().ranking()) {
            Tone tone = player.id() == me().id() ? Tone.PINK : player.ally() ? Tone.GREEN : Tone.TEXT;
            canvas.cell(area, line, 0, (line + 1) + " " + player.name(), tone, 17);
            canvas.cell(area, line, 18, "P" + player.phase().level() + "  D" + player.districts(), Tone.DIM, 8);
            canvas.cellRight(area, line, 26, String.valueOf(player.score()), Tone.YELLOW, 8);
            line++;
        }
    }

    private void scores(Canvas canvas, Area area) {
        int line = 0;
        int best = view().ranking().getFirst().score();
        for (PlayerView.Rival player : view().ranking()) {
            var history = view().scoreHistory(player.id()).stream().map(Integer::doubleValue).toList();
            canvas.cell(area, line, 0, player.name(), player.id() == me().id() ? Tone.PINK : Tone.DIM, 12);
            canvas.sparkline(area, line, 13, area.width() - 13, history,
                    player.id() == me().id() ? Tone.PINK : Tone.BLUE, 0, best);
            line++;
        }
    }
}
