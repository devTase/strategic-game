package org.hsh.games.aoe.realm;

import java.util.List;

/** Moves a great battle one tick: the battalions march, the blocks fight, and who loses too much runs away. */
final class Warfare {
    /** One block needs this much place beside and behind the next one. */
    static final double WIDE = 20;
    static final double DEEP = 15;
    /** Soldiers fight hand to hand at this distance. */
    static final double CONTACT = 18;
    /** A block leaves its place for an enemy who is so near. Who holds the line waits longer. */
    private static final double SEEK = 95;
    private static final double SEEK_HOLD = 45;
    private static final double FAR = 1e9;
    private static final double WISH = .5;
    /** Who fights turns slowly, so a second enemy comes from the side. */
    private static final double TURN_FIGHT = .012;
    /** Blocks look around and hit one time in so many ticks. */
    private static final int BEAT = 5;
    /** A machine needs longer. */
    private static final int LOAD = 40;
    /** A battalion waits if its blocks are so far behind. */
    private static final double LAG = 40;
    private static final double TURN = .03;
    private static final double RUN = 1.35;
    private static final double HASTE = 1.7;
    /** Who walks away from a fight is slow. */
    private static final double LEAVE = .55;
    /** Riders charge after so many steps, for so many ticks. */
    private static final double CHARGE = 90;
    private static final int CHARGE_TICKS = 40;
    /** Heart that comes back in each second without a fight, and who runs stands again with so much. */
    private static final double CALM = .5;
    private static final double RALLY = 45;
    private static final double SAFE = 170;
    /** The fear of the blocks beside one that runs away. */
    private static final double PANIC = 2.5;
    private static final double PANIC_RANGE = 40;
    /** A side with less than this part of its soldiers gives up. */
    private static final double LEAST = .12;
    /** After this time the side with more soldiers wins. */
    static final int LIMIT = 3600;
    /** The end of a battle is not the end of the picture: the others run. */
    private static final int CLOSE = 80;

    private final War war;
    private final Clash clash;

    Warfare(War war) {
        this.war = war;
        this.clash = new Clash(war);
    }

    void advance() {
        war.tick++;
        if (war.winner >= 0) {
            war.blocks.stream().filter(b -> b.posture == Posture.FLEE).forEach(this::flee);
            return;
        }
        count();
        if (war.tick % 20 == 1) new Captain(war).think();
        for (Corps corps : war.corps) if (corps.isStanding()) march(corps);
        for (Block block : war.blocks) if (block.posture != Posture.GONE) act(block);
        push();
        for (Block block : war.blocks) if (block.posture != Posture.GONE) settle(block);
        if (war.tick % 10 == 0) judge();
    }

    /** The sums of each battalion. */
    void count() {
        for (Corps corps : war.corps) corps.clear();
        for (Block block : war.blocks) {
            Corps corps = war.corps(block);
            corps.men += block.men;
            if (block.isStanding()) corps.count(block);
        }
        for (Corps corps : war.corps) corps.middle();
    }

    // --- Battalions

    private void march(Corps corps) {
        if (war.tick % 40 == corps.id && corps.fighting == 0) close(corps);
        aim(corps);
        if (corps.fighting > 0 && corps.will != Will.GO) {
            corps.x += (corps.middleX - corps.x) * .05;
            corps.y += (corps.middleY - corps.y) * .05;
            return;
        }
        double gap = Math.hypot(corps.goalX - corps.x, corps.goalY - corps.y);
        if (gap < 1) {
            if (corps.will == Will.GO) corps.will = Will.HOLD;
            return;
        }
        double step = Math.min(gap, pace(corps) * war.field.pace(corps.arm, corps.x, corps.y));
        if (Math.hypot(corps.middleX - corps.x, corps.middleY - corps.y) > LAG * war.size) step *= .3;
        corps.x += (corps.goalX - corps.x) / gap * step;
        corps.y += (corps.goalY - corps.y) / gap * step;
    }

    private double pace(Corps corps) {
        if (corps.boundUntil > war.tick) return 0;
        return corps.arm.speed * corps.skill.pace() * corps.formation.speed * (corps.hasteUntil > war.tick ? HASTE : 1);
    }

    /** The goal follows the enemy, and the front turns to it. */
    private void aim(Corps corps) {
        Corps prey = corps.prey < 0 ? null : war.corps.get(corps.prey);
        if (prey != null && !prey.isStanding()) {
            corps.stop(Will.AUTO);
            prey = null;
        }
        if (prey != null) {
            boolean isThere = corps.arm.isRanged() && corps.gap(prey) < corps.arm.reach * .85;
            corps.goalX = isThere ? corps.x : prey.middleX;
            corps.goalY = isThere ? corps.y : prey.middleY;
        }
        Corps front = prey != null ? prey : Captain.nearest(war, corps);
        if (front == null) return;
        turn(corps, Math.atan2(front.middleY - corps.y, front.middleX - corps.x));
    }

    private static void turn(Corps corps, double wish) {
        double gap = Math.IEEEremainder(wish - corps.heading, 2 * Math.PI);
        corps.heading += Math.clamp(gap, -TURN, TURN);
    }

    /** Who stands takes the places of those who fell. */
    void close(Corps corps) {
        int slot = 0;
        for (Block block : war.blocks) if (block.corps == corps.id && block.isStanding()) block.slot = slot++;
    }

    /** The place of a block in its battalion. */
    double[] place(Corps corps, Block block) {
        double[] slot = corps.formation.slot(block.slot, Math.max(corps.blocks, block.slot + 1));
        double k = war.size * (corps.formation == Formation.SHIELDS ? .85 : 1);
        double back = slot[0] * DEEP * k;
        double beside = slot[1] * WIDE * k;
        double cos = Math.cos(corps.heading);
        double sin = Math.sin(corps.heading);
        return new double[]{corps.x - cos * back - sin * beside, corps.y - sin * back + cos * beside};
    }

    // --- Blocks

    private void act(Block block) {
        if (block.posture == Posture.FLEE) {
            flee(block);
            return;
        }
        Corps corps = war.corps(block);
        if ((war.tick + block.id) % BEAT == 0) block.foe = nearest(block, corps);
        Block foe = block.foe < 0 ? null : war.blocks.get(block.foe);
        if (foe == null || foe.posture == Posture.GONE) follow(block, corps, 1);
        else act(block, corps, foe, block.gap(foe));
    }

    private void act(Block block, Corps corps, Block foe, double gap) {
        if (corps.will == Will.GO) follow(block, corps, gap < CONTACT * war.size ? LEAVE : 1);
        else if (gap < CONTACT * war.size) fight(block, foe);
        else if (corps.arm.isRanged() && gap < corps.arm.reach * (1 + .2 * war.field.height(block.x, block.y))) shoot(block, foe);
        else if (!corps.arm.isRanged() && gap < (corps.will == Will.HOLD ? SEEK_HOLD : SEEK)) walk(block, corps, foe.x, foe.y, 1);
        else follow(block, corps, 1);
    }

    /** Who runs away counts as farther, so nobody forgets the battle for them, and the target of the battalion as nearer. */
    private int nearest(Block block, Corps corps) {
        double least = FAR;
        int best = -1;
        for (Block other : war.blocks) {
            if (other.posture == Posture.GONE || war.corps(other).side == corps.side) continue;
            double dx = other.x - block.x;
            double dy = other.y - block.y;
            double gap = (dx * dx + dy * dy) * wish(corps, other);
            if (gap < least) {
                least = gap;
                best = other.id;
            }
        }
        return best;
    }

    private static double wish(Corps corps, Block other) {
        if (other.posture == Posture.FLEE) return 4;
        return other.corps == corps.prey ? WISH : 1;
    }

    private void fight(Block block, Block foe) {
        if (block.posture != Posture.FIGHT) {
            if (block.run > CHARGE && war.corps(block).arm == Arm.RIDERS) block.chargeUntil = war.tick + CHARGE_TICKS;
            block.run = 0;
            block.posture = Posture.FIGHT;
        }
        face(block, Math.atan2(foe.y - block.y, foe.x - block.x), TURN_FIGHT);
        if ((war.tick + block.id) % BEAT == 0) clash.hit(block, foe);
    }

    private void shoot(Block block, Block foe) {
        block.posture = Posture.SHOOT;
        face(block, Math.atan2(foe.y - block.y, foe.x - block.x), .08);
        boolean isMachine = war.corps(block).arm == Arm.MACHINES;
        if ((war.tick + block.id) % (isMachine ? LOAD : BEAT) == 0) clash.shoot(block, foe, isMachine ? LOAD / BEAT : 1);
    }

    private void follow(Block block, Corps corps, double part) {
        double[] place = place(corps, block);
        double gap = Math.hypot(place[0] - block.x, place[1] - block.y);
        if (gap < 2) {
            block.posture = Posture.STAND;
            block.run = 0;
            face(block, corps.heading, .1);
            return;
        }
        walk(block, corps, place[0], place[1], gap > 12 ? part * 1.25 : part);
    }

    private void walk(Block block, Corps corps, double x, double y, double part) {
        double gap = Math.hypot(x - block.x, y - block.y);
        double step = Math.min(gap, pace(corps) * war.field.pace(corps.arm, block.x, block.y) * part);
        block.posture = Posture.MARCH;
        if (gap < .01) return;
        block.x += (x - block.x) / gap * step;
        block.y += (y - block.y) / gap * step;
        block.run += step;
        face(block, gap < 14 ? corps.heading : Math.atan2(y - block.y, x - block.x), .1);
    }

    private static void face(Block block, double wish, double most) {
        block.heading += Math.clamp(Math.IEEEremainder(wish - block.heading, 2 * Math.PI), -most, most);
    }

    /** Runs to the own edge of the field. Who comes there is safe and goes home. */
    private void flee(Block block) {
        Corps corps = war.corps(block);
        double way = corps.side == 0 ? -1 : 1;
        block.x += way * Math.max(corps.arm.speed, .7) * RUN * war.field.pace(corps.arm, block.x, block.y);
        block.heading = corps.side == 0 ? Math.PI : 0;
        if (block.x < -30 || block.x > Field.WIDE + 30) block.posture = Posture.GONE;
    }

    /** Blocks of one side do not stand in each other. */
    private void push() {
        List<Block> all = war.blocks;
        double near = 13 * war.size;
        for (int i = 0; i < all.size(); i++) {
            Block one = all.get(i);
            if (!one.isStanding()) continue;
            int side = war.corps(one).side;
            for (int j = i + 1; j < all.size(); j++) {
                Block two = all.get(j);
                double dx = two.x - one.x;
                double dy = two.y - one.y;
                if (Math.abs(dx) >= near || Math.abs(dy) >= near || !two.isStanding() || war.corps(two).side != side) continue;
                double gap = Math.hypot(dx, dy);
                if (gap < near) part(one, two, dx, dy, gap, near);
            }
        }
    }

    private static void part(Block one, Block two, double dx, double dy, double gap, double near) {
        double by = (near - gap) * .2;
        double ux = gap < .01 ? 0 : dx / gap;
        double uy = gap < .01 ? 1 : dy / gap;
        one.x -= ux * by;
        one.y -= uy * by;
        two.x += ux * by;
        two.y += uy * by;
    }

    /** The hits of this tick count now, for all at the same time. */
    private void settle(Block block) {
        block.y = Math.clamp(block.y, 10, Field.HIGH - 10);
        block.men -= Math.min(block.men, block.wounds);
        block.morale -= block.fear / war.corps(block).skill.heart();
        boolean isHurt = block.wounds > 0;
        block.wounds = block.fear = 0;
        if (block.men < 1) {
            block.men = 0;
            block.posture = Posture.GONE;
            return;
        }
        if (!isHurt && war.tick % 10 == 0) block.morale = Math.min(Block.HEART, block.morale + CALM);
        if (block.posture == Posture.FLEE) rally(block);
        else if (block.morale <= 0) run(block);
    }

    private void run(Block block) {
        block.posture = Posture.FLEE;
        block.morale = 0;
        int side = war.corps(block).side;
        for (Block other : war.blocks) if (other.isStanding() && war.corps(other).side == side && other.gap(block) < PANIC_RANGE * war.size) other.fear += PANIC;
    }

    private void rally(Block block) {
        if (block.isRallied || war.tick % 10 != 0) return;
        Block foe = block.foe < 0 ? null : war.blocks.get(nearest(block, war.corps(block)));
        if (foe == null || block.gap(foe) < SAFE) return;
        block.morale += 6;
        if (block.morale < RALLY) return;
        block.isRallied = true;
        block.posture = Posture.STAND;
    }

    // --- The end

    private void judge() {
        count();
        double own = war.standing(0) / war.start(0);
        double other = war.standing(1) / war.start(1);
        if (own < LEAST || other < LEAST || war.tick >= LIMIT) finish(own > other ? 0 : 1);
    }

    /** The losers run. */
    void finish(int winner) {
        war.winner = winner;
        war.closesAt = war.tick + CLOSE;
        for (Block block : war.blocks) if (block.isStanding() && war.corps(block).side != winner) block.posture = Posture.FLEE;
        for (Block block : war.blocks) if (block.isStanding()) block.posture = Posture.STAND;
    }
}
