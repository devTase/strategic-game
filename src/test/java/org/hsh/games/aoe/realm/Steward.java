package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Plays a simple game, so the tests can see that a town grows and that the goals are possible. */
final class Steward {
    private static final int P = Realm.PLAYER;
    final Realm realm;
    final List<String> log = new ArrayList<>();
    private int goal;

    Steward(Realm realm) {
        this.realm = realm;
    }

    Lord lord() {
        return realm.lords.getFirst();
    }

    void play(int ticks) {
        for (int i = 0; i < ticks; i++) {
            realm.advance();
            if (realm.ticks() % 20 == 0) think();
            if (lord().goal != goal) {
                goal = lord().goal;
                log.add(Goal.values()[goal - 1] + " " + realm.ticks() / 600 + ":" + realm.ticks() % 600 / 10);
            }
        }
    }

    List<Unit> villagers() {
        return realm.units.values().stream().filter(u -> u.owner == P && u.kind == Kind.VILLAGER).toList();
    }

    List<Unit> soldiers() {
        return realm.units.values().stream().filter(u -> u.owner == P && u.kind.isSoldier() && u.kind != Kind.SCOUT && u.kind != Kind.HERO).toList();
    }

    Site site(Structure structure) {
        return realm.sites.values().stream().filter(s -> s.owner == P && s.structure == structure).findFirst().orElse(null);
    }

    private long count(Structure structure) {
        return realm.sites.values().stream().filter(s -> s.owner == P && s.structure == structure).count();
    }

    private void think() {
        Site centre = site(Structure.TOWN_CENTER);
        List<Unit> villagers = villagers();
        for (Unit unit : villagers) if (unit.task == Task.IDLE) work(unit);
        boolean wantsAge = villagers.size() >= 18 && lord().age == Age.DARK;
        if (centre.queue.isEmpty() && villagers.size() < 26 && !wantsAge) realm.execute(P, new Order.Train(centre.id, Kind.VILLAGER));
        if (wantsAge) realm.execute(P, centre.level < Upgrades.last(lord().age) ? new Order.Improve(List.of(centre.id)) : new Order.Advance(centre.id));
        boolean isBuilding = realm.sites.values().stream().anyMatch(s -> s.owner == P && !s.isReady);
        if (!isBuilding) {
            Node berries = nearest(Growth.BERRIES);
            Node tree = nearest(Growth.TREE);
            Node gold = nearest(Growth.GOLD);
            if (realm.people(P) + 4 > realm.room(P)) build(Structure.HOUSE, centre.x - 5, centre.y - 5);
            else if (count(Structure.LUMBER_CAMP) == 0 && tree != null) build(Structure.LUMBER_CAMP, tree.x, tree.y);
            else if (count(Structure.MILL) == 0 && berries != null) build(Structure.MILL, berries.x, berries.y);
            else if (count(Structure.HERO_HALL) == 0 && villagers.size() >= 9) build(Structure.HERO_HALL, centre.x - 7, centre.y);
            else if (count(Structure.BARRACKS) == 0 && villagers.size() >= 10) build(Structure.BARRACKS, centre.x + 7, centre.y + 7);
            else if (count(Structure.MINING_CAMP) == 0 && gold != null && villagers.size() >= 11) build(Structure.MINING_CAMP, gold.x, gold.y);
            else if (count(Structure.FARM) < villagers.size() / 3 && villagers.size() >= 12) build(Structure.FARM, centre.x + 5, centre.y);
            else if (lord().age == Age.FEUDAL && count(Structure.ARCHERY_RANGE) == 0) build(Structure.ARCHERY_RANGE, centre.x - 8, centre.y + 6);
        }
        Site barracks = site(Structure.BARRACKS);
        if (barracks != null && barracks.queue.isEmpty() && !wantsAge && soldiers().size() < 14) realm.execute(P, new Order.Train(barracks.id, Kind.MILITIA));
        Site range = site(Structure.ARCHERY_RANGE);
        if (range != null && range.queue.isEmpty() && soldiers().size() < 20) realm.execute(P, new Order.Train(range.id, Kind.ARCHER));
        lead();
        command(realm);
        scout();
        attack();
    }

    /** Calls a hero, sends it to the nearest chest and then home. */
    private void lead() {
        if (lord().heroesOut() == 0) for (Hero hero : lord().heroes) realm.execute(P, new Order.Summon(hero.champion));
        Unit hero = realm.units.values().stream().filter(u -> u.owner == P && u.hero != null && u.task == Task.IDLE).findFirst().orElse(null);
        Node chest = nearest(Growth.CHEST);
        if (hero != null && chest != null && lord().chests == 0) realm.execute(P, new Order.Move(List.of(hero.id), chest.x + .5, chest.y + .5));
        Site hall = site(Structure.HERO_HALL);
        if (hero != null && hall != null && lord().chests > 0 && !realm.quests.isHome(lord(), List.of(hero))) realm.execute(P, new Order.Move(List.of(hero.id), hall.centreX(), hall.centreY() + 3));
    }

    /** Puts the soldiers and heroes in the town in squad 1, and sends it on the first mission. */
    static void command(Realm realm) {
        Lord lord = realm.lords.getFirst();
        Goal goal = lord.goal < Goal.values().length ? Goal.values()[lord.goal] : null;
        if (goal != Goal.SQUAD && goal != Goal.MISSION) return;
        realm.execute(P, new Order.Form(1, realm.units.values().stream().filter(u -> u.owner == P && u.kind != Kind.VILLAGER && u.kind != Kind.SCOUT && u.task != Task.FIGHT && realm.quests.isHome(lord, List.of(u))).map(u -> u.id).toList()));
        if (goal != Goal.MISSION || lord.offers.isEmpty()) return;
        realm.execute(P, new Order.Send(1, lord.offers.getFirst().id()));
    }

    /** Sends the scout to a place that nobody knows. */
    private void scout() {
        Unit scout = realm.units.values().stream().filter(u -> u.owner == P && u.kind == Kind.SCOUT && u.task == Task.IDLE).findFirst().orElse(null);
        if (scout == null) return;
        Site centre = site(Structure.TOWN_CENTER);
        int best = -1;
        double bestGap = 1e9;
        for (int tile = 0; tile < lord().explored.length; tile += 7) {
            int x = tile % realm.size;
            int y = tile / realm.size;
            if (lord().explored[tile] || !realm.isOpen(x, y)) continue;
            double gap = Math.hypot(x - scout.x, y - scout.y) + Math.hypot(x - centre.x, y - centre.y);
            if (gap < bestGap) {
                bestGap = gap;
                best = tile;
            }
        }
        if (best >= 0) realm.execute(P, new Order.Move(List.of(scout.id), best % realm.size + .5, best / realm.size + .5));
    }

    private void attack() {
        if (soldiers().size() < 16) return;
        List<Integer> idle = soldiers().stream().filter(u -> u.task == Task.IDLE).map(u -> u.id).toList();
        Site tent = site(Structure.TENT, Realm.WILD);
        if (tent == null || idle.isEmpty()) return;
        if (!realm.execute(P, new Order.Attack(idle, tent.id)).ok()) realm.execute(P, new Order.Move(idle, tent.x + .5, tent.y - 1.5));
    }

    private Site site(Structure structure, int owner) {
        return realm.sites.values().stream().filter(s -> s.owner == owner && s.structure == structure).findFirst().orElse(null);
    }

    private void work(Unit unit) {
        long[] workers = new long[4];
        for (Unit u : villagers()) if (u.job != 0) workers[u.jobGrowth == null ? 0 : u.jobGrowth.stuff.ordinal()]++;
        Growth growth = workers[0] <= workers[1] ? Growth.BERRIES : workers[2] * 4 < villagers().size() && villagers().size() > 10 ? Growth.GOLD : Growth.TREE;
        for (Growth wish : new Growth[]{growth, Growth.TREE, Growth.BERRIES}) {
            Node node = nearest(wish);
            if (node != null && realm.execute(P, new Order.Gather(List.of(unit.id), node.id)).ok()) return;
        }
    }

    Node nearest(Growth growth) {
        Site centre = site(Structure.TOWN_CENTER);
        return realm.nodes.values().stream().filter(n -> n.growth == growth && lord().explored[n.y * realm.size + n.x])
                .min(Comparator.comparingDouble(n -> Math.hypot(n.x - centre.centreX(), n.y - centre.centreY()))).orElse(null);
    }

    Reply build(Structure structure, int x, int y) {
        List<Integer> builders = villagers().stream().limit(2).map(u -> u.id).toList();
        for (int radius = 1; radius < 12; radius++) {
            for (int ty = y - radius; ty <= y + radius; ty++) {
                for (int tx = x - radius; tx <= x + radius; tx++) {
                    if (Math.max(Math.abs(tx - x), Math.abs(ty - y)) != radius || realm.obstacle(lord(), structure, tx, ty) != null) continue;
                    return realm.execute(P, new Order.Build(builders, structure, tx, ty));
                }
            }
        }
        return Reply.no("No place");
    }
}
