package org.hsh.games.aoe.realm;

import java.io.Serializable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.stream.IntStream;

/** What one player has and knows. */
final class Lord implements Serializable {
    private static final long serialVersionUID = 1;
    private static final int MAX_NOTICES = 12;
    private static final int INCOME_SECONDS = 180;
    private static final String[] NAMES = {"You", "Ashford", "Goldfen", "Thornwick"};
    /** The names of the other towns of a world have two parts. */
    private static final String[] FIRST = {"Oak", "Raven", "Stone", "Wolf", "Silver", "Black", "White", "Iron", "Elm", "Fox", "Winter", "Hazel"};
    private static final String[] SECOND = {"ford", "holm", "wick", "stead", "mere", "burn", "gate", "hurst"};

    final int id;
    /** The name and the picture that the player chose: see {@link Persona}. Null before that. */
    String title;
    String face;
    final double[] stock = {200, 200, 100, 200};
    Age age = Age.DARK;
    /** Only in saves of older versions: one value for each tile. */
    private boolean[] explored;
    private boolean[] visible;
    /** The tiles that the town knows, and the ones that it sees now. */
    Sight known;
    Sight view;
    long exploredRevision = 1;
    /** Each goal that the player reached stays reached, also if the building falls later. */
    int goal;
    final Deque<Notice> notices = new ArrayDeque<>();
    int notice;
    int lastAlarm = -1000;
    /** Tents of bandits that this player destroyed. */
    int tents;
    boolean isFallen;
    /** The buildings of others that somebody of this town saw. */
    Set<Integer> seen = new LinkedHashSet<>();
    /** The buildings of other towns that the player heard about. */
    Set<Integer> heard = new LinkedHashSet<>();

    /** Tick of the last new age. */
    int ageAt;
    List<Hero> heroes = new ArrayList<>();
    List<Gear> bag = new ArrayList<>();
    int lastGear;
    int gems;
    /** Chests that this town opened. */
    int chests;
    Deque<Prize> prizes = new ArrayDeque<>();
    int prize;
    /** The level of each {@link Craft}. */
    int[] crafts = new int[Craft.values().length];
    /** Gold for 100 pieces of each resource on the market. */
    double[] rates = Rates.start();
    boolean hasMonument;
    /** What the level of the monument adds to its bonus. */
    double glory;

    List<Squad> squads = squads();
    /** The board with missions. */
    List<Offer> offers = new ArrayList<>();
    int lastOffer;
    int boardUntil;
    /** Missions that this town started. */
    int missions;
    /** Null before the first use. */
    private Random luck;

    /** The offers of the merchant, and the tick when they change. */
    List<Ware> wares = new ArrayList<>();
    int lastWare;
    int waresUntil;
    /** Villagers work faster, and soldiers hit harder, before these ticks. */
    int feastUntil;
    int drumsUntil;
    /** The real day of the last gift and tasks, counted by the caller. 0 before the first one. */
    long day;
    boolean isGiftReady;
    /** Gold that the traders brought home. */
    double traded;
    /** Gifts that the player took. */
    int gifts;
    List<Errand> errands = new ArrayList<>();
    /** How much of each {@link Duty} the town did since its start. */
    int[] deeds = new int[Duty.values().length];

    /** What this people is good at. */
    Folk folk = Folk.HEARTH;
    /** The special building of the people is there. */
    boolean hasSeat;
    /** The group in a dungeon, or null, and how many groups went in. */
    Delve delve;
    int delves;
    /** Bosses of dungeons that this town defeated. */
    int dens;
    /** Titans that this town helped to defeat. */
    int titans;
    /** How fast time goes in dungeons. 0 is the same as 1. */
    int pace;
    /** The {@link Runes} since the last mythic hero. */
    int runes;
    /** How many of each {@link Part} the town has. */
    int[] parts = new int[Part.values().length];
    /** The duel in the arena that this town asked for, or null, and how many there were. */
    Duel duel;
    int duels;
    /** The points in the arena, and the best {@link Rank} that the town had. */
    int points;
    int rank;
    int victories;
    /** Wins in a row. */
    int streak;
    /** The tick from which on a duel with each other town is possible. */
    int[] ringAt = new int[Realm.WORLD_RIVALS + 1];

    /** The level of each {@link Relic}. */
    int[] relics = new int[Relic.values().length];

    /** The steps of each {@link Research} that are complete, and the one that goes on now, or null. */
    int[] studies = new int[Research.values().length];
    Study study;
    /** The university starts the next research itself when it has no work. */
    boolean isAutoStudy;

    /** The monthly pass. Only the player can have an active one. */
    CrownPass pass = new CrownPass();
    /** What the town bought in the shop. Only the player buys there. */
    Shop shop = new Shop();
    /** The soldiers who live in the castle. */
    Quarters quarters = new Quarters();

    /** The eggs and the animals from them. */
    List<Egg> eggs = new ArrayList<>();
    int lastEgg;
    List<Pet> pets = new ArrayList<>();
    /** Pieces of treasure maps, the hunt that goes on, or null, and how many treasures the town has. */
    int pieces;
    Hunt hunt;
    int hunts;
    /** The things for the museum. */
    List<Find> finds = new ArrayList<>();
    boolean hasMuseum;
    /** The level of each {@link Medal} for which the town has its gems, and all levels that it heard about. */
    int[] medals = new int[Medal.values().length];
    int medalsKnown;
    /** The most waves that the town held in one siege night. */
    int bestNight;
    /** What the town did of the task of the festival before this season. */
    int feastFrom;
    boolean isFeastDone;
    /** Festivals that the town celebrated. */
    int feasts;

    /** What the buildings of {@link Works} remember. */
    Estate estate = new Estate();

    /** The battalions and the wars. Only the player has some. */
    Host host = new Host();
    Fellowship fellowship = new Fellowship();
    /** The unknown sea. Only the player goes there. */
    Atlas atlas = new Atlas();
    /** The story of the First Hearth. Only the one of the player goes on. */
    Plot plot = new Plot();

    /** The ornaments of the town and the clothes of its heroes. Only the player has some. */
    Decor decor = new Decor();

    /** The man who explores the land. Only the player sends him out. */
    Lurker lurker = new Lurker();

    /** The saga of the town, or null before the first real day. */
    Chronicle chronicle;

    /** The event of the week. Only the player has one. */
    Fair fair = new Fair();

    /** What the villagers brought home in this second, and in a normal second of the last minutes. */
    double[] brought = new double[Stuff.values().length];
    double[] income = new double[Stuff.values().length];

    /** Room that an admin gives. Nobody saves it. */
    transient int places;

    Lord(int id, int size) {
        this.id = id;
        known = new Sight(size);
        view = new Sight(size);
    }

    private static List<Squad> squads() {
        return IntStream.rangeClosed(1, Squad.COUNT).mapToObj(Squad::new).toList();
    }

    /** An old save does not have the fields that came later. */
    void update() {
        addSight();
        addHeroes();
        addSquads();
        if (heard == null) heard = new LinkedHashSet<>();
        if (wares == null) {
            wares = new ArrayList<>();
            errands = new ArrayList<>();
            deeds = new int[Duty.values().length];
        }
        if (folk == null) folk = Folk.HEARTH;
        addPlaces();
        if (relics == null) relics = new int[Relic.values().length];
        if (ringAt == null) ringAt = new int[Realm.WORLD_RIVALS + 1];
        deeds = Arrays.copyOf(deeds, Duty.values().length);
        addPets();
        addParts();
        addProgress();
        if (chronicle != null) chronicle.update(deeds.length);
    }

    private void addSight() {
        if (explored == null) return;
        known = Sight.of(explored);
        view = Sight.of(visible);
        explored = null;
        visible = null;
    }

    private void addPlaces() {
        if (lurker == null) lurker = new Lurker();
        if (estate == null) estate = new Estate();
        if (host == null) host = new Host();
        if (host.dominion == null) host.dominion = new Dominion();
        if (fellowship == null) fellowship = new Fellowship();
        if (atlas == null) atlas = new Atlas();
        if (plot == null) plot = new Plot();
        if (decor == null) decor = new Decor();
        if (fair == null) fair = new Fair();
        if (pass == null) pass = new CrownPass();
        if (shop == null) shop = new Shop();
        if (quarters == null) quarters = new Quarters();
        fair.update();
    }

    /** New medals and researches begin at zero. */
    private void addProgress() {
        medals = Arrays.copyOf(medals, Medal.values().length);
        studies = studies == null ? new int[Research.values().length] : Arrays.copyOf(studies, Research.values().length);
    }

    private void addPets() {
        if (eggs != null) return;
        eggs = new ArrayList<>();
        pets = new ArrayList<>();
        finds = new ArrayList<>();
        medals = new int[0];
        feastFrom = deeds[Season.SPRING.duty.ordinal()];
    }

    /** The things of the player from before get their traits now. */
    private void addParts() {
        boolean isOld = parts == null;
        parts = isOld ? new int[Part.values().length] : Arrays.copyOf(parts, Part.values().length);
        if (!isOld || id != Realm.PLAYER) return;
        bag.replaceAll(g -> g.rolled(luck(0)));
        for (Hero hero : heroes) hero.gear.replaceAll((slot, g) -> g.rolled(luck(0)));
    }

    private void addSquads() {
        if (squads != null) return;
        squads = squads();
        offers = new ArrayList<>();
        brought = new double[Stuff.values().length];
        income = new double[Stuff.values().length];
        goal = Math.min(goal, Goal.SQUAD.ordinal());
    }

    private void addHeroes() {
        if (heroes != null) return;
        heroes = new ArrayList<>();
        bag = new ArrayList<>();
        prizes = new ArrayDeque<>();
        crafts = new int[Craft.values().length];
        rates = Rates.start();
        goal = Math.min(goal, Goal.HALL.ordinal());
    }

    /** The chance for missions, wares and tasks. It is not the one of the realm, so they do not change the rest of the game. */
    Random luck(int tick) {
        if (luck == null) luck = new Random(31L * tick + id);
        return luck;
    }

    void did(Duty duty, int amount) {
        deeds[duty.ordinal()] += amount;
        fair.did(Merit.of(duty), amount);
    }

    int craft(Craft craft) {
        return crafts[craft.ordinal()];
    }

    int relic(Relic relic) {
        return relics[relic.ordinal()];
    }

    /** The number that a research gives now. */
    int learned(Research research) {
        return studies[research.ordinal()] * research.part;
    }

    /** The same as a part of one, for a research in percent. */
    double gain(Research research) {
        return learned(research) / 100.0;
    }

    int craftLevels() {
        return Arrays.stream(crafts).sum();
    }

    /** Null if the town does not have this hero. */
    Hero hero(Champion champion) {
        return heroes.stream().filter(h -> h.champion == champion).findFirst().orElse(null);
    }

    /** Null if the town does not have this animal. */
    Pet pet(Beast beast) {
        return pets.stream().filter(p -> p.beast == beast).findFirst().orElse(null);
    }

    /** Null if there is no squad with this number. */
    Squad squad(int number) {
        return number >= 1 && number <= Squad.COUNT ? squads.get(number - 1) : null;
    }

    /** Why this squad cannot do something now, or null if it is not away. */
    String away(int number) {
        Squad squad = squad(number);
        if (squad == null) return "There is no such squad.";
        if (squad.journey != null) return "This squad is on a mission.";
        return atlas.isAtSea(squad) ? "This squad is at sea." : null;
    }

    /** Nobody of a fallen town comes back from a place outside the map. */
    void fall() {
        isFallen = true;
        for (Squad squad : squads) squad.journey = null;
        delve = null;
        duel = null;
        host = new Host();
        atlas = new Atlas();
    }

    /** One time each second. In the winter the farms rest, but the town does not forget what they give. */
    void count(boolean isWinter) {
        for (int i = 0; i < income.length; i++) {
            if (!isWinter || i != Stuff.FOOD.ordinal() || brought[i] > income[i]) income[i] += (brought[i] - income[i]) / INCOME_SECONDS;
            brought[i] = 0;
        }
    }

    long heroesOut() {
        return heroes.stream().filter(h -> h.unit != 0 && host.dominion.of(h.champion) == null).count();
    }

    String name() {
        if (title != null) return title;
        if (id < NAMES.length) return NAMES[id];
        int number = id - NAMES.length;
        return FIRST[number % FIRST.length] + SECOND[(number / FIRST.length + number) % SECOND.length];
    }

    boolean canPay(Price price) {
        for (Stuff stuff : Stuff.values()) if (stock[stuff.ordinal()] < price.of(stuff)) return false;
        return true;
    }

    void pay(Price price) {
        for (Stuff stuff : Stuff.values()) stock[stuff.ordinal()] -= price.of(stuff);
    }

    void refund(Price price) {
        for (Stuff stuff : Stuff.values()) stock[stuff.ordinal()] += price.of(stuff);
    }

    /** For a refused order: what is missing, in words. */
    String missing(Price price) {
        StringBuilder text = new StringBuilder();
        for (Stuff stuff : Stuff.values()) {
            int gap = (int) Math.ceil(price.of(stuff) - stock[stuff.ordinal()]);
            if (gap > 0) text.append(text.isEmpty() ? "You need " : " and ").append(gap).append(" more ").append(stuff.label.toLowerCase());
        }
        return text.append('.').toString();
    }

    void tell(Notice.Tone tone, String text, double x, double y) {
        notices.addLast(new Notice(++notice, tone, text, x, y));
        while (notices.size() > MAX_NOTICES) notices.removeFirst();
    }
}
