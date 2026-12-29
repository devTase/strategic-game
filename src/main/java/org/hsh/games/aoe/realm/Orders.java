package org.hsh.games.aoe.realm;

import java.util.List;
import java.util.Objects;

/** Checks and does the orders of one player. An order examines everything first and changes the realm last. */
final class Orders {
    private static final int MAX_QUEUE = 10;
    /** Buildings that a town needs before the next age. */
    private static final int BUILDINGS_FOR_AGE = 2;

    private final Realm realm;
    private final Lord lord;
    private final Labour labour;

    Orders(Realm realm, Lord lord, Labour labour) {
        this.realm = realm;
        this.lord = lord;
        this.labour = labour;
    }

    Reply execute(Order order) {
        return switch (order) {
            case Order.Move o -> move(o);
            case Order.March o -> march(o);
            case Order.Gather o -> gather(o);
            case Order.Build o -> build(o);
            case Order.Help o -> help(o);
            case Order.Attack o -> attack(o);
            case Order.Deliver o -> deliver(o);
            case Order.Stop o -> stop(o);
            case Order.Train o -> train(o);
            case Order.Advance o -> advance(o);
            case Order.Cancel o -> cancel(o);
            case Order.Rally o -> rally(o);
            case Order.Remove o -> remove(o);
        };
    }

    /** The own units of an order. Some can be dead since the player gave it. */
    private List<Unit> own(List<Integer> ids) {
        return ids.stream().distinct().map(realm.units::get).filter(Objects::nonNull).filter(u -> u.owner == lord.id).toList();
    }

    private List<Unit> villagers(List<Integer> ids) {
        return own(ids).stream().filter(u -> u.kind == Kind.VILLAGER).toList();
    }

    private Site ownSite(int id) {
        Site site = realm.sites.get(id);
        return site != null && site.owner == lord.id ? site : null;
    }

    private Reply move(Order.Move o) {
        List<Unit> group = own(o.units());
        if (group.isEmpty()) return Reply.no("Select units first.");
        if (!realm.isInside((int) o.x(), (int) o.y())) return Reply.no("That is outside the map.");
        realm.send(group, o.x(), o.y());
        return Reply.OK;
    }

    private Reply march(Order.March o) {
        Reply reply = move(new Order.Move(o.units(), o.x(), o.y()));
        if (!reply.ok()) return reply;
        for (Unit unit : own(o.units())) {
            unit.isMarching = unit.kind.isSoldier();
            unit.marchX = unit.homeX;
            unit.marchY = unit.homeY;
        }
        return reply;
    }

    private Reply gather(Order.Gather o) {
        List<Unit> group = villagers(o.units());
        if (group.isEmpty()) return Reply.no("Only villagers gather.");
        Site farm = ownSite(o.target());
        if (farm != null) {
            if (farm.structure != Structure.FARM || !farm.isReady) return Reply.no("Nothing to gather here.");
            Unit farmer = labour.farmer(farm, null);
            if (farmer != null && !group.contains(farmer) && group.size() == 1) return Reply.no("This farm has a farmer.");
            // Each other villager of the group finds a free farm near this one.
            group.forEach(u -> labour.startFarm(u, farm));
            return Reply.OK;
        }
        Node node = realm.nodes.get(o.target());
        if (node == null || !lord.explored[node.y * realm.size + node.x]) return Reply.no("Nothing to gather here.");
        boolean canWork = false;
        for (Unit unit : group) {
            boolean hasWork = labour.start(unit, node);
            if (!hasWork) labour.end(unit);
            canWork |= hasWork;
        }
        return canWork ? Reply.OK : Reply.no("There is no way to that place.");
    }

    private Reply build(Order.Build o) {
        List<Unit> group = villagers(o.units());
        if (group.isEmpty()) return Reply.no("Only villagers build.");
        Structure structure = o.structure();
        if (structure.age == null) return Reply.no("You cannot build this.");
        if (structure.age.compareTo(lord.age) > 0) return Reply.no("You need the " + structure.age.label + ".");
        String obstacle = realm.obstacle(lord, structure, o.x(), o.y());
        if (obstacle != null) return Reply.no(obstacle);
        if (!lord.canPay(structure.price)) return Reply.no(lord.missing(structure.price));
        lord.pay(structure.price);
        Site site = realm.place(lord.id, structure, o.x(), o.y());
        group.forEach(u -> labour.startBuilding(u, site));
        if (structure != Structure.FARM) realm.clear(site);
        return Reply.OK;
    }

    private Reply help(Order.Help o) {
        List<Unit> group = villagers(o.units());
        Site site = ownSite(o.site());
        if (group.isEmpty()) return Reply.no("Only villagers build.");
        if (site == null || site.isReady && !site.isDamaged()) return Reply.no("Nothing to build here.");
        group.forEach(u -> labour.startBuilding(u, site));
        return Reply.OK;
    }

    private Reply attack(Order.Attack o) {
        Unit enemy = realm.units.get(o.target());
        Site site = realm.sites.get(o.target());
        boolean isKnown = enemy != null ? enemy.owner != lord.id && realm.isVisible(lord.id, enemy.x, enemy.y)
                : site != null && site.owner != lord.id && realm.knows(lord, site);
        if (!isKnown) return Reply.no("You do not see this target.");
        boolean isDeer = enemy != null && enemy.kind == Kind.DEER;
        List<Unit> group = isDeer ? villagers(o.units()) : own(o.units());
        if (group.isEmpty()) return Reply.no(isDeer ? "Only villagers hunt." : "Select units first.");
        for (Unit unit : group) {
            unit.rest();
            unit.job = 0;
            unit.task = Task.FIGHT;
            unit.target = o.target();
        }
        return Reply.OK;
    }

    private Reply deliver(Order.Deliver o) {
        Site site = ownSite(o.site());
        if (site == null || !site.isReady) return Reply.no("This building is not complete.");
        List<Unit> group = villagers(o.units()).stream().filter(u -> u.amount > 0 && site.structure.takes().contains(u.load)).toList();
        if (group.isEmpty()) return Reply.no("Nobody has something for this building.");
        group.forEach(u -> labour.deliver(u, site));
        return Reply.OK;
    }

    private Reply stop(Order.Stop o) {
        own(o.units()).forEach(labour::end);
        return Reply.OK;
    }

    private Reply train(Order.Train o) {
        Site site = ownSite(o.site());
        Kind kind = o.kind();
        if (site == null || !site.isReady || kind.home != site.structure) return Reply.no("This building does not train that unit.");
        if (kind.age.compareTo(lord.age) > 0) return Reply.no("You need the " + kind.age.label + ".");
        return enqueue(site, new Site.Item(kind, null));
    }

    private Reply advance(Order.Advance o) {
        Site site = ownSite(o.site());
        if (site == null || !site.isReady || site.structure != Structure.TOWN_CENTER) return Reply.no("Only a town center can do this.");
        if (lord.age.isLast()) return Reply.no("This is the last age.");
        boolean isStarted = realm.sites.values().stream().anyMatch(s -> s.owner == lord.id && s.queue.stream().anyMatch(i -> i.age() != null));
        if (isStarted) return Reply.no("Your town prepares for the next age already.");
        long kinds = realm.sites.values().stream().filter(s -> s.owner == lord.id && s.isReady && s.structure.age == Age.DARK)
                .map(s -> s.structure).filter(s -> s != Structure.HOUSE && s != Structure.FARM).distinct().count();
        if (kinds < BUILDINGS_FOR_AGE) return Reply.no("You need two of these: mill, lumber camp, mining camp, barracks.");
        return enqueue(site, new Site.Item(null, lord.age.next()));
    }

    private Reply enqueue(Site site, Site.Item item) {
        if (site.queue.size() >= MAX_QUEUE) return Reply.no("The queue is full.");
        if (!lord.canPay(item.price())) return Reply.no(lord.missing(item.price()));
        lord.pay(item.price());
        site.queue.add(item);
        return Reply.OK;
    }

    private Reply cancel(Order.Cancel o) {
        Site site = ownSite(o.site());
        if (site == null || o.index() < 0 || o.index() >= site.queue.size()) return Reply.no("This is ready already.");
        lord.refund(site.queue.remove(o.index()).price());
        if (o.index() == 0) site.progress = 0;
        site.isWaitingForRoom = false;
        return Reply.OK;
    }

    private Reply rally(Order.Rally o) {
        Site site = ownSite(o.site());
        if (site == null || !realm.isInside((int) o.x(), (int) o.y())) return Reply.no("That is outside the map.");
        site.rallyX = o.x();
        site.rallyY = o.y();
        site.rallyNode = o.node();
        return Reply.OK;
    }

    private Reply remove(Order.Remove o) {
        Site site = ownSite(o.id());
        if (site != null) {
            boolean isLastCentre = site.structure == Structure.TOWN_CENTER && realm.sites.values().stream().filter(s -> s.owner == lord.id && s.structure == Structure.TOWN_CENTER).count() == 1;
            if (isLastCentre) return Reply.no("You need your last town center.");
            if (!site.isReady) lord.refund(site.structure.price);
            site.queue.forEach(i -> lord.refund(i.price()));
            realm.remove(site);
            return Reply.OK;
        }
        Unit unit = realm.units.get(o.id());
        if (unit == null || unit.owner != lord.id) return Reply.no("This is not yours.");
        if (unit.kind == Kind.VILLAGER && realm.units.values().stream().filter(u -> u.owner == lord.id && u.kind == Kind.VILLAGER).count() == 1) {
            return Reply.no("You need your last villager.");
        }
        realm.remove(unit);
        return Reply.OK;
    }
}
