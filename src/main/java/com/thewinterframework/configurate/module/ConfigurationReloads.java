package com.thewinterframework.configurate.module;

import com.thewinterframework.component.annotation.ComponentPriority;
import com.thewinterframework.component.annotation.External;
import com.thewinterframework.service.annotation.lifecycle.OnDisable;
import com.thewinterframework.service.annotation.lifecycle.OnReload;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import org.jetbrains.annotations.NotNull;

/**
 * Owns generated container and language reload callbacks for one plugin injector. It reloads before other components,
 * so their {@link OnReload} methods read the new configuration.
 */
@External
@ComponentPriority(Integer.MIN_VALUE)
public final class ConfigurationReloads {

    /** Reads and validates a new value, without changing the current one. */
    @FunctionalInterface
    public interface Preparation {

        /**
         * Prepares a reload.
         *
         * @return the action that makes the new value current
         * @throws Exception if the new value is not valid
         */
        @NotNull
        Runnable prepare() throws Exception;
    }

    private record Reload(@NotNull String name, @NotNull Preparation preparation) {}

    private final @NotNull List<Reload> reloads = new CopyOnWriteArrayList<>();

    /**
     * Registers a callback that cannot fail. It runs only if every configuration is valid.
     *
     * @param callback the callback
     */
    public void register(final @NotNull Runnable callback) {
        Objects.requireNonNull(callback, "callback");
        register("callback", () -> callback);
    }

    /**
     * Registers a configuration that is validated together with the others.
     *
     * @param name the name to show when it is not valid
     * @param preparation reads and validates the new value
     */
    public void register(final @NotNull String name, final @NotNull Preparation preparation) {
        reloads.add(
                new Reload(Objects.requireNonNull(name, "name"), Objects.requireNonNull(preparation, "preparation")));
    }

    /**
     * Reloads every configuration, or none of them.
     *
     * @throws IllegalStateException naming every configuration that is not valid
     */
    @OnReload
    public void reload() {
        final var changes = new ArrayList<Runnable>();
        final var rejected = new ArrayList<String>();
        final var failures = new ArrayList<Exception>();
        for (final var reload : reloads) {
            try {
                changes.add(reload.preparation().prepare());
            } catch (final Exception failure) {
                rejected.add(reload.name());
                failures.add(failure);
            }
        }
        if (!failures.isEmpty()) {
            final var failure = new IllegalStateException(
                    "Nothing was reloaded because these files are not valid: " + String.join(", ", rejected),
                    failures.getFirst());
            failures.stream().skip(1).forEach(failure::addSuppressed);
            throw failure;
        }
        changes.forEach(Runnable::run);
    }

    @OnDisable
    public void clear() {
        reloads.clear();
    }
}
