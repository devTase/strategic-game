package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/** What one player sees, as maps and lists for the page. It never contains a unit that the player cannot see. */
public final class RealmView {
    private RealmView() {
    }

    /** Names, prices and sizes, and the ground. They never change, so the page asks for them one time. */
    public static Map<String, Object> rules(Realm realm) {
        Map<String, Object> structures = new LinkedHashMap<>();
        for (Structure s : Structure.values()) {
            Map<String, Object> one = new LinkedHashMap<>();
            one.put("label", s.label);
            one.put("age", s.age == null ? -1 : s.age.ordinal());
            one.put("size", s.size);
            one.put("hp", s.hp);
            one.put("work", s.work);
            one.put("price", price(s.price));
            one.put("sight", s.sight);
            one.put("effect", s.effect);
            one.put("range", s.arrows() > 0 ? s.range() : 0);
            one.put("guards", s.guards());
            one.put("takes", s.takes().stream().map(Stuff::ordinal).toList());
            if (s.hasMaterial()) one.put("ages", Arrays.stream(Age.values()).map(a -> Map.of("label", s.label(a), "hp", s.hp(a), "price", price(s.price(a)))).toList());
            one.put("isBarrier", s.isBarrier());
            one.put("fitsInWall", s.fitsInWall());
            one.put("room", s.room);
            one.put("folk", Folk.of(s));
            if (s.perk() != null) one.put("perk", Map.of("label", s.perk().label, "percent", s.perk().percent));
            structures.put(s.name(), one);
        }
        Map<String, Object> kinds = new LinkedHashMap<>();
        for (Kind k : Kind.values()) {
            Map<String, Object> one = new LinkedHashMap<>();
            one.put("label", k.label);
            one.put("home", k.home);
            one.put("age", k.age == null ? -1 : k.age.ordinal());
            one.put("price", price(k.price));
            one.put("hp", k.hp);
            one.put("attack", k.attack);
            one.put("armour", k.armour);
            one.put("reach", k.reach);
            one.put("sight", k.sight);
            one.put("isRider", k.isRider());
            one.put("isMachine", k.isMachine());
            one.put("canGuard", k.canGuard());
            one.put("isShip", k.isShip());
            one.put("isTrader", k.isTrader());
            one.put("isWorker", k.isWorker());
            one.put("isSoldier", k.isSoldier());
            one.put("isTame", k.isTame());
            one.put("folk", Folk.of(k));
            kinds.put(k.name(), one);
        }
        Map<String, Object> growths = new LinkedHashMap<>();
        for (Growth g : Growth.values()) growths.put(g.name(), Map.of("label", g.label, "stuff", g.stuff == null ? -1 : g.stuff.ordinal(), "blocks", g.blocks));
        List<Object> ages = new ArrayList<>();
        for (Age a : Age.values()) ages.add(Map.of("id", a.name(), "label", a.label, "price", price(a.price), "people", a.people, "bonus", a.bonus, "heroes", a.heroes,
                "landmarks", a.landmarks().stream().map(s -> s.label).toList(), "landmarksNeeded", a.landmarksNeeded()));
        Map<String, Object> crafts = new LinkedHashMap<>();
        for (Craft c : Craft.values()) {
            List<Object> levels = new ArrayList<>();
            for (int level = 1; level <= Craft.LEVELS; level++) levels.add(Map.of("price", price(c.price(level)), "age", Craft.age(level).ordinal()));
            crafts.put(c.name(), Map.of("label", c.label, "effect", c.effect, "levels", levels));
        }
        Map<String, Object> heroes = new LinkedHashMap<>();
        for (Champion c : Champion.values()) {
            heroes.put(c.name(), Map.of("label", c.label, "title", c.title, "rarity", c.rarity, "talent", c.talent.effect, "reach", c.reach));
        }
        Map<String, Object> rules = new LinkedHashMap<>();
        rules.put("size", realm.size);
        rules.put("names", realm.lords.stream().map(Lord::name).toList());
        rules.put("ticksPerSecond", Realm.TICKS_PER_SECOND);
        rules.put("structures", structures);
        rules.put("kinds", kinds);
        rules.put("growths", growths);
        rules.put("ages", ages);
        rules.put("crafts", crafts);
        rules.put("levels", Map.of("most", Upgrades.MOST, "safe", Upgrades.SAFE, "last", Arrays.stream(Age.values()).map(Upgrades::last).toList()));
        rules.put("heroes", heroes);
        rules.put("rarities", Arrays.stream(Rarity.values()).map(r -> r.label).toList());
        rules.put("slots", Arrays.stream(Slot.values()).map(s -> Map.of("id", s, "label", s.label)).toList());
        rules.put("chest", Map.of("gold", Fortune.CHEST.gold(), "gems", Fortune.ROYAL_CHEST));
        rules.put("trade", Rates.AMOUNT);
        Map<String, Object> goods = new LinkedHashMap<>();
        for (Goods g : Goods.values()) if (g.label != null) goods.put(g.name(), Map.of("label", g.label, "text", g.text));
        rules.put("goods", goods);
        rules.put("renew", Merchant.RENEW);
        rules.put("present", Envoys.GIFT);
        rules.put("errand", Duty.GEMS);
        Map<String, Object> bosses = new LinkedHashMap<>();
        for (Boss b : Boss.values()) bosses.put(b.kind.name(), Map.of("army", b.army, "loot", price(b.loot), "gems", b.gems, "chest", b.isRoyal ? "royal" : "chest", "isTitan", b.isTitan()));
        rules.put("bosses", bosses);
        Map<String, Object> dens = new LinkedHashMap<>();
        for (Den d : Den.values()) dens.put(d.name(), Map.of("label", d.label, "age", d.age.ordinal(), "rooms", d.rooms, "boss", d.boss, "relic", d.relic, "stuff", d.stuff.ordinal(),
                "needs", Arrays.stream(Age.values()).map(a -> Den.need(d.level(a))).toList()));
        rules.put("dens", dens);
        rules.put("chambers", Arrays.stream(Chamber.values()).collect(Collectors.toMap(Chamber::name, c -> c.label)));
        rules.put("relics", Arrays.stream(Relic.values()).map(r -> Map.of("id", r, "label", r.label, "effect", r.effect, "levels", Relic.LEVELS)).toList());
        rules.put("party", Depths.MOST);
        Map<String, Object> folks = new LinkedHashMap<>();
        for (Folk f : Folk.values()) folks.put(f.name(), Map.of("label", f.label, "effect", f.effect, "seat", f.seat, "soldier", f.soldier));
        rules.put("folks", folks);
        rules.put("folk", realm.lords.stream().map(l -> l.folk).toList());
        Map<String, Object> missions = new LinkedHashMap<>();
        for (Mission m : Mission.values()) missions.put(m.name(), Map.of("label", m.label, "text", m.text, "ticks", m.length.ticks, "chest", !m.hasChest ? "" : m.isLong() ? "royal" : "chest"));
        rules.put("missions", missions);
        rules.put("ranks", Arrays.stream(Rank.values()).map(r -> Map.of("label", r.label, "points", r.points, "gems", r.gems, "chest", r.isRoyal ? "royal" : "chest")).toList());
        rules.put("ring", Map.of("full", (int) Arena.FULL, "lift", Arena.LIFT, "most", Arena.MOST));
        rules.put("seasons", Arrays.stream(Season.values()).map(s -> Map.of("id", s, "label", s.label, "effect", s.effect, "feast", s.feast, "task", s.duty.label, "ticks", s.ticks)).toList());
        rules.put("weathers", Arrays.stream(Weather.values()).collect(Collectors.toMap(Weather::name, w -> Map.of("label", w.label, "effect", w.effect))));
        Map<String, Object> beasts = new LinkedHashMap<>();
        for (Beast b : Beast.values()) beasts.put(b.name(), Map.of("kind", b.kind, "rarity", b.rarity, "effect", b.effect, "names", b.names));
        rules.put("beasts", beasts);
        rules.put("nests", Stable.NESTS);
        rules.put("eggs", Arrays.stream(Egg.TICKS).boxed().toList());
        rules.put("troves", Arrays.stream(Trove.values()).map(t -> Map.of("id", t, "label", t.label, "effect", t.effect, "finds", t.finds())).toList());
        rules.put("finds", Arrays.stream(Find.values()).collect(Collectors.toMap(Find::name, f -> f.label)));
        rules.put("medals", Arrays.stream(Medal.values()).map(m -> Map.of("id", m, "label", m.label, "text", m.text, "amounts", Arrays.stream(m.amounts).boxed().toList())).toList());
        rules.put("medalGems", Arrays.stream(Medal.GEMS).boxed().toList());
        rules.put("pieces", Treasure.PIECES);
        rules.put("siegeWarning", Siege.WARNING);
        rules.put("ward", Wards.TICKS);
        rules.put("rideTicks", Tales.RIDE_TICKS);
        rules.put("answerTicks", Tales.ANSWER_TICKS);
        rules.put("land", land(realm));
        return rules;
    }

    private static String land(Realm realm) {
        StringBuilder land = new StringBuilder(realm.land.length);
        for (Terrain t : realm.land) land.append(t.code);
        return land.toString();
    }

    private static List<Integer> price(Price price) {
        return List.of(price.food(), price.wood(), price.gold(), price.stone());
    }

    /** @param since revision of the last answer that the page has, or 0 for everything */
    public static Map<String, Object> state(Realm realm, int player, long since) {
        Lord lord = realm.lords.get(player);
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("tick", realm.ticks());
        view.put("shift", List.of(realm.shiftX, realm.shiftY));
        if (realm.stretched > since) view.put("land", land(realm));
        view.put("size", realm.size);
        view.put("revision", realm.revision);
        view.put("stock", List.of((int) lord.stock[0], (int) lord.stock[1], (int) lord.stock[2], (int) lord.stock[3]));
        view.put("workers", workers(realm, player));
        view.put("people", realm.people(player));
        view.put("room", realm.room(player));
        view.put("age", lord.age.ordinal());
        view.put("level", realm.upgrades.town(lord));
        view.put("gems", lord.gems);
        view.put("crafts", Arrays.stream(lord.crafts).boxed().toList());
        view.put("rates", Arrays.stream(Stuff.values()).map(s -> s == Stuff.GOLD ? List.of(0, 0) : List.of(Rates.purchase(lord.rates, s), Rates.sale(lord.rates, s))).toList());
        view.put("heroes", lord.heroes.stream().map(h -> hero(realm, h)).toList());
        view.put("bag", lord.bag.stream().map(RealmView::gear).toList());
        view.put("prizes", lord.prizes.stream().map(RealmView::prize).toList());
        view.put("squads", lord.squads.stream().map(s -> squad(realm, lord, s)).toList());
        view.put("offers", lord.offers.stream().map(o -> offer(realm, lord, o)).toList());
        view.put("relics", Arrays.stream(lord.relics).boxed().toList());
        view.put("dens", lord.dens);
        view.put("delve", lord.delve == null ? null : delve(realm, lord.delve));
        view.put("powers", powers(realm, player));
        view.put("merchant", merchant(realm, lord));
        view.put("daily", daily(lord));
        view.put("isSmall", realm.isSmall());
        // Everybody hears where a boss lives. How it is now needs somebody who sees it.
        view.put("bosses", realm.units.values().stream().filter(u -> Boss.of(u.kind) != null).map(u -> boss(realm, u)).toList());
        view.put("arena", arena(realm, lord));
        view.put("season", season(realm, lord));
        view.put("eggs", lord.eggs.stream().map(e -> List.of(e.id(), e.rarity(), Math.max(0, e.readyAt() - realm.ticks()), e.gems(realm.ticks()))).toList());
        view.put("pets", lord.pets.stream().map(p -> pet(realm, p)).toList());
        view.put("pieces", lord.pieces);
        view.put("hunt", lord.hunt == null ? null : hunt(lord.hunt));
        view.put("finds", lord.finds);
        view.put("hasMuseum", lord.hasMuseum);
        view.put("medals", Arrays.stream(Medal.values()).map(m -> List.of(lord.medals[m.ordinal()], m.done(lord))).toList());
        view.put("siege", siege(realm, lord));
        view.put("ward", ward(realm));
        view.put("tale", realm.tale == null ? null : tale(realm, lord, realm.tale));
        view.put("duel", lord.duel == null ? null : duel(realm, lord.duel));
        view.put("goal", goal(realm, lord));
        view.put("lords", realm.lords.stream().map(l -> List.of(l.age.ordinal(), realm.score(l), l.isFallen ? 1 : 0, realm.upgrades.town(l))).toList());
        view.put("towns", realm.lords.stream().filter(l -> l != lord).map(l -> town(realm, lord, l)).toList());
        view.put("pacts", realm.envoys.bonds().stream().filter(b -> b.pact != Pact.WAR).map(b -> List.of(b.one, b.two, b.pact)).toList());
        view.put("traded", (int) lord.traded);
        view.put("isWon", realm.lords.size() > 1 && !lord.isFallen && realm.rivalsLeft(lord) == 0);
        view.put("notices", lord.notices.stream().map(n -> List.of(n.number(), n.tone(), n.text(), n.x(), n.y())).toList());
        view.put("units", realm.units.values().stream().filter(u -> u.owner == player || realm.isVisible(player, u.x, u.y)).map(RealmView::unit).toList());
        view.put("sites", realm.sites.values().stream().filter(s -> s.owner == player || realm.knows(lord, s)).map(s -> site(realm, s, s.owner == player, s.owner == player || realm.isVisible(player, s.centreX(), s.centreY()))).toList());
        view.put("nodes", realm.nodes.values().stream().filter(n -> n.revision > since && lord.explored[n.y * realm.size + n.x])
                .map(n -> List.of(n.id, n.growth, n.x, n.y, n.amount)).toList());
        view.put("gone", realm.gone.entrySet().stream().filter(e -> e.getValue() > since).map(Map.Entry::getKey).toList());
        view.put("shots", realm.shots.stream().filter(s -> realm.isVisible(player, s.toX(), s.toY()) || realm.isVisible(player, s.fromX(), s.fromY()))
                .map(s -> List.of(s.tick(), round(s.fromX()), round(s.fromY()), round(s.toX()), round(s.toY()), s.by() != null ? s.by().name() : s.from() == null ? "" : s.from().name())).toList());
        view.put("fallen", realm.fallen.stream().filter(f -> realm.isVisible(player, f.x(), f.y()))
                .map(f -> List.of(f.tick(), f.id(), f.kind(), f.owner(), round(f.x()), round(f.y()), f.by() == player ? f.gold() : 0)).toList());
        if (lord.exploredRevision > since) {
            view.put("explored", bits(lord.explored));
        }
        return view;
    }

    /** What is between the player and one other town. */
    private static Map<String, Object> town(Realm realm, Lord lord, Lord other) {
        Bond bond = realm.bond(lord.id, other.id);
        Bond.Proposal offer = bond.proposal;
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("id", other.id);
        one.put("pact", bond.pact);
        one.put("left", bond.pact == Pact.TRUCE ? Math.max(0, bond.until - realm.ticks()) : 0);
        one.put("isEnding", bond.isEnding);
        one.put("trust", (int) Math.round(bond.trust(other.id)));
        one.put("quiet", Math.max(0, bond.quietUntil(lord.id) - realm.ticks()));
        if (bond.quietUntil(lord.id) > realm.ticks() && bond.refusal != null) one.put("refusal", bond.refusal);
        one.put("canAlly", !other.isFallen && realm.envoys.canAlly(lord.id, other.id));
        one.put("canRenew", bond.pact == Pact.TRUCE && !bond.isEnding && bond.until - realm.ticks() <= Envoys.TRUCE_TICKS / 2);
        one.put("demand", Envoys.demand(other).gold());
        if (bond.call != null) {
            Map<String, Object> call = new LinkedHashMap<>();
            call.put("isMine", bond.call.from() == lord.id);
            call.put("boss", bond.call.boss());
            call.put("isYes", bond.call.isYes());
            call.put("reason", bond.call.reason());
            call.put("isThere", bond.call.isThere());
            one.put("call", call);
        }
        if (offer != null) one.put("offer", Map.of("isMine", offer.from() == lord.id, "wish", offer.wish(), "price", price(offer.price()), "left", Math.max(0, offer.until() - realm.ticks())));
        return one;
    }

    /** A boss, the time that a titan stays, and the part of the damage of each town in percent. */
    private static List<Object> boss(Realm realm, Unit u) {
        return List.of(u.id, u.kind, round(u.homeX), round(u.homeY), u.leavesAt == 0 ? 0 : Math.max(1, u.leavesAt - realm.ticks()), realm.lords.stream().map(l -> (int) Math.round(100 * u.part(l.id))).toList());
    }

    /** The ranking, and for each town who fights for it. */
    private static Map<String, Object> arena(Realm realm, Lord lord) {
        List<Object> towns = new ArrayList<>();
        // The fighters of each squad. The other town comes with the same number.
        List<List<Unit>> squads = lord.squads.stream().map(s -> s.journey != null ? List.<Unit>of() : realm.arena.team(lord, realm.quests.units(lord, s.number), 1)).toList();
        for (Lord l : realm.lords) {
            Map<String, Object> one = new LinkedHashMap<>();
            one.put("id", l.id);
            one.put("points", l.points);
            one.put("rank", Rank.of(l.points).ordinal());
            one.put("isFallen", l.isFallen);
            Hero champion = l.isFallen || l == lord ? null : Arena.champion(l);
            if (champion != null) {
                one.put("hero", champion.champion);
                one.put("level", champion.level);
                one.put("power", realm.arena.power(realm.arena.alone(l, champion, 1)));
                List<Unit> team = realm.arena.team(l, Arena.MOST, 1);
                one.put("teams", squads.stream().map(s -> realm.arena.power(team.subList(0, Math.min(team.size(), s.size())))).toList());
                one.put("wait", Math.max(0, lord.ringAt[l.id] - realm.ticks()));
            }
            towns.add(one);
        }
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("towns", towns);
        view.put("streak", lord.streak);
        view.put("best", lord.rank);
        view.put("victories", lord.victories);
        view.put("squads", squads.stream().map(s -> List.of(s.size() < 2 || Quests.leader(s) == null ? 0 : s.size(), realm.arena.power(s))).toList());
        view.put("heroes", lord.heroes.stream().map(h -> List.of(h.champion, h.level, realm.arena.power(realm.arena.alone(lord, h, 1)), h.unit == Hero.AWAY ? 1 : 0)).toList());
        return view;
    }

    private static Map<String, Object> duel(Realm realm, Duel d) {
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("number", d.number);
        one.put("isTeam", d.isTeam);
        one.put("sides", List.of(side(realm, d.one), side(realm, d.two)));
        one.put("start", Math.max(0, d.startsAt - realm.ticks()));
        one.put("left", Math.max(0, d.endsAt - realm.ticks()));
        one.put("hits", d.hits.stream().map(h -> List.of(h.tick(), h.from(), h.to(), h.amount(), h.isGreat() ? 1 : 0, h.isBlocked() ? 1 : 0)).toList());
        one.put("winner", d.winner);
        one.put("points", d.points);
        one.put("gold", d.gold);
        one.put("gems", d.gems);
        one.put("isNewRank", d.isNewRank);
        one.put("chests", d.chests);
        one.put("royals", d.royals);
        return one;
    }

    private static Map<String, Object> side(Realm realm, Duel.Side s) {
        int tick = realm.ticks();
        return Map.of("lord", s.lord, "health", round((double) s.health() / s.most), "fury", (int) s.fury, "lift", s.blowAt == 0 ? 0 : Math.max(1, s.blowAt - tick), "guard", Math.max(0, s.guardUntil - tick), "tired", Math.max(0, s.guardReadyAt - tick),
                "people", s.people.stream().map(u -> List.of(u.id, u.kind, u.hp, u.maxHp(), u.hero == null ? "" : u.hero.champion.name(), u.reach())).toList());
    }

    /** Four tiles in each character. */
    private static String bits(boolean[] tiles) {
        StringBuilder text = new StringBuilder(tiles.length / 4);
        for (int i = 0; i < tiles.length; i += 4) {
            int four = 0;
            for (int k = 0; k < 4; k++) if (tiles[i + k]) four |= 1 << k;
            text.append(Character.forDigit(four, 16));
        }
        return text.toString();
    }

    private static Map<String, Object> season(Realm realm, Lord lord) {
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("id", realm.season);
        one.put("left", Math.max(0, realm.seasonAt + realm.season.ticks - realm.ticks()));
        one.put("year", realm.years + 1);
        one.put("weather", realm.weather);
        one.put("isFrozen", realm.isFrozen);
        one.put("done", Math.min(realm.skies.feast(lord), realm.season.amount(lord)));
        one.put("amount", realm.season.amount(lord));
        one.put("isDone", lord.isFeastDone);
        one.put("loot", price(Merchant.scaled(lord, realm.season.loot)));
        one.put("gems", realm.season.gems);
        return one;
    }

    private static Map<String, Object> pet(Realm realm, Pet p) {
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("beast", p.beast);
        one.put("level", p.level);
        one.put("stage", p.stage());
        one.put("next", p.nextStage());
        one.put("experience", p.level == Pet.MAX_LEVEL ? 1 : round((double) p.experience / p.needed()));
        one.put("hp", p.hp());
        one.put("attack", p.attack());
        one.put("master", p.master);
        one.put("unit", p.unit);
        one.put("rest", p.unit != 0 ? 0 : Math.max(0, p.readyAt - realm.ticks()));
        return one;
    }

    /** The place itself is a secret until a hero is near it. */
    private static Map<String, Object> hunt(Hunt h) {
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("step", h.step);
        one.put("steps", Hunt.STEPS);
        one.put("clue", h.clue);
        one.put("circle", List.of(round(h.circleX), round(h.circleY), Treasure.CIRCLE));
        one.put("spot", h.isSeen ? List.of(h.x + .5, h.y + .5) : null);
        one.put("dug", round((double) h.dug / Treasure.DIG));
        return one;
    }

    private static Map<String, Object> siege(Realm realm, Lord lord) {
        Night night = realm.night;
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("isNight", realm.siege.isNight());
        one.put("next", night.nextAt == 0 ? -1 : Math.max(0, night.nextAt - realm.ticks()));
        one.put("wave", night.wave);
        one.put("waves", night.waves);
        one.put("left", realm.siege.isNight() ? realm.siege.left() : 0);
        one.put("until", night.wave < night.waves ? Math.max(0, night.waveAt - realm.ticks()) : 0);
        one.put("held", realm.siege.isNight() ? realm.siege.held() : 0);
        one.put("best", lord.bestNight);
        return one;
    }

    /** {@code left} is the time of the ring, or without a ring the time until the next free one. */
    private static Map<String, Object> ward(Realm realm) {
        Ward ward = realm.ward;
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("circle", ward == null ? null : List.of(ward.x, ward.y, ward.radius));
        one.put("isShelter", ward != null && ward.isShelter);
        one.put("left", Math.max(0, (ward == null ? realm.wardReadyAt : ward.until) - realm.ticks()));
        one.put("gems", realm.wards.price());
        return one;
    }

    private static Map<String, Object> tale(Realm realm, Lord lord, Tale t) {
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("number", t.number);
        one.put("omen", t.omen);
        one.put("label", t.omen.label);
        one.put("text", t.omen.text);
        one.put("left", Math.max(0, t.askedUntil - realm.ticks()));
        one.put("choice", t.choice);
        one.put("choices", t.askedUntil == 0 ? List.of() : Tales.choices(t).stream().map(c -> List.of(c, c.label, c.text, price(realm.tales.price(lord, t, c)))).toList());
        if (t.dragon != null) one.put("dragon", List.of(round(t.dragon.x), round(t.dragon.y), t.dragon.hp, t.dragon.most, realm.ticks() < t.fireUntil ? 1 : 0, t.isLeaving ? 1 : 0));
        if (t.omen == Omen.TOURNEY) one.put("lists", lists(realm, lord, t));
        one.put("sick", t.sick);
        if (t.omen == Omen.PLAGUE) one.put("rest", t.askedUntil > 0 ? 0 : Math.max(0, t.endsAt - realm.ticks()));
        return one;
    }

    /** The result of a ride is a secret until the clash, so the answer has it only then. */
    private static Map<String, Object> lists(Realm realm, Lord lord, Tale t) {
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("place", List.of(t.listsX, t.listsY));
        one.put("hero", t.hero);
        one.put("wins", t.wins);
        one.put("rounds", Tales.ROUNDS);
        int ride = t.rideAt == 0 ? -1 : realm.ticks() - t.rideAt;
        one.put("ride", ride);
        one.put("isHit", ride * 2 >= Tales.RIDE_TICKS ? t.isHit : null);
        one.put("chances", (t.hero == null ? realm.tales.riders(lord) : List.of(lord.hero(t.hero))).stream().map(h -> List.of(h.champion, realm.tales.chance(lord, h, Math.min(t.wins, Tales.ROUNDS - 1)))).toList());
        one.put("purses", IntStream.rangeClosed(1, Tales.ROUNDS).mapToObj(i -> List.of(Tales.purse(lord, i).gold(), Tales.gems(i))).toList());
        return one;
    }

    /** Hero, level, most health and stage are only there for who has them. */
    private static List<Object> unit(Unit u) {
        boolean isFull = u.amount > 0 && u.load != null;
        List<Object> one = new ArrayList<>(List.of(u.id, u.owner, u.kind, round(u.x), round(u.y), u.hp, u.task, u.isWalking() ? 1 : 0, u.target, isFull ? u.load.ordinal() : -1, u.amount));
        if (u.hero != null) one.addAll(List.of(u.hero.champion, u.hero.level, u.maxHp()));
        else if (u.pet != null) one.addAll(List.of("", u.pet.level, u.maxHp(), u.pet.stage()));
        else if (u.most > 0) one.addAll(List.of("", 0, u.most));
        return one;
    }

    /** The strength of one healthy unit of each kind, and of each hero, in a dungeon. */
    private static Map<String, Object> powers(Realm realm, int player) {
        Map<String, Object> powers = new LinkedHashMap<>();
        for (Unit u : realm.units.values()) {
            String name = u.hero == null ? u.kind.name() : u.hero.champion.name();
            if (u.owner != player || !u.kind.canJoin() || u.kind.isMachine() || powers.containsKey(name)) continue;
            powers.put(name, round(realm.depths.strength(u) / Math.sqrt((double) u.hp / u.maxHp())));
        }
        return powers;
    }

    private static Map<String, Object> delve(Realm realm, Delve d) {
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("number", d.number);
        one.put("den", d.den);
        one.put("level", d.level);
        one.put("room", d.room);
        one.put("chamber", d.chamber);
        one.put("isSecret", d.isSecret);
        one.put("walk", Math.max(0, d.readyAt - realm.ticks()));
        one.put("isFight", d.isFight());
        one.put("isWon", d.isWon);
        one.put("doors", d.doors);
        one.put("people", d.people.stream().map(u -> List.of(u.id, u.kind, u.hp, u.maxHp(), u.hero == null ? "" : u.hero.champion.name(), u.reach())).toList());
        one.put("foes", d.foes.stream().map(f -> List.of(f.id, f.kind, f.hp, f.most, f.isBoss ? 1 : 0)).toList());
        one.put("hits", d.hits.stream().map(h -> List.of(h.tick(), h.from(), h.to(), h.amount())).toList());
        List<Integer> loot = new ArrayList<>(List.of(0, 0, 0, 0));
        loot.set(Stuff.GOLD.ordinal(), (int) d.gold);
        loot.set(d.den.stuff.ordinal(), (int) d.stuff);
        one.put("loot", loot);
        one.put("gems", d.gems);
        one.put("chests", d.chests);
        one.put("fallen", d.fallen);
        one.put("cries", d.cries);
        one.put("cry", Math.max(0, d.cryUntil - realm.ticks()));
        one.put("strength", realm.depths.strength(d.people));
        one.put("place", List.of(d.x, d.y));
        return one;
    }

    private static Map<String, Object> hero(Realm realm, Hero h) {
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("id", h.champion);
        one.put("level", h.level);
        one.put("experience", round((double) h.experience / h.needed()));
        one.put("stars", h.stars);
        one.put("cards", h.cards);
        one.put("cardsNeeded", h.cardsNeeded());
        one.put("hp", h.hp());
        one.put("attack", h.attack());
        one.put("armour", h.armour());
        one.put("unit", h.unit);
        one.put("rest", h.unit != 0 ? 0 : Math.max(0, h.readyAt - realm.ticks()));
        one.put("gear", h.gear.values().stream().map(RealmView::gear).toList());
        return one;
    }

    private static Map<String, Object> squad(Realm realm, Lord lord, Squad s) {
        List<Unit> units = realm.quests.units(lord, s.number);
        List<Unit> all = s.journey == null ? units : s.journey.people();
        Unit leader = Quests.leader(all);
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("number", s.number);
        one.put("units", units.stream().map(u -> u.id).toList());
        one.put("count", all.size());
        one.put("leader", leader == null ? null : leader.hero.champion);
        one.put("face", all.isEmpty() ? null : all.getFirst().kind);
        one.put("hp", all.isEmpty() ? 0 : round(all.stream().mapToDouble(u -> (double) u.hp / u.maxHp()).average().orElse(0)));
        one.put("strength", realm.quests.strength(lord, all));
        one.put("isHome", s.journey == null && realm.quests.isHome(lord, units));
        Map<Kind, Integer> missing = realm.missing(lord, s);
        one.put("missing", missing.values().stream().mapToInt(Integer::intValue).sum());
        double[] price = new double[Stuff.values().length];
        missing.forEach((kind, count) -> Arrays.stream(Stuff.values()).forEach(stuff -> price[stuff.ordinal()] += kind.price.of(stuff) * count));
        one.put("price", Arrays.stream(price).mapToObj(p -> (int) p).toList());
        if (s.journey != null) {
            one.put("mission", s.journey.offer().mission());
            one.put("chance", s.journey.chance());
            one.put("isRecalled", s.isRecalled);
            one.put("left", Math.max(0, s.endsAt - realm.ticks()));
        }
        return one;
    }

    private static Map<String, Object> offer(Realm realm, Lord lord, Offer o) {
        Map<String, Object> one = new LinkedHashMap<>(offer(o));
        one.put("chances", lord.squads.stream().map(s -> Quests.chance(realm.quests.strength(lord, realm.quests.units(lord, s.number)), o)).toList());
        return one;
    }

    private static Map<String, Object> offer(Offer o) {
        return Map.of("id", o.id(), "mission", o.mission(), "need", o.need(), "loot", price(o.loot()), "gems", o.gems(), "lesson", o.lesson());
    }

    private static Map<String, Object> merchant(Realm realm, Lord lord) {
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("wares", lord.wares.stream().map(RealmView::ware).toList());
        one.put("left", Math.max(0, lord.waresUntil - realm.ticks()));
        one.put("feast", Math.max(0, lord.feastUntil - realm.ticks()));
        one.put("drums", Math.max(0, lord.drumsUntil - realm.ticks()));
        return one;
    }

    private static Map<String, Object> ware(Ware w) {
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("id", w.id());
        one.put("goods", w.goods());
        one.put("loot", w.loot() == null ? null : price(w.loot()));
        one.put("gear", w.gear() == null ? null : gear(w.gear()));
        one.put("hero", w.hero());
        one.put("sale", w.sale());
        one.put("gold", w.gold());
        one.put("gems", w.gems());
        one.put("full", w.fullGold() + w.fullGems());
        one.put("isSold", w.isSold());
        return one;
    }

    /** The gifts of these seven days and the tasks of today. */
    private static Map<String, Object> daily(Lord lord) {
        int all = Gift.values().length;
        int taken = !lord.isGiftReady && lord.gifts > 0 && lord.gifts % all == 0 ? all : lord.gifts % all;
        List<Object> gifts = new ArrayList<>();
        for (Gift g : Gift.values()) gifts.add(Map.of("loot", price(Merchant.scaled(lord, g.loot)), "gems", g.gems, "chest", g.chest == null ? "" : g.chest.name().toLowerCase()));
        List<Object> errands = new ArrayList<>();
        for (Errand e : lord.errands) errands.add(Map.of("label", e.duty().label, "done", Daily.done(lord, e), "amount", e.amount(), "isPaid", e.isPaid()));
        return Map.of("gifts", gifts, "taken", taken, "isGiftReady", lord.isGiftReady, "errands", errands);
    }

    private static Map<String, Object> gear(Gear g) {
        return Map.of("id", g.id(), "slot", g.slot(), "rarity", g.rarity(), "name", g.name(), "effect", g.effect(), "power", g.power(), "gold", g.rarity().gold);
    }

    private static Map<String, Object> prize(Prize p) {
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("number", p.number());
        one.put("hero", p.hero());
        one.put("isNew", p.isNew());
        one.put("isStar", p.isStar());
        one.put("gear", p.gear() == null ? null : gear(p.gear()));
        one.put("gold", p.gold());
        one.put("gems", p.gems());
        one.put("offer", p.offer() == null ? null : offer(p.offer()));
        one.put("isLost", p.isLost());
        one.put("fallen", p.fallen());
        one.put("title", p.title());
        one.put("loot", p.loot() == null ? null : price(p.loot()));
        one.put("relic", p.relic());
        one.put("egg", p.egg());
        one.put("beast", p.beast());
        one.put("stage", p.stage());
        one.put("find", p.find());
        return one;
    }

    private static Map<String, Object> site(Realm realm, Site s, boolean isOwn, boolean isVisible) {
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("id", s.id);
        one.put("owner", s.owner);
        one.put("structure", s.structure);
        one.put("x", s.x);
        one.put("y", s.y);
        one.put("hp", s.hp());
        if (s.level > 0) {
            one.put("level", s.level);
            one.put("most", (int) Math.ceil(s.most));
        }
        one.put("built", s.isReady ? 1 : round(s.work / s.structure.work));
        if (isVisible && s.structure.guards() > 0) one.put("guards", s.guards.stream().map(u -> List.of(u.id, u.kind, u.hp)).toList());
        if (!isOwn) return one;
        if (s.level > 0 && s.isReady && s.level < Upgrades.MOST) one.put("next", price(Upgrades.price(s, realm.lords.get(s.owner).age)));
        if (s.levelAt > 0) one.put("rise", List.of(Math.max(0, s.levelAt - realm.ticks()), Upgrades.ticks(s)));
        if (!s.queue.isEmpty()) {
            one.put("queue", s.queue.stream().map(Site.Item::name).toList());
            one.put("progress", round((double) s.progress / s.queue.getFirst().ticks()));
            one.put("isWaiting", s.isWaitingForRoom);
        }
        if (s.rallyX >= 0) one.put("rally", List.of(round(s.rallyX), round(s.rallyY)));
        return one;
    }

    /** Villagers at each resource, and then those without work. */
    private static List<Integer> workers(Realm realm, int player) {
        Map<Stuff, Integer> count = new EnumMap<>(Stuff.class);
        int idle = 0;
        for (Unit u : realm.units.values()) {
            if (u.owner != player || !u.kind.isWorker()) continue;
            if (u.job != 0) count.merge(u.jobGrowth == null ? Stuff.FOOD : u.jobGrowth.stuff, 1, Integer::sum);
            else if (u.task == Task.IDLE && u.kind == Kind.VILLAGER) idle++;
        }
        List<Integer> workers = new ArrayList<>();
        for (Stuff stuff : Stuff.values()) workers.add(count.getOrDefault(stuff, 0));
        workers.add(idle);
        return workers;
    }

    private static Map<String, Object> goal(Realm realm, Lord lord) {
        if (lord.isFallen || lord.goal >= Goal.values().length || Goal.values()[lord.goal].amount(realm) == 0) return null;
        Goal goal = Goal.values()[lord.goal];
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("label", goal.label);
        view.put("done", Math.min(goal.amount(realm), goal.done(realm, lord)));
        view.put("amount", goal.amount(realm));
        return view;
    }

    private static double round(double value) {
        return Math.round(value * 1000) / 1000.0;
    }
}
