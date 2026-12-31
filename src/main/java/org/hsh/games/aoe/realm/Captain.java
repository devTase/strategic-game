package org.hsh.games.aoe.realm;

/**
 * Decides for the battalions without an order, of the enemy and of the player. It goes for the nearest enemy and does
 * not think about strengths, so good orders win more. The leader of a hard enemy looks for weak targets.
 */
final class Captain {
    /** Riders do not run in front of everybody. */
    private static final int WAIT = 420;
    /** A battalion keeps its target if no other one is so much nearer. */
    private static final double KEEP = .7;
    /** A hero waits so long before the feat, so the player can be faster. */
    private static final int DOUBT = 300;

    private final War war;

    Captain(War war) {
        this.war = war;
    }

    void think() {
        for (Corps corps : war.corps) {
            if (corps.will != Will.AUTO || !corps.isStanding()) continue;
            if (corps.arm != Arm.RIDERS || war.tick > WAIT || isFight(corps.side)) choose(corps);
            if (corps.skill.zeal() > 0) inspire(corps);
        }
    }

    private boolean isFight(int side) {
        return war.corps.stream().anyMatch(c -> c.side == side && c.fighting > 0);
    }

    private void choose(Corps corps) {
        Corps best = null;
        double least = Double.MAX_VALUE;
        for (Corps other : war.corps) {
            if (other.side == corps.side || !other.isStanding()) continue;
            double gap = corps.gap(other) * (other.id == corps.prey ? KEEP : 1);
            if (corps.side == 1 && war.odds == Odds.HARD) gap /= corps.arm.against(other.arm);
            if (gap >= least) continue;
            least = gap;
            best = other;
        }
        corps.prey = best == null ? -1 : best.id;
    }

    private void inspire(Corps corps) {
        Feats feats = new Feats(war);
        if (feats.obstacle(corps) != null) corps.wishAt = 0;
        else if (corps.wishAt == 0) corps.wishAt = war.tick;
        else if (war.tick - corps.wishAt >= DOUBT) feats.start(corps);
    }

    /** The nearest standing battalion of the other side, or null. */
    static Corps nearest(War war, Corps corps) {
        Corps best = null;
        double least = Double.MAX_VALUE;
        for (Corps other : war.corps) {
            if (other.side == corps.side || !other.isStanding() || corps.gap(other) >= least) continue;
            least = corps.gap(other);
            best = other;
        }
        return best;
    }
}
