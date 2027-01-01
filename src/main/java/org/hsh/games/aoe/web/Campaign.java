package org.hsh.games.aoe.web;

import org.hsh.games.aoe.realm.Arm;
import org.hsh.games.aoe.realm.Champion;
import org.hsh.games.aoe.realm.Formation;
import org.hsh.games.aoe.realm.Odds;
import org.hsh.games.aoe.realm.Order;
import org.hsh.games.aoe.realm.Will;

import java.util.List;

/** The orders of the page for the battalions and the great battles. A place there is on the field and not on the map. */
final class Campaign {
    private Campaign() {
    }

    static Order order(List<String> parts) {
        return switch (parts.getFirst()) {
            case "raise" -> new Order.Raise(Arm.valueOf(RealmGame.part(parts, 1)));
            case "fill" -> new Order.Fill(RealmGame.number(parts, 1));
            case "disband" -> new Order.Disband(RealmGame.number(parts, 1));
            case "lead" -> new Order.Lead(RealmGame.number(parts, 1), parts.size() > 2 ? Champion.valueOf(parts.get(2)) : null);
            case "declare" -> new Order.Declare(RealmGame.number(parts, 1), Odds.valueOf(RealmGame.part(parts, 2)));
            case "withdraw" -> new Order.Withdraw();
            case "conquer", "plunder", "release", "govern", "defend" -> rule(parts);
            default -> command(parts);
        };
    }

    private static Order rule(List<String> parts) {
        if (parts.getFirst().equals("defend")) return new Order.Defend(RealmGame.part(parts, 1).equals("battle"));
        int town = RealmGame.number(parts, 1);
        return switch (parts.getFirst()) {
            case "conquer" -> new Order.Conquer(town);
            case "plunder" -> new Order.Plunder(town);
            case "release" -> new Order.Release(town);
            default -> new Order.Govern(town, parts.size() > 2 ? Champion.valueOf(parts.get(2)) : null);
        };
    }

    private static Order command(List<String> parts) {
        return switch (parts.getFirst()) {
            case "deploy" -> new Order.Deploy(RealmGame.number(parts, 1), RealmGame.decimal(parts, 2), RealmGame.decimal(parts, 3));
            case "begin" -> new Order.Begin();
            case "tempo" -> new Order.Tempo(RealmGame.number(parts, 1));
            case "drive" -> new Order.Drive(RealmGame.units(parts, 3), RealmGame.decimal(parts, 1), RealmGame.decimal(parts, 2));
            case "storm" -> new Order.Storm(RealmGame.units(parts, 2), RealmGame.number(parts, 1));
            case "stance" -> new Order.Stance(RealmGame.units(parts, 2), Will.valueOf(RealmGame.part(parts, 1)));
            case "array" -> new Order.Array(RealmGame.units(parts, 2), Formation.valueOf(RealmGame.part(parts, 1)));
            case "inspire" -> new Order.Inspire(RealmGame.number(parts, 1));
            default -> throw new IllegalArgumentException("Unknown order: " + parts.getFirst());
        };
    }
}
