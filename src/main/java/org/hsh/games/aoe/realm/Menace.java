package org.hsh.games.aoe.realm;

import java.util.List;

/** The great enemies from the wild. Each one offers its battle and waits: it never comes by surprise. */
public enum Menace {
    HORDE("The Horde of the Steppe", "A sea of riders. They want your gold.", 1, 1, 1, List.of(Kind.BERSERKER, Kind.SPEARMAN, Kind.BANDIT_ARCHER, Kind.SCOUT, Kind.CATAPULT),
            List.of(Arm.RIDERS, Arm.RIDERS, Arm.ARCHERS, Arm.RIDERS, Arm.FOOT)),
    DEAD("The Army of the Dead", "They are many and weak, and they are almost never afraid.", 1.2, .92, 2.5, List.of(Kind.SKELETON, Kind.GHOUL, Kind.SKELETON_ARCHER, Kind.REAVER, Kind.CATAPULT),
            List.of(Arm.FOOT, Arm.SPEARS, Arm.ARCHERS, Arm.FOOT, Arm.SPEARS)),
    OUTLAWS("The Outlaw King", "Every bandit of the land stands behind him.", 1, 1, .95, List.of(Kind.BANDIT, Kind.SPEARMAN, Kind.BANDIT_ARCHER, Kind.SCOUT, Kind.CATAPULT),
            List.of(Arm.FOOT, Arm.ARCHERS, Arm.FOOT, Arm.ARCHERS, Arm.RIDERS)),
    TROLLS("The Trolls of the North", "Slow, and as hard as rock. Their stones fly far.", 1, 1, 1.1, List.of(Kind.TROLL, Kind.SPEARMAN, Kind.BANDIT_ARCHER, Kind.SCOUT, Kind.CATAPULT),
            List.of(Arm.FOOT, Arm.MACHINES, Arm.FOOT, Arm.SPEARS, Arm.MACHINES));

    public final String label;
    public final String text;
    /** More soldiers than another enemy, each one as much weaker. */
    final double crowd;
    final double skill;
    /** Who has more heart runs away later. */
    final double heart;
    /** Who it sends for each {@link Arm}. */
    private final List<Kind> kinds;
    final List<Arm> arms;

    Menace(String label, String text, double crowd, double skill, double heart, List<Kind> kinds, List<Arm> arms) {
        this.label = label;
        this.text = text;
        this.crowd = crowd;
        this.skill = skill;
        this.heart = heart;
        this.kinds = kinds;
        this.arms = arms;
    }

    Kind kind(Arm arm) {
        return kinds.get(arm.ordinal());
    }

    Menace next() {
        return values()[(ordinal() + 1) % values().length];
    }
}
