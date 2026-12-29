package org.hsh.games.aoe.console;

import org.hsh.games.aoe.engine.Rules;

final class HelpScene implements Scene {
    private static final String[] TEXT = {
            "You lead a rebel cell. Bots lead the others, with the same rules as you.",
            "",
            "WIN     Be the first to reach phase 9, Exo-Reality.",
            "        Or control " + Rules.DISTRICTS_TO_DOMINATE + " of the 12 districts for " + Rules.DOMINATION_TICKS + " ticks.",
            "        Or have the best score when the time ends.",
            "",
            "CREW    Operatives repeat their gathering order until you change it.",
            "        A gatherer also builds and spies, and then returns to its order.",
            "ENERGY  Your crew and army use energy. At zero, all income halves.",
            "PHASES  Home shows the buildings that the next phase needs.",
            "JOBS    A contract pays when you finish it in time. One at a time.",
            "WAR     Spy first: a report shows the defence of a rival.",
            "        A sabotage takes " + Math.round(100 - 100 * Rules.SABOTAGED_DEFENCE) + "% of the defence away for " + Rules.SABOTAGE_TICKS + " ticks.",
            "        After a lost raid, a player has protection for " + Rules.SHIELD_TICKS + " ticks.",
            "TRADE   Each trade moves the price for all players. Sell high.",
            "PEACE   A cell has peace until one controls the city. A truce: " + Rules.TRUCE_TICKS + " ticks.",
            "OPS     Programs need time to run again. Each megaproject has one owner.",
            "CORPO   NovaCorp strikes one base at a time, mostly that of the leader.",
            "",
            "1 to 9, 0, O  Tabs     P  Pause     + -  Speed     D  Daily drop",
            "S  Save     Q  Save and leave the match"};

    private final App app;
    private final Scene back;

    HelpScene(App app, Scene back) {
        this.app = app;
        this.back = back;
    }

    @Override
    public void draw(Canvas canvas) {
        Area area = canvas.panel(new Area(canvas.width() / 2 - 40, Math.max(0, canvas.height() / 2 - 12), 80, TEXT.length + 2), "HOW TO PLAY", Tone.PINK);
        for (int i = 0; i < TEXT.length; i++) canvas.line(area, i, TEXT[i], Tone.TEXT);
        canvas.text(1, canvas.height() - 1, "[Esc] Back", Tone.DIM);
    }

    @Override
    public void onKey(Key key) {
        app.show(back);
    }
}
