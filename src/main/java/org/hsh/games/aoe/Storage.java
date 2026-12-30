package org.hsh.games.aoe;

import org.hsh.games.aoe.realm.Realm;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputFilter;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Optional;
import java.util.Properties;
import java.util.function.LongSupplier;

/** The saved match and the player profile, in one folder on this computer. */
public final class Storage {
    /** A save can only contain classes of the game and the Java collections. */
    private static final ObjectInputFilter FILTER =
            ObjectInputFilter.Config.createFilter("org.hsh.games.aoe.**;java.util.**;java.lang.*;!*");

    private final Path folder;

    public Storage(Path folder) {
        this.folder = folder;
    }

    /** NEON_HOME replaces the normal folder. Tests and AI agents use it, so they do not touch real saves. */
    public static Storage standard() {
        String home = System.getenv("NEON_HOME");
        return new Storage(home != null && !home.isBlank() ? Path.of(home) : Path.of(System.getProperty("user.home"), ".neon-rebellion"));
    }

    private Path match() {
        return folder.resolve("match.sav");
    }

    private Path city() {
        return folder.resolve("city.sav");
    }

    public boolean hasCity() {
        return Files.isRegularFile(city());
    }

    void saveCity(LivingCity.Save city) throws IOException {
        write(city(), city);
    }

    public Optional<LivingCity> loadCity(LongSupplier now) {
        return read(city(), LivingCity.Save.class).map(s -> LivingCity.open(s, this, now));
    }

    /** A city is the work of months. A file that does not open gets a different name, and nobody deletes it. */
    public void keepBrokenCity() throws IOException {
        if (hasCity()) Files.move(city(), folder.resolve("city-" + System.currentTimeMillis() + ".broken"));
    }

    private Path realm() {
        return folder.resolve("realm.sav");
    }

    public void saveRealm(Realm realm) throws IOException {
        write(realm(), realm);
    }

    public Optional<Realm> loadRealm() {
        return read(realm(), Realm.class);
    }

    /** A copy of the land that a town leaves, so its player can go back. */
    public void keepOldLand() throws IOException {
        if (Files.isRegularFile(realm())) Files.copy(realm(), folder.resolve("realm-before-world.sav"), StandardCopyOption.REPLACE_EXISTING);
    }

    /** As for the city: nobody deletes a save that does not open. */
    public void keepBrokenRealm() throws IOException {
        if (Files.isRegularFile(realm())) Files.move(realm(), folder.resolve("realm-" + System.currentTimeMillis() + ".broken"));
    }

    private Path profile() {
        return folder.resolve("profile.properties");
    }

    public boolean hasMatch() {
        return Files.isRegularFile(match());
    }

    public void saveMatch(GameSession session) throws IOException {
        write(match(), session);
    }

    private void write(Path target, Object content) throws IOException {
        replace(target, out -> {
            ObjectOutputStream objects = new ObjectOutputStream(new BufferedOutputStream(out));
            objects.writeObject(content);
            objects.flush();
        });
    }

    /** Empty if there is no save, or if it is damaged or comes from a different version of the game. */
    public Optional<GameSession> loadMatch() {
        return read(match(), GameSession.class);
    }

    private static <T> Optional<T> read(Path source, Class<T> type) {
        if (!Files.isRegularFile(source)) return Optional.empty();
        try (InputStream file = new BufferedInputStream(Files.newInputStream(source));
             ObjectInputStream objects = new ObjectInputStream(file)) {
            objects.setObjectInputFilter(FILTER);
            return Optional.of(type.cast(objects.readObject()));
        } catch (IOException | ClassNotFoundException | RuntimeException e) {
            return Optional.empty();
        }
    }

    public void deleteMatch() throws IOException {
        Files.deleteIfExists(match());
    }

    public Properties loadProfile() {
        Properties properties = new Properties();
        if (!Files.isRegularFile(profile())) return properties;
        try (InputStream in = Files.newInputStream(profile())) {
            properties.load(in);
        } catch (IOException | IllegalArgumentException e) {
            return new Properties();
        }
        return properties;
    }

    public void saveProfile(Properties properties) throws IOException {
        replace(profile(), out -> properties.store(out, "Neon Rebellion"));
    }

    private interface Writer {
        void write(OutputStream out) throws IOException;
    }

    /** Writes a new file first, so a crash cannot destroy the old one. */
    private void replace(Path target, Writer writer) throws IOException {
        Files.createDirectories(folder);
        Path fresh = Files.createTempFile(folder, "new", ".tmp");
        try {
            try (OutputStream out = Files.newOutputStream(fresh)) {
                writer.write(out);
            }
            Files.move(fresh, target, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(fresh);
        }
    }
}
