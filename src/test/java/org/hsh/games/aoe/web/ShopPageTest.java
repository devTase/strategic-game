package org.hsh.games.aoe.web;

import org.hsh.games.aoe.Storage;
import org.hsh.games.aoe.realm.Bundle;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/** The window of the shop: a picture for all that the pass and the packs give, and the sale of gems. */
class ShopPageTest {
    @TempDir
    private Path folder;

    private static String page(String file) throws IOException {
        try (InputStream in = ShopPageTest.class.getResourceAsStream("/realm/" + file)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void eachPrivilegeHasAPicture() throws Exception {
        String script = page("crownpass.js");
        for (Object privilege : Class.forName("org.hsh.games.aoe.realm.Privilege").getEnumConstants()) assertTrue(script.contains(privilege + ": \""), privilege.toString());
    }

    @Test
    void theWindowAndItsTileAreThere() throws IOException {
        assertTrue(page("index.html").contains("id=\"shop\""));
        assertTrue(page("main.js").contains("Warfield, Shop)"));
        assertTrue(page("panel.js").contains("Shop.draw()"));
        assertTrue(page("dock.js").contains("tileOf(Shop, \"Shop\")"));
        assertFalse(page("dock.js").contains("\"Crown Pass\""));
    }

    @Test
    void automaticOpensTheCrownPassInTheShop() throws IOException {
        assertTrue(page("crownpass.js").contains("Shop.open(\"PASS\")"));
        for (String tab : List.of("[\"PASS\", \"Crown Pass\"", "[\"PACKS\", \"Packs\"", "[\"GEMS\", \"Gems\"")) assertTrue(page("shop.js").contains(tab), tab);
    }

    @Test
    void eachPackAndEachBundleHasAPicture() throws Exception {
        String script = page("shop.js");
        for (Object pack : Class.forName("org.hsh.games.aoe.realm.Parcel").getEnumConstants()) assertTrue(script.contains(" pack" + pack + "() {"), pack.toString());
        for (Bundle bundle : Bundle.values()) assertTrue(script.contains(" gems" + bundle + "() {"), bundle.toString());
    }

    /** The goods at the top open the shop where the player can buy them, and the heroes stay in the dock. */
    @Test
    void theGoodsAtTheTopOpenTheShop() throws Exception {
        String bar = page("topbar.js");
        assertTrue(bar.contains("onclick: () => Shop.open(\"GOODS\", i)"));
        assertTrue(bar.contains("onclick: () => Shop.open(\"GEMS\")"));
        assertFalse(bar.contains("Hall.open"));
        assertTrue(page("dock.js").contains("Hall.open("));
    }

    private RealmGame game() {
        return new RealmGame(new Storage(folder), () -> 7, false);
    }

    @Test
    void gemsAreNotForSaleYet() {
        RealmGame game = game();
        for (Bundle bundle : Bundle.values()) assertTrue(game.act(List.of("buygems", bundle.name())).contains("{\"ok\":false,\"text\":\"Gems are not for sale yet.\"}"));
        String state = game.state("");
        assertTrue(state.contains("\"gems\":0,"));
        assertTrue(state.contains("\"isTestShop\":false"));
        game.close();
    }

    @Test
    void theTestShopGivesGemsForFree() {
        RealmGame game = game();
        game.openTestShop();
        assertTrue(game.act(List.of("buygems", "POUCH")).contains("\"ok\":true"));
        String state = game.state("");
        assertTrue(state.contains("\"gems\":450,"));
        assertTrue(state.contains("\"isTestShop\":true"));
        assertTrue(game.act(List.of("buypack", "WAR")).contains("You need room for 10 more people."));
        assertTrue(game.act(List.of("buypack", "BEGINNER")).contains("\"ok\":true"));
        // The chest of the pack has 1 to 4 gems.
        assertTrue(Pattern.compile("\"gems\":41[1-4],").matcher(game.state("")).find());
        game.close();
    }
}
