package org.hsh.games.aoe.engine;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** What a player keeps in the living city, also after a new beginning: heroes, bag, coins and goals. */
public final class Account implements Serializable {
    private static final long serialVersionUID = 1;

    static final double STAR_BONUS = 0.10;
    private static final double SAME_MARK = 0.15;
    private static final double TWO_WITH_SAME_MARK = 0.05;

    // Coins and bag
    long gold = 200;
    int diamonds = 100;
    int tickets = 1;
    final EnumMap<Cache, Integer> caches = new EnumMap<>(Cache.class);
    final EnumMap<Booster, Integer> boosters = new EnumMap<>(Booster.class);
    final List<Gear> gear = new ArrayList<>();
    int nextGear = 1;

    // Heroes
    final EnumMap<HeroType, Hero> heroes = new EnumMap<>(HeroType.class);
    final List<Squad> squads = new ArrayList<>();
    HeroType cityHero;
    /** Draws since the last legendary hero. */
    int drawsWithoutLegend;
    int nextFreeDraw;

    // Missions
    int stage;
    int spoilsSince;

    // City
    final List<BuildingType> plan = new ArrayList<>();
    boolean autoCrew = true;
    int stars;
    Swap swap;

    // Goals
    final List<Quest> quests = new ArrayList<>();
    int questDay = -1;
    boolean dayComplete;
    int story;
    int points;
    int tiers;
    int gifts;
    int lastGiftDay = -1;
    int nextFreeCache;

    // Shop
    final List<Deal> deals = new ArrayList<>();
    int dealsUntil;
    Deal flash;
    int flashUntil;
    int flashWait = Pace.HOUR / 6;

    // Presence
    private boolean here = true;
    int leftAt;
    final EnumMap<ResourceType, Double> earned = new EnumMap<>(ResourceType.class);
    Report report;
    Reveal reveal;

    Account() {
        for (int i = 0; i < Squad.COUNT; i++) squads.add(new Squad());
        for (HeroType type : List.of(HeroType.UMBRA, HeroType.DEX)) heroes.put(type, new Hero(type));
        cityHero = HeroType.UMBRA;
        squads.getFirst().heroes.addAll(heroes.keySet());
    }

    void setHere(boolean here) {
        this.here = here;
    }

    // --- Strength ---

    /** Bonus for the city: from the city hero, and from the stars of earlier cities. */
    double perk(Perk perk) {
        Hero hero = cityHero == null ? null : heroes.get(cityHero);
        double bonus = hero != null && hero.type().perk == perk ? hero.perk() : 0;
        return perk == Perk.INCOME || perk == Perk.GATHER || perk == Perk.BUILD_SPEED ? bonus + STAR_BONUS * stars : bonus;
    }

    public int power(Hero hero) {
        double bonus = gear.stream().filter(g -> g.wornBy == hero.type()).mapToDouble(Gear::bonus).sum();
        return (int) Math.round(hero.power() * (1 + bonus) * (1 + STAR_BONUS * stars));
    }

    public int powerOf(List<HeroType> team) {
        int power = team.stream().mapToInt(t -> power(heroes.get(t))).sum();
        return (int) Math.round(power * (1 + unity(team)));
    }

    /** Bonus of heroes with the same mark in one squad. */
    public static double unity(List<HeroType> team) {
        long same = team.stream().mapToLong(a -> team.stream().filter(b -> b.mark == a.mark).count()).max().orElse(0);
        return same >= 3 ? SAME_MARK : same == 2 ? TWO_WITH_SAME_MARK : 0;
    }

    double talent(List<HeroType> team, Talent talent) {
        return team.stream().filter(t -> t.talent == talent).mapToDouble(t -> heroes.get(t).talent()).sum();
    }

    /** Heroes that are at home help to defend the base with half of their power. */
    double guardPower() {
        List<HeroType> home = heroes.values().stream().filter(h -> squadOf(h.type()) == null || squadOf(h.type()).isHome())
                .sorted(Comparator.comparingInt((Hero h) -> power(h)).reversed()).limit(Squad.HEROES).map(Hero::type).toList();
        return 0.5 * powerOf(home);
    }

    Squad squadOf(HeroType type) {
        return squads.stream().filter(s -> s.heroes.contains(type)).findFirst().orElse(null);
    }

    // --- What others can read ---

    public long gold() {
        return gold;
    }

    public int diamonds() {
        return diamonds;
    }

    public int tickets() {
        return tickets;
    }

    public int count(Cache cache) {
        return caches.getOrDefault(cache, 0);
    }

    public int count(Booster booster) {
        return boosters.getOrDefault(booster, 0);
    }

    public List<Gear> gear() {
        return Collections.unmodifiableList(gear);
    }

    public Map<HeroType, Hero> heroes() {
        return Collections.unmodifiableMap(heroes);
    }

    public List<Squad> squads() {
        return Collections.unmodifiableList(squads);
    }

    public HeroType cityHero() {
        return cityHero;
    }

    public int drawsWithoutLegend() {
        return drawsWithoutLegend;
    }

    public int nextFreeDraw() {
        return nextFreeDraw;
    }

    public int stage() {
        return stage;
    }

    public int spoilsSince() {
        return spoilsSince;
    }

    public List<BuildingType> plan() {
        return Collections.unmodifiableList(plan);
    }

    public boolean isCrewAutomatic() {
        return autoCrew;
    }

    public int stars() {
        return stars;
    }

    /** The open offer of another player, or null. */
    public Swap swap() {
        return swap;
    }

    public List<Quest> quests() {
        return Collections.unmodifiableList(quests);
    }

    public boolean isDayComplete() {
        return dayComplete;
    }

    /** The current part of the story, or null after the last one. */
    public Story story() {
        return story < Story.values().length ? Story.values()[story] : null;
    }

    public int points() {
        return points;
    }

    public int tiers() {
        return tiers;
    }

    public int gifts() {
        return gifts;
    }

    public int lastGiftDay() {
        return lastGiftDay;
    }

    public int nextFreeCache() {
        return nextFreeCache;
    }

    public List<Deal> deals() {
        return Collections.unmodifiableList(deals);
    }

    public int dealsUntil() {
        return dealsUntil;
    }

    /** The short offer, or null. */
    public Deal flash() {
        return flash;
    }

    public int flashUntil() {
        return flashUntil;
    }

    public boolean isHere() {
        return here;
    }

    public int leftAt() {
        return leftAt;
    }

    /** What happened while the player was away, or null after the player read it. */
    public Report report() {
        return report;
    }

    public Reveal reveal() {
        return reveal;
    }
}
