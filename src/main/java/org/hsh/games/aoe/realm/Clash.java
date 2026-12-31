package org.hsh.games.aoe.realm;

/** The hits of a great battle: how many soldiers fall, and how much heart the others lose. */
final class Clash {
    /** The part of its own number that a plain block defeats with each hit, hand to hand. */
    private static final double RATE = .004;
    /** Heart that a block loses if all its soldiers fall. It runs before that. */
    private static final double FEAR = 250;
    private static final double SIDE = 1.45;
    private static final double BACK = 2;
    private static final double SIDE_FEAR = 1.7;
    private static final double BACK_FEAR = 2.6;
    private static final double SLOPE = .3;
    private static final double DEEP = .7;
    private static final double COVER = .5;
    private static final double RIDER_IN_WOOD = .6;
    private static final double CHARGE = 2.4;
    private static final double WARD = .5;
    private static final double FURY = 1.4;
    private static final double BOUND = .5;
    private static final double RUNNER = 1.5;
    /** A stone hurts the blocks beside its target too, and close ranks more. */
    private static final double SPLASH = 32;
    private static final double SPLASH_PART = .3;
    private static final double BREAK = 3;

    private final War war;

    Clash(War war) {
        this.war = war;
    }

    /** A hit hand to hand. */
    void hit(Block block, Block foe) {
        Corps by = war.corps(block);
        Corps to = war.corps(foe);
        double side = side(block, foe);
        double wounds = RATE * block.men * by.arm.melee * by.formation.hit * power(block, by, to) * side;
        if (by.arm == Arm.RIDERS && war.field.isWood(foe.x, foe.y)) wounds *= RIDER_IN_WOOD;
        if (block.chargeUntil > war.tick && !(to.arm == Arm.SPEARS && side == 1)) wounds *= CHARGE;
        if (war.field.isDeep(block.x, block.y)) wounds *= DEEP;
        hurt(foe, to, wounds * to.formation.hurt, by.formation.scare * (side == BACK ? BACK_FEAR : side == SIDE ? SIDE_FEAR : 1));
    }

    void shoot(Block block, Block foe, int load) {
        Corps by = war.corps(block);
        Corps to = war.corps(foe);
        double wounds = load * RATE * block.men * by.arm.shot * Math.min(1, by.formation.hit) * power(block, by, to);
        if (by.arm != Arm.MACHINES) {
            arrow(foe, to, wounds);
            return;
        }
        for (Block other : war.blocks) {
            if (other == foe) arrow(foe, to, wounds);
            else if (other.isStanding() && war.corps(other).side == to.side && other.gap(foe) < SPLASH * war.size) arrow(other, war.corps(other), wounds * SPLASH_PART);
        }
    }

    private void arrow(Block foe, Corps to, double wounds) {
        if (war.field.isWood(foe.x, foe.y)) wounds *= COVER;
        hurt(foe, to, wounds * to.formation.arrows, 1);
    }

    /** What the two kinds, their skill, the ground and the feats of heroes do. */
    private double power(Block block, Corps by, Corps to) {
        double power = by.arm.against(to.arm) * by.skill.hit() * (.85 + .3 * war.luck.nextDouble());
        power *= 1 + SLOPE * (war.field.height(block.x, block.y) - war.field.height(to.middleX, to.middleY));
        if (by.arm == Arm.MACHINES && to.formation == Formation.SHIELDS) power *= BREAK;
        if (by.furyUntil > war.tick) power *= FURY;
        if (by.boundUntil > war.tick) power *= BOUND;
        return power;
    }

    /** A hit from the side or from the back is harder. Who runs shows the back. */
    private static double side(Block block, Block foe) {
        if (foe.posture == Posture.FLEE) return BACK;
        double turn = Math.abs(Math.IEEEremainder(Math.atan2(block.y - foe.y, block.x - foe.x) - foe.heading, 2 * Math.PI));
        return turn > Math.PI * .67 ? BACK : turn > Math.PI * .36 ? SIDE : 1;
    }

    private void hurt(Block foe, Corps to, double wounds, double fear) {
        double part = wounds / (to.arm.tough * to.skill.guard());
        if (to.wardUntil > war.tick) part *= WARD;
        if (foe.posture == Posture.FLEE) part *= RUNNER;
        if (war.field.isDeep(foe.x, foe.y)) part /= DEEP;
        foe.wounds += part;
        foe.fear += part / foe.start * FEAR * fear;
    }

    /** A mighty hit of a hero: it takes this part of each block near the place. */
    void smash(Corps target, int side, double part) {
        for (Block block : war.blocks) {
            if (!block.isStanding() || war.corps(block).side == side || Math.hypot(block.x - target.middleX, block.y - target.middleY) > 110) continue;
            block.wounds += block.men * part;
            block.fear += part * FEAR;
        }
    }
}
