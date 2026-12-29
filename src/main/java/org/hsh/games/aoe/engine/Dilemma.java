package org.hsh.games.aoe.engine;

import static org.hsh.games.aoe.engine.ResourceType.*;

/** A question with two answers for one player. No answer in time means no. */
public enum Dilemma {
    DEFECTOR("A corpo defector asks for shelter", Cost.of(ENERGY, 60)) {
        @Override
        void yes(World world, Faction f) {
            if (world.random.nextDouble() < 0.25) lose(world, f, DATA, 0.15, "The defector was a corporate spy");
            else if (f.operatives.size() < Rules.operativeSlots(f)) {
                Crew.hire(f);
                good(world, f, "The defector stays: " + f.operatives.getLast().name() + " joins your crew.");
            } else gain(world, f, Cost.of(DATA, 130), "The defector moves on, but leaves corporate files");
        }
    },
    SMUGGLER("A smuggler sells a sealed crate", Cost.of(ENERGY, 80)) {
        @Override
        void yes(World world, Faction f) {
            double luck = world.random.nextDouble();
            if (luck < 0.2) gain(world, f, Cost.of(best(f), Math.max(1, 1800 / best(f).baseValue)), "Jackpot in the crate");
            else if (luck < 0.75) gain(world, f, Cost.of(f.phase.level() > 1 ? COMPONENTS : DATA, 90), "The crate has good parts");
            else bad(world, f, "The crate is full of old cables.");
        }
    },
    GANG("A gang wants money, or it robs your depot", Cost.of(DATA, 50)) {
        @Override
        void yes(World world, Faction f) {
            good(world, f, "The gang takes the money and leaves.");
        }

        @Override
        void no(World world, Faction f) {
            if (world.random.nextBoolean()) lose(world, f, ENERGY, 0.20, "The gang robs your depot");
            else good(world, f, "The gang does not dare to come.");
        }
    },
    CHIP("A young hacker sells a stolen skill chip", Cost.of(DATA, 90)) {
        @Override
        void yes(World world, Faction f) {
            if (f.research != null && world.random.nextDouble() < 0.75) {
                f.research.remaining = 1;
                good(world, f, "The chip is real. Your research is complete.");
            } else if (f.research == null) gain(world, f, Cost.of(DATA, 160), "Without research to use it, you sell the chip again");
            else bad(world, f, "The chip is a copy of a pop song.");
        }
    },
    CLINIC("A street clinic asks for energy", Cost.of(ENERGY, 70)) {
        @Override
        void yes(World world, Faction f) {
            int guards = 2 + f.phase.level() / 2;
            f.addUnits(UnitType.SENTINEL, guards);
            good(world, f, "The street does not forget: " + guards + " Sentinels guard your base.");
        }
    },
    RACE("Street race tonight. Do you bet?", Cost.of(ENERGY, 100)) {
        @Override
        void yes(World world, Faction f) {
            if (world.random.nextDouble() < 0.45) gain(world, f, Cost.of(ENERGY, 260), "Your driver wins the race");
            else bad(world, f, "Your driver hits a wall. The bet is lost.");
        }
    },
    LEAK("A leak has files about all your rivals", Cost.of(DATA, 60)) {
        @Override
        void yes(World world, Faction f) {
            for (Faction other : world.factions) if (other != f) f.learn(other.id(), Crew.scan(world, other));
            good(world, f, "The files are real. You have fresh reports about all rivals.");
        }
    },
    ROGUE_AI("A rogue AI offers to run your base", Cost.of(DATA, 70)) {
        @Override
        void yes(World world, Faction f) {
            if (world.random.nextDouble() < 0.65) {
                f.overclockUntil = world.tick() + 2 * f.pace().effect;
                good(world, f, "The AI keeps its word: +50% gathering and income for " + (f.isLiving() ? "2 hours." : "2:00."));
            } else lose(world, f, COMPONENTS, 0.25, "The AI escapes with your parts");
        }
    };

    public final String question;
    private final Cost price;

    Dilemma(String question, Cost price) {
        this.question = question;
        this.price = price;
    }

    /** What the answer yes costs. */
    public Cost cost(Faction f) {
        return price.times(f.phase().level() * Rules.wealth(f));
    }

    abstract void yes(World world, Faction f);

    void no(World world, Faction f) {
    }

    // --- Results ---

    private static ResourceType best(Faction f) {
        ResourceType best = DATA;
        for (ResourceType type : ResourceType.values()) if (type.unlockPhase <= f.phase.level()) best = type;
        return best;
    }

    private static void good(World world, Faction f, String text) {
        world.tell(f.id(), LogEntry.Kind.GOOD, text);
    }

    private static void bad(World world, Faction f, String text) {
        world.tell(f.id(), LogEntry.Kind.BAD, text);
    }

    private static void gain(World world, Faction f, Cost perPhase, String text) {
        Cost gift = perPhase.times(f.phase.level() * Rules.wealth(f));
        gift.amounts().forEach(f::add);
        good(world, f, text + " (+" + gift + ").");
    }

    private static void lose(World world, Faction f, ResourceType type, double share, String text) {
        int lost = (int) f.take(type, f.amount(type) * share);
        bad(world, f, text + " (-" + lost + " " + type.code + ").");
    }

    // --- Time ---

    static void advance(World world, Faction f) {
        if (f.dilemma != null && world.tick() >= f.dilemmaUntil) answer(world, f, false);
        // Nobody asks a player who is away.
        if (f.isLiving() && !f.account.isHere()) f.nextDilemma++;
        if (world.tick() < f.nextDilemma) return;
        f.nextDilemma = world.tick() + (int) ((f.isLiving() ? 1 : world.mode.eventGap) * world.random.nextInt(260, 460));
        f.dilemma = values()[world.random.nextInt(values().length)];
        f.dilemmaUntil = world.tick() + f.pace().offer;
    }

    static Result answer(World world, Faction f, boolean accept) {
        Dilemma dilemma = f.dilemma;
        if (dilemma == null) return Result.no("There is no question.");
        Cost cost = dilemma.cost(f);
        if (accept && !f.canPay(cost)) return Result.no("Missing " + f.missing(cost) + ".");
        f.dilemma = null;
        if (accept) {
            f.pay(cost);
            dilemma.yes(world, f);
        } else {
            dilemma.no(world, f);
        }
        return Result.ok(accept ? "You accept." : "You refuse.");
    }
}
