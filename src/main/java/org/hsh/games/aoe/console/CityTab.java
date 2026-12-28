package org.hsh.games.aoe.console;

import org.hsh.games.aoe.engine.Command;
import org.hsh.games.aoe.engine.PlayerView;
import org.hsh.games.aoe.engine.Rules;

import java.util.List;

/** The twelve districts. */
final class CityTab extends Tab {
    CityTab(MatchScene match) {
        super(match);
    }

    @Override
    String title() {
        return "City";
    }

    @Override
    String hints() {
        return "[↑↓] District  [Enter] Attack with the strike force";
    }

    @Override
    void draw(Canvas canvas, Area area) {
        List<PlayerView.Place> places = view().places();
        Area table = canvas.panel(area, "DISTRICTS  yours " + view().districtCount() + ", " + Rules.DISTRICTS_TO_DOMINATE + " to dominate", Tone.ORANGE);
        int power = match.strike.power(me());
        Area list = table.top(table.height() - 2);
        int first = firstRow(row, list.height() - 1);
        canvas.cell(list, 0, 0, "DISTRICT", Tone.DIM, 16);
        canvas.cell(list, 0, 18, "INCOME", Tone.DIM, 18);
        canvas.cell(list, 0, 32, "OWNER", Tone.DIM, 15);
        canvas.cell(list, 0, 49, "DEFENCE", Tone.DIM, 8);
        canvas.cell(list, 0, 59, "ODDS", Tone.DIM, 10);
        for (int i = first; i < places.size(); i++) {
            PlayerView.Place place = places.get(i);
            int line = i - first + 1;
            canvas.cell(list, line, 0, place.district().name(), place.mine() ? Tone.PINK : Tone.TEXT, 16);
            canvas.cell(list, line, 18, String.format("+%d %s/min", Math.round(place.district().perTick() * 60), place.district().resource().code),
                    Tone.of(place.district().resource()), 13);
            canvas.cell(list, line, 32, place.owner().isEmpty() ? "corporations" : place.owner(),
                    place.mine() ? Tone.PINK : place.ally() ? Tone.GREEN : place.owner().isEmpty() ? Tone.DIM : Tone.ORANGE, 15);
            canvas.cellRight(list, line, 49, String.valueOf(place.defence()), Tone.TEXT, 7);
            if (!place.mine() && !place.ally()) {
                StrikeForce.Odds odds = StrikeForce.Odds.of(power, place.defence());
                canvas.cell(list, line, 59, odds.label, odds.tone, 10);
            }
            if (i == row) canvas.highlight(list, line);
        }
        canvas.line(table, table.height() - 1, "Strike force attack " + power, Tone.CYAN);
    }

    @Override
    void onKey(Key key) {
        if (moved(key, view().places().size())) return;
        if (key.is(Key.Kind.ENTER)) send(new Command.SeizeDistrict(row, match.strike.army(me())));
    }
}
