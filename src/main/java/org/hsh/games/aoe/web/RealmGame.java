package org.hsh.games.aoe.web;

import org.hsh.games.aoe.Storage;
import org.hsh.games.aoe.realm.Admin;
import org.hsh.games.aoe.realm.Away;
import org.hsh.games.aoe.realm.Beast;
import org.hsh.games.aoe.realm.Boon;
import org.hsh.games.aoe.realm.Bundle;
import org.hsh.games.aoe.realm.Champion;
import org.hsh.games.aoe.realm.Choice;
import org.hsh.games.aoe.realm.ClanView;
import org.hsh.games.aoe.realm.Craft;
import org.hsh.games.aoe.realm.FairView;
import org.hsh.games.aoe.realm.Folk;
import org.hsh.games.aoe.realm.Kind;
import org.hsh.games.aoe.realm.Level;
import org.hsh.games.aoe.realm.LevelView;
import org.hsh.games.aoe.realm.LurkerView;
import org.hsh.games.aoe.realm.Medal;
import org.hsh.games.aoe.realm.Order;
import org.hsh.games.aoe.realm.Parcel;
import org.hsh.games.aoe.realm.Part;
import org.hsh.games.aoe.realm.Persona;
import org.hsh.games.aoe.realm.Price;
import org.hsh.games.aoe.realm.Rarity;
import org.hsh.games.aoe.realm.Realm;
import org.hsh.games.aoe.realm.RealmView;
import org.hsh.games.aoe.realm.Reply;
import org.hsh.games.aoe.realm.Research;
import org.hsh.games.aoe.realm.SeaView;
import org.hsh.games.aoe.realm.Slot;
import org.hsh.games.aoe.realm.Structure;
import org.hsh.games.aoe.realm.Stuff;
import org.hsh.games.aoe.realm.Till;
import org.hsh.games.aoe.realm.Wish;

import java.io.IOException;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.LongSupplier;

/** The medieval game behind the page: its clock, its save and the orders of the player. */
final class RealmGame implements Page {
    static final List<Integer> SPEEDS = List.of(0, 1, 2, 4);
    /** The orders with whole tiles, and the ones with a line of them. */
    private static final List<String> TILES = List.of("build", "wall", "plant", "pave", "sweep", "shift");
    private static final List<String> LINES = List.of("wall", "pave", "sweep");
    private static final List<Integer> SIZES = List.of(Realm.WORLD, Realm.SIZE, Realm.HUGE);
    /** Without a page that asks for the state, nobody plays. The clock then stops, so a closed window loses nothing. */
    private static final double SECONDS_ALONE = 2;
    private static final double SECONDS_BETWEEN_SAVES = 30;
    /** A world is large, and the game stands still for a moment while it is saved. */
    private static final double SECONDS_FOR_WORLD = 120;
    /** After a shorter time without the page the town did not rest. */
    private static final long MIN_REST = 10;
    /** The page tells about a longer time than this. */
    private static final long MIN_REPORT = 300;

    private final Turns turns = new Turns();
    private final Storage storage;
    private final LongSupplier seeds;
    /** The time in milliseconds. */
    private final LongSupplier clock;
    /** The gems of the player never end. */
    private final boolean isAdmin;
    /** Gems of the shop come without a payment, to test it. Only an option of the start turns this on. */
    private boolean isTestShop;
    private Realm realm;
    /** A different number for each valley, so the page knows when it must start from zero. */
    private int game = 1;
    private int speed = 1;
    private double silence = SECONDS_ALONE;
    private double unsaved;
    private boolean isSaveBroken;
    /** What the town did without the player, until the player has read it. */
    private Away away;
    private int absences;

    RealmGame(Storage storage, LongSupplier seeds, boolean isAdmin) {
        this(storage, seeds, System::currentTimeMillis, isAdmin);
    }

    RealmGame(Storage storage, LongSupplier seeds, LongSupplier clock, boolean isAdmin) {
        this.isAdmin = isAdmin;
        this.storage = storage;
        this.seeds = seeds;
        this.clock = clock;
        realm = storage.loadRealm().orElse(null);
        if (realm == null) {
            try {
                storage.keepBrokenRealm();
            } catch (IOException e) {
                isSaveBroken = true;
            }
            realm = new Realm(seeds.getAsLong(), Realm.WORLD, Realm.WORLD_RIVALS, Level.NORMAL);
        }
        realm.shelter();
    }

    @Override
    public String folder() {
        return "realm";
    }

    @Override
    public List<String> files() {
        return List.of("index.html", "realm.css", "words.js", "pt-units1.js", "pt-units2.js", "pt-story.js", "pt-news1.js", "pt-news2.js", "pt-page1.js", "pt-page2.js", "pt-town.js", "pt-sea.js", "dom.js", "ground.js", "buildings.js", "plans.js", "figures.js", "champions.js", "monsters.js", "demons.js", "gloom.js", "companions.js", "voices.js", "sound.js", "music.js", "map.js", "smallmap.js", "scenes.js", "panel.js", "topbar.js", "help.js", "dock.js", "touch.js", "idlers.js", "hud.css", "persona.js", "ranking.js", "roster.js", "things.js", "recycle.js", "hall.js", "inventory.js", "smithy.js", "missions.js", "squads.js", "admin.js", "merchant.js", "deals.js", "council.js", "banners.js", "behemoths.js", "clan.js", "clanfight.js", "clan.css", "dens.js", "dungeon.js", "arena.js", "sky.js", "tale.js", "levels.js", "works.js", "powers.js", "voyage.js", "spells.js", "powersounds.js", "wonders.js", "beasts.js", "stable.js", "museum.js", "university.js", "research.js", "sagaland.js", "saga.js", "portraits.js", "story.js", "storyland.js", "storysounds.js", "storyfoes.js", "storybosses.js", "story.css", "ornaments.js", "charms.js", "charmstone.js", "charmlife.js", "attire.js", "tailoring.js", "joys.js", "ornaments.css", "throne.js", "lurker.js", "army.js", "warsigns.js", "warland.js", "warpaint.js", "warplay.js", "warfield.js", "war3.js", "town3.js", "town3mason.js", "town3paint.js", "town3homes.js", "town3walls.js", "town3gate.js", "town3castle.js", "town3works.js", "town3great.js", "town3yards.js", "town3land.js", "town3things.js", "town3air.js", "town3beasts.js", "town3folk.js", "town3watch.js", "town3fleet.js", "town3lens.js", "town3signs.js", "town3auras.js", "town3show.js", "town3powers.js", "town3names.js", "town3throne.js", "town3camps.js", "town3tales.js", "town3story.js", "town3charms.js", "town3statues.js", "town3far.js", "town3toys.js", "town3shoals.js", "town3marks.js", "town3stage.js", "warlens.js", "three.min.js", "war3shader.js", "war3crowd.js", "war3land.js", "war3sky.js", "war3flora.js", "war3army.js", "war3camera.js", "war3effects.js", "war3/figures.bin", "war3/beasts.bin", "war3/grass.webp", "war3/dry.webp", "war3/mud.webp", "war3/wood.webp", "war3/rock.webp", "war3/snow.webp", "war3/bark.webp", "war3/grass-normal.webp", "war3/mud-normal.webp", "war3/town.webp", "war3/town-normal.webp", "war.css", "conquest.js", "conquest.css", "frames.js", "keepsakes.js", "charmfar.js", "toyart.js", "jubilee.js", "toys.js", "toysounds.js", "jubilee.css", "seapen.js", "isles.js", "leviathans.js", "seasigns.js", "seasounds.js", "seapaper.js", "seafight.js", "seahomes.js", "seapanel.js", "seashow.js", "seachart.js", "seachart.css", "townlist.js", "studylist.js", "crownpass.js", "shop.js", "shop.css", "townlist.css", "look.css", "upright.css", "main.js", "icon.svg", "icon.png", "app.webmanifest");
    }

    @Override
    public String statePath() {
        return "/api/realm";
    }

    @Override
    public void onTime(double seconds) {
        for (int due = turns.take(() -> ticksAfter(seconds)); due > 0; due--) turns.take(this::tick);
        turns.take(() -> saveAfter(seconds));
    }

    private int ticksAfter(double seconds) {
        silence += seconds;
        return silence > SECONDS_ALONE ? 0 : turns.due(seconds * speed * Realm.TICKS_PER_SECOND);
    }

    /** The player can stop the clock between two ticks. */
    private boolean tick() {
        if (speed > 0) realm.advance();
        return speed > 0;
    }

    private boolean saveAfter(double seconds) {
        boolean isAlone = silence > SECONDS_ALONE;
        if (!isAlone) unsaved += seconds;
        double between = realm.isWorld() ? SECONDS_FOR_WORLD : SECONDS_BETWEEN_SAVES;
        boolean isTime = unsaved > (isAlone ? 0 : between);
        if (isTime) save();
        return isTime;
    }

    /** A closed page or a closed game: the town goes on without its player. */
    private void rest() {
        long now = clock.getAsLong();
        long seconds = realm.leftAt() == 0 ? 0 : (now - realm.leftAt()) / 1000;
        realm.leaveAt(now);
        realm.dawn(Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay());
        if (seconds < MIN_REST) return;
        Away report = realm.rest(seconds);
        if (seconds < MIN_REPORT) return;
        away = report;
        absences++;
        save();
    }

    private void save() {
        unsaved = 0;
        try {
            storage.saveRealm(realm);
            isSaveBroken = false;
        } catch (IOException e) {
            isSaveBroken = true;
        }
    }

    private void keepOldLand() {
        save();
        try {
            storage.keepOldLand();
        } catch (IOException e) {
            isSaveBroken = true;
        }
    }

    @Override
    public void close() {
        turns.take(() -> {
            save();
            return null;
        });
    }

    /** The query is {@code <game>-<revision>} of the last answer that the page has. Without it the answer has everything. */
    @Override
    public String state(String query) {
        return turns.take(() -> {
            silence = 0;
            rest();
            if (isAdmin) Admin.refill(realm);
            return Json.write(view(since(query)));
        });
    }

    /** @param since revision of the last answer that the page has, or 0 for everything */
    Map<String, Object> view(long since) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("game", game);
        view.put("speed", speed);
        view.put("isSaveBroken", isSaveBroken);
        view.put("isAdmin", isAdmin);
        view.put("isTestShop", isTestShop);
        if (isAdmin) view.put("levy", Admin.kinds().stream().map(Kind::name).toList());
        view.put("isFresh", since == 0);
        if (since == 0) view.putAll(rules());
        view.putAll(town(since));
        if (away != null) view.put("away", Map.of("number", absences, "seconds", away.seconds(), "stock", away.stock(), "prize", away.prize()));
        return view;
    }

    void openTestShop() {
        isTestShop = true;
    }

    Realm realm() {
        return realm;
    }

    boolean isSaveBroken() {
        return isSaveBroken;
    }

    /** What never changes during a game. */
    private Map<String, Object> rules() {
        Map<String, Object> rules = new LinkedHashMap<>();
        rules.put("rules", RealmView.rules(realm));
        rules.put("clanRules", ClanView.rules());
        rules.put("fairRules", FairView.rules());
        rules.put("seaRules", SeaView.rules());
        return rules;
    }

    private Map<String, Object> town(long since) {
        Map<String, Object> town = LevelView.with(RealmView.state(realm, Realm.PLAYER, since), realm, Realm.PLAYER);
        LurkerView.add(town, realm);
        ClanView.add(town, realm);
        FairView.add(town, realm);
        SeaView.add(town, realm, since);
        return town;
    }

    @Override
    public String act(List<String> parts) {
        return turns.take(() -> answer(parts));
    }

    private String answer(List<String> parts) {
        if (isAdmin) Admin.refill(realm);
        Reply reply = switch (parts.getFirst()) {
            case "speed" -> hurry(number(parts, 1));
            case "new" -> begin(parts);
            case "welcome" -> {
                away = null;
                yield new Reply(true, "");
            }
            // The town goes to the world and keeps all that it has.
            case "widen" -> widen();
            case "levy", "complete" -> admin(parts);
            case "buygems" -> isTestShop ? Till.give(realm, Bundle.valueOf(part(parts, 1))) : new Reply(false, "Gems are not for sale yet.");
            default -> realm.execute(Realm.PLAYER, order(moved(parts)));
        };
        return Json.write(Map.of("ok", reply.ok(), "text", reply.text()));
    }

    private Reply hurry(int wish) {
        if (!SPEEDS.contains(wish)) throw new IllegalArgumentException("Speed " + wish);
        speed = wish;
        return new Reply(true, "");
    }

    /** A new game keeps only the name and the picture of the player. */
    private Reply begin(List<String> parts) {
        int rivals = parts.size() > 1 ? number(parts, 1) : Realm.WORLD_RIVALS;
        Level level = parts.size() > 2 ? Level.valueOf(parts.get(2)) : Level.NORMAL;
        int size = parts.size() > 3 ? number(parts, 3) : Realm.WORLD;
        if (!SIZES.contains(size)) throw new IllegalArgumentException("Size " + size);
        Folk folk = parts.size() > 4 ? Folk.valueOf(parts.get(4)) : Folk.HEARTH;
        realm = Persona.keep(realm, new Realm(seeds.getAsLong(), size, rivals, level, folk));
        realm.shelter();
        game++;
        speed = 1;
        away = null;
        save();
        return new Reply(true, "");
    }

    private Reply widen() {
        if (!realm.canMove()) return new Reply(false, "Your town cannot move to the world.");
        keepOldLand();
        realm = realm.widen(seeds.getAsLong(), Realm.WORLD, Realm.WORLD_RIVALS, Level.NORMAL);
        realm.shelter();
        game++;
        save();
        return new Reply(true, "");
    }

    /** The revision that the page has of this game, or 0. */
    private long since(String query) {
        if (query == null || !query.matches("\\d{1,9}-\\d{1,18}")) return 0;
        String[] parts = query.split("-");
        return Integer.parseInt(parts[0]) == game ? Long.parseLong(parts[1]) : 0;
    }

    /** Only the start of the game turns this on, so the page of a normal player cannot do it. */
    private Reply admin(List<String> parts) {
        if (!isAdmin) return new Reply(false, "Only an admin can do this.");
        return parts.getFirst().equals("levy") ? Admin.levy(realm, Kind.valueOf(part(parts, 1))) : Admin.complete(realm);
    }

    /**
     * The name of an order can end with the shift that the page knows, as in {@code move@80-0}. If the land grew after
     * the last answer, the place of the order moves with it.
     */
    private List<String> moved(List<String> parts) {
        String[] name = parts.getFirst().split("@", 2);
        if (name.length < 2) return parts;
        List<String> order = new ArrayList<>(parts);
        order.set(0, name[0]);
        if (!name[1].matches("\\d{1,5}-\\d{1,5}")) throw new IllegalArgumentException("Not a shift: " + name[1]);
        String[] shift = name[1].split("-");
        int dx = realm.shiftX() - Integer.parseInt(shift[0]);
        int dy = realm.shiftY() - Integer.parseInt(shift[1]);
        if (dx == 0 && dy == 0) return order;
        int first = switch (name[0]) {
            case "move", "march", "wall", "land", "lurkto" -> 1;
            case "build", "rally" -> 2;
            case "plant", "pave", "sweep", "shift" -> Adornment.PLACE;
            default -> order.size();
        };
        int last = LINES.contains(name[0]) ? first + 4 : first + 2;
        for (int i = first; i < Math.min(last, order.size()); i++) {
            int by = (i - first) % 2 == 0 ? dx : dy;
            boolean isTile = TILES.contains(name[0]);
            order.set(i, isTile ? String.valueOf(number(order, i) + by) : String.valueOf(decimal(order, i) + by));
        }
        return order;
    }

    /** The units are always the last part, with a comma between two numbers. */
    private static Order order(List<String> parts) {
        return switch (parts.getFirst()) {
            case "move" -> new Order.Move(units(parts, 3), decimal(parts, 1), decimal(parts, 2));
            case "march" -> new Order.March(units(parts, 3), decimal(parts, 1), decimal(parts, 2));
            case "gather" -> new Order.Gather(units(parts, 2), number(parts, 1));
            case "build" -> new Order.Build(units(parts, 4), Structure.valueOf(part(parts, 1)), number(parts, 2), number(parts, 3));
            case "wall" -> new Order.Wall(units(parts, 5), number(parts, 1), number(parts, 2), number(parts, 3), number(parts, 4), parts.size() > 6 ? Structure.valueOf(part(parts, 6)) : Structure.WALL);
            case "help" -> new Order.Help(units(parts, 2), number(parts, 1));
            case "attack" -> new Order.Attack(units(parts, 2), number(parts, 1));
            case "deliver" -> new Order.Deliver(units(parts, 2), number(parts, 1));
            case "enter" -> new Order.Enter(units(parts, 2), number(parts, 1));
            case "leave" -> new Order.Leave(number(parts, 1), number(parts, 2));
            case "stop" -> new Order.Stop(units(parts, 1));
            case "train" -> new Order.Train(number(parts, 1), Kind.valueOf(part(parts, 2)));
            case "advance" -> new Order.Advance(number(parts, 1));
            case "improve" -> new Order.Improve(units(parts, 1));
            case "cancel" -> new Order.Cancel(number(parts, 1), number(parts, 2));
            case "rally" -> new Order.Rally(number(parts, 1), decimal(parts, 2), decimal(parts, 3), number(parts, 4));
            case "remove" -> new Order.Remove(number(parts, 1));
            case "research" -> new Order.Research(number(parts, 1), Craft.valueOf(part(parts, 2)));
            case "buy" -> new Order.Trade(Stuff.valueOf(part(parts, 1)), false);
            case "sell" -> new Order.Trade(Stuff.valueOf(part(parts, 1)), true);
            case "chest" -> new Order.OpenChest(part(parts, 1).equals("royal"));
            case "summon" -> new Order.Summon(Champion.valueOf(part(parts, 1)));
            case "introduce" -> new Order.Introduce(part(parts, 1), part(parts, 2));
            case "takeoff", "equip", "best", "sellgear", "sellparts", "forge", "fuse", "reforge", "recycle" -> outfit(parts);
            case "form" -> new Order.Form(number(parts, 1), parts.size() > 2 ? units(parts, 2) : List.of());
            case "refill" -> new Order.Refill(number(parts, 1));
            case "purchase" -> new Order.Buy(number(parts, 1));
            case "route" -> new Order.Route(units(parts, 2), number(parts, 1));
            case "seek" -> new Order.Seek(units(parts, 2), number(parts, 1));
            case "escort" -> new Order.Escort(units(parts, 2), number(parts, 1));
            case "propose" -> new Order.Propose(number(parts, 1), Wish.valueOf(part(parts, 2)), parts.size() > 3 ? Price.only(Stuff.valueOf(part(parts, 3)), number(parts, 4)) : Price.FREE);
            case "answer" -> new Order.Answer(number(parts, 1), part(parts, 2).equals("yes"));
            case "endpeace" -> new Order.EndPeace(number(parts, 1));
            case "give" -> new Order.Give(number(parts, 1), Stuff.valueOf(part(parts, 2)));
            case "explore" -> new Order.Explore(units(parts, 2), number(parts, 1));
            case "door", "cry", "climb", "hurry" -> descent(parts);
            case "hire", "callguards" -> service(parts);
            case "board", "land", "unload" -> voyage(parts);
            case "duel" -> new Order.Challenge(number(parts, 1), number(parts, 2), parts.size() > 3 ? Champion.valueOf(part(parts, 3)) : null);
            case "blow" -> new Order.GreatBlow();
            case "shield" -> new Order.LiftShield();
            case "yield" -> new Order.LeaveArena();
            case "arms" -> new Order.CallToArms(number(parts, 1), number(parts, 2));
            case "hatch" -> new Order.Hatch(number(parts, 1));
            case "follow" -> new Order.Follow(Beast.valueOf(part(parts, 1)), parts.size() > 2 ? Champion.valueOf(part(parts, 2)) : null);
            case "map" -> new Order.ReadMap();
            case "ward" -> new Order.RaiseWard();
            case "power" -> new Order.UsePower(Champion.valueOf(part(parts, 1)));
            case "decide" -> new Order.Decide(Choice.valueOf(part(parts, 1)), parts.size() > 2 ? Champion.valueOf(part(parts, 2)) : null);
            case "medal" -> new Order.TakeMedal(Medal.valueOf(part(parts, 1)));
            case "renew" -> new Order.Renew();
            case "gift", "claim", "step", "boon", "unleash", "listen", "buypass", "buypack", "passgems", "autoraise" -> reward(parts);
            case "study", "unstudy", "autostudy" -> study(parts);
            case "lurk", "lurkto" -> lurk(parts);
            case "recall" -> new Order.Recall(number(parts, 1));
            case "send" -> new Order.Send(number(parts, 1), number(parts, 2));
            default -> muster(parts);
        };
    }

    private static Order muster(List<String> parts) {
        return switch (parts.getFirst()) {
            case "enlist" -> new Order.Enlist(number(parts, 1), Kind.valueOf(part(parts, 2)), number(parts, 3));
            case "appoint" -> new Order.Appoint(number(parts, 1), Champion.valueOf(part(parts, 2)), part(parts, 3).equals("yes"));
            case "pick" -> new Order.PickBest(number(parts, 1), number(parts, 2));
            case "clan" -> Fellows.order(parts);
            case "plant", "pave", "sweep", "shift", "putaway", "tailor", "wear" -> Adornment.order(parts);
            case "fair" -> Fairground.order(parts);
            case "sea" -> Sailing.order(parts);
            default -> Campaign.order(parts);
        };
    }

    private static Order lurk(List<String> parts) {
        if (parts.getFirst().equals("lurk")) return new Order.CallLurker(part(parts, 1).equals("out"));
        return new Order.SendLurker(decimal(parts, 1), decimal(parts, 2));
    }

    private static Order reward(List<String> parts) {
        return switch (parts.getFirst()) {
            case "gift" -> new Order.TakeGift();
            case "claim" -> new Order.Claim(number(parts, 1));
            case "boon" -> new Order.ChooseBoon(Boon.valueOf(part(parts, 1)));
            case "unleash" -> new Order.UseBoon();
            case "buypass" -> new Order.BuyPass();
            case "buypack" -> new Order.BuyParcel(Parcel.valueOf(part(parts, 1)));
            case "passgems" -> new Order.TakePassGems();
            case "autoraise" -> new Order.AutoRaise(part(parts, 1).equals("yes"));
            case "listen" -> new Order.Listen(number(parts, 1));
            default -> new Order.TakeStep(number(parts, 1));
        };
    }

    /** The things of the heroes. Some of them, or some heroes, are one part with a comma between two. */
    private static Order outfit(List<String> parts) {
        return switch (parts.getFirst()) {
            case "takeoff" -> new Order.TakeOff(Champion.valueOf(part(parts, 1)), Slot.valueOf(part(parts, 2)));
            case "equip" -> new Order.Equip(Champion.valueOf(part(parts, 1)), number(parts, 2));
            case "best" -> new Order.EquipBest(parts.size() > 1 ? Champion.valueOf(part(parts, 1)) : null);
            case "sellgear" -> new Order.SellMany(units(parts, 1));
            case "sellparts" -> new Order.SellParts(parts.size() > 1 ? Part.valueOf(part(parts, 1)) : null);
            case "forge" -> new Order.Forge(Slot.valueOf(part(parts, 1)), Rarity.valueOf(part(parts, 2)));
            case "fuse" -> new Order.Fuse(units(parts, 1));
            case "reforge" -> new Order.Reforge(number(parts, 1));
            default -> new Order.Recycle(Arrays.stream(part(parts, 1).split(",")).map(Champion::valueOf).toList());
        };
    }

    private static Order service(List<String> parts) {
        return parts.getFirst().equals("hire") ? new Order.Hire(number(parts, 1), Kind.valueOf(part(parts, 2))) : new Order.CallGuards(number(parts, 1));
    }

    private static Order voyage(List<String> parts) {
        return switch (parts.getFirst()) {
            case "board" -> new Order.Board(units(parts, 2), number(parts, 1));
            case "land" -> new Order.Land(units(parts, 3), decimal(parts, 1), decimal(parts, 2));
            default -> new Order.Unload(number(parts, 1), parts.size() > 2 ? units(parts, 2) : List.of());
        };
    }

    private static Order study(List<String> parts) {
        return switch (parts.getFirst()) {
            case "study" -> new Order.StartStudy(Research.valueOf(part(parts, 1)));
            case "autostudy" -> new Order.AutoStudy(part(parts, 1).equals("yes"));
            default -> new Order.StopStudy();
        };
    }

    private static Order descent(List<String> parts) {
        return switch (parts.getFirst()) {
            case "door" -> new Order.OpenDoor(number(parts, 1));
            case "cry" -> new Order.WarCry();
            case "hurry" -> new Order.Hurry(number(parts, 1));
            default -> new Order.ClimbOut();
        };
    }

    static String part(List<String> parts, int index) {
        if (index >= parts.size()) throw new IllegalArgumentException("The order is too short.");
        return parts.get(index);
    }

    static int number(List<String> parts, int index) {
        return Integer.parseInt(part(parts, index));
    }

    static double decimal(List<String> parts, int index) {
        double value = Double.parseDouble(part(parts, index));
        if (!Double.isFinite(value)) throw new IllegalArgumentException("Not a place.");
        return value;
    }

    static List<Integer> units(List<String> parts, int index) {
        return Arrays.stream(part(parts, index).split(",")).map(Integer::valueOf).toList();
    }
}
