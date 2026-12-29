package org.hsh.games.aoe.engine;

/** Rebel cells and chat. */
final class Diplomacy {
    private static final int MAX_TEXT = 70;
    private static final int OFFER_TICKS = 60;

    private Diplomacy() {
    }

    static Result found(World world, Faction f, Command.FoundCell c) {
        String name = Names.clean(c.name());
        if (f.phase.level() < Rules.CELL_PHASE) return Result.no("Cells unlock in phase " + Rules.CELL_PHASE + ".");
        if (world.cellOf(f.id()) != null) return Result.no("Leave your cell first.");
        if (name.length() < Names.MIN) return Result.no("The name needs " + Names.MIN + " characters or more.");
        if (world.cells.stream().anyMatch(x -> x.name().equalsIgnoreCase(name))) return Result.no("That name is taken.");
        int id = world.cells.stream().mapToInt(Cell::id).max().orElse(-1) + 1;
        world.cells.add(new Cell(id, name, f.id()));
        f.inviteCellId = -1;
        world.say(LogEntry.Kind.INFO, f.name() + " founds the cell " + name + ".");
        return Result.ok("You lead the cell " + name + " now.");
    }

    static Result invite(World world, Faction f, Command.Invite c) {
        Cell cell = world.cellOf(f.id());
        if (cell == null || cell.leader() != f.id()) return Result.no("Only a cell leader can invite.");
        if (!War.isRival(world, f, c.targetId())) return Result.no("Choose another player.");
        Faction target = world.faction(c.targetId());
        if (cell.members.size() >= maxMembers(world)) return Result.no("Your cell is full.");
        if (world.cellOf(target.id()) != null) return Result.no(target.name() + " has a cell already.");
        if (target.phase.level() < Rules.CELL_PHASE) return Result.no(target.name() + " is not in phase " + Rules.CELL_PHASE + " yet.");
        if (target.inviteCellId >= 0) return Result.no(target.name() + " has an open invitation.");
        target.inviteCellId = cell.id();
        target.inviteFrom = f.id();
        world.tell(target.id(), LogEntry.Kind.INFO, f.name() + " invites you to the cell " + cell.name() + ".");
        return Result.ok("Invitation sent to " + target.name() + ".");
    }

    /** At least one player always stays outside, so a match always has an enemy. */
    static int maxMembers(World world) {
        return Math.min(Rules.CELL_MAX_MEMBERS, world.factions.size() - 1);
    }

    static Result answer(World world, Faction f, Command.AnswerInvite c) {
        int cellId = f.inviteCellId;
        if (cellId < 0) return Result.no("You have no invitation.");
        Cell cell = world.cells.stream().filter(x -> x.id() == cellId).findFirst().orElse(null);
        int from = f.inviteFrom;
        f.inviteCellId = -1;
        f.inviteFrom = -1;
        if (!c.accept()) {
            world.tell(from, LogEntry.Kind.INFO, f.name() + " refuses your invitation.");
            return Result.ok("Invitation refused.");
        }
        if (cell == null || cell.members.size() >= maxMembers(world)) return Result.no("That cell is not open any more.");
        if (world.cellOf(f.id()) != null) return Result.no("Leave your cell first.");
        cell.members.add(f.id());
        world.say(LogEntry.Kind.INFO, f.name() + " joins the cell " + cell.name() + ".");
        return Result.ok("Welcome to " + cell.name() + ".");
    }

    static Result leave(World world, Faction f) {
        Cell cell = world.cellOf(f.id());
        if (cell == null) return Result.no("You have no cell.");
        cell.members.remove((Integer) f.id());
        if (cell.members.isEmpty()) world.cells.remove(cell);
        world.say(LogEntry.Kind.INFO, f.name() + " leaves the cell " + cell.name() + ".");
        return Result.ok("You left " + cell.name() + ".");
    }

    static Result donate(World world, Faction f, Command.Donate c) {
        Cell cell = world.cellOf(f.id());
        if (cell == null) return Result.no("You have no cell.");
        if (cell.level >= Rules.CELL_MAX_LEVEL) return Result.no("Your cell has its maximum level.");
        if (c.amount() <= 0 || f.amount(c.resource()) < c.amount()) return Result.no("Not enough " + c.resource().label + ".");
        f.pay(Cost.of(c.resource(), c.amount()));
        int value = c.amount() * c.resource().baseValue;
        cell.vault += value;
        cell.given.merge(f.id(), value, Integer::sum);
        while (cell.level < Rules.CELL_MAX_LEVEL && cell.vault >= Rules.cellLevelValue(cell.level)) {
            cell.vault -= Rules.cellLevelValue(cell.level);
            cell.level++;
            world.say(LogEntry.Kind.EVENT, "The cell " + cell.name() + " reaches level " + cell.level + ".");
        }
        return Result.ok("The vault receives " + c.amount() + " " + c.resource().label + ".");
    }

    // --- Truces ---

    static Result offerTruce(World world, Faction f, Command.OfferTruce c) {
        if (!War.isRival(world, f, c.targetId())) return Result.no("Choose a rival.");
        Faction target = world.faction(c.targetId());
        if (world.havePeace(f.id(), target.id())) return Result.no("You have peace with " + target.name() + " already.");
        if (world.dominator() == f.id() || world.dominator() == target.id()) return Result.no("No truce while one of you controls the city.");
        if (world.tick() < f.nextTruceOffer) return Result.no("Wait " + (f.nextTruceOffer - world.tick()) + " ticks before the next offer.");
        if (target.truceFrom >= 0) return Result.no(target.name() + " has another offer.");
        target.truceFrom = f.id();
        target.truceOfferUntil = world.tick() + OFFER_TICKS;
        f.nextTruceOffer = world.tick() + OFFER_TICKS;
        return Result.ok("Truce offered to " + target.name() + ".");
    }

    static Result answerTruce(World world, Faction f, boolean accept) {
        if (f.truceFrom < 0) return Result.no("Nobody offers a truce.");
        Faction from = world.faction(f.truceFrom);
        f.truceFrom = -1;
        if (!accept) {
            world.tell(from.id(), LogEntry.Kind.INFO, f.name() + " refuses the truce.");
            return Result.ok("Truce refused.");
        }
        world.truces.removeIf(t -> t.isBetween(f.id(), from.id()));
        world.truces.add(new Truce(from.id(), f.id(), world.tick() + Rules.TRUCE_TICKS));
        world.say(LogEntry.Kind.INFO, from.name() + " and " + f.name() + " agree on a truce.");
        return Result.ok("Truce with " + from.name() + ".");
    }

    static void advance(World world, Faction f) {
        if (f.truceFrom >= 0 && world.tick() >= f.truceOfferUntil) f.truceFrom = -1;
    }

    static Result say(World world, Faction f, Command.Say c) {
        String text = Names.printable(c.text());
        if (text.isBlank()) return Result.no("Write a message.");
        world.say(LogEntry.Kind.CHAT, f.name() + ": " + text.substring(0, Math.min(MAX_TEXT, text.length())));
        return Result.ok("Message sent.");
    }
}
