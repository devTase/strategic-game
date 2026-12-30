package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/** Checks and does the orders of one player. An order examines everything first and changes the realm last. */
final class Orders {
    private static final int MAX_QUEUE = 10;
    private static final double MONK_GAP = 4;
    /** Tiles of the longest wall of one order. */
    static final int MAX_WALL = 80;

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
            case Order.Wall o -> wall(o);
            case Order.Help o -> help(o);
            case Order.Attack o -> attack(o);
            case Order.Deliver o -> deliver(o);
            case Order.Stop o -> stop(o);
            case Order.Enter o -> enter(o);
            case Order.Leave o -> leave(o);
            case Order.Train o -> train(o);
            case Order.Advance o -> advance(o);
            case Order.Improve o -> improve(o);
            case Order.Cancel o -> cancel(o);
            case Order.Rally o -> rally(o);
            case Order.Remove o -> remove(o);
            case Order.Research o -> research(o);
            case Order.Trade o -> trade(o);
            case Order.OpenChest o -> openChest(o);
            case Order.Summon o -> summon(o);
            case Order.Equip o -> equip(o);
            case Order.SellGear o -> sellGear(o);
            case Order.Form o -> form(o);
            case Order.Refill o -> refill(o);
            case Order.Send o -> send(o);
            case Order.Recall o -> recall(o);
            case Order.Buy o -> buy(o);
            case Order.Renew o -> renew();
            case Order.TakeGift o -> takeGift();
            case Order.Claim o -> claim(o);
            case Order.Route o -> route(o);
            case Order.Escort o -> escort(o);
            case Order.Propose o -> realm.envoys.propose(lord, o.lord(), o.wish(), o.price());
            case Order.Answer o -> realm.envoys.answer(lord, o.lord(), o.isYes());
            case Order.EndPeace o -> realm.envoys.end(lord, o.lord());
            case Order.Explore o -> explore(o);
            case Order.Challenge o -> challenge(o);
            case Order.GreatBlow o -> greatBlow();
            case Order.LiftShield o -> liftShield();
            case Order.LeaveArena o -> leaveArena();
            case Order.CallToArms o -> realm.envoys.call(lord, o.lord(), realm.units.get(o.boss()));
            case Order.AnswerCall o -> realm.envoys.answerCall(lord, o.lord(), o.isYes(), o.reason());
            case Order.OpenDoor o -> openDoor(o);
            case Order.WarCry o -> cry();
            case Order.ClimbOut o -> climbOut();
            case Order.Hatch o -> hatch(o);
            case Order.Follow o -> follow(o);
            case Order.ReadMap o -> readMap();
            case Order.TakeMedal o -> takeMedal(o);
            case Order.RaiseWard o -> realm.wards.raise(lord);
            case Order.UsePower o -> realm.powers.use(lord, o.hero());
            case Order.Decide o -> realm.tales.decide(lord, o.choice(), o.hero());
            case Order.Give o -> realm.envoys.give(lord, o.lord(), o.stuff());
        };
    }

    /** The own units of an order. Some can be dead since the player gave it. */
    private List<Unit> own(List<Integer> ids) {
        return ids.stream().distinct().map(realm.units::get).filter(Objects::nonNull).filter(u -> u.owner == lord.id && u.pet == null).toList();
    }

    private List<Unit> villagers(List<Integer> ids) {
        return own(ids).stream().filter(u -> u.kind == Kind.VILLAGER).toList();
    }

    private Site ownSite(int id) {
        Site site = realm.sites.get(id);
        return site != null && site.owner == lord.id ? site : null;
    }

    private Reply move(Order.Move o) {
        return move(o, false);
    }

    private Reply move(Order.Move o, boolean isMarch) {
        List<Unit> group = own(o.units());
        if (group.isEmpty()) return Reply.no("Select units first.");
        if (!realm.isInside((int) o.x(), (int) o.y())) return Reply.no("That is outside the map.");
        realm.send(group, o.x(), o.y(), isMarch);
        // A complete squad stays together, so all have the speed of the slowest one.
        int squad = group.getFirst().squad;
        if (squad != 0 && group.size() > 1 && group.stream().allMatch(u -> u.squad == squad)) {
            double pace = group.stream().mapToDouble(realm.might::speed).min().orElse(0);
            group.forEach(u -> u.pace = pace);
        }
        return Reply.OK;
    }

    private Reply march(Order.March o) {
        Reply reply = move(new Order.Move(o.units(), o.x(), o.y()), true);
        if (!reply.ok()) return reply;
        for (Unit unit : own(o.units())) {
            unit.marchX = unit.homeX;
            unit.marchY = unit.homeY;
        }
        return reply;
    }

    private Reply gather(Order.Gather o) {
        Node fish = realm.nodes.get(o.target());
        boolean isFish = fish != null && fish.growth == Growth.FISH;
        List<Unit> group = isFish ? own(o.units()).stream().filter(u -> u.kind == Kind.FISHING_BOAT).toList() : villagers(o.units());
        if (isFish && group.isEmpty()) return Reply.no("You need a fishing boat.");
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
        if (Den.of(node.growth) != null) return Reply.no("Only a hero can lead people into a dungeon.");
        if (node.growth == Growth.CHEST) return Reply.no("Only a hero can open a chest.");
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
        Folk folk = Folk.of(structure);
        if (folk != null && folk != lord.folk) return Reply.no("Only the " + folk.label + " can build this.");
        String obstacle = realm.obstacle(lord, structure, o.x(), o.y());
        if (obstacle != null) return Reply.no(obstacle);
        Price price = structure.price(lord.age);
        if (!lord.canPay(price)) return Reply.no(lord.missing(price));
        Site site = found(structure, price, o.x(), o.y());
        group.forEach(u -> labour.startBuilding(u, site));
        return Reply.OK;
    }

    private Site found(Structure structure, Price price, int x, int y) {
        // A gate, a tower or a cauldron takes the place of a piece of the wall.
        Site wall = realm.siteAt(x, y);
        if (wall != null) {
            if (!wall.isReady) lord.refund(wall.paid());
            realm.remove(wall);
        }
        lord.pay(price);
        Site site = realm.place(lord.id, structure, x, y);
        site.paid = price;
        if (!site.isFlat()) realm.clear(site);
        return site;
    }

    private Reply wall(Order.Wall o) {
        List<Unit> group = villagers(o.units());
        if (group.isEmpty()) return Reply.no("Only villagers build.");
        if (!realm.isInside(o.fromX(), o.fromY()) || !realm.isInside(o.toX(), o.toY())) return Reply.no("That is outside the map.");
        List<int[]> line = line(o.fromX(), o.fromY(), o.toX(), o.toY());
        if (line.size() > MAX_WALL) return Reply.no("This wall is too long. Build it in two parts.");
        Structure piece = o.piece();
        if (piece != Structure.WALL && piece != Structure.SPIKES) return Reply.no("You cannot build a line of this.");
        if (piece.age.compareTo(lord.age) > 0) return Reply.no("You need the " + piece.age.label + ".");
        List<int[]> free = line.stream().filter(t -> realm.obstacle(lord, piece, t[0], t[1]) == null).toList();
        if (free.isEmpty()) return Reply.no(realm.obstacle(lord, piece, o.toX(), o.toY()));
        Price price = piece.price(lord.age);
        Price all = price.times(free.size());
        if (!lord.canPay(all)) return Reply.no(lord.missing(all));
        List<Site> pieces = free.stream().map(t -> found(piece, price, t[0], t[1])).toList();
        for (int i = 0; i < group.size(); i++) labour.startBuilding(group.get(i), pieces.get(i * pieces.size() / group.size()));
        return Reply.OK;
    }

    /** First the diagonal part and then the straight one. The page draws the same line. */
    static List<int[]> line(int fromX, int fromY, int toX, int toY) {
        List<int[]> tiles = new ArrayList<>();
        int x = fromX;
        int y = fromY;
        tiles.add(new int[]{x, y});
        while (x != toX || y != toY) {
            x += Integer.signum(toX - x);
            y += Integer.signum(toY - y);
            tiles.add(new int[]{x, y});
        }
        return tiles;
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
        int owner = enemy != null ? enemy.owner : site != null ? site.owner : Realm.WILD;
        if (owner != lord.id && !realm.isEnemy(lord.id, owner)) return Reply.no((realm.isAlly(lord.id, owner) ? "%s is your ally." : "You have a truce with %s.").formatted(realm.lords.get(owner).name()));
        boolean isKnown = enemy != null ? enemy.owner != lord.id && realm.isVisible(lord.id, enemy.x, enemy.y)
                : site != null && site.owner != lord.id && realm.knows(lord, site);
        if (!isKnown) return Reply.no("You do not see this target.");
        boolean isDeer = enemy != null && enemy.kind == Kind.DEER;
        List<Unit> group = isDeer ? villagers(o.units()) : own(o.units()).stream().filter(u -> u.kind.attack > 0 || u.kind == Kind.MONK).toList();
        if (group.isEmpty()) return Reply.no(isDeer ? "Only villagers hunt." : "Select units first.");
        double x = enemy != null ? enemy.x : site.centreX();
        double y = enemy != null ? enemy.y : site.centreY();
        List<Unit> able = group.stream().filter(u -> realm.canReach(u, enemy, site)).toList();
        if (able.isEmpty()) return Reply.no("They cannot reach this target.");
        for (Unit unit : able) {
            if (unit.kind == Kind.MONK) {
                // A monk does not fight, but it follows the soldiers.
                double gap = Math.max(1, Math.hypot(x - unit.x, y - unit.y));
                double part = Math.max(0, gap - MONK_GAP) / gap;
                realm.send(List.of(unit), unit.x + (x - unit.x) * part, unit.y + (y - unit.y) * part);
                continue;
            }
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
        List<Unit> group = own(o.units()).stream().filter(u -> u.kind.isWorker() && u.kind.isShip() == (site.structure == Structure.DOCK) && u.amount > 0 && site.structure.takes().contains(u.load)).toList();
        if (group.isEmpty()) return Reply.no("Nobody has something for this building.");
        group.forEach(u -> labour.deliver(u, site));
        return Reply.OK;
    }

    private Reply stop(Order.Stop o) {
        own(o.units()).forEach(labour::end);
        return Reply.OK;
    }

    private Reply route(Order.Route o) {
        Site site = realm.sites.get(o.site());
        if (site == null || site.owner == Realm.WILD || site.owner != lord.id && !realm.knows(lord, site)) return Reply.no("You do not know this place.");
        return realm.caravans.send(lord, own(o.units()), site);
    }

    private Reply escort(Order.Escort o) {
        Unit charge = realm.units.get(o.unit());
        if (charge == null || charge.owner != lord.id) return Reply.no("This is not yours.");
        List<Unit> group = own(o.units()).stream().filter(u -> u.kind.isSoldier() && u.kind.isShip() == charge.kind.isShip() && u != charge).toList();
        if (group.isEmpty()) return Reply.no(charge.kind.isShip() ? "Only warships can escort a ship." : "Only soldiers can escort somebody.");
        for (Unit unit : group) {
            unit.rest();
            unit.job = 0;
            unit.task = Task.ESCORT;
            unit.target = unit.charge = charge.id;
        }
        return Reply.OK;
    }

    private Reply enter(Order.Enter o) {
        Site site = ownSite(o.site());
        if (site == null || site.structure.guards() == 0) return Reply.no("Nobody can guard this building.");
        if (!site.isReady) return Reply.no("This building is not complete.");
        List<Unit> group = own(o.units()).stream().filter(u -> u.kind.canGuard()).toList();
        if (group.isEmpty()) return Reply.no("Only soldiers on foot can guard a tower.");
        long coming = realm.units.values().stream().filter(u -> u.task == Task.ENTER && u.target == site.id && !group.contains(u)).count();
        long free = site.structure.guards() - site.guards.size() - coming;
        if (free <= 0) return Reply.no("This tower has all its guards.");
        group.stream().sorted(Comparator.comparingDouble(u -> Math.hypot(u.x - site.centreX(), u.y - site.centreY()))).limit(free).forEach(u -> {
            u.rest();
            u.task = Task.ENTER;
            u.target = site.id;
        });
        return Reply.OK;
    }

    private Reply leave(Order.Leave o) {
        Site site = ownSite(o.site());
        List<Unit> group = site == null ? List.of() : site.guards.stream().filter(u -> o.unit() == 0 || u.id == o.unit()).toList();
        if (group.isEmpty()) return Reply.no("Nobody is on this tower.");
        realm.leave(site, group);
        return Reply.OK;
    }

    private Reply train(Order.Train o) {
        Site site = ownSite(o.site());
        Kind kind = o.kind();
        if (site == null || !site.isReady || kind.home != site.structure) return Reply.no("This building does not train that unit.");
        if (kind.age.compareTo(lord.age) > 0) return Reply.no("You need the " + kind.age.label + ".");
        return enqueue(site, Site.Item.of(kind));
    }

    private Reply advance(Order.Advance o) {
        Site site = ownSite(o.site());
        if (site == null || !site.isReady || site.structure != Structure.TOWN_CENTER) return Reply.no("Only a town center can do this.");
        if (lord.age.isLast()) return Reply.no("This is the last age.");
        boolean isStarted = realm.sites.values().stream().anyMatch(s -> s.owner == lord.id && s.queue.stream().anyMatch(i -> i.age() != null));
        if (isStarted) return Reply.no("Your town prepares for the next age already.");
        List<Structure> landmarks = lord.age.landmarks();
        long ready = landmarks.stream().filter(this::hasReady).count();
        if (ready < lord.age.landmarksNeeded()) {
            String names = landmarks.stream().map(s -> s.label.toLowerCase()).collect(Collectors.joining(", "));
            return Reply.no(landmarks.size() > lord.age.landmarksNeeded() ? "You need two of these: " + names + "." : "Build this first: " + names + ".");
        }
        int level = Upgrades.last(lord.age);
        if (realm.upgrades.town(lord) < level) return Reply.no("Your town center needs level " + level + " first.");
        return enqueue(site, Site.Item.of(lord.age.next()));
    }

    /** Starts as many levels as the town can pay. */
    private Reply improve(Order.Improve o) {
        String reason = "This has no levels.";
        boolean isStarted = false;
        for (int id : o.sites()) {
            Site site = ownSite(id);
            String obstacle = realm.upgrades.obstacle(lord, site);
            if (obstacle == null) {
                Price price = Upgrades.price(site, lord.age);
                if (!lord.canPay(price)) return isStarted ? Reply.OK : Reply.no(lord.missing(price));
                lord.pay(price);
                realm.upgrades.start(site);
                isStarted = true;
            } else reason = obstacle;
        }
        return isStarted ? Reply.OK : Reply.no(reason);
    }

    private boolean hasReady(Structure structure) {
        return realm.sites.values().stream().anyMatch(s -> s.owner == lord.id && s.isReady && s.structure == structure);
    }

    private Reply research(Order.Research o) {
        Site site = ownSite(o.site());
        if (site == null || !site.isReady || site.structure != Structure.BLACKSMITH) return Reply.no("Only a blacksmith can do this.");
        int level = lord.craft(o.craft()) + 1;
        if (level > Craft.LEVELS) return Reply.no("This is the best level.");
        if (Craft.age(level).compareTo(lord.age) > 0) return Reply.no("You need the " + Craft.age(level).label + ".");
        boolean isStarted = realm.sites.values().stream().anyMatch(s -> s.owner == lord.id && s.queue.stream().anyMatch(i -> i.craft() == o.craft()));
        if (isStarted) return Reply.no("The blacksmith works on this already.");
        return enqueue(site, Site.Item.of(o.craft(), level));
    }

    private Reply trade(Order.Trade o) {
        if (!hasReady(Structure.MARKET)) return Reply.no("You need a market.");
        if (o.stuff() == Stuff.GOLD) return Reply.no("You pay with gold.");
        int index = o.stuff().ordinal();
        int gold = Stuff.GOLD.ordinal();
        if (o.isSale()) {
            if (lord.stock[index] < Rates.AMOUNT) return Reply.no("You need " + Rates.AMOUNT + " " + o.stuff().label.toLowerCase() + ".");
            lord.stock[index] -= Rates.AMOUNT;
            lord.stock[gold] += Rates.sale(lord.rates, o.stuff());
        } else {
            Price price = new Price(0, 0, Rates.purchase(lord.rates, o.stuff()), 0);
            if (!lord.canPay(price)) return Reply.no(lord.missing(price));
            lord.pay(price);
            lord.stock[index] += Rates.AMOUNT;
        }
        Rates.move(lord.rates, o.stuff(), o.isSale());
        return Reply.OK;
    }

    private Reply openChest(Order.OpenChest o) {
        if (!hasReady(Structure.HERO_HALL)) return Reply.no("You need a hall of heroes.");
        if (o.isRoyal()) {
            if (lord.gems < Fortune.ROYAL_CHEST) return Reply.no("You need " + (Fortune.ROYAL_CHEST - lord.gems) + " more gems.");
            lord.gems -= Fortune.ROYAL_CHEST;
        } else {
            if (!lord.canPay(Fortune.CHEST)) return Reply.no(lord.missing(Fortune.CHEST));
            lord.pay(Fortune.CHEST);
        }
        realm.fortune.open(lord, o.isRoyal(), -1, -1);
        return Reply.OK;
    }

    private Reply summon(Order.Summon o) {
        Hero hero = lord.hero(o.hero());
        if (hero == null) return Reply.no("This hero is not in your town.");
        Site hall = realm.sites.values().stream().filter(s -> s.owner == lord.id && s.isReady && s.structure == Structure.HERO_HALL).findFirst().orElse(null);
        if (hall == null) return Reply.no("You need a hall of heroes.");
        if (hero.unit != 0) return Reply.no("This hero is on the map already.");
        if (hero.readyAt > realm.ticks()) return Reply.no("This hero still rests.");
        if (lord.heroesOut() >= lord.age.heroes) return Reply.no("Your town can lead " + lord.age.heroes + (lord.age.heroes == 1 ? " hero" : " heroes") + " in this age.");
        realm.summon(hero, hall);
        return Reply.OK;
    }

    private Reply equip(Order.Equip o) {
        Hero hero = lord.hero(o.hero());
        Gear gear = gear(o.gear());
        if (hero == null || gear == null) return Reply.no("This is not in your bag.");
        int before = hero.hp();
        lord.bag.remove(gear);
        Gear old = hero.gear.put(gear.slot(), gear);
        if (old != null) lord.bag.add(old);
        Unit unit = realm.units.get(hero.unit);
        if (unit != null) unit.hp = Math.clamp(unit.hp + hero.hp() - before, 1, hero.hp());
        return Reply.OK;
    }

    private Reply sellGear(Order.SellGear o) {
        Gear gear = gear(o.gear());
        if (gear == null) return Reply.no("This is not in your bag.");
        lord.bag.remove(gear);
        lord.stock[Stuff.GOLD.ordinal()] += gear.rarity().gold;
        return Reply.OK;
    }

    private Reply form(Order.Form o) {
        Squad squad = lord.squad(o.squad());
        if (squad == null) return Reply.no("There is no such squad.");
        if (squad.journey != null) return Reply.no("This squad is on a mission.");
        List<Unit> group = own(o.units()).stream().filter(u -> u.kind.canJoin()).toList();
        if (group.isEmpty() && !o.units().isEmpty()) return Reply.no("Only soldiers on land and heroes can be in a squad.");
        for (Unit unit : realm.quests.units(lord, squad.number)) unit.squad = 0;
        for (Hero hero : lord.heroes) if (hero.squad == squad.number) hero.squad = 0;
        squad.wish.clear();
        for (Unit unit : group) {
            if (unit.squad != 0) lord.squad(unit.squad).want(unit.kind, -1);
            unit.squad = squad.number;
            squad.want(unit.kind, 1);
        }
        return Reply.OK;
    }

    private Reply refill(Order.Refill o) {
        Squad squad = lord.squad(o.squad());
        if (squad == null) return Reply.no("There is no such squad.");
        Reply reply = Reply.no("Nobody is missing in this squad.");
        boolean isStarted = false;
        for (Map.Entry<Kind, Integer> missing : realm.missing(lord, squad).entrySet()) {
            Kind kind = missing.getKey();
            for (int i = 0; i < missing.getValue(); i++) {
                Site site = realm.sites.values().stream().filter(s -> s.owner == lord.id && s.isReady && s.structure == kind.home).min(Comparator.comparingInt(s -> s.queue.size())).orElse(null);
                reply = site == null ? Reply.no("You need this building: " + kind.home.label.toLowerCase() + ".") : enqueue(site, Site.Item.of(kind, squad.number));
                if (!reply.ok()) break;
                isStarted = true;
            }
        }
        return isStarted ? Reply.OK : reply;
    }

    private Reply send(Order.Send o) {
        Squad squad = lord.squad(o.squad());
        Offer offer = lord.offers.stream().filter(x -> x.id() == o.offer()).findFirst().orElse(null);
        if (squad == null) return Reply.no("There is no such squad.");
        if (offer == null) return Reply.no("This mission is not there any more.");
        if (squad.journey != null) return Reply.no("This squad is on a mission.");
        List<Unit> people = realm.quests.units(lord, squad.number);
        if (Quests.leader(people) == null) return Reply.no("A hero must lead the squad.");
        if (people.stream().anyMatch(u -> u.task == Task.FIGHT)) return Reply.no("This squad fights now.");
        if (!realm.quests.isHome(lord, people)) return Reply.no("Bring the squad to your town first.");
        if (Quests.chance(realm.quests.strength(lord, people), offer) < Quests.MIN_CHANCE) return Reply.no("This squad is too weak for the mission.");
        realm.quests.send(lord, squad, offer);
        return Reply.OK;
    }

    private Reply explore(Order.Explore o) {
        Node node = realm.nodes.get(o.node());
        if (node == null || Den.of(node.growth) == null || !lord.explored[node.y * realm.size + node.x]) return Reply.no("There is no dungeon here.");
        if (lord.delve != null) return Reply.no("Your people are in a dungeon already.");
        List<Unit> group = own(o.units());
        List<Unit> people = realm.depths.choose(group);
        if (people.stream().noneMatch(u -> u.hero != null)) return Reply.no("A hero must lead the way into a dungeon.");
        for (Unit unit : people) {
            unit.rest();
            unit.job = 0;
            unit.task = Task.ENTER;
            unit.target = node.id;
        }
        List<Unit> others = group.stream().filter(u -> !people.contains(u) && u.kind.canJoin()).toList();
        if (!others.isEmpty()) realm.send(others, node.x, node.y + 3);
        return Reply.OK;
    }

    private Reply challenge(Order.Challenge o) {
        if (realm.quests.hall(lord) == null) return Reply.no("Build a hall of heroes first.");
        if (lord.duel != null) return Reply.no("Your people are in the arena already.");
        if (o.lord() < 0 || o.lord() >= realm.lords.size() || o.lord() == lord.id) return Reply.no("There is no such town.");
        Lord other = realm.lords.get(o.lord());
        if (other.isFallen) return Reply.no("This town has fallen.");
        if (Arena.champion(other) == null) return Reply.no(other.name() + " has no hero yet.");
        if (lord.ringAt[other.id] > realm.ticks()) return Reply.no(other.name() + " must rest before the next duel.");
        List<Unit> own;
        if (o.squad() == 0) {
            Hero hero = o.hero() == null ? null : lord.hero(o.hero());
            if (hero == null) return Reply.no("You do not have this hero.");
            if (hero.unit == Hero.AWAY) return Reply.no(hero.champion.label + " is away.");
            own = realm.arena.alone(lord, hero, 1);
        } else {
            Squad squad = lord.squad(o.squad());
            if (squad == null) return Reply.no("There is no such squad.");
            if (squad.journey != null) return Reply.no("This squad is on a mission.");
            own = realm.arena.team(lord, realm.quests.units(lord, squad.number), 1);
            if (Quests.leader(own) == null) return Reply.no("A hero must lead the squad.");
            if (own.size() < 2) return Reply.no("Put some soldiers in this squad first.");
        }
        int first = own.size() + 1;
        List<Unit> theirs = o.squad() == 0 ? realm.arena.alone(other, Arena.champion(other), first) : realm.arena.team(other, own.size(), first);
        realm.arena.start(lord, other, own, theirs, o.squad() != 0);
        return Reply.OK;
    }

    /** Null if the own people fight in the arena now. */
    private Reply noDuel() {
        if (lord.duel == null || lord.duel.isOver()) return Reply.no("Your people do not fight in the arena now.");
        return realm.ticks() < lord.duel.startsAt ? Reply.no("The duel starts in a moment.") : null;
    }

    private Reply greatBlow() {
        Reply no = noDuel();
        if (no != null) return no;
        if (lord.duel.one.blowAt != 0 || lord.duel.one.fury < Arena.FULL) return Reply.no("Your hero is not ready for a great blow.");
        realm.arena.lift(lord.duel.one);
        return Reply.OK;
    }

    private Reply liftShield() {
        Reply no = noDuel();
        if (no != null) return no;
        if (lord.duel.one.guardReadyAt > realm.ticks()) return Reply.no("The shield is still heavy.");
        realm.arena.guard(lord.duel.one);
        return Reply.OK;
    }

    private Reply leaveArena() {
        if (lord.duel == null) return Reply.no("Nobody is in the arena.");
        realm.arena.leave(lord);
        return Reply.OK;
    }

    private Reply openDoor(Order.OpenDoor o) {
        if (lord.delve == null) return Reply.no("Nobody is in a dungeon.");
        if (lord.delve.isFight()) return Reply.no("First your people must win this fight.");
        if (o.door() < 0 || o.door() >= lord.delve.doors.size()) return Reply.no("There is no such door.");
        realm.depths.go(lord, o.door());
        return Reply.OK;
    }

    private Reply cry() {
        if (lord.delve == null || !lord.delve.isFight()) return Reply.no("Your people do not fight in a dungeon now.");
        if (lord.delve.cries == 0) return Reply.no("There is no war cry left.");
        if (realm.ticks() < lord.delve.cryUntil) return Reply.no("Your people hear the last war cry still.");
        realm.depths.cry(lord.delve);
        return Reply.OK;
    }

    private Reply climbOut() {
        if (lord.delve == null) return Reply.no("Nobody is in a dungeon.");
        realm.depths.leave(lord);
        return Reply.OK;
    }

    private Reply recall(Order.Recall o) {
        Squad squad = lord.squad(o.squad());
        if (squad == null || squad.journey == null) return Reply.no("This squad is not on a mission.");
        if (squad.isRecalled) return Reply.no("This squad is on its way home.");
        realm.quests.recall(squad);
        return Reply.OK;
    }

    private Reply buy(Order.Buy o) {
        Ware ware = lord.wares.stream().filter(w -> w.id() == o.ware()).findFirst().orElse(null);
        if (ware == null) return Reply.no("The merchant does not have this any more.");
        String obstacle = realm.merchant.obstacle(lord, ware);
        if (obstacle != null) return Reply.no(obstacle);
        realm.merchant.sell(lord, ware);
        return Reply.OK;
    }

    private Reply renew() {
        if (lord.id != Realm.PLAYER) return Reply.no("The merchant is not in your town.");
        if (lord.gems < Merchant.RENEW) return Reply.no("You need " + (Merchant.RENEW - lord.gems) + " more gems.");
        lord.gems -= Merchant.RENEW;
        realm.merchant.renew(lord);
        return Reply.OK;
    }

    private Reply takeGift() {
        if (!lord.isGiftReady) return Reply.no("The next gift comes tomorrow.");
        realm.daily.give(lord);
        return Reply.OK;
    }

    private Reply claim(Order.Claim o) {
        if (o.errand() < 0 || o.errand() >= lord.errands.size()) return Reply.no("There is no such task.");
        Errand errand = lord.errands.get(o.errand());
        if (errand.isPaid()) return Reply.no("You have these gems already.");
        if (!Daily.isDone(lord, errand)) return Reply.no("This task is not complete.");
        realm.daily.pay(lord, o.errand());
        return Reply.OK;
    }

    /** An egg that is not ready costs gems. */
    private Reply hatch(Order.Hatch o) {
        Egg egg = lord.eggs.stream().filter(e -> e.id() == o.egg()).findFirst().orElse(null);
        if (egg == null) return Reply.no("This egg is not in your stable.");
        int gems = egg.gems(realm.ticks());
        if (lord.gems < gems) return Reply.no("You need " + (gems - lord.gems) + " more gems.");
        lord.gems -= gems;
        realm.stable.hatch(lord, egg);
        return Reply.OK;
    }

    private Reply follow(Order.Follow o) {
        Pet pet = lord.pet(o.beast());
        if (pet == null) return Reply.no("You do not have this animal.");
        if (o.hero() != null && lord.hero(o.hero()) == null) return Reply.no("This hero is not in your town.");
        if (pet.master == o.hero()) return Reply.OK;
        // Two animals change their heroes.
        for (Pet other : lord.pets) if (o.hero() != null && other.master == o.hero()) {
            other.master = pet.master;
            realm.stable.leave(other);
        }
        pet.master = o.hero();
        realm.stable.leave(pet);
        return Reply.OK;
    }

    private Reply readMap() {
        String obstacle = realm.treasure.obstacle(lord);
        if (obstacle != null) return Reply.no(obstacle);
        if (!realm.treasure.start(lord)) return Reply.no("Nobody can read this map now.");
        lord.tell(Notice.Tone.GOOD, "The map shows a first place.", lord.hunt.circleX, lord.hunt.circleY);
        return Reply.OK;
    }

    private Reply takeMedal(Order.TakeMedal o) {
        int index = o.medal().ordinal();
        if (lord.medals[index] >= o.medal().level(lord)) return Reply.no("You do not have this medal yet.");
        lord.gems += Medal.GEMS[lord.medals[index]++];
        return Reply.OK;
    }

    private Gear gear(int id) {
        return lord.bag.stream().filter(g -> g.id() == id).findFirst().orElse(null);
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
            if (!site.isReady) lord.refund(site.paid());
            site.queue.forEach(i -> lord.refund(i.price()));
            realm.remove(site);
            return Reply.OK;
        }
        Unit unit = realm.units.get(o.id());
        if (unit == null || unit.owner != lord.id) return Reply.no("This is not yours.");
        if (unit.pet != null) return Reply.no("Nobody sends this animal away.");
        if (unit.kind == Kind.VILLAGER && realm.units.values().stream().filter(u -> u.owner == lord.id && u.kind == Kind.VILLAGER).count() == 1) {
            return Reply.no("You need your last villager.");
        }
        realm.remove(unit);
        return Reply.OK;
    }
}
