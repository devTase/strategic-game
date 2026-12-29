package org.hsh.games.aoe.bots;

import org.hsh.games.aoe.engine.Account;
import org.hsh.games.aoe.engine.Booster;
import org.hsh.games.aoe.engine.BuildingType;
import org.hsh.games.aoe.engine.Cache;
import org.hsh.games.aoe.engine.Command;
import org.hsh.games.aoe.engine.Gear;
import org.hsh.games.aoe.engine.Hero;
import org.hsh.games.aoe.engine.HeroType;
import org.hsh.games.aoe.engine.Pace;
import org.hsh.games.aoe.engine.LogEntry;
import org.hsh.games.aoe.engine.PlayerView;
import org.hsh.games.aoe.engine.Quest;
import org.hsh.games.aoe.engine.Rarity;
import org.hsh.games.aoe.engine.ResourceType;
import org.hsh.games.aoe.engine.Rules;
import org.hsh.games.aoe.engine.Shop;
import org.hsh.games.aoe.engine.Squad;
import org.hsh.games.aoe.engine.Story;

import java.io.Serializable;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * A bot in the living city behaves like a person with a phone: it comes some times each day for some minutes, sleeps at
 * night, takes its prizes, trains its heroes and sends its squads away before it leaves.
 */
final class OnlineLife implements Serializable {
    private static final long serialVersionUID = 1;

    private static final int MINUTE = Pace.HOUR / 60;
    private static final int BED_TIME = 1;
    private static final int BREAKFAST = 8;
    /** The first word that is in the text of the player gives the answer. */
    private static final List<Answer> ANSWERS = List.of(
            new Answer("trade", "depends, what do you have?", "I send you something later"), new Answer("truce", "maybe. ask nicely", "peace is expensive"),
            new Answer("help", "send a squad to the boss, easy cache", "keep sentinels at home"), new Answer("gg", "gg", "gg wp"),
            new Answer("hi", "hey", "yo", "hi hi", "evening"), new Answer("hello", "hey", "hello runner"), new Answer("hey", "yo", "hey hey"),
            new Answer("ola", "ola!", "boas"));
    private static final List<String> SMALL_TALK = List.of("who took my district??", "one more draw, then sleep", "boss when?", "anyone selling circuits?",
            "this rain never stops", "my generator sounds sick", "finally, phase up", "need components, pay well", "brb, noodles", "Umbra or Torque for city hero?");
    private static final List<String> SMALL_ANSWERS = List.of("lol", "true", "same here", "respect", "no comment", "good one", "careful now");

    /** How often this player comes. 1 is about six times each day. */
    private final double keen;
    private final Random random;
    private boolean here;
    private int until;
    private int nextVisit;
    private int nextTurn;
    private int nextTalk;

    OnlineLife(Random random) {
        this.random = random;
        this.keen = 0.7 + 0.9 * random.nextDouble();
        this.nextVisit = random.nextInt(5 * MINUTE);
        this.here = true;
        this.until = 30 * MINUTE + random.nextInt(40 * MINUTE);
    }

    /** Returns true when the bot is there and does something now. */
    boolean isTurn(PlayerView view) {
        int now = view.tick();
        if (!here) {
            if (now < nextVisit) return false;
            here = true;
            until = now + 6 * MINUTE + random.nextInt(18 * MINUTE);
            view.execute(new Command.Presence(true));
        }
        if (now >= until) {
            leave(view);
            return false;
        }
        if (now < nextTurn) return false;
        nextTurn = now + MINUTE / 2 + random.nextInt(2 * MINUTE);
        return true;
    }

    private void leave(PlayerView view) {
        here = false;
        // The squads work while the player is away.
        for (int i = 0; i < view.squadsOpen(); i++) view.execute(new Command.Expedition(i, view.hour() >= 21 || view.hour() < 5 ? 8 : random.nextBoolean() ? 4 : 1));
        view.execute(new Command.Presence(false));
        nextVisit = view.tick() + (int) (Pace.HOUR * (1.2 + 3 * random.nextDouble()) / keen);
        int hour = (view.hour() + (nextVisit - view.tick()) / Pace.HOUR) % 24;
        if (hour >= BED_TIME && hour < BREAKFAST) nextVisit += (int) ((BREAKFAST - hour + random.nextDouble()) * Pace.HOUR);
    }

    // --- Prizes and heroes ---

    void collect(PlayerView view) {
        Account a = view.me().account();
        view.execute(new Command.CloseReport());
        view.execute(new Command.CollectSpoils());
        view.execute(new Command.ClaimGift());
        view.execute(new Command.ClaimFreeCache());
        for (int i = 0; i < view.squadsOpen(); i++) view.execute(new Command.EndExpedition(i));
        for (int i = 0; i < a.quests().size(); i++) {
            Quest quest = a.quests().get(i);
            if (!quest.claimed() && quest.progress(view.me()) >= quest.amount()) view.execute(new Command.ClaimQuest(i));
        }
        view.execute(new Command.ClaimDay());
        Story story = a.story();
        if (story != null && story.progress(view.me()) >= story.amount) view.execute(new Command.ClaimStory());
        view.execute(new Command.ClaimSeason());
        for (Cache cache : Cache.values()) if (a.count(cache) > 0) view.execute(new Command.OpenCache(cache, a.count(cache)));
    }

    void trainHeroes(PlayerView view) {
        Account a = view.me().account();
        while (view.isDrawFree() || a.tickets() > 0) if (!view.execute(new Command.Draw(1)).ok()) break;
        if (a.diamonds() >= 1000) view.execute(new Command.Draw(10));
        for (HeroType type : List.copyOf(a.heroes().keySet())) view.execute(new Command.StarHero(type));
        view.execute(new Command.AutoEquip());
        view.execute(new Command.ScrapAll(Rarity.RARE));
        view.execute(new Command.AutoSquads());
        for (HeroType type : a.squads().getFirst().heroes()) view.execute(new Command.LevelHero(type, 2));
        a.gear().stream().filter(g -> g.wornBy() != null && g.level() < Gear.MAX_LEVEL).min(Comparator.comparingLong(Gear::upgradePrice))
                .filter(g -> g.upgradePrice() < a.gold() / 3).ifPresent(g -> view.execute(new Command.UpgradeGear(g.id())));
        Hero best = a.heroes().values().stream().max(Comparator.comparingDouble(Hero::perk)).orElseThrow();
        if (a.cityHero() != best.type()) view.execute(new Command.CityHero(best.type()));
        view.execute(new Command.Fight(0));
    }

    /** Uses the items for the longest work, and fills the plan. */
    void build(PlayerView view, List<BuildingType> wishes) {
        Account a = view.me().account();
        for (BuildingType type : wishes) if (a.plan().size() < 4 && !a.plan().contains(type)) view.execute(new Command.Plan(type));
        view.me().operatives().stream().filter(o -> o.job() != null && o.job().building != null).max(Comparator.comparingInt(o -> o.job().remaining())).ifPresent(o -> {
            int left = o.job().remaining();
            for (Booster booster : List.of(Booster.SPEED_8H, Booster.SPEED_1H, Booster.SPEED_5M)) {
                if (left >= booster.ticks && a.count(booster) > 0) {
                    view.execute(new Command.Hurry(Command.Work.BUILD, o.id(), booster));
                    return;
                }
            }
            if (left <= Shop.FREE_TICKS) view.execute(new Command.Hurry(Command.Work.BUILD, o.id(), null));
        });
        if (a.count(Booster.RUSH) > 0 && view.me().overclockUntil() <= view.tick()) view.execute(new Command.UseBooster(Booster.RUSH));
        if (view.ascendProblem() == null && random.nextInt(20) == 0) view.execute(new Command.Ascend());
    }

    // --- Squads ---

    /** Some squads fight, and the others go on expeditions when the player leaves. */
    void march(PlayerView view, double aggression, double caution) {
        for (int i = 0; i < view.squadsOpen(); i++) {
            Squad squad = view.me().account().squads().get(i);
            if (!squad.isHome() || squad.heroes().isEmpty() || random.nextInt(3) > 0) continue;
            int index = i;
            double attack = view.squadAttack(i);
            if (view.boss().isHere() && random.nextInt(3) > 0) {
                view.execute(new Command.March(i, Command.Goal.BOSS, 0));
                continue;
            }
            double mood = random.nextDouble();
            if (mood < aggression * 0.12) {
                view.rivals().stream().filter(r -> !r.ally() && r.truceTicks() == 0 && r.shieldTicks() == 0)
                        .filter(r -> view.expectedDefence(r) >= 0 && attack > view.expectedDefence(r) * caution)
                        .findAny().ifPresent(r -> view.execute(new Command.March(index, Command.Goal.RIVAL, r.id())));
            } else if (mood < 0.10 + aggression * 0.4) {
                view.places().stream().filter(p -> !p.mine() && !p.peace() && attack > p.defence() * caution)
                        // It leaves the others in peace most of the time.
                        .filter(p -> p.owner().isEmpty() || random.nextInt(6) == 0)
                        .max(Comparator.comparingDouble(p -> p.district().perTick() * p.district().resource().baseValue))
                        .ifPresent(p -> view.execute(new Command.March(index, Command.Goal.DISTRICT, p.district().id())));
            }
        }
    }

    // --- People ---

    /** Offers goods that it has too many of. Sometimes the price is good, sometimes not. */
    void offerSwap(PlayerView view) {
        if (random.nextInt(12) > 0) return;
        var me = view.me();
        List<ResourceType> known = List.of(ResourceType.values()).stream().filter(r -> r.unlockPhase <= me.phase().level()).toList();
        ResourceType give = known.stream().max(Comparator.comparingInt(me::amount)).orElseThrow(), want = known.stream().min(Comparator.comparingInt(me::amount)).orElseThrow();
        List<PlayerView.Rival> others = view.rivals().stream().filter(PlayerView.Rival::online).toList();
        if (give == want || others.isEmpty()) return;
        int amount = round(Math.min(me.amount(give) / 3, Rules.storageCap(me) / 8));
        int price = round((int) (amount * (double) give.baseValue / want.baseValue * (0.6 + 0.6 * random.nextDouble())));
        if (amount > 0 && price > 0) view.execute(new Command.OfferSwap(others.get(random.nextInt(others.size())).id(), give, amount, want, price));
    }

    private static int round(int amount) {
        int step = amount >= 1000 ? 100 : amount >= 100 ? 10 : 1;
        return amount / step * step;
    }

    void answerSwap(PlayerView view) {
        var swap = view.me().account().swap();
        if (swap == null) return;
        double value = (double) swap.giveAmount() * swap.give().baseValue / (swap.wantAmount() * (double) swap.want().baseValue);
        view.execute(new Command.AnswerSwap(value > 0.9));
    }

    void talk(PlayerView view, int since) {
        if (view.tick() < nextTalk) return;
        String me = view.me().name();
        for (var entry : view.news()) {
            if (entry.tick() <= since) break;
            if (entry.kind() != LogEntry.Kind.CHAT || entry.text().startsWith(me)) continue;
            String text = entry.text().substring(entry.text().indexOf(':') + 1).toLowerCase().strip();
            boolean isHuman = view.rivals().stream().anyMatch(r -> r.human() && entry.text().startsWith(r.name()));
            if (random.nextInt(isHuman ? 2 : 8) > 0) continue;
            List<String> words = List.of(text.split("\\W+"));
            List<String> lines = ANSWERS.stream().filter(a -> words.contains(a.word)).map(a -> a.lines).findFirst().orElse(isHuman ? SMALL_ANSWERS : null);
            if (lines != null) say(view, lines);
            return;
        }
        if (random.nextInt(25) == 0) say(view, SMALL_TALK);
    }

    private void say(PlayerView view, List<String> lines) {
        nextTalk = view.tick() + 3 * MINUTE + random.nextInt(10 * MINUTE);
        view.execute(new Command.Say(lines.get(random.nextInt(lines.size()))));
    }

    private record Answer(String word, List<String> lines) {
        private Answer(String word, String... lines) {
            this(word, List.of(lines));
        }
    }
}
