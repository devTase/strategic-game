package org.hsh.games.aoe.web;

import org.hsh.games.aoe.realm.Load;
import org.hsh.games.aoe.realm.Order;
import org.hsh.games.aoe.realm.Parcel;
import org.hsh.games.aoe.realm.Stuff;

import java.util.List;

/** The orders of the shop and of the Crown Pass, from their parts. */
final class ShopOrders {
    private ShopOrders() {
    }

    static Order read(List<String> parts) {
        return switch (parts.getFirst()) {
            case "buypass" -> new Order.BuyPass();
            case "buypack" -> new Order.BuyParcel(Parcel.valueOf(RealmGame.part(parts, 1)));
            case "buyload" -> new Order.BuyLoad(Stuff.valueOf(RealmGame.part(parts, 1)), Load.valueOf(RealmGame.part(parts, 2)));
            case "passgems" -> new Order.TakePassGems();
            default -> new Order.AutoRaise(RealmGame.part(parts, 1).equals("yes"));
        };
    }
}
