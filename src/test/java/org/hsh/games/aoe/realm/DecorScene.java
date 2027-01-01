package org.hsh.games.aoe.realm;

import java.util.List;
import java.util.Map;
import java.util.function.IntPredicate;
import java.util.stream.IntStream;

/** A town with empty, explored land around it, for the tests of ornaments and clothes. */
final class DecorScene {
    static final int P = Realm.PLAYER;
    static final int SECOND = Realm.TICKS_PER_SECOND;

    final Realm realm;
    final Lord lord;
    final Site home;
    /** The first tile of the town center. */
    final int x;
    final int y;

    DecorScene() {
        this(new Realm(7, Realm.SIZE, 0, Level.NORMAL));
    }

    /** Takes trees and mines away and makes the land dry, 20 tiles to each side of the town center. */
    DecorScene(Realm realm) {
        this.realm = realm;
        lord = realm.lords.getFirst();
        home = realm.centre(P);
        x = home.x;
        y = home.y;
        for (int ty = y - 20; ty <= y + 20; ty++) for (int tx = x - 20; tx <= x + 20; tx++) clear(tx, ty);
        stock(0, 0, 0, 0);
    }

    void clear(int tx, int ty) {
        Node node = realm.nodeAt(tx, ty);
        if (node != null) realm.remove(node);
        realm.land[ty * realm.size + tx] = Terrain.GRASS;
        lord.known.add(tx, ty);
    }

    void stock(int food, int wood, int gold, int stone) {
        int[] all = {food, wood, gold, stone};
        for (int i = 0; i < all.length; i++) lord.stock[i] = all[i];
    }

    int stock(Stuff stuff) {
        return (int) lord.stock[stuff.ordinal()];
    }

    void run(int ticks) {
        for (int i = 0; i < ticks; i++) realm.advance();
    }

    /** {@code dx} and {@code dy} are tiles from the town center. */
    Reply place(Ornament what, int dx, int dy) {
        return realm.execute(P, new DecorOrder.Place(what, x + dx, y + dy));
    }

    Reply lay(Ornament what, int dx, int dy, int toX, int toY) {
        return realm.execute(P, new DecorOrder.Lay(what, x + dx, y + dy, x + toX, y + toY));
    }

    /** Puts an ornament there without a price. */
    Piece free(Ornament what, int dx, int dy) {
        lord.decor.keep(what, 1);
        Reply reply = place(what, dx, dy);
        if (!reply.ok()) throw new IllegalStateException(reply.text());
        return at(dx, dy);
    }

    Piece at(int dx, int dy) {
        return lord.decor.at(x + dx, y + dy);
    }

    int count(Ornament what) {
        return (int) lord.decor.pieces.stream().filter(p -> p.what() == what).count();
    }

    Map<?, ?> view() {
        return (Map<?, ?>) RealmView.state(realm, P, 0).get("decor");
    }

    List<String> news() {
        return lord.notices.stream().map(Notice::text).toList();
    }

    Hero hero(Champion champion) {
        Hero hero = new Hero(champion);
        lord.heroes.add(hero);
        return hero;
    }

    /** The first tile of the map that is right, or -1. */
    int tile(IntPredicate isRight) {
        return IntStream.range(0, realm.size * realm.size).filter(isRight).findFirst().orElse(-1);
    }
}
