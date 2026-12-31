package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** The fight of two armies on a field: strengths, ground, heart, formations and the time that it needs. */
class GreatBattleTest {
    private static final Corps.Skill PLAIN = new Corps.Skill(1.5, 1.1, 1, 1, 0);

    /** A flat field with one battalion on each side. */
    static War war(Arm one, Arm two, long seed) {
        War war = field(seed);
        add(war, 0, one, 600);
        add(war, 1, two, 600);
        return ready(war);
    }

    private static War field(long seed) {
        War war = new War(1, "Nobody", -1, null, Odds.FAIR, 20_000, seed);
        war.field.hills.clear();
        war.field.woods.clear();
        return war;
    }

    private static Corps add(War war, int side, Arm arm, double y) {
        Corps corps = new Corps(war.corps.size(), side, 0, arm, arm.kind, null, PLAIN, 20_000);
        war.corps.add(corps);
        corps.heading = side == 0 ? 0 : Math.PI;
        for (int i = 0; i < 40; i++) {
            Block block = new Block(war.blocks.size(), corps.id, 500);
            block.slot = i;
            block.heading = corps.heading;
            war.blocks.add(block);
        }
        Campaigns.set(war, corps, side == 0 ? 500 : 1000, y);
        return corps;
    }

    private static War ready(War war) {
        war.isBegun = true;
        new Warfare(war).count();
        return war;
    }

    private static void run(War war, int ticks) {
        Warfare warfare = new Warfare(war);
        for (int i = 0; i < ticks && war.winner < 0; i++) warfare.advance();
    }

    /** How much more of the first army is alive at the end, on average. */
    private static double lead(Arm one, Arm two) {
        double sum = 0;
        for (int seed = 1; seed <= 7; seed++) {
            War war = war(one, two, seed);
            run(war, Warfare.LIMIT);
            assertTrue(war.winner >= 0);
            sum += war.alive(0) / war.start(0) - war.alive(1) / war.start(1);
        }
        return sum / 7;
    }

    @ParameterizedTest
    @CsvSource({"SPEARS, RIDERS", "RIDERS, ARCHERS", "ARCHERS, FOOT", "FOOT, SPEARS", "RIDERS, MACHINES", "MACHINES, ARCHERS"})
    void eachKindIsStrongAgainstAnother(Arm strong, Arm weak) {
        assertTrue(strong.against(weak) >= weak.against(strong));
        assertTrue(lead(strong, weak) > .1, strong + " against " + weak);
    }

    @ParameterizedTest
    @EnumSource(Arm.class)
    void theSameKindIsFairForBothSides(Arm arm) {
        assertEquals(0, lead(arm, arm), .16);
    }

    /** What one hit does to a block that looks to the right. The enemy stands at this place. */
    private static double[] hit(double x, double y, Formation formation) {
        War war = war(Arm.FOOT, Arm.FOOT, 5);
        Block foe = war.blocks.getFirst();
        Block by = war.blocks.getLast();
        war.corps.getFirst().formation = formation;
        foe.x = foe.y = 600;
        foe.heading = 0;
        by.x = 600 + x;
        by.y = 600 + y;
        for (int i = 0; i < 200; i++) new Clash(war).hit(by, foe);
        return new double[]{foe.wounds, foe.fear};
    }

    @Test
    void aHitFromTheSideOrTheBackHurtsMoreAndFrightensMore() {
        double[] front = hit(15, 0, Formation.LINE);
        double[] side = hit(0, 15, Formation.LINE);
        double[] back = hit(-15, 0, Formation.LINE);
        assertTrue(side[0] > front[0] * 1.3 && back[0] > side[0] * 1.2);
        assertTrue(side[1] / side[0] > front[1] / front[0] * 1.4 && back[1] / back[0] > side[1] / side[0] * 1.2);
    }

    @Test
    void aShieldWallTakesLessAndMachinesBreakIt() {
        assertTrue(hit(15, 0, Formation.SHIELDS)[0] < hit(15, 0, Formation.LINE)[0] * .8);
        assertTrue(shot(Arm.ARCHERS, Formation.SHIELDS) < shot(Arm.ARCHERS, Formation.LINE) * .6);
        assertTrue(shot(Arm.MACHINES, Formation.SHIELDS) > shot(Arm.MACHINES, Formation.LINE) * 1.2);
        assertTrue(shot(Arm.ARCHERS, Formation.WEDGE) > shot(Arm.ARCHERS, Formation.LINE) * 1.2);
    }

    private static double shot(Arm arm, Formation formation) {
        War war = war(Arm.FOOT, arm, 5);
        war.corps.getFirst().formation = formation;
        for (int i = 0; i < 200; i++) new Clash(war).shoot(war.blocks.getLast(), war.blocks.getFirst(), 1);
        return war.blocks.getFirst().wounds;
    }

    @Test
    void theGroundMatters() {
        Field.Patch patch = new Field.Patch(600, 600, 100, 100);
        War war = war(Arm.FOOT, Arm.ARCHERS, 5);
        Block foe = war.blocks.getFirst();
        foe.x = foe.y = 600;
        double open = shotAt(war, foe);
        war.field.woods.add(patch);
        assertTrue(shotAt(war, foe) < open * .7, "a wood hides from arrows");
        assertTrue(war.field.pace(Arm.RIDERS, 600, 600) < war.field.pace(Arm.FOOT, 600, 600));
        war.field.woods.clear();
        war.field.hills.add(new Field.Patch(war.blocks.getLast().x, war.blocks.getLast().y, 100, 100));
        assertTrue(shotAt(war, foe) > open * 1.15, "from a hill it hits harder");
        assertEquals(1, war.field.pace(Arm.FOOT, 60, 60));
    }

    private static double shotAt(War war, Block foe) {
        foe.wounds = 0;
        for (int i = 0; i < 200; i++) new Clash(war).shoot(war.blocks.getLast(), foe, 1);
        return foe.wounds;
    }

    @Test
    void aRiverSlowsAndHurtsButItHasFords() {
        Field field = null;
        for (int seed = 0; field == null || !field.hasRiver; seed++) field = new Field(new java.util.Random(seed));
        double ford = Field.HIGH / 2 + field.ford;
        assertTrue(field.isDeep(field.river(600), 600));
        assertFalse(field.isDeep(field.river(ford), ford));
        assertTrue(field.pace(Arm.FOOT, field.river(600), 600) < field.pace(Arm.FOOT, field.river(ford), ford));
    }

    @Test
    void theFieldIsFairForBothSides() {
        for (int seed = 0; seed < 40; seed++) {
            Field field = new Field(new java.util.Random(seed));
            for (double x = 10; x < Field.WIDE; x += 90) for (double y = 10; y < Field.HIGH; y += 90) {
                assertEquals(field.height(x, y), field.height(Field.WIDE - x, Field.HIGH - y), 1e-6);
                assertEquals(field.isWood(x, y), field.isWood(Field.WIDE - x, Field.HIGH - y));
                assertEquals(field.isDeep(x, y), field.isDeep(Field.WIDE - x, Field.HIGH - y));
            }
        }
    }

    @Test
    void aBlockThatLosesTooMuchRunsAwayAndFrightensTheOnesBesideIt() {
        War war = war(Arm.FOOT, Arm.FOOT, 3);
        Block block = war.blocks.get(5);
        Block beside = war.blocks.stream().filter(b -> b.corps == 0 && b != block).min(java.util.Comparator.comparingDouble(block::gap)).orElseThrow();
        block.morale = -1;
        run(war, 1);
        assertEquals(Posture.FLEE, block.posture);
        run(war, 1);
        assertTrue(beside.morale < Block.HEART);
        double x = block.x;
        run(war, 20);
        assertTrue(block.x < x, "it runs to its own side");
        assertTrue(block.men > 400);
    }

    @Test
    void theHeartBreaksLongBeforeTheLastSoldierFalls() {
        War war = war(Arm.FOOT, Arm.FOOT, 3);
        run(war, Warfare.LIMIT);
        double lost = 1 - war.alive(1 - war.winner) / 20_000;
        assertTrue(lost > .2 && lost < .75, "lost " + lost);
        assertTrue(war.blocks.stream().noneMatch(b -> b.men < 0));
    }

    @Test
    void battlesTakeSomeMinutes() {
        double ticks = 0;
        for (int seed = 0; seed < 12; seed++) {
            War war = full(seed);
            run(war, Warfare.LIMIT + 10);
            assertTrue(war.winner >= 0 && war.tick <= Warfare.LIMIT);
            ticks += war.tick / 12.0;
        }
        assertTrue(ticks > 1500 && ticks < Warfare.LIMIT, "ticks " + ticks);
    }

    /** All that a battle can be: five battalions of 20,000 on each side. */
    static War full(long seed) {
        War war = field(seed);
        for (int side = 0; side < 2; side++) for (Arm arm : Arm.values()) add(war, side, arm, 170 + arm.ordinal() * 215);
        return ready(war);
    }

    @Test
    void oneTickOfTheLargestBattleIsShort() {
        run(full(1), Warfare.LIMIT);
        War war = full(2);
        assertEquals(200_000, war.start(0) + war.start(1));
        long before = System.nanoTime();
        run(war, 1500);
        double millis = (System.nanoTime() - before) / 1e6 / war.tick;
        assertTrue(millis < 2, "one tick needs " + millis + " ms");
    }

    @ParameterizedTest
    @EnumSource(Formation.class)
    void eachFormationHasAPlaceForEachBlock(Formation formation) {
        java.util.Set<String> places = new java.util.TreeSet<>();
        for (int i = 0; i < 40; i++) places.add(java.util.Arrays.toString(formation.slot(i, 40)));
        assertEquals(40, places.size());
        assertEquals(0, formation.slot(0, 40)[0]);
    }

    @ParameterizedTest
    @EnumSource(Power.class)
    void thePowerOfEachHeroHasAFeat(Power power) {
        assertNotNull(Feat.of(power));
    }

    @ParameterizedTest
    @EnumSource(Feat.class)
    void eachFeatHelps(Feat feat) {
        Champion hero = java.util.Arrays.stream(Champion.values()).filter(c -> Feat.of(c.power) == feat).findFirst().orElseThrow();
        War war = field(4);
        Corps led = new Corps(0, 0, 1, Arm.FOOT, Kind.ROYAL_GUARD, hero, new Corps.Skill(1.5, 1.1, 1, 1, 1), 1000);
        war.corps.add(led);
        war.blocks.add(new Block(0, 0, 500));
        war.blocks.add(new Block(1, 0, 500));
        Corps foe = add(war, 1, Arm.FOOT, 600);
        Campaigns.set(war, led, 500, 600);
        Campaigns.set(war, foe, 600, 600);
        ready(war);
        led.fighting = 0;
        led.prey = 1;
        war.blocks.getFirst().morale = 20;
        if (feat == Feat.WARD || feat == Feat.FURY) led.fighting = 1;
        Feats feats = new Feats(war);
        assertNull(feats.obstacle(led));
        feats.start(led);
        assertEquals("The hero must rest first.", feats.obstacle(led));
        boolean helps = switch (feat) {
            case RALLY -> war.blocks.getFirst().morale > 50;
            case HASTE -> led.hasteUntil > war.tick;
            case WARD -> led.wardUntil > war.tick;
            case FURY -> led.furyUntil > war.tick;
            case BIND -> foe.boundUntil > war.tick;
            case STRIKE -> war.blocks.getLast().wounds > 0;
        };
        assertTrue(helps);
    }
}
