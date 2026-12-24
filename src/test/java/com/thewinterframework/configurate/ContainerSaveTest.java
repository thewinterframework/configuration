package com.thewinterframework.configurate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.slf4j.helpers.NOPLogger;
import org.spongepowered.configurate.objectmapping.ConfigSerializable;

class ContainerSaveTest {

    private static final @NotNull String YAML = """
			# Header
			title: 'quoted'   # Inline
			ratio: 5

			# Worlds
			worlds:
			  # The first one
			  - spawn
			  - nether
			homes:
			  # Alice's home
			  alice: 1
			  bob: 2
			text: |
			  first: line
			  second line
			custom: keep-me
			# Footer
			""";

    @TempDir
    @NotNull
    Path directory;

    @Test
    void anUpdateWithoutChangesKeepsTheFileAsItIs() throws IOException {
        assertEquals(YAML, update(YAML, settings -> {}));
    }

    @Test
    void savesListChanges() throws IOException {
        final var yaml = update(YAML, settings -> settings.worlds = List.of("spawn", "end"));

        assertEquals(List.of("spawn", "end"), reopen().worlds);
        assertTrue(yaml.contains("# Worlds\nworlds:"));
        assertTrue(yaml.contains("title: 'quoted'   # Inline"));
    }

    @Test
    void savesAddedChangedAndRemovedMapEntries() throws IOException {
        final var yaml = update(YAML, settings -> {
            settings.homes.remove("bob");
            settings.homes.put("alice", 10);
            settings.homes.put("carol", 3);
        });

        assertEquals(Map.of("alice", 10, "carol", 3), reopen().homes);
        assertTrue(yaml.contains("  # Alice's home\n  alice: 10\n  carol: 3\n"));
    }

    @Test
    void savesMapsThatBecomeEmptyOrStopBeing() throws IOException {
        update(YAML, settings -> settings.homes.clear());
        assertEquals(Map.of(), reopen().homes);

        update(Files.readString(file()), settings -> settings.homes.put("dave", 4));
        assertEquals(Map.of("dave", 4), reopen().homes);
    }

    @Test
    void addsOnlyTheMissingKeysThatChanged() throws IOException {
        final var yaml = update("title: x\n", settings -> settings.ratio = 7);

        assertEquals("title: x\nratio: 7.0\n", yaml);
    }

    @Test
    void writesIntoAnEmptyFlowMap() throws IOException {
        update("{}\n", settings -> settings.title = "new");

        assertEquals("new", reopen().title);
    }

    @Test
    void textKeepsItsTypeAndLines() throws IOException {
        for (final var value : List.of(
                "123",
                "1.5",
                "yes",
                "null",
                " padded ",
                "a\nb: c\n",
                "- item",
                "x # y",
                "<red>\"It's\": 100%</red>",
                "long ".repeat(100))) {
            update(YAML, settings -> settings.title = value);
            assertEquals(value, reopen().title);
            assertEquals("keep-me", load().getNode().node("custom").getString());
        }
    }

    @Test
    void changesMultilineText() throws IOException {
        update(YAML, settings -> settings.text = "one: 1\ntwo\n");

        assertEquals("one: 1\ntwo\n", reopen().text);
    }

    @Test
    void keepsTextLinesThatLookLikeARepeatedKey() throws IOException {
        final var yaml = "title: x\ntext: |\n  a: 1\n  a: 2\n";
        assertEquals(yaml.replace("title: x", "title: y"), update(yaml, settings -> settings.title = "y"));
    }

    @Test
    void keepsNumericKeys() throws IOException {
        final var yaml = "homes:\n  1: 10\n  2: 20\n";
        assertEquals("homes:\n  1: 11\n  2: 20\n", update(yaml, settings -> settings.homes.put("1", 11)));
    }

    @Test
    void savesNodesAddedThroughTheBackingNode() throws IOException {
        Files.writeString(file(), YAML);
        final var container = load();
        container.getNode().node("added", "value").set(1);

        assertTrue(container.save());
        assertEquals(1, load().getNode().node("added", "value").getInt());
    }

    @Test
    void aFailedSaveKeepsThePreviousConfiguration() throws IOException {
        Files.writeString(file(), YAML);
        final var container = load();
        final var previous = container.get();
        Files.delete(file());
        Files.createDirectories(file().resolve("not-a-file"));

        assertFalse(container.update(settings -> new Settings()));
        assertSame(previous, container.get());
    }

    @Test
    void createsTheFolderOfANestedFile() throws IOException {
        final var container = Container.load(NOPLogger.NOP_LOGGER, directory, Nested.class, "nested/settings.yml");

        assertEquals("from resource", container.get().value);
    }

    private @NotNull String update(final @NotNull String yaml, final @NotNull Consumer<Settings> change)
            throws IOException {
        Files.writeString(file(), yaml);
        assertTrue(load().update(settings -> {
            change.accept(settings);
            return settings;
        }));
        return Files.readString(file()).replace("\r\n", "\n");
    }

    private @NotNull Settings reopen() throws IOException {
        return load().get();
    }

    private @NotNull Container<Settings> load() throws IOException {
        return Container.load(NOPLogger.NOP_LOGGER, directory, Settings.class, "settings");
    }

    private @NotNull Path file() {
        return directory.resolve("settings.yml");
    }

    @ConfigSerializable
    public static class Settings {
        public @NotNull String title = "default";
        public double ratio = 1;
        public @NotNull List<String> worlds = List.of();
        public @NotNull Map<String, Integer> homes = new LinkedHashMap<>();
        public @NotNull String text = "";
    }

    @ConfigSerializable
    public static class Nested {
        public @NotNull String value;
    }
}
