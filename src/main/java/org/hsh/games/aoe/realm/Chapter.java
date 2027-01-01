package org.hsh.games.aoe.realm;

import java.util.List;

/** The story of the First Hearth. Each chapter has four missions and a boss. {@link Script} has all its words. */
public enum Chapter {
    COLD_HEARTHS("The Cold Hearths", Boss.RUSK, new Bounty(1, 0, null, null, null),
            Act.deed("Gather 500 wood in all", Duty.WOOD, 500),
            Act.goal("Have 8 soldiers", Goal.ARMY, 8),
            Act.story("Free Snip from the wax cart", Aim.FREE, 1, 3),
            Act.deed("Defeat 5 enemies in all", Duty.FIGHT, 5)),
    SMOKE("Smoke without Fire", Boss.DRIPSNOUT, new Bounty(0, 1, null, null, null),
            Act.goal("Advance to the Feudal Age", Goal.FEUDAL, 1),
            Act.goal("Build an archery range", Goal.RANGE, 1),
            Act.story("Light the 3 cold beacons on the hills", Aim.STAND, 3, 0),
            Act.goal("Open 3 chests in all", Goal.CHESTS, 3)),
    KNIGHT("The Knight Who Counts", Boss.GRABB, new Bounty(0, 0, null, Champion.HESPER, null),
            Act.goal("Advance to the Age of Guilds", Goal.GUILDS, 1),
            Act.goal("Build a blacksmith", Goal.BLACKSMITH, 1),
            Act.story("Hold the old toll house with Dame Hesper", Aim.HOLD, 180, 5),
            Act.goal("Improve 3 things at the blacksmith", Goal.CRAFT, 3)),
    CANDLE_LORD("The Candle Lord", Boss.TALLOW, new Bounty(0, 1, Rarity.EPIC, null, null),
            Act.goal("Advance to the Age of Castles", Goal.CASTLES, 1),
            Act.goal("Build a castle", Goal.CASTLE, 1),
            Act.story("Follow the trail of wax", Aim.TRAIL, 4, 0),
            Act.deed("Gather 1,500 stone in all", Duty.STONE, 1500)),
    WARMEST_PLACE("The Warmest Place", Boss.LAMPBLACK, new Bounty(0, 0, null, null, Beast.SOOT),
            Act.goal("Advance to the Age of Faith", Goal.FAITH, 1),
            Act.goal("Build a church", Goal.CHURCH, 1),
            Act.story("Find Soot, the hearth cat", Aim.FIND, 3, 0),
            Act.deed("Succeed in 3 missions of your squads in all", Duty.MISSION, 3)),
    WAX_TOWN("A Town of Wax", Boss.REGENT, new Bounty(0, 2, null, null, null),
            Act.goal("Advance to the Age of Knights", Goal.KNIGHTS, 1),
            Act.goal("Build a siege workshop", Goal.WORKSHOP, 1),
            Act.story("Break the 5 wax houses of the false town", Aim.BREAK, 5, 8),
            Act.goal("Have 30 soldiers", Goal.ARMY, 30)),
    LONG_DARK("The Long Dark", Boss.LONG_THREAD, new Bounty(0, 1, Rarity.LEGENDARY, null, null),
            Act.goal("Advance to the Age of Steel", Goal.STEEL, 1),
            Act.level("Raise your town center to level 23", 23),
            Act.story("Go with Oona to the First Hearth", Aim.ESCORT, 100, 4),
            Act.deed("Defeat 60 enemies in all", Duty.FIGHT, 60)),
    FIRST_HEARTH("The First Hearth", Boss.TALLOW_LAST, new Bounty(0, 0, Rarity.LEGENDARY, Champion.OONA, null),
            Act.goal("Advance to the Golden Age", Goal.GOLDEN, 1),
            Act.goal("Build the monument", Goal.MONUMENT, 1),
            Act.story("Hold the First Hearth", Aim.HOLD, 300, 8),
            Act.goal("Have 50 soldiers", Goal.ARMY, 50));

    /** The prize of its boss beside the gems: chests, a thing, a hero and an animal. Null for nothing. */
    public record Bounty(int chests, int royals, Rarity gear, Champion hero, Beast beast) {
    }

    public final String title;
    public final Boss boss;
    public final Bounty bounty;
    public final List<Act> acts;

    Chapter(String title, Boss boss, Bounty bounty, Act... acts) {
        this.title = title;
        this.boss = boss;
        this.bounty = bounty;
        this.acts = List.of(acts);
    }

    /** The words of the mission after the fourth one. */
    public String finale() {
        return "Defeat " + boss.kind.label.split(",")[0].replace("The ", "the ");
    }
}
