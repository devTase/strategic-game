package org.hsh.games.aoe.realm;

/** The kinds of islands: in which sea the first one is, what a colony sends, and the special good of its workshop. */
public enum Isle {
    PALM("Palm island", 1, Stuff.FOOD, Stuff.WOOD, "Sunfruit", "Villagers get food %d%% faster", 1),
    CORAL("Coral island", 1, Stuff.GOLD, Stuff.FOOD, "Pearls", "Trade carts bring %d%% more gold", 2),
    MUSHROOM("Mushroom island", 2, Stuff.WOOD, Stuff.FOOD, "Glowcaps", "Researches are ready %d%% faster", 1),
    BIRD("Bird island", 2, Stuff.FOOD, Stuff.STONE, "Storm feathers", "Soldiers and heroes walk %d%% faster", 1),
    ICE("Ice island", 3, Stuff.STONE, Stuff.FOOD, "Blue ice", "Tired heroes are ready %d%% faster", 2),
    DROWNED("Drowned island", 3, Stuff.STONE, Stuff.GOLD, "Old bronze", "Buildings have %d%% more health", 1),
    FIRE("Fire island", 4, Stuff.STONE, Stuff.GOLD, "Emberglass", "Soldiers hit %d%% harder", 1),
    TURTLE("Turtle island", 5, Stuff.WOOD, Stuff.GOLD, "Shellwood", "Buildings are built and raised %d%% faster", 2);

    /** The part of the goods that is the first one. The rest is the second one. */
    static final double FIRST = .6;

    public final String label;
    /** The first sea with this kind. */
    final int sea;
    final Stuff first;
    final Stuff second;
    public final String good;
    private final String effect;
    /** What one level of the workshop gives, in percent. */
    final int percent;

    Isle(String label, int sea, Stuff first, Stuff second, String good, String effect, int percent) {
        this.label = label;
        this.sea = sea;
        this.first = first;
        this.second = second;
        this.good = good;
        this.effect = effect;
        this.percent = percent;
    }

    String effect(int level) {
        return effect.formatted(percent * level);
    }

    /** The part of the goods of a colony that is this. */
    double share(Stuff stuff) {
        return stuff == first ? FIRST : stuff == second ? 1 - FIRST : 0;
    }
}
