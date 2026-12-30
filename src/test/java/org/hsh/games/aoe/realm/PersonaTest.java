package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

/** The name and the picture of the player. */
class PersonaTest {
    private final Realm realm = new Realm(7, Realm.SMALL, 1, Level.NORMAL, Folk.HEARTH);
    private final Lord lord = realm.lords.getFirst();

    private Reply introduce(String name, String face) {
        return realm.execute(Realm.PLAYER, new Order.Introduce(name, face));
    }

    @Test
    void thePlayerChoosesANameAndAPicture() {
        assertEquals("You", lord.name());
        assertEquals("", Persona.view(lord).get("name"));
        assertTrue(introduce("  João   II ", "unit:KNIGHT").ok());
        assertEquals("João II", lord.name());
        assertEquals("unit:KNIGHT", Persona.view(lord).get("face"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "A", "A name that is too long", "<b>Me</b>", "- -", "Ashford", "ASHFORD", "One\u0000Two"})
    void aBadNameChangesNothing(String name) {
        assertFalse(introduce(name, "unit:KNIGHT").ok());
        assertEquals("You", lord.name());
        assertNull(lord.face);
    }

    @Test
    void theLongestNameFits() {
        assertTrue(introduce("A".repeat(Persona.LONGEST), Persona.FIRST_FACE).ok());
        assertFalse(introduce("A".repeat(Persona.LONGEST + 1), Persona.FIRST_FACE).ok());
    }

    @Test
    void aHeroAndAnAnimalGiveTheirPictures() {
        assertFalse(introduce("Rose", "hero:ODO").ok());
        assertFalse(introduce("Rose", "pet:FALCON").ok());
        assertFalse(introduce("Rose", "something").ok());
        lord.heroes.add(new Hero(Champion.ODO));
        lord.pets.add(new Pet(Beast.FALCON));
        assertTrue(introduce("Rose", "pet:FALCON").ok());
        assertTrue(introduce("Rose", "hero:ODO").ok());
    }

    @Test
    void aNewGameKeepsBoth() {
        lord.heroes.add(new Hero(Champion.ODO));
        introduce("Rose", "hero:ODO");
        Realm next = Persona.keep(realm, new Realm(8));
        assertEquals("Rose", next.lords.getFirst().name());
        assertTrue(next.execute(Realm.PLAYER, new Order.Introduce("Rosa", "hero:ODO")).ok(), "the picture stays without its hero");
    }
}
