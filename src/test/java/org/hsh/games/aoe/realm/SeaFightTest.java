package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/** The fights of the ship with the monsters of the sea. */
class SeaFightTest extends SeaScene {
    private Skirmish fight() {
        return sea().fight;
    }

    private Map<?, ?> shownFight() {
        return (Map<?, ?>) view().get("fight");
    }

    /** The ship meets this monster in the fourth row, and the guns are in range. */
    private void meet(Leviathan monster) {
        at(monster(monster), 2);
        does(new SeaOrder.Engage());
        run(Broadsides.START);
    }

    private void untilSign(int beat) {
        for (int i = 0; i < 200 && fight().beat != beat; i++) realm.advance();
        assertEquals(beat, fight().beat);
    }

    private void press(Helm helm) {
        does(new SeaOrder.Act(helm));
    }

    @Test
    void thePlayerWinsTheFightWithAMonsterOfTheSea() {
        Mark mark = monster(Leviathan.PINCHBOTTOM);
        meet(Leviathan.PINCHBOTTOM);
        untilSign(0);
        assertEquals(Helm.FIRE, ((Map<?, ?>) shownFight().get("sign")).get("answer"));
        press(Helm.FIRE);
        assertEquals(.98, sea().hull, 1e-9);
        assertEquals(26, shownFight().get("open"));
        fight().health = .001;
        run(SECOND);
        assertEquals(Skirmish.End.WON, fight().end);
        assertEquals(760, sea().goods[2]);
        assertEquals(1, sea().chests);
        assertEquals(3, sea().gems);
        assertEquals(true, shown(mark).get("isDone"));
        assertNull(view().get("monster"));
        assertEquals(Leviathan.PINCHBOTTOM.end, last(Report.Type.WIN).text());
        does(new SeaOrder.Steer(mark.lines.getFirst()));
    }

    @Test
    void aShipThatLosesAFightComesHomeWithAPartOfItsLoad() {
        Mark mark = monster(Leviathan.BURBLEBACK);
        meet(Leviathan.BURBLEBACK);
        sea().goods[1] = 900;
        sea().goods[2] = 600;
        sea().chests = 2;
        sea().gems = 5;
        List<Mark> found = atlas().marks.stream().filter(m -> m.isFound).toList();
        sea().hull = .15;
        untilSign(0);
        press(Helm.TURN);
        assertEquals(Skirmish.End.LOST, fight().end);
        assertEquals("HOMING", shown().get("phase").toString());
        assertEquals(2 * MINUTE, shown().get("left"));
        assertEquals(List.of(0, 600, 400, 0), shown().get("goods"));
        assertEquals(List.of(5, 2, 0), shown().get("prizes"));
        assertTrue(mark.isBlocked());
        run(2 * MINUTE);
        assertEquals(11, realm.quests.units(lord, 1).size());
        Unit back = realm.units.values().stream().filter(u -> u.kind == Kind.GALLEON).findFirst().orElseThrow();
        assertEquals(90, back.hp, 1);
        assertTrue(found.stream().allMatch(m -> shown(m) != null));
        assertEquals(600, stock().get(1));
    }

    @Test
    void theMonsterDivesAfterAMinute() {
        Mark mark = monster(Leviathan.BURBLEBACK);
        meet(Leviathan.BURBLEBACK);
        int gold = sea().goods[2];
        for (int i = 0; i < 600; i++) {
            fight().health = 1;
            sea().hull = 1;
            assertNull(fight().end, "after " + i);
            realm.advance();
        }
        assertEquals(Skirmish.End.DIVED, fight().end);
        assertEquals(Expedition.Phase.WAITING, sea().phase);
        assertEquals(gold, sea().goods[2]);
        assertTrue(mark.isBlocked());
        assertEquals("Burbleback is in the way.", order(new SeaOrder.Steer(mark.lines.getFirst())));
        does(new SeaOrder.Engage());
        assertEquals(2, fight().number);
    }

    @Test
    void theShipCanTurnBackForOneBarrel() {
        Mark mark = monster(Leviathan.BURBLEBACK);
        at(mark, 1);
        assertTrue(ways().isEmpty(), "nobody sails past a monster");
        does(new SeaOrder.TurnBack());
        assertEquals(0, sea().barrels);
        assertEquals(10 * SECOND, sea().left);
        assertEquals(3, atlas().mark(sea().target).row);
        run(10 * SECOND);
        does(new SeaOrder.Steer(mark.id));
        run(10 * SECOND);
        assertEquals("The ship has no barrel for this.", order(new SeaOrder.TurnBack()));
        assertTrue(mark.isBlocked());
        assertTrue(atlas().marks.stream().filter(m -> mark.lines.contains(m.id)).noneMatch(m -> m.isSeen));
    }

    // --- The buttons

    @Test
    void eachMonsterHasItsOwnAnswer() {
        Map<Leviathan, List<Helm>> answers = Map.of(Leviathan.PINCHBOTTOM, List.of(Helm.FIRE), Leviathan.BURBLEBACK, List.of(Helm.BRACE), Leviathan.DIMLIGHT, List.of(Helm.TURN),
                Leviathan.HOARBELLY, List.of(Helm.BRACE, Helm.BRACE, Helm.BRACE), Leviathan.YAWN, List.of(Helm.TURN, Helm.FIRE));
        answers.forEach((monster, buttons) -> {
            meet(monster);
            sea().hull = 1;
            fight().firesAt = 9999;
            for (int i = 0; i < buttons.size(); i++) {
                untilSign(i);
                assertEquals(0, shownFight().get("open"));
                press(buttons.get(i));
            }
            assertEquals(-1, fight().beat);
            assertEquals(.98, sea().hull, 1e-9, monster.label);
            assertEquals(1, fight().stopped);
            assertEquals(26, shownFight().get("open"));
            sea().phase = Expedition.Phase.WAITING;
        });
    }

    @Test
    void noAnswerCostsAPartOfTheHealthOfTheShip() {
        for (Leviathan monster : List.of(Leviathan.PINCHBOTTOM, Leviathan.DIMLIGHT, Leviathan.HOARBELLY, Leviathan.KETTLEWYRM, Leviathan.YAWN)) {
            meet(monster);
            sea().hull = 1;
            untilSign(0);
            for (int i = 0; i < 100 && fight().beat >= 0; i++) realm.advance();
            assertEquals(.85, sea().hull, 1e-9, monster.label);
            assertEquals(0, fight().stopped);
            assertEquals(0, shownFight().get("open"));
            sea().phase = Expedition.Phase.WAITING;
        }
    }

    @Test
    void oneOfThreeBlocksCostsAThird() {
        meet(Leviathan.HOARBELLY);
        sea().hull = 1;
        untilSign(0);
        press(Helm.BRACE);
        press(Helm.TURN);
        press(Helm.BRACE);
        assertEquals(1 - .05 - 2 * .02 / 3, sea().hull, 1e-9);
        assertEquals(0, fight().stopped);
    }

    @Test
    void theKettlewyrmBurstsWhenSomebodyShoots() {
        meet(Leviathan.KETTLEWYRM);
        sea().hull = 1;
        untilSign(0);
        assertNull(((Map<?, ?>) shownFight().get("sign")).get("answer"));
        assertEquals("Wait until the whistle stops.", order(new SeaOrder.Act(Helm.TURN)));
        assertEquals("Wait until the whistle stops.", order(new SeaOrder.Act(Helm.BRACE)));
        run(5);
        assertTrue(fight().blows.stream().noneMatch(b -> b.type() == Skirmish.Blow.Type.SHOT && b.tick() > fight().beatFrom), "the guns are silent");
        press(Helm.FIRE);
        assertEquals(.85, sea().hull, 1e-9);
        assertEquals(-1, fight().beat, "the attack is over");
        untilSign(1);
        press(Helm.TURN);
        assertEquals(.83, sea().hull, 1e-9);
        assertEquals(1, fight().stopped);
    }

    @Test
    void theBroadsideNeedsEightSeconds() {
        meet(Leviathan.BURBLEBACK);
        double before = fight().health;
        press(Helm.FIRE);
        double blow = before - fight().health;
        assertEquals(30 * fight().rate, blow, 1e-9);
        assertEquals("The guns are not ready.", order(new SeaOrder.Act(Helm.FIRE)));
        fight().nextAt = 9999;
        run(79);
        assertEquals("The guns are not ready.", order(new SeaOrder.Act(Helm.FIRE)));
        assertEquals(1, shownFight().get("reload"));
        run(1);
        fight().openUntil = fight().tick + 5;
        before = fight().health;
        press(Helm.FIRE);
        assertEquals(2 * blow, before - fight().health, 1e-9, "an open monster loses two times as much");
    }

    @Test
    void theAnswerWorksWithoutAReadyBroadside() {
        meet(Leviathan.PINCHBOTTOM);
        press(Helm.FIRE);
        untilSign(0);
        double health = fight().health;
        press(Helm.FIRE);
        assertEquals(1, fight().stopped);
        assertEquals(health, fight().health, "but it is no broadside");
    }

    @Test
    void aShotThatLeavesAtTheBeginOfASignIsNoAnswer() {
        meet(Leviathan.BURBLEBACK);
        untilSign(0);
        run(3);
        press(Helm.FIRE);
        assertEquals(0, fight().beat, "the sign goes on");
        fight().firesAt = 0;
        run(1);
        press(Helm.FIRE);
        assertEquals(-1, fight().beat);
        assertEquals(.85, sea().hull, 1e-9);
    }

    @Test
    void theCrewRestsAfterItMovedForNothing() {
        meet(Leviathan.BURBLEBACK);
        fight().nextAt = 9999;
        press(Helm.BRACE);
        assertEquals("The crew needs a moment.", order(new SeaOrder.Act(Helm.TURN)));
        run(19);
        assertEquals("The crew needs a moment.", order(new SeaOrder.Act(Helm.BRACE)));
        run(1);
        press(Helm.TURN);
        fight().nextAt = 0;
        untilSign(0);
        press(Helm.BRACE);
        assertEquals(1, fight().stopped, "a sign gives the crew new strength");
    }

    @Test
    void nobodyActsBeforeTheStartAndAfterTheEnd() {
        at(monster(Leviathan.BURBLEBACK), 2);
        assertEquals("Your ship does not fight now.", order(new SeaOrder.Act(Helm.FIRE)));
        does(new SeaOrder.Engage());
        assertEquals("The guns are not in range.", order(new SeaOrder.Act(Helm.FIRE)));
        assertEquals("Your ship fights now.", order(new SeaOrder.Engage()));
        assertEquals("Your ship fights now.", order(new SeaOrder.GoHome()));
        assertEquals("Your ship fights now.", order(new SeaOrder.TurnBack()));
        run(Broadsides.START - 1);
        assertEquals(1, fight().health);
    }

    @Test
    void friendsHelpInAFight() {
        for (Tribe tribe : List.of(Tribe.PATCHWRIGHTS, Tribe.HUMFOLK)) {
            atlas().tribes.put(tribe, new Kinship());
            atlas().tribes.get(tribe).trust = 50;
        }
        meet(Leviathan.BURBLEBACK);
        untilSign(0);
        assertEquals(25, ((Map<?, ?>) shownFight().get("sign")).get("left"));
        press(Helm.TURN);
        assertEquals(1 - .15 / 1.1, sea().hull, 1e-9);
    }

    @Test
    void monstersAreStrongerInEachSeaUntilTheFifth() {
        assertEquals(List.of(455, 553, 650, 747, 845, 845), List.of(1, 2, 3, 4, 5, 6).stream().map(sea -> Leviathan.need(Age.POWDER, sea)).toList());
        at(monster(Leviathan.BURBLEBACK), 2);
        Map<?, ?> shown = (Map<?, ?>) view().get("monster");
        assertEquals(455, shown.get("need"));
        assertEquals(Broadsides.strength(realm, sea().people), shown.get("strength"));
        assertTrue((int) shown.get("strength") > 0);
    }

    @Test
    void theTwelveBestFight() {
        soldiers(60, 1);
        assertEquals(realm.depths.strength(realm.depths.choose(realm.quests.units(lord, 1))), Broadsides.strength(realm, realm.quests.units(lord, 1)));
    }

    // --- The balance

    private enum Player {
        WATCHES, SIMPLE
    }

    /** The part of 400 fights with each monster that this player wins with a ship of this strength. */
    private int wins(Leviathan monster, Player player, int strength) {
        int wins = 0;
        for (int i = 0; i < 400; i++) {
            at(monster(monster), 2);
            atlas().luck = new Random(i);
            Random mind = new Random(1000 + i);
            sea().hull = 1;
            sea().fight = Broadsides.start(1, monster, strength, 455);
            sea().phase = Expedition.Phase.FIGHTING;
            play(player, mind);
            if (fight().end == Skirmish.End.WON) wins++;
            sea().phase = Expedition.Phase.WAITING;
        }
        return wins / 4;
    }

    /** Simple good play: it fires when it can, needs about 6 to 12 tenths of a second for a sign, and takes the wrong button one of four times. */
    private void play(Player player, Random mind) {
        int seen = -1;
        int actsAt = 0;
        while (fight().end == null) {
            new Broadsides(realm, lord).advance();
            if (player == Player.WATCHES || fight().end != null || fight().tick < Broadsides.START) continue;
            if (fight().beat < 0) {
                if (fight().tick >= fight().firesAt) new Broadsides(realm, lord).act(Helm.FIRE);
                continue;
            }
            if (seen != fight().beatFrom) {
                seen = fight().beatFrom;
                actsAt = fight().tick + 6 + mind.nextInt(7);
            }
            Helm answer = fight().now().answer();
            if (answer == null || fight().tick != actsAt) continue;
            new Broadsides(realm, lord).act(mind.nextInt(4) == 0 ? Helm.values()[(answer.ordinal() + 1) % 3] : answer);
        }
    }

    @Test
    void whoOnlyWatchesSeldomWinsAndSimpleGoodPlayAlmostAlways() {
        StringBuilder all = new StringBuilder();
        for (Leviathan monster : Leviathan.values()) {
            int watches = wins(monster, Player.WATCHES, 455);
            int strong = wins(monster, Player.WATCHES, 570);
            int plays = wins(monster, Player.SIMPLE, 455);
            int weak = wins(monster, Player.SIMPLE, 275);
            all.append("\n").append(monster.label).append(": watches ").append(watches).append(", with a quarter more strength ").append(strong).append(", plays ").append(plays).append(", with 60% of the strength ").append(weak);
            if (watches < 10 || watches > 35 || strong < 90 || plays < 90 || weak < 60) all.append(" <- not good");
        }
        System.out.println(all);
        assertFalse(all.toString().contains("not good"), all.toString());
    }
}
