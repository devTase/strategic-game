package org.hsh.games.aoe.realm;

/** Executes the orders for the group in a dungeon. */
record Descents(Realm realm, Lord lord) {
    Reply execute(Order.Descent order) {
        return switch (order) {
            case Order.OpenDoor o -> open(o.door());
            case Order.WarCry o -> cry();
            case Order.Hurry o -> hurry(o.pace());
            case Order.ClimbOut o -> climb();
        };
    }

    private Reply open(int door) {
        if (lord.delve == null) return Reply.no("Nobody is in a dungeon.");
        if (lord.delve.isFight()) return Reply.no("First your people must win this fight.");
        if (door < 0 || door >= lord.delve.doors.size()) return Reply.no("There is no such door.");
        realm.depths.go(lord, door);
        return Reply.OK;
    }

    private Reply cry() {
        if (lord.delve == null || !lord.delve.isFight()) return Reply.no("Your people do not fight in a dungeon now.");
        if (lord.delve.cries == 0) return Reply.no("There is no war cry left.");
        if (lord.delve.time(realm) < lord.delve.cryUntil) return Reply.no("Your people hear the last war cry still.");
        realm.depths.cry(lord.delve);
        return Reply.OK;
    }

    private Reply hurry(int pace) {
        if (pace != 1 && pace != 2 && pace != 4) return Reply.no("Time in a dungeon goes 1, 2 or 4 times as fast.");
        lord.pace = pace;
        return Reply.OK;
    }

    private Reply climb() {
        if (lord.delve == null) return Reply.no("Nobody is in a dungeon.");
        realm.depths.leave(lord);
        return Reply.OK;
    }
}
