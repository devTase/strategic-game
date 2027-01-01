package org.hsh.games.aoe.realm;

/**
 * One mission of the story. {@code duty} and {@code goal} are null if the aim does not use them, and {@code enemies} is
 * the number of thieves of each group, or 0.
 */
public record Act(String label, Aim aim, int amount, Duty duty, Goal goal, int enemies) {
    static Act deed(String label, Duty duty, int amount) {
        return new Act(label, Aim.DEED, amount, duty, null, 0);
    }

    static Act goal(String label, Goal goal, int amount) {
        return new Act(label, Aim.GOAL, amount, null, goal, 0);
    }

    static Act level(String label, int amount) {
        return new Act(label, Aim.LEVEL, amount, null, null, 0);
    }

    /** What only the story brings to the map. */
    static Act story(String label, Aim aim, int amount, int enemies) {
        return new Act(label, aim, amount, null, null, enemies);
    }

    int done(Realm realm, Lord lord) {
        return switch (aim) {
            case DEED -> lord.deeds[duty.ordinal()];
            case GOAL -> goal.done(realm, lord);
            case LEVEL -> realm.upgrades.town(lord);
            default -> lord.plot.done;
        };
    }
}
