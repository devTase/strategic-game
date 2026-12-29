package org.hsh.games.aoe.web;

import org.hsh.games.aoe.engine.Achievement;
import org.hsh.games.aoe.engine.BuildingType;
import org.hsh.games.aoe.engine.Cell;
import org.hsh.games.aoe.engine.Contract;
import org.hsh.games.aoe.engine.ContractBoard;
import org.hsh.games.aoe.engine.Cost;
import org.hsh.games.aoe.engine.Faction;
import org.hsh.games.aoe.engine.Job;
import org.hsh.games.aoe.engine.Market;
import org.hsh.games.aoe.engine.Megaproject;
import org.hsh.games.aoe.engine.Operative;
import org.hsh.games.aoe.engine.PlayerView;
import org.hsh.games.aoe.engine.Program;
import org.hsh.games.aoe.engine.ResourceType;
import org.hsh.games.aoe.engine.Rules;

import java.util.List;
import java.util.Map;

import static org.hsh.games.aoe.web.CityView.object;

/** What a person does with the city: market, jobs, powers, the cell and the news. */
final class CityLife {
    private static final int NEWS = 60;

    private CityLife() {
    }

    /** @param today day number for the daily drop */
    static Map<String, Object> of(PlayerView view, long today) {
        return object("market", market(view), "jobs", jobs(view, today), "programs", programs(view), "projects", projects(view),
                "cell", cell(view), "cellPhase", Rules.CELL_PHASE, "cellBonus", percent(Rules.cellBonus(1)),
                "log", view.news().stream().limit(NEWS).map(n -> object("tick", n.tick(), "kind", n.kind(), "text", n.text())).toList());
    }

    private static Map<String, Object> market(PlayerView view) {
        Faction me = view.me();
        Market market = view.market();
        return object("open", me.level(BuildingType.TRADE_HUB) > 0, "phase", BuildingType.TRADE_HUB.unlockPhase, "fee", Rules.marketFee(me),
                "cap", Rules.storageCap(me),
                "prices", List.of(ResourceType.values()).stream().map(r -> object("id", r, "code", r.code, "name", r.label,
                        "price", market.price(r), "trend", percent(market.trend(r)), "history", market.history(r),
                        "locked", r.unlockPhase > me.phase().level(), "unlockPhase", r.unlockPhase)).toList());
    }

    private static Map<String, Object> jobs(PlayerView view, long today) {
        Faction me = view.me();
        ContractBoard board = me.contracts();
        Contract active = board.active();
        return object("active", active == null ? null : object("goal", active.goal(), "done", board.progress(me), "amount", active.amount(),
                        "ticks", board.deadline() - view.tick(), "reward", gift(active.reward())),
                "offers", board.offers().stream().map(o -> object("goal", o.goal(), "reward", gift(o.reward()))).toList(),
                "newOffers", Math.max(0, board.nextOffers() - view.tick()), "limit", ContractBoard.TIME_LIMIT,
                "done", me.stats().contracts(), "drop", !me.isLiving() && me.lastDropDay() < today, "streak", me.dropStreak(),
                "achievements", List.of(Achievement.values()).stream().map(a -> object("name", a.label, "goal", a.goal,
                        "done", me.achievements().contains(a), "reward", gift(Cost.of(a.reward, a.amount)))).toList());
    }

    private static List<Object> gift(Cost reward) {
        return reward.amounts().entrySet().stream().map(e -> (Object) object("code", e.getKey().code, "amount", e.getValue())).toList();
    }

    private static List<?> programs(PlayerView view) {
        Faction me = view.me();
        return List.of(Program.values()).stream().map(p -> object("id", p, "name", p.label, "effect", p.effect, "unlockPhase", p.unlockPhase,
                "locked", p.unlockPhase > me.phase().level(), "wait", Math.max(0, me.readyAt(p) - view.tick()),
                "cost", BaseView.cost(me, Rules.programCost(me, p)))).toList();
    }

    private static List<?> projects(PlayerView view) {
        Faction me = view.me();
        return List.of(Megaproject.values()).stream().map(p -> {
            Job work = me.operatives().stream().map(Operative::job).filter(j -> j != null && j.project == p).findFirst().orElse(null);
            return object("id", p, "name", p.label, "effect", p.effect, "unlockPhase", p.unlockPhase, "locked", p.unlockPhase > me.phase().level(),
                    "owner", view.ownerOf(p), "mine", me.projects().contains(p), "ticks", p.ticks(me), "cost", BaseView.cost(me, p.cost(me)),
                    "work", work == null ? null : object("progress", work.progress(), "ticks", work.remaining()));
        }).toList();
    }

    private static Map<String, Object> cell(PlayerView view) {
        Cell cell = view.cell();
        if (cell == null) return null;
        boolean isTop = cell.level() >= Rules.CELL_MAX_LEVEL;
        return object("name", cell.name(), "room", view.cellRoom(), "leader", cell.leader() == view.me().id(),
                "level", cell.level(), "bonus", percent(Rules.cellBonus(cell.level())), "vault", cell.vault(),
                "needed", isTop ? 0 : Rules.cellLevelValue(view.me(), cell.level()),
                "members", cell.members().stream().map(id -> object("id", id, "name", view.nameOf(id), "rank", cell.rankOf(id), "given", cell.givenBy(id))).toList());
    }

    private static long percent(double share) {
        return Math.round(100 * share);
    }
}
