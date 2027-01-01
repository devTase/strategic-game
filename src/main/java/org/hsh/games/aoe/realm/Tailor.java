package org.hsh.games.aoe.realm;

/** The clothes of the heroes. They are only for the eye. */
record Tailor(Realm realm, Lord lord) {
    /** Gives clothes to the town, from anywhere in the game. True if they are new, and false if the town has them already. */
    static boolean give(Realm realm, Lord lord, Attire attire) {
        Bounty bounty = new Bounty(realm, lord);
        boolean isNew = bounty.add(attire);
        bounty.show();
        return isNew;
    }

    boolean has(Attire attire) {
        return attire.isFromStart() || lord.decor.clothes.contains(attire);
    }

    Reply wear(Champion champion, Attire attire) {
        if (lord.hero(champion) == null) return Reply.no("You do not have this hero.");
        if (attire == null) lord.decor.worn.remove(champion);
        else if (has(attire)) lord.decor.worn.put(champion, attire);
        else return Reply.no(attire.origin == null ? "Buy these clothes first." : attire.origin.words(lord) + ".");
        lord.decor.changed(realm);
        return Reply.OK;
    }

    Reply buy(Attire attire) {
        if (has(attire)) return Reply.no("Your heroes have these clothes already.");
        if (attire.gems == 0) return Reply.no(attire.origin.words(lord) + ".");
        if (lord.gems < attire.gems) return Reply.no("You need " + (attire.gems - lord.gems) + " more gems.");
        lord.gems -= attire.gems;
        give(realm, lord, attire);
        return Reply.OK;
    }
}
