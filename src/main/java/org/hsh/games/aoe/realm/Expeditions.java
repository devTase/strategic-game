package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.stream.Stream;

/**
 * The ship of the player in the unknown sea: how it leaves, sails, finds something and comes home. {@link Charts} has the
 * chart, {@link Broadsides} the fights, {@link Cargo} the load, {@link Barters} the trade and {@link Colonies} the colonies.
 */
final class Expeditions {
    static final Age AGE = Age.CASTLES;
    static final int BARRELS = 3;
    static final int MOST_BARRELS = 8;
    static final int SOLDIERS = 5;
    static final int PEOPLE = 100;
    /** What the harbour master wants for his ship. */
    static final int RENT = 400;
    private static final double DOCK_RANGE = 6;
    /** How near to a dock the people of a squad are at home. */
    private static final double QUAY = 16;
    /** No sea in this distance from the town center: no place for a dock. */
    private static final int COAST = 60;
    /** Ticks for one place of an island. */
    static final int SEARCH = 30 * Realm.TICKS_PER_SECOND;
    private static final int SURPRISE = 4;
    private static final int ISLAND_GOODS = 60;
    private static final int TREASURE_GOLD = 150;
    private static final List<Yield> SURPRISES = List.of(Yield.of(Yield.Type.GEMS, 2), Yield.of(Yield.Type.BARRELS, 1), Yield.of(Yield.Type.HULL, 10), Yield.of(Yield.Type.LESSON, 20));
    private static final List<Yield> PRIZE = List.of(Yield.of(Yield.Type.GOLD, 200), Yield.of(Yield.Type.CHEST, 1), Yield.of(Yield.Type.GEMS, 3), Yield.of(Yield.Type.LESSON, 30));
    /** A ship that loses a fight comes home with this part of its health. */
    private static final double WRECKED = .3;

    private final Realm realm;
    private final Lord lord;
    private final Atlas atlas;

    Expeditions(Realm realm, Lord lord) {
        this.realm = realm;
        this.lord = lord;
        atlas = lord.atlas;
        if (atlas.luck != null || lord.id != Realm.PLAYER) return;
        atlas.luck = new Random(seed());
        new Charts(atlas).open();
        touch();
    }

    /** Each map gives a different chart, and the same map always the same one. */
    private long seed() {
        Site home = realm.centre(lord.id);
        return home == null ? 53 : 53L * home.x + 6151L * home.y + realm.size;
    }

    /** The page needs the chart again. */
    private void touch() {
        atlas.revision = ++realm.revision;
    }

    Reply execute(SeaOrder order) {
        if (lord.id != Realm.PLAYER) return Reply.no("Only your town can do this.");
        Reply reply = switch (order) {
            case SeaOrder.Depart o -> depart(o);
            case SeaOrder.Steer o -> steer(o.mark());
            case SeaOrder.Choose o -> choose(o.way());
            case SeaOrder.Explore o -> explore(o.place());
            case SeaOrder.Engage o -> engage();
            case SeaOrder.Act o -> act(o.helm());
            case SeaOrder.TurnBack o -> turnBack();
            case SeaOrder.GoHome o -> goHome();
            case SeaOrder.Barter o -> new Barters(realm, lord).trade(o.tribe());
            case SeaOrder.Settle o -> new Colonies(realm, lord).settle();
            case SeaOrder.Raise o -> new Colonies(realm, lord).raise(o.colony(), o.hut());
            case SeaOrder.GiveUp o -> new Colonies(realm, lord).giveUp(o.colony());
        };
        if (reply.ok() && !(order instanceof SeaOrder.Act)) touch();
        return reply;
    }

    // --- The start

    /** Null if a ship can leave now, or the reason why not. */
    String obstacle(boolean isBorrowed) {
        if (lord.age.compareTo(AGE) < 0) return "You need the " + AGE.label + ".";
        if (atlas.expedition != null) return "Your ship is at sea already.";
        boolean hasDock = docks().findFirst().isPresent();
        if (!hasDock && (!isBorrowed || hasCoast())) return "Build a dock first.";
        if (!isBorrowed) return galleon() == null ? "Bring an empty galleon to your dock first." : null;
        Price rent = Price.only(Stuff.GOLD, RENT);
        return lord.canPay(rent) ? null : lord.missing(rent);
    }

    private Stream<Site> docks() {
        return realm.census.sites(lord.id).stream().filter(s -> s.owner == lord.id && s.isReady && s.structure == Structure.DOCK);
    }

    private boolean hasCoast() {
        Site home = realm.centre(lord.id);
        for (int y = home.y - COAST; y <= home.y + COAST; y++) {
            for (int x = home.x - COAST; x <= home.x + COAST; x++) if (realm.isInside(x, y) && realm.terrain(x, y) == Terrain.SEA) return true;
        }
        return false;
    }

    /** The healthiest own galleon at a dock without people on board, or null. */
    Unit galleon() {
        List<Site> docks = docks().toList();
        return realm.census.units(lord.id).stream().filter(u -> u.owner == lord.id && u.kind == Kind.GALLEON && (u.crew == null || u.crew.people.isEmpty()))
                .filter(u -> docks.stream().anyMatch(s -> Realm.gap(u, s.x, s.y, s.structure.size) <= DOCK_RANGE))
                .max(Comparator.<Unit>comparingInt(u -> u.hp).thenComparing(u -> -u.id)).orElse(null);
    }

    /** Null if this squad can go to sea, or the reason why not. */
    String obstacle(Squad squad) {
        String away = new Muster(realm, lord).away(squad);
        if (away != null) return away;
        List<Unit> people = realm.quests.units(lord, squad.number);
        if (people.isEmpty()) return "Nobody is in this squad.";
        if (Quests.leader(people) == null) return "A hero must lead the squad.";
        if (people.stream().filter(u -> u.hero == null).count() < SOLDIERS) return "Take at least " + SOLDIERS + " soldiers.";
        if (people.size() > PEOPLE) return "The ship has room for " + PEOPLE + " people.";
        if (people.stream().anyMatch(u -> u.task == Task.FIGHT)) return "This squad fights now.";
        return realm.quests.isHome(lord, afar(people)) ? null : "Bring the squad to your town first.";
    }

    /** The people who are not at a dock. A squad comes home there, so it can sail again at once. */
    private List<Unit> afar(List<Unit> people) {
        List<Site> docks = docks().toList();
        List<Unit> aboard = realm.voyages.aboard(lord.id);
        return people.stream().filter(u -> aboard.contains(u) || docks.stream().noneMatch(d -> Math.hypot(d.centreX() - u.x, d.centreY() - u.y) <= QUAY)).toList();
    }

    /** The food for so many barrels. */
    Price food(int barrels) {
        return Price.only(Stuff.FOOD, Cargo.BARREL * (atlas.isFriend(Tribe.SNAILHERDS) ? barrels - 1 : barrels));
    }

    private Reply depart(SeaOrder.Depart o) {
        Squad squad = lord.squad(o.squad());
        if (squad == null) return Reply.no("There is no such squad.");
        String obstacle = obstacle(o.isBorrowed());
        if (obstacle == null) obstacle = obstacle(squad);
        if (obstacle != null) return Reply.no(obstacle);
        if (o.barrels() < BARRELS || o.barrels() > MOST_BARRELS) return Reply.no("Load " + BARRELS + " to " + MOST_BARRELS + " barrels.");
        Integer way = new Charts(atlas).ways(0).get(o.mark());
        if (way == null) return Reply.no("The ship does not know the way.");
        Price food = food(o.barrels());
        if (!lord.canPay(food)) return Reply.no(lord.missing(food));
        lord.pay(food);
        if (o.isBorrowed()) lord.pay(Price.only(Stuff.GOLD, RENT));
        board(squad, o.isBorrowed() ? null : galleon(), o.barrels());
        sail(o.mark(), way);
        return Reply.OK;
    }

    /** The ship and its people leave the map. */
    private void board(Squad squad, Unit ship, int barrels) {
        List<Unit> people = new ArrayList<>(realm.quests.units(lord, squad.number));
        double hull = ship == null ? 1 : (double) ship.hp / ship.maxHp();
        atlas.expedition = new Expedition(++atlas.expeditions, squad.number, people, ship, hull, barrels);
        for (Unit unit : people) {
            leave(unit);
            if (unit.hero != null) unit.hero.unit = Hero.AWAY;
        }
        if (ship != null) leave(ship);
    }

    private void leave(Unit unit) {
        unit.rest();
        unit.job = 0;
        realm.units.remove(unit.id);
        realm.census.remove(unit);
    }

    // --- The ways

    /** How much faster all ways are. */
    double speed() {
        double signal = atlas.colonies.stream().mapToDouble(Colony::signal).max().orElse(0);
        return 1 + lord.estate.sail + lord.gain(Research.NEW_SAILS) + signal;
    }

    /** The real ticks of the next way, in full seconds. */
    int ticks(int way) {
        Expedition ship = atlas.expedition;
        double ticks = way / speed() * (ship == null ? 1 : ship.haste) + (ship == null ? 0 : ship.late);
        return Math.max(1, (int) Math.round(ticks / Realm.TICKS_PER_SECOND)) * Realm.TICKS_PER_SECOND;
    }

    private void sail(int mark, int way) {
        Expedition ship = atlas.expedition;
        ship.target = mark;
        ship.start(Expedition.Phase.SAILING, ticks(way));
        ship.haste = 1;
        ship.late = 0;
    }

    /** Null if the ship waits for an order at a point, or the reason why not. */
    String busy() {
        Expedition ship = atlas.expedition;
        if (ship == null) return "You have no ship at sea.";
        return switch (ship.phase) {
            case SAILING -> "The ship is on its way.";
            case EXPLORING -> "Your people explore the island.";
            case FIGHTING -> "Your ship fights now.";
            case HOMING -> "The ship is on its way home.";
            case WAITING -> null;
        };
    }

    private Reply steer(int mark) {
        String busy = busy();
        if (busy != null) return Reply.no(busy);
        Expedition ship = atlas.expedition;
        if (atlas.mark(ship.mark).isBlocked()) return Reply.no(atlas.mark(ship.mark).monster.label + " is in the way.");
        Integer way = new Charts(atlas).ways(ship.mark).get(mark);
        if (way == null) return Reply.no("The ship does not know the way.");
        if (!atlas.mark(mark).isFound && ship.barrels == 0) return Reply.no("The ship has no barrel for a new point.");
        sail(mark, way);
        return Reply.OK;
    }

    private Reply goHome() {
        Expedition ship = atlas.expedition;
        if (ship == null || ship.phase == Expedition.Phase.FIGHTING || ship.phase == Expedition.Phase.HOMING) return Reply.no(busy());
        homeward();
        return Reply.OK;
    }

    private void homeward() {
        Expedition ship = atlas.expedition;
        ship.target = 0;
        ship.start(Expedition.Phase.HOMING, ticks(Charts.home(atlas.mark(ship.mark))));
    }

    private Reply turnBack() {
        String busy = busy();
        if (busy != null) return Reply.no(busy);
        Expedition ship = atlas.expedition;
        Mark mark = atlas.mark(ship.mark);
        if (!mark.isBlocked()) return Reply.no("No monster is here.");
        if (ship.barrels == 0) return Reply.no("The ship has no barrel for this.");
        Mark before = new Charts(atlas).before(mark);
        ship.barrels--;
        sail(before.id, new Charts(atlas).ways(before.id).getOrDefault(mark.id, SEARCH));
        return Reply.OK;
    }

    // --- The time

    /** One time each second. Without a ship and a colony this costs nothing. */
    void check() {
        for (Kinship one : atlas.tribes.values()) one.left = Math.max(0, one.left - Realm.TICKS_PER_SECOND);
        if (!atlas.colonies.isEmpty()) new Colonies(realm, lord).check();
        pass(Realm.TICKS_PER_SECOND);
    }

    /** The time without the player. A choice, a fight and an island wait for him. */
    void rest(int ticks) {
        for (Kinship one : atlas.tribes.values()) one.left = Math.max(0, one.left - ticks);
        new Colonies(realm, lord).rest(ticks);
        pass(ticks);
    }

    private void pass(int ticks) {
        Expedition ship = atlas.expedition;
        if (ship == null || !ship.isMoving()) return;
        ship.left = Math.max(0, ship.left - ticks);
        if (ship.left > 0) return;
        switch (ship.phase) {
            case SAILING -> arrive(ship);
            case EXPLORING -> find(ship);
            default -> land(ship);
        }
        touch();
    }

    private void arrive(Expedition ship) {
        Mark mark = atlas.mark(ship.target);
        ship.mark = mark.id;
        ship.phase = Expedition.Phase.WAITING;
        if (mark.isFound) return;
        ship.barrels--;
        mark.isFound = true;
        Charts charts = new Charts(atlas);
        if (mark.row == Charts.ROWS && mark.sea == atlas.seas) open(charts, ship);
        if (!mark.isBlocked()) charts.show(mark);
        switch (mark.sign) {
            case EVENT -> meet(mark, charts.incident());
            case FIND -> take(mark);
            case ISLAND -> see(mark.land);
            case MONSTER -> atlas.tell(Report.Type.MONSTER, mark.monster.label, mark.monster.text, mark.monster, List.of());
            case CALM -> atlas.tell(Report.Type.CALM, "Calm water", "Nothing happens here. It is very nice.", null, List.of());
        }
    }

    /** The first ship in the last row opens the next sea. */
    private void open(Charts charts, Expedition ship) {
        charts.open();
        ship.royals++;
        atlas.tell(Report.Type.SEA, Waters.of(atlas.seas).label, Waters.of(atlas.seas).text, Waters.of(atlas.seas), List.of(Yield.of(Yield.Type.ROYAL, 1)));
    }

    private void meet(Mark mark, Incident incident) {
        mark.incident = incident;
        atlas.tell(Report.Type.EVENT, incident.label, incident.text, incident, List.of());
    }

    private void take(Mark mark) {
        mark.isDone = true;
        List<Yield> loot = mark.flotsam.loot(atlas.luck.nextInt(100) < mark.flotsam.chest);
        atlas.tell(Report.Type.FIND, mark.flotsam.label, mark.flotsam.text, mark.flotsam, new Cargo(realm, lord).take(loot));
    }

    private void see(Land land) {
        if (land.tribe == null) {
            atlas.tell(Report.Type.ISLAND, land.name, land.kind.label, land.kind, List.of());
            return;
        }
        atlas.tribes.putIfAbsent(land.tribe, new Kinship());
        atlas.tell(Report.Type.TRIBE, land.tribe.label, land.tribe.hello, land.tribe, List.of());
    }

    // --- What is at a point

    /** What is missing for this answer, or null. */
    String obstacle(Incident.Way way) {
        Expedition ship = atlas.expedition;
        boolean isPeace = way.good().yields().stream().anyMatch(y -> y.type() == Yield.Type.PEACE);
        if (isPeace && new Charts(atlas).monster(atlas.mark(ship.mark)) == null) return "No monster is near here.";
        if (way.cost() == null) return null;
        Yield cost = way.cost().scaled(lord);
        if (cost.type() == Yield.Type.BARRELS) return ship.barrels >= cost.amount() ? null : "The ship has no barrel for this.";
        return lord.canPay(cost.price()) ? null : lord.missing(cost.price());
    }

    private Reply choose(int number) {
        String busy = busy();
        if (busy != null) return Reply.no(busy);
        Expedition ship = atlas.expedition;
        Mark mark = atlas.mark(ship.mark);
        if (mark.sign != Mark.Sign.EVENT || mark.isDone) return Reply.no("Nobody waits for an answer here.");
        if (number < 0 || number >= mark.incident.ways.size()) return Reply.no("There is no such answer.");
        Incident.Way way = mark.incident.ways.get(number);
        String obstacle = obstacle(way);
        if (obstacle != null) return Reply.no(obstacle);
        pay(way, ship);
        mark.isDone = true;
        Incident.Outcome outcome = way.bad() == null || atlas.luck.nextInt(100) < way.chance() ? way.good() : way.bad();
        atlas.tell(Report.Type.EVENT, mark.incident.label, outcome.text(), mark.incident, new Cargo(realm, lord).take(outcome.yields()));
        return Reply.OK;
    }

    private void pay(Incident.Way way, Expedition ship) {
        if (way.cost() == null) return;
        Yield cost = way.cost().scaled(lord);
        if (cost.type() == Yield.Type.BARRELS) ship.barrels -= cost.amount();
        else lord.pay(cost.price());
    }

    private Reply explore(int place) {
        String busy = busy();
        if (busy != null) return Reply.no(busy);
        Expedition ship = atlas.expedition;
        Land land = atlas.mark(ship.mark).land;
        if (land == null) return Reply.no("There is no island here.");
        if (place < 0 || place >= Land.PLACES || land.explored[place]) return Reply.no("Your people know this place already.");
        ship.nook = place;
        ship.start(Expedition.Phase.EXPLORING, SEARCH);
        return Reply.OK;
    }

    private void find(Expedition ship) {
        Mark mark = atlas.mark(ship.mark);
        Land land = mark.land;
        Nook nook = land.nooks.get(ship.nook);
        ship.phase = Expedition.Phase.WAITING;
        land.explored[ship.nook] = true;
        boolean isTreasure = ship.nook == land.treasure;
        atlas.tell(isTreasure ? Report.Type.TREASURE : Report.Type.PLACE, nook.label, nook.text, land.tribe != null && isTreasure ? land.tribe.keepsake : land.kind, new Cargo(realm, lord).take(loot(land, isTreasure)));
    }

    /** What a place has. The treasure of a people is an ornament for the town. */
    private List<Yield> loot(Land land, boolean isTreasure) {
        if (isTreasure) return List.of(Yield.of(Yield.Type.GOLD, TREASURE_GOLD), Yield.of(land.tribe == null ? Yield.Type.CHEST : Yield.Type.KEEPSAKE, 1));
        if (atlas.luck.nextInt(SURPRISE) == 0) return List.of(SURPRISES.get(atlas.luck.nextInt(SURPRISES.size())));
        return List.of(Yield.of(atlas.luck.nextDouble() < Isle.FIRST ? land.kind.first : land.kind.second, ISLAND_GOODS));
    }

    // --- The fight

    private Reply engage() {
        String busy = busy();
        if (busy != null) return Reply.no(busy);
        Expedition ship = atlas.expedition;
        Mark mark = atlas.mark(ship.mark);
        if (!mark.isBlocked()) return Reply.no("No monster is here.");
        int number = ship.fight == null ? 1 : ship.fight.number + 1;
        ship.fight = Broadsides.start(number, mark.monster, Broadsides.strength(realm, ship.people), Leviathan.need(lord.age, mark.sea));
        ship.phase = Expedition.Phase.FIGHTING;
        return Reply.OK;
    }

    private Reply act(Helm helm) {
        return atlas.isFighting() ? new Broadsides(realm, lord).act(helm) : Reply.no("Your ship does not fight now.");
    }

    /** The fight is over. */
    void end(Skirmish fight) {
        Expedition ship = atlas.expedition;
        Mark mark = atlas.mark(ship.mark);
        ship.phase = Expedition.Phase.WAITING;
        switch (fight.end) {
            case WON -> {
                mark.isDone = true;
                new Charts(atlas).show(mark);
                atlas.tell(Report.Type.WIN, mark.monster.label, mark.monster.end, mark.monster, new Cargo(realm, lord).take(PRIZE));
            }
            case LOST -> lose(ship, mark.monster);
            case DIVED -> atlas.tell(Report.Type.DIVE, mark.monster.label, "It is tired and goes down. It will be back.", mark.monster, List.of());
        }
        touch();
    }

    /** A third of the goods goes into the sea. Chests, gems and all people come home. */
    private void lose(Expedition ship, Leviathan monster) {
        ship.isLost = true;
        ship.hull = WRECKED;
        for (int i = 0; i < ship.goods.length; i++) ship.goods[i] = ship.goods[i] * 2 / 3;
        atlas.tell(Report.Type.LOSS, monster.label, "The ship breaks off and turns for home. Everybody is on board.", monster, List.of());
        homeward();
    }

    // --- The end

    private void land(Expedition ship) {
        Site dock = docks().findFirst().orElse(null);
        Site centre = realm.centre(lord.id);
        Site home = dock == null || ship.ship == null ? centre : dock;
        realm.welcome(home, ship.people);
        if (ship.ship != null) anchor(ship, dock == null ? centre : dock);
        new Cargo(realm, lord).unload(home);
        atlas.expedition = null;
        atlas.tell(Report.Type.HOME, "Back from the unknown sea", "", null, List.of());
        lord.tell(ship.isLost ? Notice.Tone.ALARM : Notice.Tone.GOOD, "Squad " + ship.squad + " is back from the unknown sea.", home.centreX(), home.centreY());
    }

    /** The galleon is beside its dock again, or at the nearest coast of a town without one. */
    private void anchor(Expedition ship, Site place) {
        int tile = shore((int) place.centreX(), (int) place.centreY());
        int row = tile / realm.size;
        Unit unit = realm.add(lord.id, Kind.GALLEON, tile % realm.size + .5, row + .5);
        unit.hp = Math.max(1, (int) Math.round(ship.hull * unit.maxHp()));
        // Another ship can be at this place.
        realm.send(List.of(unit), unit.x, unit.y);
    }

    /** The nearest deep water, or the nearest river if there is none near the town. */
    private int shore(int x, int y) {
        for (int far = 0; far <= COAST; far++) {
            for (int ty = y - far; ty <= y + far; ty++) {
                for (int tx = x - far; tx <= x + far; tx++) {
                    if (Math.max(Math.abs(tx - x), Math.abs(ty - y)) == far && realm.isWater(tx, ty) && realm.terrain(tx, ty) == Terrain.SEA) return ty * realm.size + tx;
                }
            }
        }
        return realm.freeTile(x, y, true);
    }
}
