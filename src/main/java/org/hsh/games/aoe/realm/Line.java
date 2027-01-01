package org.hsh.games.aoe.realm;

/** What somebody says: at most {@link #MOST} characters and two sentences. */
public record Line(Speaker speaker, String text) {
    static final int MOST = 140;
}
