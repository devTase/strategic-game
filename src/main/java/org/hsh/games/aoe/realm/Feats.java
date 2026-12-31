package org.hsh.games.aoe.realm;

import java.util.List;

/** The powers of the heroes in a great battle: see {@link Feat}. */
final class Feats {
    private static final double RALLY = 45;
    private static final int HASTE = 220;
    private static final int BIND = 120;
    private static final int WARD = 180;
    private static final int FURY = 180;
    private static final double STRIKE = .12;
    /** Below this heart a block needs help. */
    private static final double AFRAID = 60;
    /** The leader of an enemy has the feat that its kind of battalion needs. */
    private static final Feat[] ENEMY = {Feat.FURY, Feat.WARD, Feat.STRIKE, Feat.HASTE, Feat.STRIKE};

    private final War war;

    Feats(War war) {
        this.war = war;
    }

    static Feat of(Corps corps) {
        return corps.hero == null ? ENEMY[corps.arm.ordinal()] : Feat.of(corps.hero.power);
    }

    /** Null if the feat helps now, or the reason why not. */
    String obstacle(Corps corps) {
        if (corps.skill.zeal() <= 0) return "No hero leads this battalion.";
        if (!corps.isStanding()) return "This battalion ran away.";
        if (corps.featAt > war.tick) return "The hero must rest first.";
        Feat feat = of(corps);
        boolean canHelp = switch (feat) {
            case RALLY -> war.blocks.stream().anyMatch(b -> isAfraid(corps, b));
            case HASTE -> near(corps, corps.side).stream().anyMatch(c -> c.fighting == 0 && (c.prey >= 0 || c.will == Will.GO));
            case BIND -> !near(corps, 1 - corps.side).isEmpty();
            case WARD, FURY -> near(corps, corps.side).stream().anyMatch(c -> c.fighting > 0);
            case STRIKE -> !near(corps, 1 - corps.side).isEmpty();
        };
        return canHelp ? null : feat.nobody + ".";
    }

    private List<Corps> near(Corps corps, int side) {
        return war.corps.stream().filter(c -> c.side == side && c.isStanding() && c.gap(corps) < Feat.RANGE).toList();
    }

    private boolean isAfraid(Corps corps, Block block) {
        return block.posture != Posture.GONE && block.morale < AFRAID && war.corps(block).side == corps.side && Math.hypot(block.x - corps.middleX, block.y - corps.middleY) < Feat.RANGE;
    }

    void start(Corps corps) {
        corps.featAt = war.tick + Feat.REST;
        corps.wishAt = 0;
        corps.featNumber++;
        double zeal = corps.skill.zeal();
        switch (of(corps)) {
            case RALLY -> war.blocks.stream().filter(b -> isAfraid(corps, b)).forEach(b -> calm(b, RALLY * zeal));
            case HASTE -> near(corps, corps.side).forEach(c -> c.hasteUntil = war.tick + (int) (HASTE * zeal));
            case BIND -> near(corps, 1 - corps.side).forEach(c -> c.boundUntil = war.tick + (int) (BIND * zeal));
            case WARD -> near(corps, corps.side).forEach(c -> c.wardUntil = war.tick + (int) (WARD * zeal));
            case FURY -> near(corps, corps.side).forEach(c -> c.furyUntil = war.tick + (int) (FURY * zeal));
            case STRIKE -> new Clash(war).smash(Captain.nearest(war, corps), corps.side, STRIKE * zeal);
        }
    }

    private static void calm(Block block, double heart) {
        block.morale = Math.min(Block.HEART, block.morale + heart);
        if (block.posture == Posture.FLEE) block.posture = Posture.STAND;
    }
}
