package org.hsh.games.aoe.web;

import org.hsh.games.aoe.engine.BuildingType;
import org.hsh.games.aoe.engine.Cost;
import org.hsh.games.aoe.engine.Faction;
import org.hsh.games.aoe.engine.Job;
import org.hsh.games.aoe.engine.Odds;
import org.hsh.games.aoe.engine.Operative;
import org.hsh.games.aoe.engine.PlayerView;
import org.hsh.games.aoe.engine.Raid;
import org.hsh.games.aoe.engine.ResourceType;
import org.hsh.games.aoe.engine.Rules;
import org.hsh.games.aoe.engine.SkillType;
import org.hsh.games.aoe.engine.UnitType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.hsh.games.aoe.web.CityView.object;

/** What a person needs to lead a base: buildings, army, skills, crew and the open question. */
final class BaseView {
    private BaseView() {
    }

    static Map<String, Object> of(PlayerView view) {
        Faction me = view.me();
        return object("nextPhase", me.phase().next().label,
                "buildings", List.of(BuildingType.values()).stream().map(b -> building(view, b)).toList(),
                "units", List.of(UnitType.values()).stream().map(u -> unit(me, u)).toList(),
                "training", me.training() == null ? null : object("unit", me.training().unit(), "count", me.training().count(),
                        "progress", me.training().progress(), "ticks", me.training().remaining()),
                "room", Rules.armyRoom(me), "roomUsed", Rules.armyRoomUsed(me),
                "skills", List.of(SkillType.values()).stream().map(s -> skill(me, s)).toList(),
                "crew", me.operatives().stream().map(o -> operative(view, o)).toList(),
                "slots", Rules.operativeSlots(me), "recruitCost", cost(me, Rules.recruitCost(me)),
                "teams", me.isLiving() ? Rules.BUILDING_TEAMS : 0,
                "gather", gather(view),
                "tripTicks", Rules.raidTicks(me),
                "spyPhase", Rules.SPY_PHASE, "sabotagePhase", Rules.SABOTAGE_PHASE,
                "bountyPrice", cost(me, Cost.of(ResourceType.ENERGY, Rules.bountyStep(me))),
                "raids", view.myRaids().stream().map(r -> raid(view, r)).toList(),
                "odds", List.of(Odds.values()).stream().map(o -> object("label", o.label, "from", o.from)).toList(),
                "hungry", me.isHungry(),
                "question", question(view));
    }

    /** Each part of a price, with the information if the player has enough of it. */
    static List<Object> cost(Faction me, Cost cost) {
        List<Object> parts = new ArrayList<>();
        cost.amounts().forEach((type, amount) -> parts.add(object("code", type.code, "amount", amount, "enough", me.amount(type) >= amount)));
        return parts;
    }

    private static Map<String, Object> building(PlayerView view, BuildingType type) {
        Faction me = view.me();
        int level = me.level(type);
        int offline = me.offlineUntil(type) - view.tick();
        String blocked = null;
        if (type.unlockPhase > me.phase().level()) blocked = "Phase " + type.unlockPhase;
        else if (level >= type.maxLevel) blocked = "Maximum level";
        else if (level >= Rules.levelCap(me, type)) blocked = "Phase " + level;
        else if (offline > 0) blocked = "Offline";
        Job work = me.operatives().stream().map(Operative::job).filter(j -> j != null && j.building == type).findFirst().orElse(null);
        return object("id", type, "name", type.label, "effect", type.effect, "level", level,
                "goal", me.phase().requirements().getOrDefault(type, 0), "unlockPhase", type.unlockPhase,
                "locked", type.unlockPhase > me.phase().level(), "blocked", blocked, "offline", Math.max(0, offline),
                "work", work == null ? null : object("progress", work.progress(), "ticks", work.remaining()),
                "ticks", Rules.buildTicks(me, type), "cost", cost(me, Rules.buildCost(me, type)));
    }

    private static Map<String, Object> unit(Faction me, UnitType unit) {
        boolean open = me.level(unit.facility) >= unit.facilityLevel;
        int most = (Rules.armyRoom(me) - Rules.armyRoomUsed(me)) / unit.room;
        for (var part : Rules.unitCost(me, unit).amounts().entrySet()) most = Math.min(most, me.amount(part.getKey()) / part.getValue());
        return object("id", unit, "name", unit.label, "home", me.unitsHome(unit), "away", me.unitsAway(unit),
                "attack", unit.attack, "defence", unit.defence, "carry", unit.carry, "room", unit.room,
                "power", Rules.attackPower(me, Map.of(unit, 1)), "ticks", Rules.unitTicks(me, unit), "most", Math.max(0, most),
                "needs", open ? null : unit.facility.label + " level " + unit.facilityLevel, "cost", cost(me, Rules.unitCost(me, unit)));
    }

    private static Map<String, Object> raid(PlayerView view, Raid raid) {
        String target = raid.isAgainstBoss() ? view.boss().name() : raid.targetFaction() >= 0 ? view.nameOf(raid.targetFaction()) : view.places().get(raid.targetDistrict()).district().name();
        return object("target", target, "returning", raid.isReturning(), "units", raid.survivors().values().stream().mapToInt(n -> n).sum(),
                "work", object("progress", raid.progress(), "ticks", raid.remaining()));
    }

    private static Map<String, Object> skill(Faction me, SkillType skill) {
        int level = me.skill(skill);
        String blocked = level >= SkillType.MAX_LEVEL ? "Maximum level"
                : level >= Rules.skillCap(me) ? BuildingType.TACTICAL_CENTER.label + " level " + (level + 1) : null;
        boolean isLearning = me.research() != null && me.research().skill() == skill;
        return object("id", skill, "name", skill.label, "effect", skill.effect, "level", level, "max", SkillType.MAX_LEVEL,
                "blocked", blocked, "work", isLearning ? object("progress", me.research().progress(), "ticks", me.research().remaining()) : null,
                "ticks", Rules.skillTicks(me, skill), "cost", cost(me, Rules.skillCost(me, skill)));
    }

    private static Map<String, Object> operative(PlayerView view, Operative operative) {
        Job job = operative.job();
        return object("id", operative.id(), "name", operative.name(), "order", operative.standingOrder(),
                "task", job == null ? "Idle" : switch (job.kind) {
                    case GATHER -> "Gathers " + job.resource.label;
                    case BUILD -> "Builds " + job.building.label;
                    case PROJECT -> "Builds " + job.project.label;
                    case SPY -> "Spies on " + view.nameOf(job.target);
                    case SABOTAGE -> "Sabotages " + view.nameOf(job.target);
                },
                "work", job == null ? null : object("progress", job.progress(), "ticks", job.remaining()));
    }

    /** What one operative brings on average. */
    private static List<Object> gather(PlayerView view) {
        List<Object> all = new ArrayList<>();
        for (ResourceType type : ResourceType.values()) {
            if (type.unlockPhase > view.me().phase().level()) continue;
            double perTick = (type.minYield + type.maxYield) / 2.0 / type.gatherTicks * Rules.gatherFactor(view.me()) * view.mode().gathering;
            all.add(object("id", type, "code", type.code, "name", type.label, "perMinute", Math.round(60 * perTick),
                    "lossPercent", 100 * type.risk.lossChance));
        }
        return all;
    }

    /** The question that waits for an answer, or null. The order is the same as in the console. */
    private static Map<String, Object> question(PlayerView view) {
        Faction me = view.me();
        if (view.truceOfferFrom() >= 0) {
            return object("id", "truce", "text", view.nameOf(view.truceOfferFrom()) + " offers a truce", "cost", List.of(), "ticks", view.truceOfferTicks());
        }
        if (me.dilemma() != null) {
            return object("id", "dilemma", "text", me.dilemma().question, "cost", cost(me, me.dilemma().cost(me)), "ticks", me.dilemmaUntil() - view.tick());
        }
        if (view.invitation() != null) {
            return object("id", "invite", "text", view.nameOf(me.inviteFrom()) + " invites you to " + view.invitation(), "cost", List.of(), "ticks", 0);
        }
        return null;
    }
}
