package org.hsh.games.aoe.web;

import org.hsh.games.aoe.realm.Banner;
import org.hsh.games.aoe.realm.Champion;
import org.hsh.games.aoe.realm.ClanOrder;
import org.hsh.games.aoe.realm.Emblem;
import org.hsh.games.aoe.realm.Order;
import org.hsh.games.aoe.realm.Stuff;
import org.hsh.games.aoe.realm.Weave;

import java.util.Arrays;
import java.util.List;

/** The orders of the page for the clan. All of them begin with {@code clan}. */
final class Fellows {
    private Fellows() {
    }

    static Order order(List<String> parts) {
        return switch (RealmGame.part(parts, 1)) {
            case "join" -> new ClanOrder.Join(RealmGame.number(parts, 2));
            case "found" -> new ClanOrder.Found(RealmGame.part(parts, 2), new Banner(Weave.valueOf(RealmGame.part(parts, 3)), Emblem.valueOf(RealmGame.part(parts, 4)), RealmGame.number(parts, 5), RealmGame.number(parts, 6)));
            case "invite" -> new ClanOrder.Invite(RealmGame.number(parts, 2));
            case "quit" -> new ClanOrder.Quit();
            case "ask" -> new ClanOrder.Ask(Stuff.valueOf(RealmGame.part(parts, 2)));
            case "aid" -> new ClanOrder.Aid(RealmGame.part(parts, 2).equals("yes"));
            case "level" -> new ClanOrder.TakeLevel();
            case "cheer" -> new ClanOrder.Cheer();
            default -> fight(parts);
        };
    }

    private static Order fight(List<String> parts) {
        return switch (RealmGame.part(parts, 1)) {
            case "heroes" -> new ClanOrder.Assail(0, Arrays.stream(RealmGame.part(parts, 2).split(",")).map(Champion::valueOf).toList());
            case "squad" -> new ClanOrder.Assail(RealmGame.number(parts, 2), List.of());
            case "smite" -> new ClanOrder.Smite();
            case "brace" -> new ClanOrder.Brace();
            case "retreat" -> new ClanOrder.Retreat();
            default -> throw new IllegalArgumentException("Unknown order: clan " + parts.get(1));
        };
    }
}
