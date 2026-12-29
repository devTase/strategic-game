package org.hsh.games.aoe.console;

import org.hsh.games.aoe.engine.Command;
import org.hsh.games.aoe.engine.Intel;
import org.hsh.games.aoe.engine.Odds;
import org.hsh.games.aoe.engine.PlayerView;
import org.hsh.games.aoe.engine.ResourceType;
import org.hsh.games.aoe.engine.Rules;
import org.hsh.games.aoe.engine.UnitType;

import java.util.List;

/** The other players: public facts, spy reports and all actions against them. */
final class RivalsTab extends Tab {
    /** The list sorts by score, so the selection follows the player and not the line. */
    private int chosenId = -1;

    RivalsTab(MatchScene match) {
        super(match);
    }

    private PlayerView.Rival chosen(List<PlayerView.Rival> rivals) {
        for (int i = 0; i < rivals.size(); i++) if (rivals.get(i).id() == chosenId) row = i;
        PlayerView.Rival chosen = rivals.get(selected(rivals.size()));
        chosenId = chosen.id();
        return chosen;
    }

    @Override
    String title() {
        return "Rivals";
    }

    @Override
    String hints() {
        return "[↑↓] Rival [Enter] Spy [R]aid [B] Sabotage [W] Bounty [T]ruce [I]nvite";
    }

    @Override
    void draw(Canvas canvas, Area area) {
        List<PlayerView.Rival> rivals = view().rivals();
        PlayerView.Rival chosen = chosen(rivals);
        Area table = canvas.panel(area.top(rivals.size() + 3), "RIVALS", Tone.PINK);
        canvas.cell(table, 0, 0, "PLAYER", Tone.DIM, 14);
        canvas.cell(table, 0, 16, "PHASE", Tone.DIM, 20);
        canvas.cell(table, 0, 38, "SCORE", Tone.DIM, 6);
        canvas.cell(table, 0, 45, "CITY", Tone.DIM, 5);
        canvas.cell(table, 0, 51, "CELL", Tone.DIM, 14);
        canvas.cell(table, 0, 66, "STATUS", Tone.DIM, 10);
        for (int i = 0; i < rivals.size(); i++) {
            PlayerView.Rival rival = rivals.get(i);
            int line = i + 1;
            canvas.cell(table, line, 0, rival.name(), rival.ally() ? Tone.GREEN : Tone.TEXT, 14);
            canvas.cell(table, line, 16, rival.phase().level() + " " + rival.phase().label, Tone.CYAN, 21);
            canvas.cell(table, line, 38, String.valueOf(rival.score()), Tone.YELLOW, 6);
            canvas.cell(table, line, 45, String.valueOf(rival.districts()), Tone.TEXT, 5);
            canvas.cell(table, line, 51, rival.cell().isEmpty() ? "-" : rival.cell(), Tone.TEXT, 14);
            canvas.cell(table, line, 66, status(rival), tone(rival), 10);
            if (i == row) canvas.highlight(table, line);
        }
        report(canvas, canvas.panel(area.below(rivals.size() + 3), chosen.name().toUpperCase(), Tone.VIOLET), chosen);
    }

    private static String status(PlayerView.Rival rival) {
        if (rival.ally()) return "ally";
        if (rival.truceTicks() > 0) return "truce " + clock(rival.truceTicks());
        if (rival.shieldTicks() > 0) return "safe " + clock(rival.shieldTicks());
        return rival.weakTicks() > 0 ? "weak " + clock(rival.weakTicks()) : "open";
    }

    private static Tone tone(PlayerView.Rival rival) {
        if (rival.ally() || rival.truceTicks() > 0) return Tone.GREEN;
        if (rival.shieldTicks() > 0) return Tone.BLUE;
        return rival.weakTicks() > 0 ? Tone.RED : Tone.ORANGE;
    }

    private void report(Canvas canvas, Area area, PlayerView.Rival rival) {
        canvas.line(area, 0, rival.origin().label + ", " + rival.origin().effect, Tone.TEXT);
        String price = Rules.bountyStep(me()) + " ENE";
        canvas.line(area, 1, rival.bounty() == 0 ? "No bounty. You can offer " + price + " for the next winning raid."
                : "Bounty " + rival.bounty() + " ENE for the next winning raid", rival.bounty() == 0 ? Tone.DIM : Tone.YELLOW);
        area = area.below(3);
        Intel intel = view().intelOn(rival.id());
        if (intel == null) {
            boolean locked = me().phase().level() < Rules.SPY_PHASE;
            canvas.line(area, 0, locked ? "Spies unlock in phase " + Rules.SPY_PHASE + "." : "No fresh report. Army and stock are unknown.", Tone.DIM);
            return;
        }
        int power = match.strike.power(me());
        int defence = view().expectedDefence(rival);
        Odds odds = Odds.of(power, defence);
        canvas.cell(area, 0, 0, "Defence " + defence + "   Your strike force " + power + "   Odds", Tone.TEXT, 50);
        canvas.cell(area, 0, 52, odds.label, StrikeForce.tone(odds), 12);
        int line = 1;
        canvas.cell(area, line, 0, "UNITS " + clock(view().tick() - intel.tick()) + " AGO", Tone.DIM, 20);
        canvas.cell(area, line, 46, "STOCK", Tone.DIM, 20);
        for (UnitType unit : UnitType.values()) {
            int column = unit.ordinal() / 4 * 22;
            canvas.cell(area, line + 1 + unit.ordinal() % 4, column, unit.label, Tone.TEXT, 13);
            canvas.cellRight(area, line + 1 + unit.ordinal() % 4, column + 13, "" + intel.unitsHome().getOrDefault(unit, 0), Tone.TEXT, 5);
        }
        for (ResourceType type : ResourceType.values()) {
            int half = type.ordinal() % 4;
            int column = 46 + type.ordinal() / 4 * 14;
            canvas.cell(area, line + 1 + half, column, type.code, Tone.of(type), 4);
            canvas.cellRight(area, line + 1 + half, column + 4, compact(intel.stock().get(type)), Tone.TEXT, 6);
        }
    }

    @Override
    void onKey(Key key) {
        List<PlayerView.Rival> rivals = view().rivals();
        int target = chosen(rivals).id();
        if (moved(key, rivals.size())) {
            chosenId = rivals.get(row).id();
            return;
        }
        if (key.is(Key.Kind.ENTER)) send(new Command.Spy(target));
        else if (key.is('r')) send(new Command.RaidPlayer(target, match.strike.army(me())));
        else if (key.is('b')) send(new Command.Sabotage(target));
        else if (key.is('w')) send(new Command.PlaceBounty(target));
        else if (key.is('t')) send(new Command.OfferTruce(target));
        else if (key.is('i')) send(new Command.Invite(target));
    }
}
