package org.hsh.games.aoe.realm;

import java.util.List;

/** All that the player can do with a clan. */
public sealed interface ClanOrder extends Order.Union {
    /** @param clan the number of one of the clans that the player knows */
    record Join(int clan) implements ClanOrder {
    }

    /** A new clan with only the player in it. */
    record Found(String name, Banner banner) implements ClanOrder {
    }

    /** Asks a town to come into the clan of the player. */
    record Invite(int lord) implements ClanOrder {
    }

    record Quit() implements ClanOrder {
    }

    /** Asks all members for some of this. */
    record Ask(Stuff stuff) implements ClanOrder {
    }

    /** Gives a member what it asks for, or says no. */
    record Aid(boolean isYes) implements ClanOrder {
    }

    /** The people of a squad attack the boss, or without a squad (0) some heroes. */
    record Assail(int squad, List<Champion> heroes) implements ClanOrder {
    }

    /** The great blow of the group. */
    record Smite() implements ClanOrder {
    }

    /** All lift their shields for a moment. */
    record Brace() implements ClanOrder {
    }

    /** Goes home. Before the end of the fight, only the damage until now counts. */
    record Retreat() implements ClanOrder {
    }

    /** Takes the prize of the next level of the clan. */
    record TakeLevel() implements ClanOrder {
    }

    /** The player saw the end of a boss. */
    record Cheer() implements ClanOrder {
    }
}
