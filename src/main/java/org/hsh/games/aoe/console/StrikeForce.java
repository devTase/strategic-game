package org.hsh.games.aoe.console;

import org.hsh.games.aoe.engine.Faction;
import org.hsh.games.aoe.engine.Rules;
import org.hsh.games.aoe.engine.UnitType;

import java.util.EnumMap;
import java.util.Map;

/** The part of the army that attacks. The rest stays at home. */
final class StrikeForce {
    private final EnumMap<UnitType, Integer> percent = new EnumMap<>(UnitType.class);

    StrikeForce() {
        for (UnitType unit : UnitType.values()) percent.put(unit, unit == UnitType.SENTINEL || unit == UnitType.TURRET ? 0 : 100);
    }

    int percent(UnitType unit) {
        return percent.get(unit);
    }

    void cycle(UnitType unit) {
        percent.put(unit, (percent.get(unit) + 50) % 150);
    }

    Map<UnitType, Integer> army(Faction f) {
        Map<UnitType, Integer> army = new EnumMap<>(UnitType.class);
        f.armyHome().forEach((unit, count) -> {
            int part = count * percent.get(unit) / 100;
            if (part > 0) army.put(unit, part);
        });
        return army;
    }

    int power(Faction f) {
        return (int) Rules.attackPower(f, army(f));
    }

    enum Odds {
        SAFE("safe", Tone.GREEN), GOOD("good", Tone.YELLOW), RISKY("risky", Tone.ORANGE), HOPELESS("hopeless", Tone.RED);

        final String label;
        final Tone tone;

        Odds(String label, Tone tone) {
            this.label = label;
            this.tone = tone;
        }

        /** Each side rolls between 90% and 110%, so above 1.22 the attacker always wins. */
        static Odds of(double attack, double defence) {
            double ratio = attack / Math.max(1, defence);
            return ratio >= 1.22 ? SAFE : ratio >= 1.05 ? GOOD : ratio >= 0.82 ? RISKY : HOPELESS;
        }
    }
}
