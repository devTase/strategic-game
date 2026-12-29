package org.hsh.games.aoe.web;

import org.hsh.games.aoe.LivingCity;
import org.hsh.games.aoe.engine.Account;
import org.hsh.games.aoe.engine.Booster;
import org.hsh.games.aoe.engine.Boss;
import org.hsh.games.aoe.engine.Cache;
import org.hsh.games.aoe.engine.Campaign;
import org.hsh.games.aoe.engine.Cost;
import org.hsh.games.aoe.engine.Deal;
import org.hsh.games.aoe.engine.Gear;
import org.hsh.games.aoe.engine.Hero;
import org.hsh.games.aoe.engine.HeroType;
import org.hsh.games.aoe.engine.Pace;
import org.hsh.games.aoe.engine.PlayerView;
import org.hsh.games.aoe.engine.Prize;
import org.hsh.games.aoe.engine.Quest;
import org.hsh.games.aoe.engine.Report;
import org.hsh.games.aoe.engine.Reveal;
import org.hsh.games.aoe.engine.Season;
import org.hsh.games.aoe.engine.Shop;
import org.hsh.games.aoe.engine.Slot;
import org.hsh.games.aoe.engine.Squad;
import org.hsh.games.aoe.engine.Story;
import org.hsh.games.aoe.engine.Swap;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import static org.hsh.games.aoe.web.CityView.object;

/** What exists only in the living city: heroes, bag, squads, missions, shop and goals. */
final class LivingView {
    private LivingView() {
    }

    static Map<String, Object> of(LivingCity city) {
        PlayerView view = city.view();
        Account a = view.me().account();
        return object("tickSeconds", Pace.TICK_SECONDS, "second", city.secondsInTick(), "caughtUp", city.caughtUp(),
                "gold", a.gold(), "diamonds", a.diamonds(), "tickets", a.tickets(), "stars", a.stars(),
                "heroes", List.of(HeroType.values()).stream().map(t -> hero(view, t)).toList(),
                "gear", a.gear().stream().map(LivingView::gear).toList(),
                "slots", List.of(Slot.values()).stream().map(s -> object("id", s, "name", s.label)).toList(),
                "squads", IntStream.range(0, Squad.COUNT).mapToObj(i -> squad(view, i)).toList(),
                "expeditions", Squad.EXPEDITIONS, "squadSize", Squad.HEROES,
                "escort", view.escort().entrySet().stream().map(e -> object("name", e.getKey().label, "count", e.getValue())).toList(),
                "missions", missions(view), "draw", draw(view), "bag", bag(a), "shop", shop(view),
                "goals", goals(view), "season", season(view), "boss", boss(view),
                "plan", a.plan().stream().map(b -> object("id", b, "name", b.label)).toList(), "autoCrew", a.isCrewAutomatic(),
                "swap", swap(view), "report", report(a.report()), "reveal", reveal(a.reveal()),
                "ascend", object("problem", view.ascendProblem(), "last", view.me().phase().isLast()));
    }

    static Map<String, Object> prize(Prize prize) {
        return object("kind", prize.kind(), "id", prize.id(), "amount", prize.amount(), "name", prize.label(), "rarity", prize.rarity());
    }

    private static List<?> prizes(List<Prize> prizes) {
        return prizes.stream().map(LivingView::prize).toList();
    }

    private static long percent(double share) {
        return Math.round(100 * share);
    }

    private static int left(PlayerView view, int tick) {
        return Math.max(0, tick - view.tick());
    }

    // --- Heroes ---

    private static Map<String, Object> hero(PlayerView view, HeroType type) {
        Account a = view.me().account();
        Hero hero = a.heroes().get(type);
        Map<String, Object> card = object("id", type, "name", type.label, "rarity", type.rarity, "mark", type.mark.label, "story", type.story,
                "talent", type.talent.label, "perk", type.perk.label, "owned", hero != null);
        if (hero == null) return card;
        int squad = IntStream.range(0, Squad.COUNT).filter(i -> a.squads().get(i).heroes().contains(type)).findFirst().orElse(-1);
        card.putAll(object("level", hero.level(), "cap", view.heroLevelCap(), "most", Hero.MAX_LEVEL, "stars", hero.stars(), "maxStars", Hero.MAX_STARS,
                "shards", hero.shards(), "needed", hero.shardsNeeded(), "price", hero.levelPrice(), "power", a.power(hero),
                "talentBonus", percent(hero.talent()), "perkBonus", percent(hero.perk()), "leads", a.cityHero() == type,
                "squad", squad, "home", squad < 0 || a.squads().get(squad).isHome()));
        return card;
    }

    private static Map<String, Object> gear(Gear gear) {
        return object("id", gear.id(), "slot", gear.slot(), "rarity", gear.rarity(), "name", gear.slot().nameOf(gear.rarity()), "level", gear.level(),
                "top", gear.level() >= Gear.MAX_LEVEL, "bonus", percent(gear.bonus()), "price", gear.upgradePrice(), "parts", gear.scrapPrice(), "hero", gear.wornBy());
    }

    private static Map<String, Object> draw(PlayerView view) {
        Account a = view.me().account();
        var rules = view.drawRules();
        return object("free", view.isDrawFree(), "wait", left(view, a.nextFreeDraw()), "price", rules.price(), "tenPrice", rules.tenPrice(),
                "legendary", percent(rules.legendary()), "epic", percent(rules.epic()), "rare", percent(1 - rules.legendary() - rules.epic()),
                "sure", rules.legendAfter() - a.drawsWithoutLegend());
    }

    // --- Squads and missions ---

    private static Map<String, Object> squad(PlayerView view, int index) {
        Squad squad = view.me().account().squads().get(index);
        var raid = view.myRaids().stream().filter(r -> r.squad() == index + 1).findFirst().orElse(null);
        int back = left(view, squad.backAt());
        return object("open", index < view.squadsOpen(), "phase", Squad.phaseOf(index), "heroes", squad.heroes(),
                "power", view.me().account().powerOf(squad.heroes()), "attack", Math.floor(view.squadAttack(index)),
                "unity", percent(Account.unity(squad.heroes())), "home", squad.isHome(), "marching", squad.isMarching(), "hours", squad.hours(),
                "back", squad.hours() > 0 ? back : raid == null ? 0 : raid.remaining(),
                "progress", squad.hours() > 0 ? 1 - (double) back / (squad.hours() * Pace.HOUR) : raid == null ? 0 : raid.progress());
    }

    private static Map<String, Object> missions(PlayerView view) {
        int next = view.me().account().stage() + 1;
        double hours = view.spoilHours();
        return object("next", next, "need", (int) Math.ceil(Campaign.need(next)), "chapter", Campaign.chapter(next), "stages", Campaign.STAGES,
                "boss", next % Campaign.STAGES == 0, "goldPerHour", Math.round(view.goldPerHour()), "hours", hours, "full", hours / Campaign.SPOIL_HOURS,
                "gold", Math.round(hours * view.goldPerHour()));
    }

    private static Map<String, Object> boss(PlayerView view) {
        Boss boss = view.boss();
        return object("here", boss.isHere(), "name", boss.isHere() ? boss.name() : null, "health", boss.health(), "maxHealth", boss.maxHealth(),
                "ticks", left(view, boss.changesAt()),
                "damage", view.ranking().stream().filter(p -> view.bossDamage(p.id()) > 0).sorted((p, q) -> view.bossDamage(q.id()) - view.bossDamage(p.id()))
                        .map(p -> object("id", p.id(), "name", p.name(), "damage", view.bossDamage(p.id()))).toList());
    }

    // --- Bag and shop ---

    private static Map<String, Object> bag(Account a) {
        return object("caches", List.of(Cache.values()).stream().map(c -> object("id", c, "name", c.label, "rarity", c.rarity, "count", a.count(c))).toList(),
                "boosters", List.of(Booster.values()).stream().map(b -> object("id", b, "name", b.label, "effect", b.effect, "rarity", b.rarity,
                        "count", a.count(b), "speedUp", b.isSpeedUp(), "ticks", b.ticks)).toList());
    }

    private static Map<String, Object> shop(PlayerView view) {
        Account a = view.me().account();
        return object("deals", a.deals().stream().map(LivingView::deal).toList(), "newDeals", left(view, a.dealsUntil()),
                "flash", a.flash() == null ? null : deal(a.flash()), "flashTicks", left(view, a.flashUntil()),
                "items", List.of(Shop.Item.values()).stream().map(i -> object("id", i, "price", i.price, "prize", prize(i.prize))).toList(),
                "freeTicks", Shop.FREE_TICKS);
    }

    private static Map<String, Object> deal(Deal deal) {
        return object("name", deal.name(), "prizes", prizes(deal.prizes()), "normal", deal.normalPrice(), "price", deal.price(),
                "discount", deal.discount(), "sold", deal.sold());
    }

    // --- Goals ---

    private static Map<String, Object> goals(PlayerView view) {
        Account a = view.me().account();
        Story story = a.story();
        List<Object> gifts = new ArrayList<>();
        int size = view.gifts().size(), week = (view.isGiftReady() ? a.gifts() : a.gifts() - 1) / size;
        for (int i = 0; i < size; i++) gifts.add(object("day", week * size + i + 1, "prizes", prizes(view.gifts().get(i)), "taken", week * size + i < a.gifts()));
        return object("story", story == null ? null : object("id", story, "goal", story.goal, "done", story.progress(view.me()), "amount", story.amount,
                        "number", story.ordinal() + 1, "count", Story.values().length, "prizes", prizes(story.prizes)),
                "quests", a.quests().stream().map(q -> quest(view, q)).toList(), "newQuests", view.ticksToMidnight(),
                "dayPrizes", prizes(view.dayPrizes()), "dayComplete", a.isDayComplete(),
                "gifts", gifts, "giftReady", view.isGiftReady(), "freeCache", left(view, a.nextFreeCache()));
    }

    private static Map<String, Object> quest(PlayerView view, Quest quest) {
        return object("goal", quest.goal(), "kind", quest.kind(), "done", Math.max(0, quest.progress(view.me())), "amount", quest.amount(),
                "claimed", quest.claimed(), "prizes", prizes(quest.prizes()));
    }

    private static Map<String, Object> season(PlayerView view) {
        Account a = view.me().account();
        Season season = view.season();
        return object("name", season.name(), "number", season.number(), "ticks", left(view, season.endsAt()), "points", a.points(), "tierPoints", Season.TIER_POINTS,
                "claimed", a.tiers(), "reached", Math.min(Season.TIERS, a.points() / Season.TIER_POINTS),
                "tiers", IntStream.rangeClosed(1, Season.TIERS).mapToObj(t -> object("tier", t, "prizes", prizes(Season.prizesOf(t)))).toList(),
                "ranking", view.ranking().stream().sorted((p, q) -> q.points() - p.points()).map(p -> object("id", p.id(), "name", p.name(), "points", p.points())).toList());
    }

    // --- Messages ---

    private static Map<String, Object> swap(PlayerView view) {
        Swap swap = view.me().account().swap();
        return swap == null ? null : object("from", view.nameOf(swap.from()), "give", BaseView.cost(view.me(), Cost.of(swap.give(), swap.giveAmount())),
                "want", BaseView.cost(view.me(), Cost.of(swap.want(), swap.wantAmount())), "ticks", left(view, swap.until()));
    }

    private static Map<String, Object> report(Report report) {
        return report == null ? null : object("ticks", report.ticks(),
                "earned", report.earned().amounts().entrySet().stream().map(e -> object("code", e.getKey().code, "amount", e.getValue())).toList(),
                "news", report.news().stream().map(n -> object("tick", n.tick(), "kind", n.kind(), "text", n.text())).toList());
    }

    private static Map<String, Object> reveal(Reveal reveal) {
        return reveal == null ? null : object("number", reveal.number(), "title", reveal.title(), "prizes", prizes(reveal.prizes()));
    }
}
