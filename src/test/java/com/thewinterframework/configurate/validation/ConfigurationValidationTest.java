package com.thewinterframework.configurate.validation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.inject.Key;
import com.google.inject.TypeLiteral;
import com.thewinterframework.configurate.Container;
import com.thewinterframework.test.WinterTest;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ConfigurationValidationTest {
    @TempDir
    @NotNull
    Path folder;

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            value = {
                "max-homes: 0|must be between 1 and 50, but is 0",
                "max-homes: 51|must be between 1 and 50, but is 51",
                "multiplier: 0.25|must be at least 0.5, but is 0.25",
                "tiers: {vip: {homes: 6}}|must be at most 5, but is 6",
                "min-players: 20|min-players is higher than max-players"
            })
    void anInvalidFileStopsThePlugin(final @NotNull String yaml, final @NotNull String problem) throws IOException {
        write(yaml);

        final var failure = assertThrows(IllegalStateException.class, this::start);

        assertTrue(describe(failure).contains(problem), describe(failure));
    }

    @Test
    void anInvalidReloadKeepsTheCurrentValues() throws IOException {
        try (final var test = start()) {
            write("max-homes: 0");
            assertThrows(IllegalStateException.class, test::reload);
            assertEquals(3, limits(test).get().maxHomes());

            write("max-homes: 50");
            test.reload();
            assertEquals(50, limits(test).get().maxHomes());
        }
    }

    @Test
    void anInvalidUpdateIsNotSaved() throws IOException {
        try (final var test = start()) {
            final var before = Files.readString(folder.resolve("limits.yml"));

            assertFalse(limits(test).update(limits -> limits.withMaxHomes(0)));
            assertEquals(3, limits(test).get().maxHomes());
            assertEquals(before, Files.readString(folder.resolve("limits.yml")));

            assertTrue(limits(test).update(limits -> limits.withMaxHomes(7)));
            assertEquals(7, limits(test).get().maxHomes());
        }
    }

    private @NotNull WinterTest start() {
        return WinterTest.of(LimitsPlugin.class).dataFolder(folder).start();
    }

    private void write(final @NotNull String yaml) throws IOException {
        Files.writeString(folder.resolve("limits.yml"), yaml);
    }

    private static @NotNull Container<Limits> limits(final @NotNull WinterTest test) {
        return test.injector().getInstance(Key.get(new TypeLiteral<>() {}));
    }

    private static @NotNull String describe(final @NotNull Throwable failure) {
        final var text = new StringWriter();
        failure.printStackTrace(new PrintWriter(text));
        return text.toString();
    }
}
