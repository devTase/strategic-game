package org.hsh.games.aoe.realm;

import java.util.List;

/** Raises the ring of light, lets it grow with the town, and ends it. A small town has one all the time. */
final class Wards {
    static final int TICKS = 6000;
    /** After the end of a ring the next free one comes after this time. */
    static final int REST = 6000;
    /** The price of a ring that is not ready, or of more time for the one that is there. */
    static final int GEMS = 10;
    private static final int WARNING = 600;
    /** Buildings that are farther from the town center than this are outside. Spikes need no protection. */
    private static final double REACH = 26;
    private static final double LEAST = 12;
    /** Free land around the last building, and between the ring and the buildings of other towns. */
    private static final double EDGE = 2;
    private static final double GAP = 4;
    private static final int PUSH = 30;

    private final Realm realm;

    Wards(Realm realm) {
        this.realm = realm;
    }

    /** The gems for a ring or for more time now. */
    int price() {
        return realm.ward != null || realm.ticks() < realm.wardReadyAt ? GEMS : 0;
    }

    Reply raise(Lord lord) {
        Site home = home();
        int gems = price();
        if (lord.id != Realm.PLAYER || home == null) return Reply.no("You need a town center.");
        if (realm.thrones.isHolder(lord.id)) return Reply.no("Who sits on the black throne has no ring of light.");
        if (realm.ward != null && realm.ward.isShelter) return Reply.no("Your town is safe until level " + Upgrades.SAFE + ".");
        if (lord.gems < gems) return Reply.no("You need " + (gems - lord.gems) + " more gems.");
        lord.gems -= gems;
        if (realm.ward != null) {
            realm.ward.until += TICKS;
            return Reply.OK;
        }
        begin(home);
        lord.tell(Notice.Tone.GOOD, "A ring of light protects your town.", -1, -1);
        return Reply.OK;
    }

    private void begin(Site home) {
        realm.ward = new Ward(realm.ticks() + TICKS);
        fit(home);
        expel();
        realm.siege.flee();
    }

    private boolean isSmall(Site home) {
        return realm.hasShelter && home != null && realm.upgrades.town(realm.lords.getFirst()) < Upgrades.SAFE;
    }

    /** Who attacks somebody waits for a new shelter as long as for a new ring. A ring from before becomes a shelter. */
    private void shelter(Lord lord, Site home) {
        boolean isSmall = isSmall(home);
        if (isSmall && realm.ward == null && realm.ticks() >= realm.wardReadyAt) begin(home);
        if (realm.ward == null) return;
        if (isSmall) realm.ward.until = realm.ticks() + TICKS;
        else if (realm.ward.isShelter) lord.tell(Notice.Tone.ALARM, "Your town is level " + Upgrades.SAFE + ". Enemies can attack it when the ring of light goes away.", -1, -1);
        realm.ward.isShelter = isSmall;
    }

    /** One time each second. */
    void advance() {
        Lord lord = realm.lords.getFirst();
        Site home = home();
        shelter(lord, home);
        Ward ward = realm.ward;
        if (ward == null) return;
        if (home == null || realm.ticks() >= ward.until) {
            end();
            lord.tell(Notice.Tone.ALARM, "The ring of light is gone.", -1, -1);
            return;
        }
        if (ward.until - realm.ticks() == WARNING) lord.tell(Notice.Tone.ALARM, "The ring of light goes away in one minute.", -1, -1);
        fit(home);
        expel();
    }

    /** Who attacks the buildings of another town loses the ring. */
    void breakBy(int owner) {
        if (realm.ward == null || owner != Realm.PLAYER) return;
        end();
        realm.lords.getFirst().tell(Notice.Tone.ALARM, realm.hasShelter && isSmall(home()) ? "You attack a town, so your ring of light breaks. It comes back after 10 minutes." : "You attack a town, so your ring of light breaks.", -1, -1);
    }

    /** Who takes the throne of the black tower can be attacked. */
    void giveUp() {
        if (realm.ward == null) return;
        end();
        realm.lords.getFirst().tell(Notice.Tone.ALARM, "The black throne puts out your ring of light.", -1, -1);
    }

    /** Also the free ring does not come while the town is on the throne. */
    void keepAway() {
        realm.wardReadyAt = Math.max(realm.wardReadyAt, realm.ticks() + WARNING);
    }

    private void end() {
        realm.ward = null;
        realm.wardReadyAt = realm.ticks() + REST;
    }

    private Site home() {
        return realm.census.sites(Realm.PLAYER).stream().filter(s -> s.owner == Realm.PLAYER && s.isReady && s.structure == Structure.TOWN_CENTER).findFirst().orElse(null);
    }

    /** The ring goes around all buildings near the town center, but never into another town. */
    private void fit(Site home) {
        double radius = LEAST;
        double most = Double.MAX_VALUE;
        for (Site site : realm.sites.values()) {
            double gap = Math.hypot(site.centreX() - home.centreX(), site.centreY() - home.centreY());
            if (site.owner == Realm.PLAYER && gap <= REACH && site.structure != Structure.SPIKES) radius = Math.max(radius, gap + site.structure.size * .7 + EDGE);
            else if (site.owner > Realm.PLAYER) most = Math.min(most, gap - GAP);
        }
        realm.ward.x = home.centreX();
        realm.ward.y = home.centreY();
        realm.ward.radius = Math.min(radius, most);
    }

    /** The light pushes every enemy out. Deer are no enemies, and ships cannot hurt the town. */
    private void expel() {
        for (Unit unit : List.copyOf(realm.units.values())) {
            if (unit.kind != Kind.DEER && !unit.kind.isShip() && realm.isWarded(unit.owner, unit.x, unit.y)) push(unit);
        }
    }

    private void push(Unit unit) {
        Ward ward = realm.ward;
        double side = Math.atan2(unit.y - ward.y, unit.x - ward.x);
        for (int far = 1; far < PUSH; far++) {
            for (int i = 0; i < 16; i++) {
                // First straight out, then a little more to each side.
                int step = (i % 2 == 0 ? i : -i - 1) / 2;
                double turn = side + step * .1;
                int x = (int) (ward.x + Math.cos(turn) * (ward.radius + far));
                int y = (int) (ward.y + Math.sin(turn) * (ward.radius + far));
                if (!realm.isOpen(x, y, unit.owner)) continue;
                realm.census.jump();
                unit.x = x + .5;
                unit.y = y + .5;
                unit.rest();
                // Who lives in the ring needs a new place. The others go back to their old one.
                if (!ward.covers(unit.homeX, unit.homeY)) return;
                unit.homeX = unit.x;
                unit.homeY = unit.y;
                return;
            }
        }
    }
}
