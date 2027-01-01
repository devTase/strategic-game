package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** What the page gets about the battalions, the possible wars and the battle that goes on. It gets blocks and never soldiers. */
final class WarView {
    private WarView() {
    }

    static Map<String, Object> rules() {
        Map<String, Object> rules = new LinkedHashMap<>();
        rules.put("first", Recruits.FIRST);
        rules.put("steps", List.of(Upgrades.first(Age.STEEL), Upgrades.first(Age.POWDER)));
        rules.put("arms", Arrays.stream(Arm.values()).map(a -> Map.of("id", a, "label", a.label, "text", a.text, "reach", a.reach, "against", Arrays.stream(Arm.values()).map(a::against).toList())).toList());
        rules.put("formations", Arrays.stream(Formation.values()).map(f -> Map.of("id", f, "label", f.label, "text", f.text)).toList());
        rules.put("odds", Arrays.stream(Odds.values()).map(o -> Map.of("id", o, "label", o.label, "breach", o.breach)).toList());
        rules.put("glories", Arrays.stream(Glory.values()).map(g -> Map.of("label", g.label, "laurels", g.laurels, "gems", g.gems)).toList());
        rules.put("menaces", Arrays.stream(Menace.values()).collect(Collectors.toMap(Menace::name, m -> Map.of("label", m.label, "text", m.text))));
        rules.put("talents", Arrays.stream(Talent.values()).collect(Collectors.toMap(Talent::name, Skills::effect)));
        rules.put("feats", Arrays.stream(Power.values()).collect(Collectors.toMap(Power::name, p -> Feat.of(p).effect)));
        rules.put("leaders", Arrays.stream(Champion.values()).collect(Collectors.toMap(Champion::name, c -> c.talent)));
        rules.put("rest", Feat.REST);
        rules.put("field", List.of(Field.WIDE, Field.HIGH, Field.RIVER, Field.WAVE, Field.FORD));
        rules.put("zone", List.of(WarOrders.FIRST, WarOrders.LAST, WarOrders.EDGE));
        rules.put("governor", Map.of("guard", Conquest.GUARD, "goods", Math.round(100 * Conquest.PER_LEVEL)));
        return rules;
    }

    static Map<String, Object> of(Realm realm, Lord lord) {
        Recruits muster = new Recruits(realm, lord);
        Host host = lord.host;
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("isOpen", muster.isOpen());
        view.put("glory", host.glory);
        view.put("laurels", host.laurels);
        view.put("won", host.won);
        view.put("lost", host.lost);
        view.put("triumphs", host.triumphs.stream().map(t -> List.of(t.number(), t.foe(), t.owner(), t.odds(), t.own(), t.others(), t.lost(), t.minutes())).toList());
        view.put("war", host.war == null ? null : war(host.war));
        view.put("conquest", ConquestView.of(realm, lord));
        if (!muster.isOpen()) return view;
        battalions(view, lord, muster);
        if (host.war == null) wars(view, realm, lord);
        return view;
    }

    private static void battalions(Map<String, Object> view, Lord lord, Recruits muster) {
        view.put("most", Recruits.most(muster.level()));
        view.put("slots", Recruits.slots(muster.level()));
        view.put("ticks", Recruits.ticks(muster.level()));
        view.put("rate", Recruits.rate(muster.level()));
        view.put("battalions", lord.host.battalions.stream().map(b -> battalion(muster, b)).toList());
        view.put("prices", Arrays.stream(Arm.values()).map(a -> RealmView.price(Recruits.price(a, muster.level()))).toList());
        view.put("kinds", Arrays.stream(Arm.values()).map(a -> a.kind(lord.folk)).toList());
    }

    private static List<Object> battalion(Recruits muster, Battalion b) {
        return List.of(b.id, b.arm, b.ready(), b.target, b.hero == null ? "" : b.hero, muster.missing(b), RealmView.price(muster.price(b)));
    }

    /** Who can be the enemy, how large each army is and what a win gives. */
    private static void wars(Map<String, Object> view, Realm realm, Lord lord) {
        Campaigns campaigns = new Campaigns(realm, lord);
        Host host = lord.host;
        List<Battalion> ready = campaigns.ready();
        view.put("menace", host.menace);
        view.put("menaceLeft", host.menaceLeft);
        List<Object> foes = new ArrayList<>();
        if (!ready.isEmpty()) {
            if (host.menace != null) foes.add(foe(campaigns, lord, Campaigns.WILD));
            for (Lord other : realm.lords) if (other != lord && (campaigns.obstacle(other.id) == null || host.rests.containsKey(other.id) && realm.isEnemy(lord.id, other.id) && host.dominion.resistance(other.id) > 0)) foes.add(foe(campaigns, lord, other.id));
        }
        view.put("foes", foes);
        view.put("prizes", Arrays.stream(Odds.values()).map(o -> prize(campaigns, o)).toList());
    }

    /** What a win gives with the soldiers who are ready now. */
    static List<Object> prize(Campaigns campaigns, Odds o) {
        double part = campaigns.part(campaigns.ownSoldiers());
        return List.of(RealmView.price(campaigns.loot(o, part)), Campaigns.gems(o, part), Campaigns.great(o.chests, part), Campaigns.great(o.royals, part), Campaigns.great(o.laurels, part));
    }

    private static List<Object> foe(Campaigns campaigns, Lord lord, int id) {
        return List.of(id, campaigns.arms(id), Arrays.stream(Odds.values()).map(o -> campaigns.soldiers(id, o)).toList(), campaigns.rest(id), id == Campaigns.WILD ? Resolve.MOST : lord.host.dominion.resistance(id));
    }

    private static Map<String, Object> war(War war) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("number", war.number);
        view.put("foe", war.foe);
        view.put("owner", war.owner);
        view.put("menace", war.menace);
        view.put("odds", war.odds);
        view.put("tick", war.tick);
        view.put("left", Warfare.LIMIT - war.tick);
        view.put("isBegun", war.isBegun);
        view.put("pace", war.pace);
        view.put("winner", war.winner);
        view.put("size", war.size);
        view.put("men", war.men);
        view.put("end", war.isPaid ? end(war) : null);
        view.put("field", field(war.field));
        view.put("corps", war.corps.stream().map(c -> corps(war, c)).toList());
        view.put("blocks", war.blocks.stream().map(WarView::block).toList());
        return view;
    }

    private static Map<String, Object> field(Field f) {
        return Map.of("hills", f.hills.stream().map(WarView::patch).toList(), "woods", f.woods.stream().map(WarView::patch).toList(), "river", f.hasRiver ? List.of(f.bend, f.ford) : List.of());
    }

    private static List<Double> patch(Field.Patch p) {
        return List.of(p.x(), p.y(), p.wide(), p.high());
    }

    private static Map<String, Object> corps(War war, Corps c) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("id", c.id);
        view.put("side", c.side);
        view.put("arm", c.arm);
        view.put("kind", c.kind);
        view.put("hero", c.hero);
        view.put("start", c.start);
        view.put("men", (int) Math.ceil(c.men));
        view.put("standing", (int) Math.ceil(c.standing));
        view.put("place", List.of((int) c.middleX, (int) c.middleY));
        view.put("goal", List.of((int) c.goalX, (int) c.goalY));
        view.put("formation", c.formation);
        plans(view, war, c);
        view.put("featNumber", c.featNumber);
        view.put("signs", signs(war, c));
        return view;
    }

    private static void plans(Map<String, Object> view, War war, Corps c) {
        // The plan of the enemy is a secret.
        view.put("will", c.side == 0 ? c.will : null);
        view.put("prey", c.side == 0 ? c.prey : -1);
        view.put("feat", c.skill.zeal() > 0 ? Feats.of(c) : null);
        if (c.side == 0 && c.hero != null) {
            view.put("featLeft", Math.max(0, c.featAt - war.tick));
            view.put("canInspire", war.isFight() && new Feats(war).obstacle(c) == null);
        }
    }

    /** The feats of heroes that go on for this battalion. */
    private static List<Feat> signs(War war, Corps c) {
        List<Feat> signs = new ArrayList<>();
        if (c.hasteUntil > war.tick) signs.add(Feat.HASTE);
        if (c.wardUntil > war.tick) signs.add(Feat.WARD);
        if (c.furyUntil > war.tick) signs.add(Feat.FURY);
        if (c.boundUntil > war.tick) signs.add(Feat.BIND);
        return signs;
    }

    /** The number, the battalion, the place, where it looks, who still lives, what it does, its enemy, its heart, and who it was at the start. */
    private static List<Integer> block(Block b) {
        boolean isBusy = b.posture == Posture.FIGHT || b.posture == Posture.SHOOT;
        return List.of(b.id, b.corps, (int) Math.round(b.x), (int) Math.round(b.y), (int) Math.toDegrees(Math.IEEEremainder(b.heading, 2 * Math.PI)), (int) Math.ceil(b.men), b.posture.ordinal(), isBusy ? b.foe : -1, (int) b.morale, b.start);
    }

    private static Map<String, Object> end(War war) {
        Map<String, Object> end = new LinkedHashMap<>();
        end.put("isWon", war.winner == 0);
        end.put("isRetreat", war.isRetreat);
        end.put("loot", RealmView.price(war.loot));
        end.put("gems", war.gems);
        end.put("chests", war.chests);
        end.put("royals", war.royals);
        end.put("fallen", war.fallen);
        end.put("beaten", war.beaten);
        end.put("saved", war.saved);
        end.put("isNewGlory", war.isNewGlory);
        return end;
    }
}
