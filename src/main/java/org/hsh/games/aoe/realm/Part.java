package org.hsh.games.aoe.realm;

/** What enemies leave behind and what the smith needs. New ones go to the end. */
public enum Part {
    IRON("Scrap Iron", "Bandits and pirates", 5),
    HIDE("Thick Hide", "Animals", 5),
    BONE("Old Bone", "Skeletons, trolls and ogres", 6),
    DUST("Star Dust", "Bosses, dungeons and missions", 60),
    HEART("Titan Heart", "Titans, and sometimes dungeons", 400);

    public final String label;
    /** Who leaves it. */
    public final String source;
    /** For one of them. */
    final int gold;

    Part(String label, String source, int gold) {
        this.label = label;
        this.source = source;
        this.gold = gold;
    }
}
