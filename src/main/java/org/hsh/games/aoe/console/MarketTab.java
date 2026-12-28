package org.hsh.games.aoe.console;

import org.hsh.games.aoe.engine.BuildingType;
import org.hsh.games.aoe.engine.Command;
import org.hsh.games.aoe.engine.Market;
import org.hsh.games.aoe.engine.ResourceType;
import org.hsh.games.aoe.engine.Rules;

/** The black market with live prices. */
final class MarketTab extends Tab {
    private static final int[] SHARES = {10, 25, 50, 100};

    private ResourceType sell = ResourceType.ENERGY;
    private int share = 1;

    MarketTab(MatchScene match) {
        super(match);
    }

    @Override
    String title() {
        return "Market";
    }

    @Override
    String hints() {
        return "[↑↓] Resource  [V] Sell this one  [←→] Amount  [Enter] Buy this one";
    }

    private int amount() {
        return me().amount(sell) * SHARES[share] / 100;
    }

    @Override
    void draw(Canvas canvas, Area area) {
        Market market = view().market();
        Area table = canvas.panel(area.top(10), "BLACK MARKET", Tone.PINK);
        int chart = table.width() - 47;
        canvas.cell(table, 0, 0, "RESOURCE", Tone.DIM, 16);
        canvas.cellRight(table, 0, 16, "YOU HAVE", Tone.DIM, 9);
        canvas.cellRight(table, 0, 26, "PRICE", Tone.DIM, 8);
        canvas.cellRight(table, 0, 35, "TREND", Tone.DIM, 7);
        canvas.cell(table, 0, 46, "LAST 10 MINUTES", Tone.DIM, chart);
        for (ResourceType type : ResourceType.values()) {
            int line = type.ordinal() + 1;
            boolean open = isUnlocked(me(), type);
            double trend = market.trend(type);
            canvas.cell(table, line, 0, type.label, open ? Tone.of(type) : Tone.DIM, 16);
            canvas.cellRight(table, line, 16, compact(me().amount(type)), Tone.TEXT, 9);
            canvas.cellRight(table, line, 26, String.format("%.1f", market.price(type)), Tone.YELLOW, 8);
            canvas.cellRight(table, line, 35, String.format("%+d%%", Math.round(100 * trend)), trend < 0 ? Tone.RED : Tone.GREEN, 7);
            canvas.sparkline(table, line, 46, Math.min(60, chart), market.history(type), open ? Tone.of(type) : Tone.DIM);
            if (type.ordinal() == row) canvas.highlight(table, line);
        }
        deal(canvas, canvas.panel(area.below(10), "DEAL", Tone.YELLOW));
    }

    private void deal(Canvas canvas, Area area) {
        if (me().level(BuildingType.TRADE_HUB) == 0) {
            canvas.line(area, 0, "Build a Trade Hub to trade here. It unlocks in phase " + BuildingType.TRADE_HUB.unlockPhase + ".", Tone.DIM);
            return;
        }
        ResourceType buy = ResourceType.values()[row];
        double fee = Rules.marketFee(me());
        canvas.line(area, 0, "Sell  " + amount() + " " + sell.label + "  (" + SHARES[share] + "%)", Tone.of(sell));
        if (buy == sell) canvas.line(area, 1, "Buy   select another resource", Tone.DIM);
        else canvas.line(area, 1, "Buy   " + view().market().quote(sell, amount(), buy, fee) + " " + buy.label, Tone.of(buy));
        canvas.line(area, 3, "Fee   " + Math.round(100 * fee) + "%, lower with each Trade Hub level", Tone.DIM);
    }

    @Override
    void onKey(Key key) {
        if (moved(key, ResourceType.values().length)) return;
        if (key.is(Key.Kind.LEFT)) share = Math.max(0, share - 1);
        else if (key.is(Key.Kind.RIGHT)) share = Math.min(SHARES.length - 1, share + 1);
        else if (key.is('v')) sell = ResourceType.values()[row];
        else if (key.is(Key.Kind.ENTER)) send(new Command.Trade(sell, amount(), ResourceType.values()[row]));
    }
}
