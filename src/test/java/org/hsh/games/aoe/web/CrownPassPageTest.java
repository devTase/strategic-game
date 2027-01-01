package org.hsh.games.aoe.web;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

/** The window of the Crown Pass has a picture for all that the pass gives. */
class CrownPassPageTest {
    private static String page(String file) throws IOException {
        try (InputStream in = CrownPassPageTest.class.getResourceAsStream("/realm/" + file)) {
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
        assertTrue(page("index.html").contains("id=\"crownpass\""));
        assertTrue(page("main.js").contains("Warfield, CrownPass)"));
        assertTrue(page("panel.js").contains("CrownPass.draw()"));
        assertTrue(page("dock.js").contains("tileOf(CrownPass"));
    }
}
