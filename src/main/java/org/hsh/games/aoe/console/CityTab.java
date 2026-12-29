package org.hsh.games.aoe.console;

import org.hsh.games.aoe.engine.Command;
import org.hsh.games.aoe.engine.Odds;
import org.hsh.games.aoe.engine.PlayerView;
import org.hsh.games.aoe.engine.Rules;

import java.util.List;

/** The twelve districts, with a map on a wide terminal. */
final class CityTab extends Tab {
    private static final int WIDE = 118;
    private static final int TABLE = 80;
    private static final Tone[] PLAYERS = {Tone.PINK, Tone.CYAN, Tone.YELLOW, Tone.GREEN, Tone.ORANGE, Tone.VIOLET};

    CityTab(MatchScene match) {
        super(match);
    }

    @Override
    String title() {
        return "City";
    }

    @Override
    String hints() {
        return "[↑↓] District  [Enter] Attack with the strike force  [F]ortify";
    }

    @Override
    void draw(Canvas canvas, Area area) {
        List<PlayerView.Place> places = view().places();
        if (area.width() >= WIDE) {
            map(canvas, area.right(area.width() - TABLE), places);
            area = area.left(TABLE);
        }
        Area table = canvas.panel(area, "DISTRICTS  yours " + view().districtCount() + ", " + Rules.DISTRICTS_TO_DOMINATE + " to dominate", Tone.ORANGE);
        int power = match.strike.power(me());
        Area list = table.top(table.height() - 2);
        int first = firstRow(row, list.height() - 1);
        canvas.cell(list, 0, 0, "DISTRICT", Tone.DIM, 16);
        canvas.cell(list, 0, 18, "INCOME", Tone.DIM, 18);
        canvas.cell(list, 0, 32, "OWNER", Tone.DIM, 15);
        canvas.cell(list, 0, 49, "DEFENCE", Tone.DIM, 8);
        canvas.cell(list, 0, 59, "ODDS", Tone.DIM, 10);
        canvas.cell(list, 0, 70, "WALLS", Tone.DIM, 6);
        for (int i = first; i < places.size(); i++) {
            PlayerView.Place place = places.get(i);
            int line = i - first + 1;
            canvas.cell(list, line, 0, place.district().name(), place.mine() ? Tone.PINK : Tone.TEXT, 16);
            canvas.cell(list, line, 18, String.format("+%d %s/min", Math.round(place.district().perTick() * 60), place.district().resource().code),
                    Tone.of(place.district().resource()), 13);
            canvas.cell(list, line, 32, place.owner().isEmpty() ? "corporations" : place.owner(),
                    place.mine() ? Tone.PINK : place.peace() ? Tone.GREEN : place.owner().isEmpty() ? Tone.DIM : Tone.ORANGE, 15);
            canvas.cellRight(list, line, 49, String.valueOf(place.defence()), Tone.TEXT, 7);
            if (!place.mine() && !place.peace()) {
                Odds odds = Odds.of(power, place.defence());
                canvas.cell(list, line, 59, odds.label, StrikeForce.tone(odds), 10);
            }
            canvas.cell(list, line, 70, "■".repeat(place.district().fort()), Tone.BLUE, 6);
            if (i == row) canvas.highlight(list, line);
        }
        PlayerView.Place chosen = places.get(row);
        int last = table.height() - 1;
        if (!chosen.mine()) canvas.line(table, last, "Strike force attack " + power, Tone.CYAN);
        else if (chosen.district().fort() >= Rules.MAX_FORT) canvas.line(table, last, "All walls complete", Tone.DIM);
        else {
            canvas.cell(table, last, 0, "Next wall, +" + Rules.FORT_DEFENCE + " defence", Tone.TEXT, 30);
            cost(canvas, table, last, 32, Rules.fortCost(me(), chosen.district()));
        }
    }

    /** One box for each district. The colour shows who controls it. */
    private void map(Canvas canvas, Area area, List<PlayerView.Place> places) {
        int columns = area.width() >= 76 ? 4 : area.width() >= 57 ? 3 : 2;
        int rows = places.size() / columns;
        int width = area.width() / columns;
        int height = Math.min(5, area.height() / rows);
        if (height < 3) return;
        for (int i = 0; i < places.size(); i++) {
            PlayerView.Place place = places.get(i);
            int owner = place.district().owner();
            Tone tone = owner < 0 ? Tone.DIM : PLAYERS[owner % PLAYERS.length];
            Area box = canvas.panel(new Area(area.x() + i % columns * width, area.y() + i / columns * height, width, height),
                    (i == row ? "► " : "") + place.district().name(), tone);
            canvas.line(box, 0, owner < 0 ? "corporations" : "● " + place.owner(), tone);
            canvas.line(box, 1, "+" + Math.round(place.district().perTick() * 60) + " " + place.district().resource().code + "/min",
                    Tone.of(place.district().resource()));
        }
    }

    @Override
    void onKey(Key key) {
        if (moved(key, view().places().size())) return;
        if (key.is('f')) send(new Command.Fortify(row));
        else if (key.is(Key.Kind.ENTER)) send(new Command.SeizeDistrict(row, match.strike.army(me())));
    }
}
