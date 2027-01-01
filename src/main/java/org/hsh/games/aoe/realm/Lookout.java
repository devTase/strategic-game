package org.hsh.games.aoe.realm;

/** What each town sees now, and the land and the buildings that it remembers. */
final class Lookout {
    /** Ticks between two looks at what each player sees. */
    private static final int TICKS = 5;
    /** The same for the rivals of a world. */
    private static final int WORLD_TICKS = 15;
    /** The player knows the land around another town center up to this distance. */
    private static final int TOWN_NEWS = 13;

    private final Realm realm;

    Lookout(Realm realm) {
        this.realm = realm;
    }

    /** The towns of a world take turns, or a look of all of them would stop the game for a moment. */
    void advance() {
        int tick = realm.ticks();
        if (!realm.isWorld()) {
            if (tick % TICKS == 0) look();
            return;
        }
        for (Lord lord : realm.lords) if ((tick + lord.id) % (lord.id == Realm.PLAYER ? TICKS : WORLD_TICKS) == 0) look(lord);
    }

    void look() {
        realm.lords.forEach(this::look);
    }

    private void look(Lord lord) {
        Sight view = new Sight(realm.size);
        boolean isNew = false;
        for (Lord friend : realm.lords) {
            if (friend != lord && !realm.envoys.standsWith(friend.id, lord.id)) continue;
            for (Unit unit : realm.census.units(friend.id)) isNew |= see(lord, view, unit.x, unit.y, unit.kind.sight + friend.learned(Research.SPYGLASS) + realm.stable.knacks.sight(unit));
            for (Site site : realm.census.sites(friend.id)) isNew |= see(lord, view, site.centreX(), site.centreY(), site.isReady ? site.structure.sight : 2);
        }
        lord.view = view;
        if (lord.id == Realm.PLAYER) isNew |= hear(lord);
        for (Unit unit : Beacon.seen(realm, lord)) isNew |= see(lord, view, unit.x, unit.y, 1);
        if (isNew) lord.exploredRevision = ++realm.revision;
    }

    /** Travellers tell the player about the other towns: where they are, and what they build. They do not tell about people. */
    private boolean hear(Lord lord) {
        boolean isNew = false;
        for (Lord other : realm.lords) if (other != lord && World.hears(realm, lord.id, other.id)) isNew |= hear(lord, other);
        return isNew;
    }

    private boolean hear(Lord lord, Lord other) {
        boolean isNew = false;
        for (Site site : realm.census.sites(other.id)) {
            if (!lord.heard.add(site.id)) continue;
            lord.seen.add(site.id);
            isNew |= see(lord, null, site.centreX(), site.centreY(), site.structure == Structure.TOWN_CENTER ? TOWN_NEWS : site.structure.size + 2);
        }
        return isNew;
    }

    /** This town knows the land around a place from now on, also if nobody was there. */
    void explore(Lord lord, int x, int y, int radius) {
        if (see(lord, null, x, y, radius)) lord.exploredRevision = ++realm.revision;
    }

    /** @param view null if nobody is there now */
    private boolean see(Lord lord, Sight view, double x, double y, int radius) {
        boolean isNew = false;
        double far = (radius + .3) * (radius + .3);
        int right = Math.min(realm.size - 1, (int) x + radius);
        int bottom = Math.min(realm.size - 1, (int) y + radius);
        for (int ty = Math.max(0, (int) y - radius); ty <= bottom; ty++) {
            for (int tx = Math.max(0, (int) x - radius); tx <= right; tx++) {
                double dx = tx + .5 - x;
                double dy = ty + .5 - y;
                if (dx * dx + dy * dy > far) continue;
                if (view != null && view.add(tx, ty)) meet(lord, realm.siteAt(tx, ty));
                if (!lord.known.add(tx, ty)) continue;
                isNew = true;
                learn(lord, tx, ty);
                if (view != null) lord.fair.did(Merit.LAND, 1);
            }
        }
        return isNew;
    }

    private static void meet(Lord lord, Site site) {
        if (site != null && site.owner != lord.id) lord.seen.add(site.id);
    }

    /** A tile that this town did not know before. */
    private void learn(Lord lord, int x, int y) {
        if (lord.id == Realm.PLAYER) lord.known.stamp(x, y, realm.revision + 1);
        Node node = realm.nodeAt(x, y);
        if (node == null) return;
        realm.touch(node);
        Den den = lord.id == Realm.PLAYER ? Den.of(node.growth) : null;
        if (den != null) lord.tell(Notice.Tone.NEWS, "You know a dungeon: " + den.label + ".", node.x + .5, node.y + .5);
    }
}
