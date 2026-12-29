package org.hsh.games.aoe.console;

import org.hsh.games.aoe.engine.Cell;
import org.hsh.games.aoe.engine.Command;
import org.hsh.games.aoe.engine.ResourceType;
import org.hsh.games.aoe.engine.Rules;

/** The rebel cell: members, vault and invitations. */
final class CellTab extends Tab {
    CellTab(MatchScene match) {
        super(match);
    }

    @Override
    String title() {
        return "Cell";
    }

    @Override
    String hints() {
        if (view().cell() != null) return "[↑↓] Resource  [Enter] Give 25% to the vault  [L]eave the cell";
        return view().invitation() != null ? "[Y] Join  [N] Refuse  [F]ound a cell" : "[F]ound a cell";
    }

    @Override
    void draw(Canvas canvas, Area area) {
        Cell cell = view().cell();
        if (cell == null) {
            Area panel = canvas.panel(area, "NO CELL", Tone.GREEN);
            canvas.line(panel, 0, "Members cannot attack each other, and each member adds 10% to the defence of the others.", Tone.TEXT);
            canvas.line(panel, 1, "Gifts to the vault raise the cell level: +" + percent(1) + " income for all members per level.", Tone.TEXT);
            if (view().invitation() != null) {
                canvas.line(panel, 3, view().nameOf(me().inviteFrom()) + " invites you to " + view().invitation() + ".", Tone.CYAN);
            } else if (me().phase().level() < Rules.CELL_PHASE) {
                canvas.line(panel, 3, "Cells unlock in phase " + Rules.CELL_PHASE + ".", Tone.DIM);
            }
            return;
        }
        Area members = canvas.panel(area.top(8), cell.name().toUpperCase() + "  " + cell.members().size() + "/" + view().cellRoom() + " members", Tone.GREEN);
        int line = 0;
        for (int id : cell.members()) {
            canvas.cell(members, line, 0, view().nameOf(id), id == me().id() ? Tone.PINK : Tone.TEXT, 16);
            canvas.cell(members, line, 18, cell.rankOf(id), Tone.CYAN, 14);
            canvas.cell(members, line++, 34, "gave " + compact(cell.givenBy(id)), Tone.DIM, 20);
        }
        boolean top = cell.level() >= Rules.CELL_MAX_LEVEL;
        int needed = Rules.cellLevelValue(cell.level());
        canvas.cell(members, 4, 0, "Level " + cell.level() + "  +" + percent(cell.level()) + " income", Tone.GREEN, 24);
        canvas.bar(members, 5, 0, 40, top ? 1 : (double) cell.vault() / needed, Tone.GREEN);
        canvas.cell(members, 5, 42, top ? "maximum level" : compact(cell.vault()) + "/" + compact(needed), Tone.DIM, 20);
        gifts(canvas, canvas.panel(area.below(8), "GIFT", Tone.YELLOW));
    }

    private static String percent(int cellLevel) {
        return Math.round(100 * Rules.cellBonus(cellLevel)) + "%";
    }

    private void gifts(Canvas canvas, Area area) {
        for (ResourceType type : ResourceType.values()) {
            int amount = me().amount(type) / 4;
            canvas.cell(area, type.ordinal(), 0, type.label, Tone.of(type), 18);
            canvas.cellRight(area, type.ordinal(), 18, String.valueOf(amount), Tone.TEXT, 7);
            canvas.cell(area, type.ordinal(), 28, "worth " + compact(amount * type.baseValue), Tone.DIM, 20);
            if (type.ordinal() == row) canvas.highlight(area, type.ordinal());
        }
    }

    @Override
    void onKey(Key key) {
        if (view().cell() == null) {
            if (key.is('y')) send(new Command.AnswerInvite(true));
            else if (key.is('n')) send(new Command.AnswerInvite(false));
            else if (key.is('f')) match.ask("Name of your cell", name -> send(new Command.FoundCell(name)));
            return;
        }
        if (moved(key, ResourceType.values().length)) return;
        ResourceType type = ResourceType.values()[row];
        if (key.is(Key.Kind.ENTER)) send(new Command.Donate(type, me().amount(type) / 4));
        else if (key.is('l')) send(new Command.LeaveCell());
    }
}
