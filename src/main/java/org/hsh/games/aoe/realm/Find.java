package org.hsh.games.aoe.realm;

/** What the heroes dig up. Each thing is there only one time. New ones go to the end. */
public enum Find {
    GOLDEN_CROWN("Golden Crown", Trove.KINGS),
    SCEPTRE("Sceptre of Amber", Trove.KINGS),
    SIGNET("Signet of the First King", Trove.KINGS),
    SICKLE("Silver Sickle", Trove.HARVEST),
    CAULDRON("Bronze Cauldron", Trove.HARVEST),
    HARVEST_IDOL("Idol of the Harvest", Trove.HARVEST),
    HORNED_HELM("Horned Helm", Trove.WARRIORS),
    WAR_HORN("Horn of War", Trove.WARRIORS),
    RUNE_AXE("Axe with Runes", Trove.WARRIORS),
    COMPASS("Compass of Stars", Trove.TRAVELLERS),
    LANTERN("Lantern of the Pilgrim", Trove.TRAVELLERS),
    SEA_SHELL("Singing Shell", Trove.TRAVELLERS);

    public final String label;
    public final Trove trove;

    Find(String label, Trove trove) {
        this.label = label;
        this.trove = trove;
    }
}
