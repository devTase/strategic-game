package org.hsh.games.aoe.web;

import java.util.List;

/** One game behind the server: its files, its state and its orders. Requests and the clock use different threads. */
interface Page {
    /** The folder of the files in the jar. */
    String folder();

    List<String> files();

    String statePath();

    /** @param query the part of the address after the question mark, or null */
    String state(String query);

    /** @throws IllegalArgumentException if the parts are not an order */
    String act(List<String> parts);

    void onTime(double seconds);

    void close();
}
