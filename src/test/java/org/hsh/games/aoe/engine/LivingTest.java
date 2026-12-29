package org.hsh.games.aoe.engine;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Rules of the living city. */
class LivingTest {
    private final TestWorld t = new TestWorld(3, Mode.LIVING);
    private final Faction me = t.player(0);
    private final Account account = me.account;

    private void ok(Command command) {
        Result result = t.send(0, command);
        assertTrue(result.ok(), result.message());
    }

    private void no(Command command) {
        assertFalse(t.send(0, command).ok());
    }

    @Test
    void aMatchHasNoHeroes() {
        TestWorld match = new TestWorld(2);
        assertFalse(match.send(0, new Command.Draw(1)).ok());
        assertFalse(match.player(0).isLiving());
    }

    @Test
    void theCityHasNoEnd() {
        for (int i = 0; i < Rules.DISTRICTS_TO_DOMINATE; i++) t.world.districts.get(i).owner = 1;
        t.phase(0, TechPhase.values()[8]).run(Rules.DOMINATION_TICKS + 5);
        assertNull(t.world.victory());
    }

    // --- Heroes ---

    @Test
    void oneDrawADayIsFreeThenATicketAndThenDiamondsPay() {
        ok(new Command.Draw(1));
        assertEquals(1, account.tickets);
        ok(new Command.Draw(1));
        assertEquals(0, account.tickets);
        ok(new Command.Draw(1));
        assertEquals(0, account.diamonds);
        no(new Command.Draw(1));
        t.run(Pace.DAY);
        ok(new Command.Draw(1));
    }

    @Test
    void aLegendaryHeroIsSureInFiftyDrawsAndTenDrawsHaveAnEpicOne() {
        account.tickets = 2000;
        int withoutLegend = 0;
        for (int i = 0; i < 200; i++) {
            ok(new Command.Draw(10));
            List<Prize> prizes = account.reveal.prizes();
            assertTrue(prizes.stream().anyMatch(p -> p.rarity().compareTo(Rarity.EPIC) >= 0));
            for (Prize p : prizes) {
                withoutLegend = p.rarity() == Rarity.LEGENDARY ? 0 : withoutLegend + 1;
                assertTrue(withoutLegend < Barracks.LEGEND_AFTER);
            }
        }
    }

    @Test
    void aSecondCardGivesShardsAndShardsGiveAStar() {
        Hero dex = account.heroes.get(HeroType.DEX);
        no(new Command.StarHero(HeroType.DEX));
        dex.shards = dex.shardsNeeded();
        double before = dex.power();
        ok(new Command.StarHero(HeroType.DEX));
        assertEquals(1, dex.stars());
        assertEquals(0, dex.shards());
        assertTrue(dex.power() > before);
    }

    @Test
    void thePhaseLimitsTheLevelOfHeroes() {
        account.gold = 10_000_000;
        ok(new Command.LevelHero(HeroType.DEX, 100));
        assertEquals(20, account.heroes.get(HeroType.DEX).level());
        no(new Command.LevelHero(HeroType.DEX, 1));
        t.phase(0, TechPhase.values()[1]);
        ok(new Command.LevelHero(HeroType.DEX, 1));
        no(new Command.LevelHero(HeroType.SAINT, 1));
    }

    @Test
    void equipmentMakesAHeroStrongerAndOnlyOneHeroWearsIt() {
        account.gear.add(new Gear(1, Slot.WEAPON, Rarity.LEGENDARY));
        account.gear.add(new Gear(2, Slot.WEAPON, Rarity.COMMON));
        int before = account.power(account.heroes.get(HeroType.DEX));
        ok(new Command.Equip(HeroType.DEX, 2));
        ok(new Command.Equip(HeroType.DEX, 1));
        assertTrue(account.power(account.heroes.get(HeroType.DEX)) > before);
        assertNull(Barracks.find(me, 2).wornBy());
        no(new Command.ScrapGear(1));
        ok(new Command.Equip(HeroType.UMBRA, 1));
        assertEquals(before, account.power(account.heroes.get(HeroType.DEX)));
        long gold = account.gold;
        ok(new Command.ScrapAll(Rarity.LEGENDARY));
        assertTrue(account.gold > gold);
        assertEquals(1, account.gear.size(), "what a hero wears stays");
    }

    // --- Squads ---

    @Test
    void squadsOpenWithThePhasesAndAHeroIsInOneSquad() {
        no(new Command.SetSquad(1, List.of(HeroType.DEX)));
        t.phase(0, TechPhase.values()[8]);
        assertEquals(4, t.view(0).squadsOpen());
        ok(new Command.SetSquad(1, List.of(HeroType.DEX)));
        assertEquals(List.of(HeroType.UMBRA), account.squads.getFirst().heroes());
        no(new Command.SetSquad(1, List.of(HeroType.DEX, HeroType.DEX)));
        no(new Command.SetSquad(1, List.of(HeroType.SAINT)));
    }

    @Test
    void anExpeditionBringsItsLootOnlyAfterItsTime() {
        ok(new Command.Expedition(0, 1));
        no(new Command.Fight(0));
        no(new Command.SetSquad(0, List.of(HeroType.DEX)));
        no(new Command.EndExpedition(0));
        t.run(Pace.HOUR);
        long gold = account.gold;
        ok(new Command.EndExpedition(0));
        assertTrue(account.gold > gold);
        no(new Command.EndExpedition(0));
    }

    @Test
    void aSquadTakesADistrictAndComesHome() {
        t.phase(0, TechPhase.values()[4]).units(0, UnitType.CYBORG, 20);
        ok(new Command.March(0, Command.Goal.DISTRICT, 0));
        assertFalse(account.squads.getFirst().isHome());
        no(new Command.March(0, Command.Goal.DISTRICT, 1));
        t.run(Pace.HOUR);
        assertEquals(0, t.world.districts.getFirst().owner);
        assertTrue(account.squads.getFirst().isHome());
    }

    @Test
    void allPlayersHitTheBossAndEachOneGetsAPrize() {
        no(new Command.March(0, Command.Goal.BOSS, 0));
        t.run(6 * Pace.HOUR + 1);
        assertTrue(t.view(0).boss().isHere());
        int health = t.view(0).boss().health();
        ok(new Command.March(0, Command.Goal.BOSS, 0));
        t.run(Pace.HOUR);
        assertTrue(t.view(0).boss().health() < health);
        assertTrue(account.squads.getFirst().isHome());
        assertEquals(0, account.count(Cache.STREET));
        t.run(Pace.DAY);
        assertFalse(t.view(0).boss().isHere());
        assertEquals(1, account.count(Cache.STREET), "it left before it lost");
    }

    // --- Missions ---

    @Test
    void aSquadFightsUntilAMissionIsTooHard() {
        ok(new Command.Fight(0));
        int power = account.powerOf(account.squads.getFirst().heroes());
        assertTrue(account.stage > 0 && power < Campaign.need(account.stage + 1));
        no(new Command.Fight(0));
    }

    @Test
    void theSpoilsWaitForTwelveHoursAtMost() {
        t.run(Campaign.SPOIL_HOURS * Pace.HOUR);
        assertEquals(Campaign.SPOIL_HOURS, t.view(0).spoilHours(), 0.01);
        t.run(Pace.HOUR);
        assertEquals(Campaign.SPOIL_HOURS, t.view(0).spoilHours(), 0.01);
        long gold = account.gold;
        ok(new Command.CollectSpoils());
        assertTrue(account.gold >= gold + 12 * 120);
        no(new Command.CollectSpoils());
    }

    // --- City ---

    @Test
    void theCityBuildsThePlanAlone() {
        ok(new Command.Plan(BuildingType.COMMAND_CENTER));
        ok(new Command.Plan(BuildingType.OP_BASE));
        no(new Command.Plan(BuildingType.TECH_FOUNDRY));
        t.run(Pace.HOUR);
        assertEquals(1, me.level(BuildingType.COMMAND_CENTER));
        assertEquals(1, me.level(BuildingType.OP_BASE));
        assertTrue(account.plan.isEmpty());
    }

    @Test
    void diamondsFinishAWorkAndTheLastMinutesAreFree() {
        ok(new Command.Build(BuildingType.OP_BASE));
        Operative builder = me.operatives.stream().filter(o -> o.job != null && o.job.kind == Job.Kind.BUILD).findFirst().orElseThrow();
        builder.job.remaining = 10 * Shop.FREE_TICKS;
        account.boosters.put(Booster.SPEED_5M, 1);
        ok(new Command.Hurry(Command.Work.BUILD, builder.id(), Booster.SPEED_5M));
        assertEquals(10 * Shop.FREE_TICKS - Booster.SPEED_5M.ticks, builder.job.remaining);
        no(new Command.Hurry(Command.Work.BUILD, builder.id(), Booster.SPEED_5M));
        account.diamonds = 0;
        no(new Command.Hurry(Command.Work.BUILD, builder.id(), null));
        builder.job.remaining = Shop.FREE_TICKS;
        ok(new Command.Hurry(Command.Work.BUILD, builder.id(), null));
        assertEquals(1, me.level(BuildingType.OP_BASE));
    }

    @Test
    void aReturnShowsWhatTheCityDid() {
        ok(new Command.Presence(false));
        t.run(2 * Pace.HOUR);
        ok(new Command.Presence(true));
        assertEquals(2 * Pace.HOUR, account.report.ticks());
        assertNotEquals(Cost.FREE, account.report.earned());
        ok(new Command.CloseReport());
        ok(new Command.Presence(false));
        t.run(5);
        ok(new Command.Presence(true));
        assertNull(account.report, "a short absence is not news");
    }

    // --- Goals and shop ---

    @Test
    void theGiftComesOneTimeEachDay() {
        ok(new Command.ClaimGift());
        no(new Command.ClaimGift());
        t.run(Pace.DAY);
        ok(new Command.ClaimGift());
        assertEquals(2, account.gifts);
    }

    @Test
    void eachDayHasNewGoalsAndAGoalPaysOneTime() {
        t.run(1);
        List<Quest> first = List.copyOf(account.quests);
        assertEquals(4, first.size());
        no(new Command.ClaimQuest(0));
        no(new Command.ClaimDay());
        account.quests.replaceAll(q -> new Quest(q.kind(), q.resource(), 0, q.start(), q.prizes(), false));
        int diamonds = account.diamonds;
        for (int i = 0; i < 4; i++) ok(new Command.ClaimQuest(i));
        no(new Command.ClaimQuest(0));
        ok(new Command.ClaimDay());
        no(new Command.ClaimDay());
        assertTrue(account.diamonds >= diamonds + 70);
        t.run(Pace.DAY);
        assertTrue(account.quests.stream().noneMatch(Quest::claimed));
    }

    @Test
    void anOfferCostsDiamondsAndSellsOneTime() {
        t.run(1);
        account.diamonds = 0;
        no(new Command.BuyDeal(0));
        account.diamonds = 1000;
        Deal deal = account.deals.getFirst();
        ok(new Command.BuyDeal(0));
        assertTrue(account.diamonds < 1000 && deal.price() < deal.normalPrice());
        no(new Command.BuyDeal(0));
        no(new Command.BuyDeal(9));
    }

    @Test
    void aTradeNeedsTheGoodsOfBothPlayers() {
        t.stock(0, 200).stock(1, 200);
        ok(new Command.OfferSwap(1, ResourceType.ENERGY, 100, ResourceType.DATA, 50));
        no(new Command.OfferSwap(1, ResourceType.ENERGY, 100, ResourceType.DATA, 50));
        assertTrue(t.send(1, new Command.AnswerSwap(true)).ok());
        assertEquals(100, me.amount(ResourceType.ENERGY));
        assertEquals(250, me.amount(ResourceType.DATA));
        assertEquals(300, t.player(1).amount(ResourceType.ENERGY));
        ok(new Command.OfferSwap(1, ResourceType.ENERGY, 100, ResourceType.DATA, 50));
        me.take(ResourceType.ENERGY, 100);
        assertFalse(t.send(1, new Command.AnswerSwap(true)).ok());
        assertEquals(150, t.player(1).amount(ResourceType.DATA));
    }

    // --- New beginning ---

    @Test
    void aNewCityKeepsTheHeroesAndGivesAStar() {
        no(new Command.Ascend());
        t.phase(0, TechPhase.values()[8]).level(0, BuildingType.COMMAND_CENTER, 5);
        t.world.districts.getFirst().owner = 0;
        account.heroes.get(HeroType.DEX).level = 33;
        ok(new Command.Ascend());
        assertEquals(1, account.stars);
        assertEquals(1, me.phase().level());
        assertEquals(0, me.level(BuildingType.COMMAND_CENTER));
        assertEquals(33, account.heroes.get(HeroType.DEX).level());
        assertEquals(District.NEUTRAL, t.world.districts.getFirst().owner);
        assertEquals(1, account.count(Cache.PRISM));
        assertEquals(4, t.view(0).squadsOpen());
        t.run(Pace.HOUR);
    }
}
