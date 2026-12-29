package org.hsh.games.aoe.engine;

import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class WorldTest {
    @Test
    void aConstructionTakesTimeAndThenGivesTheLevel() {
        TestWorld t = new TestWorld(2);
        assertTrue(t.send(0, new Command.Build(BuildingType.OP_BASE)).ok());
        assertEquals(190, t.player(0).amount(ResourceType.ENERGY));
        assertFalse(t.send(0, new Command.Build(BuildingType.OP_BASE)).ok(), "one construction per building");
        t.run(9);
        assertEquals(0, t.player(0).level(BuildingType.OP_BASE));
        t.run(1);
        assertEquals(1, t.player(0).level(BuildingType.OP_BASE));
    }

    @Test
    void aRefusedCommandChangesNothing() {
        TestWorld t = new TestWorld(2).stock(0, 10);
        Result result = t.send(0, new Command.Build(BuildingType.OP_BASE));
        assertFalse(result.ok());
        assertTrue(result.message().contains("50 ENE"), result.message());
        assertEquals(10, t.player(0).amount(ResourceType.ENERGY));
        assertTrue(t.player(0).operatives().stream().allMatch(o -> o.job() == null));
    }

    @Test
    void aBuilderReturnsToItsStandingOrder() {
        TestWorld t = new TestWorld(2);
        for (Operative o : t.player(0).operatives()) t.send(0, new Command.Gather(o.id(), ResourceType.DATA));
        t.send(0, new Command.Build(BuildingType.OP_BASE));
        t.run(11);
        assertTrue(t.player(0).operatives().stream().allMatch(o -> o.job().kind == Job.Kind.GATHER));
    }

    @Test
    void thePhaseGoalsMoveThePlayerForward() {
        TestWorld t = new TestWorld(2);
        for (TechPhase phase : TechPhase.values()) {
            if (phase.isLast()) break;
            assertEquals(phase, t.player(0).phase());
            phase.requirements().forEach((type, level) -> t.level(0, type, level));
            t.run(1);
        }
        assertEquals(TechPhase.EXO_REALITY, t.player(0).phase());
        assertEquals(new Victory(0, Victory.Kind.ASCENSION), t.world.victory());
        assertFalse(t.send(0, new Command.Recruit()).ok(), "no commands after the end");
    }

    @Test
    void otherBuildingsDoNotStopAPhaseChange() {
        TestWorld t = new TestWorld(2).level(0, BuildingType.TACTICAL_CENTER, 1).level(0, BuildingType.PROCESSING_PLANT, 1)
                .level(0, BuildingType.COMMAND_CENTER, 1).level(0, BuildingType.OP_BASE, 1).run(1);
        assertEquals(TechPhase.AUGMENTED_STREETS, t.player(0).phase());
    }

    @Test
    void withoutEnergyTheCrewShrinksButNeverUnderTheMinimum() {
        TestWorld t = new TestWorld(2).stock(0, 0).run(140); // Before the first random event.
        assertTrue(t.player(0).isHungry());
        assertEquals(Rules.MIN_OPERATIVES, t.player(0).operatives().size());
        assertEquals(0, t.player(0).amount(ResourceType.ENERGY));
    }

    @Test
    void trainingNeedsRoomAndGivesUnits() {
        TestWorld t = new TestWorld(2).phase(0, TechPhase.AUGMENTED_STREETS).level(0, BuildingType.TRAINING_FACILITY, 1).stock(0, 600);
        assertFalse(t.send(0, new Command.Train(UnitType.RUNNER, 9)).ok());
        assertFalse(t.send(0, new Command.Train(UnitType.DRONE, 1)).ok());
        assertTrue(t.send(0, new Command.Train(UnitType.RUNNER, 3)).ok());
        t.run(12);
        assertEquals(3, t.player(0).unitsHome(UnitType.RUNNER));
    }

    @Test
    void skillsNeedATacticalCenterOfTheSameLevel() {
        TestWorld t = new TestWorld(2).stock(0, 600);
        assertFalse(t.send(0, new Command.Learn(SkillType.WARFARE)).ok());
        t.level(0, BuildingType.TACTICAL_CENTER, 1);
        assertTrue(t.send(0, new Command.Learn(SkillType.WARFARE)).ok());
        t.run(30);
        assertEquals(1, t.player(0).skill(SkillType.WARFARE));
        assertFalse(t.send(0, new Command.Learn(SkillType.WARFARE)).ok());
    }

    @Test
    void theDailyDropCountsTheStreak() {
        TestWorld t = new TestWorld(2).stock(0, 0);
        assertTrue(t.send(0, new Command.ClaimDrop(100)).ok());
        assertFalse(t.send(0, new Command.ClaimDrop(100)).ok());
        assertFalse(t.send(0, new Command.ClaimDrop(99)).ok(), "the clock of the computer went back");
        t.send(0, new Command.ClaimDrop(101));
        assertEquals(2, t.player(0).dropStreak());
        t.send(0, new Command.ClaimDrop(103));
        assertEquals(1, t.player(0).dropStreak());
    }

    @Test
    void anAchievementPaysOneTime() {
        TestWorld t = new TestWorld(2);
        t.player(0).stats().built = 1;
        t.run(1);
        assertTrue(t.player(0).achievements().contains(Achievement.FIRST_MODULE));
        int energy = t.player(0).amount(ResourceType.ENERGY);
        t.run(1);
        assertTrue(t.player(0).amount(ResourceType.ENERGY) <= energy);
    }

    @Test
    void aTimeLimitGivesTheMatchToTheBestScore() {
        World world = new World(1, 50, Mode.CLASSIC);
        world.addPlayer("First", true, Origin.NOMAD);
        world.addPlayer("Second", false, Origin.NOMAD);
        world.faction(1).raiseLevel(BuildingType.OP_BASE);
        for (int i = 0; i < 60; i++) world.advance();
        assertEquals(50, world.tick());
        assertEquals(new Victory(1, Victory.Kind.SCORE), world.victory());
    }

    @Test
    void dominationNeedsAllTheTime() {
        TestWorld t = new TestWorld(2);
        for (int i = 0; i < Rules.DISTRICTS_TO_DOMINATE; i++) t.world.districts.get(i).owner = 1;
        t.run(Rules.DOMINATION_TICKS - 1);
        assertNull(t.world.victory());
        t.world.districts.getFirst().owner = 0;
        t.run(1);
        t.world.districts.getFirst().owner = 1;
        t.run(Rules.DOMINATION_TICKS - 1);
        assertNull(t.world.victory(), "a lost district starts the count again");
        t.run(1);
        assertEquals(new Victory(1, Victory.Kind.DOMINATION), t.world.victory());
    }

    /** Random commands from all players: nothing may crash and no stock may be negative. */
    @Test
    void randomCommandsNeverBreakTheWorld() {
        for (int seed = 0; seed < 12; seed++) {
            Random random = new Random(seed);
            World world = new World(seed, 0, Mode.values()[seed % Mode.values().length]);
            for (int i = 0; i < 4; i++) world.addPlayer("Player" + i, false, Origin.values()[i]);
            world.factions.forEach(f -> {
                f.phase = TechPhase.values()[random.nextInt(7)];
                for (BuildingType type : BuildingType.values()) if (random.nextBoolean()) f.raiseLevel(type);
            });
            for (int step = 0; step < 2500 && !world.isOver(); step++) {
                if (step % 3 == 0) world.factions.forEach(f -> f.add(ResourceType.values()[random.nextInt(7)], 60));
                world.execute(random.nextInt(4), world.mode == Mode.LIVING && random.nextInt(3) > 0 ? anyLivingCommand(random) : anyCommand(random));
                world.advance();
                for (Faction f : world.factions) checkSane(f);
            }
        }
    }

    private static void checkSane(Faction f) {
        for (ResourceType type : ResourceType.values()) assertTrue(f.amount(type) >= 0, f.name() + " " + type);
        for (UnitType unit : UnitType.values()) {
            assertTrue(f.unitsHome(unit) >= 0 && f.unitsAway(unit) >= 0, f.name() + " " + unit);
        }
        assertTrue(f.operatives().size() >= Rules.MIN_OPERATIVES);
        if (!f.isLiving()) return;
        Account a = f.account;
        assertTrue(a.gold >= 0 && a.diamonds >= 0 && a.tickets >= 0, f.name());
        for (Cache cache : Cache.values()) assertTrue(a.count(cache) >= 0);
        for (Booster booster : Booster.values()) assertTrue(a.count(booster) >= 0);
        List<HeroType> team = a.squads.stream().flatMap(s -> s.heroes.stream()).toList();
        assertEquals(team.size(), team.stream().distinct().count(), "a hero is in one squad only");
        for (HeroType type : HeroType.values()) for (Slot slot : Slot.values()) {
            assertTrue(a.gear.stream().filter(g -> g.wornBy == type && g.slot() == slot).count() <= 1, "one piece in each slot");
        }
    }

    /** The living city has many more commands, and the walk through the modes gives it only three seeds. */
    @Test
    void randomCommandsNeverBreakTheLivingCity() {
        for (int seed = 0; seed < 8; seed++) {
            Random random = new Random(seed);
            World world = new World(seed, 0, Mode.LIVING);
            for (int i = 0; i < 4; i++) world.addPlayer("Player" + i, false, Origin.values()[i]);
            for (Faction f : world.factions) {
                f.phase = TechPhase.values()[random.nextInt(9)];
                for (BuildingType type : BuildingType.values()) if (random.nextBoolean()) f.raiseLevel(type);
                for (Rarity rarity : Rarity.values()) f.account.gear.add(new Gear(f.account.nextGear++, Slot.WEAPON, rarity));
                f.account.tickets = 30;
                f.account.diamonds = 5000;
                f.account.gold = 100_000;
            }
            for (int step = 0; step < 6000; step++) {
                Faction f = world.factions.get(random.nextInt(4));
                long[] before = {f.account.gold, f.account.diamonds, f.account.tickets, f.account.gear.size(), f.account.stars};
                Result result = world.execute(f.id(), random.nextInt(4) == 0 ? anyCommand(random) : anyLivingCommand(random));
                if (!result.ok()) assertArrayEquals(before, new long[]{f.account.gold, f.account.diamonds, f.account.tickets, f.account.gear.size(), f.account.stars}, result.message());
                for (int i = 0; i < 5; i++) world.advance();
                for (Faction each : world.factions) checkSane(each);
            }
        }
    }

    private static Command anyLivingCommand(Random r) {
        HeroType hero = HeroType.values()[r.nextInt(HeroType.values().length)];
        Booster booster = Booster.values()[r.nextInt(Booster.values().length)];
        int squad = r.nextInt(6) - 1, gear = r.nextInt(12);
        ResourceType give = ResourceType.values()[r.nextInt(7)], want = ResourceType.values()[r.nextInt(7)];
        List<Command> all = List.of(
                new Command.Presence(r.nextBoolean()), new Command.CloseReport(), new Command.Plan(BuildingType.values()[r.nextInt(16)]), new Command.Unplan(r.nextInt(6) - 1),
                new Command.AutoCrew(r.nextBoolean()), new Command.Hurry(Command.Work.values()[r.nextInt(3)], r.nextInt(6), r.nextBoolean() ? null : booster),
                new Command.Draw(r.nextInt(3) == 0 ? 10 : r.nextInt(3)), new Command.LevelHero(hero, r.nextInt(12) - 1), new Command.StarHero(hero), new Command.CityHero(hero),
                new Command.Equip(hero, gear), new Command.Unequip(gear), new Command.AutoEquip(), new Command.UpgradeGear(gear), new Command.ScrapGear(gear), new Command.ScrapAll(Rarity.values()[r.nextInt(4)]),
                new Command.SetSquad(squad, List.of(hero, HeroType.values()[r.nextInt(3)])), new Command.AutoSquads(), new Command.March(squad, Command.Goal.values()[r.nextInt(3)], r.nextInt(14) - 1),
                new Command.Expedition(squad, r.nextInt(9)), new Command.EndExpedition(squad), new Command.Fight(squad), new Command.CollectSpoils(),
                new Command.OpenCache(Cache.values()[r.nextInt(4)], r.nextInt(4) - 1), new Command.UseBooster(booster), new Command.ClaimFreeCache(), new Command.ClaimGift(),
                new Command.ClaimQuest(r.nextInt(6) - 1), new Command.ClaimDay(), new Command.ClaimStory(), new Command.ClaimSeason(), new Command.BuyDeal(r.nextInt(6) - 2),
                new Command.Buy(Shop.Item.values()[r.nextInt(Shop.Item.values().length)]), new Command.OfferSwap(r.nextInt(6) - 1, give, r.nextInt(90) - 5, want, r.nextInt(90) - 5),
                new Command.AnswerSwap(r.nextBoolean()), new Command.Ascend());
        return all.get(r.nextInt(all.size()));
    }

    private static Command anyCommand(Random r) {
        ResourceType resource = ResourceType.values()[r.nextInt(7)];
        Map<UnitType, Integer> army = new EnumMap<>(UnitType.class);
        for (UnitType unit : UnitType.values()) army.put(unit, r.nextInt(4) - (r.nextInt(20) == 0 ? 5 : 0));
        int target = r.nextInt(6) - 1;
        List<Command> all = List.of(
                new Command.Gather(r.nextInt(6), resource), new Command.Recall(r.nextInt(6)), new Command.Recruit(),
                new Command.Build(BuildingType.values()[r.nextInt(16)]), new Command.Train(UnitType.values()[r.nextInt(6)], r.nextInt(5) - 1),
                new Command.Learn(SkillType.values()[r.nextInt(6)]), new Command.RaidPlayer(target, army),
                new Command.SeizeDistrict(r.nextInt(14) - 1, army), new Command.Spy(target), new Command.Sabotage(target),
                new Command.Trade(resource, r.nextInt(200) - 10, ResourceType.values()[r.nextInt(7)]),
                new Command.FoundCell("Cell" + r.nextInt(3)), new Command.Invite(target), new Command.AnswerInvite(r.nextBoolean()),
                new Command.LeaveCell(), new Command.Donate(resource, r.nextInt(100) - 5), new Command.ClaimDrop(r.nextInt(5)),
                new Command.TakeContract(r.nextInt(5) - 1), new Command.PlaceBounty(target), new Command.Say("hello"),
                new Command.RunProgram(Program.values()[r.nextInt(5)]), new Command.BuildProject(Megaproject.values()[r.nextInt(5)]),
                new Command.AnswerDilemma(r.nextBoolean()), new Command.OfferTruce(target), new Command.AnswerTruce(r.nextBoolean()),
                new Command.Fortify(r.nextInt(14) - 1));
        return all.get(r.nextInt(all.size()));
    }
}
