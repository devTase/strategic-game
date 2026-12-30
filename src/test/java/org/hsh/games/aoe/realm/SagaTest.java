package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.io.*;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** The road of prizes, and the fame that opens it. */
class SagaTest {
    private static final int P = Realm.PLAYER;
    private static final long DAY = 20_000;
    private static final int LAST = Step.ALL.size();

    private final Realm realm = new Realm(7);
    private final Lord lord = realm.lords.getFirst();

    @BeforeEach
    void start() {
        realm.dawn(DAY);
    }

    private void second() {
        for (int i = 0; i < Realm.TICKS_PER_SECOND; i++) realm.advance();
    }

    private Reply take(int step) {
        return realm.execute(P, new Order.TakeStep(step));
    }

    private int step(Treat treat) {
        for (int i = 0; i < LAST; i++) if (Step.ALL.get(i).treat() == treat) return i + 1;
        throw new AssertionError(treat);
    }

    /** Puts the town on the road of this saga, with all its steps open. */
    private void finish(Saga saga) {
        lord.chronicle = new Chronicle(saga, DAY, lord.deeds);
        lord.chronicle.fame = Step.fame(LAST);
    }

    @Test
    void theRoadStartsNearAndEndsWithTheGreatestPrize() {
        assertEquals(30, LAST);
        assertEquals(50, Step.fame(1));
        assertEquals(250, Step.fame(5));
        assertEquals(350, Step.fame(6));
        assertEquals(2750, Step.fame(LAST));
        assertEquals(Treat.FRIEND, Step.ALL.get(14).treat());
        assertEquals(Treat.LAST, Step.ALL.getLast().treat());
        assertEquals(0, Step.reached(49));
        assertEquals(1, Step.reached(50));
        assertEquals(LAST, Step.reached(99_999));
    }

    @Test
    void theFirstDayStartsTheFirstSaga() {
        assertEquals(Saga.EMBER, lord.chronicle.saga);
        assertEquals(28, Sagas.daysLeft(lord));
        realm.dawn(DAY + 27);
        assertEquals(1, Sagas.daysLeft(lord));
        assertEquals(Saga.EMBER, lord.chronicle.saga);
    }

    @Test
    void whatTheTownDoesGivesFame() {
        lord.did(Duty.MISSION, 2);
        lord.did(Duty.FOOD, 2 * Duty.FOOD.share - 1);
        lord.did(Duty.FIGHT, Duty.FIGHT.share - 1);
        second();
        int missions = 2 * Duty.MISSION.fame;
        assertEquals(missions + 1, lord.chronicle.fame);
        lord.did(Duty.FOOD, 1);
        lord.did(Duty.FIGHT, 1);
        second();
        assertEquals(missions + 3, lord.chronicle.fame, "the rest counts later");
        second();
        assertEquals(missions + 3, lord.chronicle.fame, "but nothing counts two times");
    }

    @Test
    void aLaterAgeAsksForMoreAndTakesNothingAway() {
        lord.did(Duty.WOOD, 2 * Duty.WOOD.share);
        second();
        int fame = lord.chronicle.fame;
        assertEquals(2, fame);
        lord.age = Age.values()[5];
        second();
        assertEquals(fame, lord.chronicle.fame);
        assertTrue(Sagas.share(lord, Duty.WOOD) > Duty.WOOD.share);
        assertEquals(1, Sagas.share(lord, Duty.MISSION));
    }

    @Test
    void theGiftAndTheTasksOfTheDayGiveFame() {
        assertTrue(realm.execute(P, new Order.TakeGift()).ok());
        assertEquals(15, lord.chronicle.fame);
        Errand errand = lord.errands.getFirst();
        lord.errands.set(0, new Errand(errand.duty(), lord.deeds[errand.duty().ordinal()], 0, false));
        assertTrue(realm.execute(P, new Order.Claim(0)).ok());
        assertEquals(40, lord.chronicle.fame);
    }

    @Test
    void aStepGivesItsPrizeOneTime() {
        assertEquals("You need 50 more fame.", take(1).text());
        Sagas.earn(lord, 150);
        int prizes = lord.prize;
        assertTrue(take(1).ok());
        assertEquals(prizes + 1, lord.prize);
        assertEquals("You have this prize already.", take(1).text());
        int gems = lord.gems;
        assertTrue(take(3).ok(), "the player can leave out a step");
        assertEquals(gems + 8, lord.gems);
        double food = lord.stock[0];
        assertTrue(take(2).ok());
        assertEquals(food + 350, lord.stock[0]);
        for (int wrong : new int[]{-1, 0, LAST + 2, Integer.MAX_VALUE, Integer.MIN_VALUE}) assertFalse(take(wrong).ok());
    }

    @Test
    void anEggNeedsANest() {
        finish(Saga.EMBER);
        for (int i = 0; i < Stable.NESTS; i++) lord.eggs.add(new Egg(++lord.lastEgg, Rarity.COMMON, 90_000));
        assertEquals("All your nests are full.", take(step(Treat.EGG)).text());
        lord.eggs.removeLast();
        assertTrue(take(step(Treat.EGG)).ok());
        assertEquals(Stable.NESTS, lord.eggs.size());
    }

    @Test
    void aPieceOfAMapComesToTheOthers() {
        finish(Saga.EMBER);
        take(step(Treat.PIECE));
        assertEquals(1, lord.pieces);
    }

    @ParameterizedTest
    @EnumSource(Saga.class)
    void eachSagaHasAFriendInTheMiddleAndAGreaterOneAtTheEnd(Saga saga) {
        finish(saga);
        assertTrue(take(step(Treat.FRIEND)).ok());
        assertTrue(saga.friend == null ? lord.pet(saga.animal) != null : lord.hero(saga.friend) != null);
        assertTrue(take(LAST).ok());
        assertTrue(saga.lastFriend == null ? lord.pet(saga.lastAnimal) != null : lord.hero(saga.lastFriend) != null);
        Rarity last = saga.lastFriend == null ? saga.lastAnimal.rarity : saga.lastFriend.rarity;
        assertEquals(Rarity.LEGENDARY, last);
        assertTrue((saga.friend == null) != (saga.animal == null));
        assertTrue((saga.lastFriend == null) != (saga.lastAnimal == null));
    }

    @Test
    void aHeroThatTheTownHasGetsAStarAndLaterAChest() {
        Hero hero = new Hero(Champion.CEDRIC);
        lord.heroes.add(hero);
        while (hero.cardsNeeded() > 0) {
            int stars = hero.stars;
            finish(Saga.STORM);
            assertTrue(take(LAST).ok());
            assertEquals(stars + 1, hero.stars);
        }
        finish(Saga.STORM);
        int chest = lord.prize;
        assertTrue(take(LAST).ok());
        assertTrue(lord.prize > chest);
    }

    @Test
    void anAnimalThatTheTownHasLearns() {
        Pet pet = new Pet(Beast.DRAKE);
        lord.pets.add(pet);
        int before = pet.hp();
        finish(Saga.EMBER);
        assertTrue(take(LAST).ok());
        assertEquals(1, lord.pets.size());
        assertTrue(pet.hp() > before);
    }

    @Test
    void afterTheEndOfTheRoadThereAreMoreChests() {
        finish(Saga.EMBER);
        assertEquals("You need 150 more fame.", take(LAST + 1).text());
        Sagas.earn(lord, 2 * Step.MORE);
        int prizes = lord.prize;
        assertTrue(take(LAST + 1).ok());
        assertTrue(take(LAST + 1).ok());
        assertFalse(take(LAST + 1).ok());
        assertEquals(prizes + 2, lord.prize);
    }

    @Test
    void atTheEndTheTownGetsWhatItDidNotTake() {
        lord.did(Duty.MISSION, 600);
        second();
        take(3);
        int gems = lord.gems;
        realm.dawn(DAY + 28 + 40);
        assertEquals(Saga.STORM, lord.chronicle.saga);
        assertEquals(28, Sagas.daysLeft(lord), "a new saga has all its days, also after a long time away");
        assertEquals(0, lord.chronicle.fame);
        assertTrue(lord.gems > gems);
        assertNotNull(lord.hero(Champion.ULRIC));
        assertNull(lord.pet(Beast.DRAKE), "this step was too far");
        second();
        assertEquals(0, lord.chronicle.fame, "the old work does not count again");
    }

    @Test
    void theSagasStartAgainAfterTheLastOne() {
        for (int i = 1; i <= Saga.values().length; i++) realm.dawn(DAY + (long) i * Sagas.DAYS);
        assertEquals(Saga.EMBER, lord.chronicle.saga);
    }

    @Test
    void aClockThatGoesBackDoesNotMakeASagaLonger() {
        realm.dawn(DAY - 300);
        assertEquals(28, Sagas.daysLeft(lord));
        realm.dawn(DAY - 300 + 28);
        assertEquals(Saga.STORM, lord.chronicle.saga);
    }

    @Test
    void thePlayerHearsAboutANewPrizeOneTime() {
        Sagas.earn(lord, 60);
        second();
        long before = news();
        assertEquals(1, before);
        second();
        assertEquals(before, news());
        Sagas.earn(lord, 50);
        second();
        assertEquals(before + 1, news());
    }

    private long news() {
        return lord.notices.stream().filter(n -> n.text().contains("waits on your road")).count();
    }

    @Test
    void theRoadIsInTheSaveAndOnThePage() throws Exception {
        Sagas.earn(lord, 120);
        take(1);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ObjectOutputStream stream = new ObjectOutputStream(out)) {
            stream.writeObject(realm);
        }
        Realm again;
        try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(out.toByteArray()))) {
            again = (Realm) in.readObject();
        }
        assertEquals(120, again.lords.getFirst().chronicle.fame);
        assertTrue(again.lords.getFirst().chronicle.taken[0]);
        Map<?, ?> saga = (Map<?, ?>) RealmView.state(again, P, 0).get("saga");
        assertEquals(Saga.EMBER, saga.get("id"));
        assertEquals(1, ((List<?>) saga.get("taken")).getFirst());
        assertEquals(LAST, ((List<?>) RealmView.rules(again).get("steps")).size());
    }

    @Test
    void onlyThePlayerHasASaga() {
        assertTrue(new Realm(4, Realm.SIZE, 2, Level.NORMAL).lords.stream().allMatch(l -> l.chronicle == null));
        Realm large = new Realm(4, Realm.SIZE, 2, Level.NORMAL);
        large.dawn(DAY);
        assertEquals(List.of(true, false, false), large.lords.stream().map(l -> l.chronicle != null).toList());
        assertTrue(Arrays.stream(Duty.values()).allMatch(d -> d.share > 0 && d.fame > 0));
    }
}
