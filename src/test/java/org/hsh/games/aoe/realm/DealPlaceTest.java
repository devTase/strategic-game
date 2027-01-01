package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The black tower and its village keep their land, so no trade camp stands there. */
class DealPlaceTest {
    private final Realm realm = new Realm(2, Realm.WORLD, Realm.WORLD_RIVALS, Level.NORMAL);
    private final Throne throne = realm.throne;

    /** The market of the player is beside the village, and no enemy is there. */
    private void market() {
        realm.rivals.clear();
        realm.units.values().removeIf(u -> u.owner == Realm.WILD);
        realm.census.jump();
        realm.lords.getFirst().known.fill();
        realm.raise(Realm.PLAYER, Structure.MARKET, (int) throne.x + Hollow.RADIUS + 6, (int) throne.y);
    }

    /** From the nearest corner of the camp, which has 3 x 3 tiles. */
    private double gap(Deal deal) {
        double dx = Math.max(0, Math.abs(deal.x + .5 - throne.x) - 1);
        double dy = Math.max(0, Math.abs(deal.y + .5 - throne.y) - 1);
        return Math.hypot(dx, dy);
    }

    @Test
    void noCampAppearsInTheVillageOfTheTower() {
        market();
        int near = 0;
        for (int i = 0; i < 1500; i++) {
            realm.bargains.deals.clear();
            realm.bargains.nextAt = 0;
            realm.peddlers.advance();
            for (Deal deal : realm.bargains.deals) {
                assertTrue(gap(deal) >= Hollow.RADIUS, "a camp at " + gap(deal) + " tiles from the tower");
                if (gap(deal) < 2 * Hollow.RADIUS) near++;
            }
        }
        assertTrue(near > 0, "there is room for camps beside the village");
    }

    @Test
    void aCampFromBeforeInTheVillageGoesAway() {
        market();
        realm.bargains.nextAt = Integer.MAX_VALUE;
        for (int x = -18; x <= 18; x++) for (int y = -18; y <= 18; y++) camp((int) throne.x + x, (int) throne.y + y);
        List<Deal> outside = realm.bargains.deals.stream().filter(d -> gap(d) >= Hollow.RADIUS).toList();
        assertTrue(realm.bargains.deals.size() > outside.size() + 20, "there are open places in the village");
        realm.peddlers.advance();
        assertEquals(outside, realm.bargains.deals);
    }

    /** A camp here if nothing is on its tiles. */
    private void camp(int x, int y) {
        for (int ty = y - 1; ty <= y + 1; ty++) {
            for (int tx = x - 1; tx <= x + 1; tx++) if (!realm.terrain(tx, ty).canBuild || realm.nodeAt(tx, ty) != null || realm.siteAt(tx, ty) != null) return;
        }
        realm.bargains.deals.add(new Deal(++realm.bargains.last, Stall.FARMERS, x, y, 40, false, 100_000));
    }
}
