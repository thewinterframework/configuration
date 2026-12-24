package com.thewinterframework.configurate.feedback.resource;

import com.thewinterframework.configurate.feedback.Feedback;
import com.thewinterframework.configurate.feedback.resource.provider.FeedbackNodeProvider;
import com.thewinterframework.configurate.feedback.resource.provider.FeedbackProvider;
import com.thewinterframework.plugin.WinterPlugin;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentSkipListMap;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.configurate.ConfigurationNode;

/** Finds the messages of every Winter plugin on the server. */
public class FeedbackResourceManager {

    // Shared on purpose: Feedback.path is static, so it can only reach the messages of every plugin through one
    // instance.
    private static final @NotNull FeedbackResourceManager INSTANCE = new FeedbackResourceManager();
    private static final @NotNull StackWalker CALLERS =
            StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE);

    private record Messages(
            @NotNull FeedbackProvider provider, @NotNull ClassLoader classLoader) {}

    /** Sorted by namespace, so that a search through every plugin always gives the same result. */
    private final @NotNull Map<String, Messages> messages = new ConcurrentSkipListMap<>();

    public static @NotNull FeedbackResourceManager instance() {
        return INSTANCE;
    }

    /**
     * Registers the messages of a plugin, replacing the ones it had.
     *
     * @param plugin the plugin that provides the feedback
     * @param node the node with the messages
     */
    public @NotNull FeedbackResourceManager registerProvider(
            final @NotNull WinterPlugin plugin, final @NotNull ConfigurationNode node) {
        messages.put(
                plugin.namespace(),
                new Messages(
                        new FeedbackNodeProvider(node), plugin.getBootClass().getClassLoader()));
        return this;
    }

    /**
     * Unregisters the messages of a plugin.
     *
     * @param plugin the plugin that provides the feedback
     */
    public @NotNull FeedbackResourceManager unregisterProvider(final @NotNull WinterPlugin plugin) {
        messages.remove(plugin.namespace());
        return this;
    }

    /**
     * Gets a feedback of one plugin.
     *
     * @param plugin the plugin that owns the message
     * @param key the key of the feedback
     * @return the feedback, or the key as a chat message if the plugin does not have it
     */
    public @NotNull Feedback getFeedback(final @NotNull WinterPlugin plugin, final @NotNull String key) {
        final var owned = messages.get(plugin.namespace());
        final var feedback = owned == null ? null : find(owned, key);
        return feedback == null ? Feedback.plain(key) : feedback;
    }

    /**
     * Gets a feedback of the calling plugin. If it does not have the key, looks at the plugins that called it, and then
     * at the rest by name.
     *
     * @param key the key of the feedback
     * @return the feedback, or the key as a chat message if no plugin has it
     */
    @NotNull
    public Feedback getFeedback(final @NotNull String key) {
        final var own = CALLERS.walk(frames -> frames.map(
                        frame -> frame.getDeclaringClass().getClassLoader())
                .distinct()
                .flatMap(loader -> messages.values().stream().filter(candidate -> candidate.classLoader() == loader))
                .map(candidate -> find(candidate, key))
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null));
        if (own != null) {
            return own;
        }

        for (final var candidate : messages.values()) {
            final var feedback = find(candidate, key);
            if (feedback != null) {
                return feedback;
            }
        }
        return Feedback.plain(key);
    }

    private static @Nullable Feedback find(final @NotNull Messages messages, final @NotNull String key) {
        try {
            return messages.provider().getFeedback(key);
        } catch (final Exception e) {
            throw new RuntimeException("Failed to get feedback with key " + key, e);
        }
    }
}
