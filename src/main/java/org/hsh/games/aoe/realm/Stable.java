package org.hsh.games.aoe.realm;

import java.util.List;
import java.util.Random;

/** The eggs and the animals of the player. An animal follows its hero on the map and fights beside it. */
final class Stable {
    /** Eggs that a town can keep. For one more it gets gems. */
    static final int NESTS = 6;
    private static final int GEMS = 5;
    /** Experience for an animal that the town has already, for each step of its rarity. */
    private static final int AGAIN = 90;
    /** An animal that fell rests this long. */
    private static final int REST_TICKS = 600;
    /** It never stays farther behind its hero than this. */
    private static final double FAR = 15;
    /** The white stag heals in this distance. */
    static final double STAG_RANGE = 5;
    /** The fire of the dragon hurts everybody in this distance from its target. */
    static final double FIRE = 1.1;

    private final Realm realm;
    final Knacks knacks;

    Stable(Realm realm) {
        this.realm = realm;
        this.knacks = new Knacks(realm);
    }

    /** Perhaps an egg. {@code percent} is the chance. Only the player finds eggs. */
    void perhaps(Lord lord, int percent, boolean isRoyal, double x, double y) {
        if (lord.id == Realm.PLAYER && lord.luck(realm.ticks()).nextInt(100) < percent) find(lord, isRoyal, x, y);
    }

    void find(Lord lord, boolean isRoyal, double x, double y) {
        Random luck = lord.luck(realm.ticks());
        int roll = luck.nextInt(100);
        Rarity rarity = Rarity.COMMON;
        for (Rarity one : Rarity.values()) {
            roll -= isRoyal ? one.royal : one.normal;
            if (roll >= 0) continue;
            rarity = one;
            break;
        }
        if (lord.eggs.size() >= NESTS) {
            lord.gems += GEMS;
            lord.tell(Notice.Tone.NEWS, "You find an egg, but all your nests are full. You sell it for " + GEMS + " gems.", x, y);
            return;
        }
        lord.eggs.add(new Egg(++lord.lastEgg, rarity, realm.ticks() + (int) Math.round(Egg.TICKS[rarity.ordinal()] / (1 + lord.gain(Research.WARM_NESTS)))));
        realm.fortune.show(lord, Prize.egg(++lord.prize, rarity));
        lord.tell(Notice.Tone.GOOD, "You find an egg. It hatches in your stable.", x, y);
    }

    /** Which animal comes out. One that the town does not have is better. */
    void hatch(Lord lord, Egg egg) {
        lord.eggs.remove(egg);
        List<Beast> all = Beast.of(egg.rarity());
        List<Beast> free = all.stream().filter(b -> lord.pet(b) == null).toList();
        List<Beast> choice = free.isEmpty() ? youngest(lord, all) : free;
        join(lord, choice.get(lord.luck(realm.ticks()).nextInt(choice.size())));
    }

    /** With all of a category, a new egg teaches one that has the lowest level. */
    private static List<Beast> youngest(Lord lord, List<Beast> all) {
        int least = all.stream().mapToInt(b -> lord.pet(b).level).min().orElseThrow();
        return all.stream().filter(b -> lord.pet(b).level == least).toList();
    }

    /** A new animal. If the town has it already, the animal learns. */
    void join(Lord lord, Beast beast) {
        Pet pet = lord.pet(beast);
        boolean isNew = pet == null;
        if (isNew) {
            pet = new Pet(beast);
            lord.pets.add(pet);
            // The first hero without an animal takes it.
            lord.heroes.stream().filter(h -> lord.pets.stream().noneMatch(p -> p.master == h.champion)).max((a, b) -> Boolean.compare(a.unit > 0, b.unit > 0)).ifPresent(h -> lord.pet(beast).master = h.champion);
        }
        realm.fortune.show(lord, Prize.beast(++lord.prize, beast, pet.stage(), isNew, false));
        lord.tell(Notice.Tone.GOOD, isNew ? pet.name() + " joins you." : pet.name() + " learns from its little brother.", -1, -1);
        if (!isNew) teach(lord, pet, AGAIN * (beast.rarity.ordinal() + 1));
    }

    void teach(Lord lord, Pet pet, int lesson) {
        int stage = pet.stage();
        int before = pet.hp();
        if (!pet.learn(lesson)) return;
        Unit unit = realm.units.get(pet.unit);
        if (unit != null) unit.hp += pet.hp() - before;
        if (pet.stage() == stage) return;
        realm.fortune.show(lord, Prize.beast(++lord.prize, pet.beast, pet.stage(), false, true));
        lord.tell(Notice.Tone.GOOD, pet.beast.name(stage) + " grows up. It is a " + pet.name() + " now.", unit == null ? -1 : unit.x, unit == null ? -1 : unit.y);
    }

    /** One time each second. */
    void check(Lord lord) {
        if (realm.season == Season.SPRING) lord.eggs.replaceAll(e -> e.readyAt() > realm.ticks() ? e.sooner(Realm.TICKS_PER_SECOND) : e);
        for (Pet pet : lord.pets) tend(lord, pet);
        knacks.check(lord);
    }

    private void tend(Lord lord, Pet pet) {
        Unit unit = realm.units.get(pet.unit);
        if (unit == null) pet.unit = 0;
        Hero hero = pet.master == null ? null : lord.hero(pet.master);
        Unit master = hero == null || hero.unit <= 0 ? null : realm.units.get(hero.unit);
        if (master == null) {
            leave(pet);
            return;
        }
        if (unit == null) {
            if (realm.ticks() >= pet.readyAt) come(lord, pet, master);
            return;
        }
        if (unit.task == Task.FIGHT) return;
        if (Math.hypot(unit.x - master.x, unit.y - master.y) > FAR) stand(unit, master);
        if (unit.task != Task.ESCORT || unit.charge != master.id) follow(unit, master);
    }

    /** The animal goes home with its hero, or because it has a different one now. */
    void leave(Pet pet) {
        realm.units.remove(pet.unit);
        pet.unit = 0;
    }

    private void come(Lord lord, Pet pet, Unit master) {
        Unit unit = realm.add(lord.id, pet.beast.kind, master.x, master.y);
        unit.pet = pet;
        unit.hp = pet.hp();
        pet.unit = unit.id;
        stand(unit, master);
        follow(unit, master);
    }

    private void stand(Unit unit, Unit master) {
        int tile = realm.freeTile(master.tileX(), Math.min(realm.size - 1, master.tileY() + 1));
        realm.census.jump();
        unit.x = tile % realm.size + .5;
        unit.y = tile / realm.size + .5;
        unit.stand();
    }

    private void follow(Unit unit, Unit master) {
        unit.rest();
        unit.task = Task.ESCORT;
        unit.target = unit.charge = master.id;
    }

    void tire(Unit unit) {
        unit.pet.unit = 0;
        unit.pet.readyAt = realm.ticks() + REST_TICKS;
        realm.lords.get(unit.owner).tell(Notice.Tone.ALARM, unit.pet.name() + " is hurt and rests in the stable.", unit.x, unit.y);
    }
}
