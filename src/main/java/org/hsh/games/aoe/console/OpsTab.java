package org.hsh.games.aoe.console;

import org.hsh.games.aoe.engine.Command;
import org.hsh.games.aoe.engine.Megaproject;
import org.hsh.games.aoe.engine.Program;
import org.hsh.games.aoe.engine.Rules;

/** Programs and megaprojects. One selection moves through both lists. */
final class OpsTab extends Tab {
    private static final int PROGRAMS = Program.values().length;

    OpsTab(MatchScene match) {
        super(match);
    }

    @Override
    String title() {
        return "Ops";
    }

    @Override
    String hints() {
        return row < PROGRAMS ? "[↑↓] Select  [Enter] Run the program" : "[↑↓] Select  [Enter] Build the megaproject";
    }

    @Override
    void draw(Canvas canvas, Area area) {
        int rows = PROGRAMS + 3;
        Area programs = canvas.panel(area.top(rows), "PROGRAMS", Tone.CYAN);
        canvas.cell(programs, 0, 13, "EFFECT", Tone.DIM, 10);
        canvas.cell(programs, 0, 56, "COST", Tone.DIM, 8);
        canvas.cell(programs, 0, 66, "STATUS", Tone.DIM, 10);
        for (Program program : Program.values()) line(canvas, programs, program);
        Area projects = canvas.panel(area.below(rows).top(Megaproject.values().length + 3), "MEGAPROJECTS, ONE OF EACH IN THE CITY", Tone.YELLOW);
        canvas.cell(projects, 0, 16, "EFFECT", Tone.DIM, 10);
        canvas.cell(projects, 0, 43, "COST", Tone.DIM, 8);
        canvas.cell(projects, 0, 71, "TIME", Tone.DIM, 5);
        for (Megaproject project : Megaproject.values()) line(canvas, projects, project);
    }

    private void line(Canvas canvas, Area area, Program program) {
        int line = program.ordinal() + 1;
        boolean open = program.unlockPhase <= me().phase().level();
        canvas.cell(area, line, 0, program.label, open ? Tone.TEXT : Tone.DIM, 12);
        canvas.cell(area, line, 13, program.effect, Tone.DIM, 42);
        if (!open) canvas.cell(area, line, 56, "unlocks in phase " + program.unlockPhase, Tone.DIM, 20);
        else {
            cost(canvas, area, line, 56, Rules.programCost(me(), program));
            int wait = me().readyAt(program) - view().tick();
            canvas.cell(area, line, 66, wait > 0 ? clock(wait) : "ready", wait > 0 ? Tone.ORANGE : Tone.GREEN, 10);
        }
        if (program.ordinal() == row) canvas.highlight(area, line);
    }

    private void line(Canvas canvas, Area area, Megaproject project) {
        int line = project.ordinal() + 1;
        String owner = view().ownerOf(project);
        boolean mine = me().projects().contains(project);
        boolean open = owner == null && project.unlockPhase <= me().phase().level();
        canvas.cell(area, line, 0, project.label, mine ? Tone.PINK : open ? Tone.TEXT : Tone.DIM, 15);
        canvas.cell(area, line, 16, project.effect, Tone.DIM, 26);
        if (owner != null) canvas.cell(area, line, 43, mine ? "yours" : "owned by " + owner, mine ? Tone.PINK : Tone.ORANGE, 30);
        else if (me().isBuilding(project)) canvas.cell(area, line, 43, "under construction", Tone.GREEN, 30);
        else if (!open) canvas.cell(area, line, 43, "unlocks in phase " + project.unlockPhase, Tone.DIM, 30);
        else {
            cost(canvas, area, line, 43, project.cost(me()));
            canvas.cell(area, line, 71, clock(project.ticks), Tone.TEXT, 5);
        }
        if (PROGRAMS + project.ordinal() == row) canvas.highlight(area, line);
    }

    @Override
    void onKey(Key key) {
        if (moved(key, PROGRAMS + Megaproject.values().length)) return;
        if (!key.is(Key.Kind.ENTER)) return;
        if (row < PROGRAMS) send(new Command.RunProgram(Program.values()[row]));
        else send(new Command.BuildProject(Megaproject.values()[row - PROGRAMS]));
    }
}
