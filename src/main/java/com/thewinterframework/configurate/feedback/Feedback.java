package com.thewinterframework.configurate.feedback;

import com.thewinterframework.component.ComponentJoiner;
import com.thewinterframework.configurate.feedback.resource.FeedbackResourceManager;
import com.thewinterframework.plugin.WinterPlugin;
import java.util.List;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.configurate.objectmapping.ConfigSerializable;

/** Represents a feedback type that can be sent to an {@link Audience}. */
@ConfigSerializable
public interface Feedback {

    /**
     * Sends the feedback to the specified {@link Audience}.
     *
     * @param audience the audience to send the feedback to
     * @param resolver the tag resolvers to use
     */
    void send(@NotNull Audience audience, TagResolver @NotNull ... resolver);

    /**
     * Converts the feedback to a component.
     *
     * @param resolver the tag resolvers to use
     * @return the component representation of the feedback
     * @throws IllegalStateException if the feedback cannot be converted to a component
     */
    default @NotNull Component asComponent(final TagResolver @NotNull ... resolver) throws IllegalStateException {
        return ComponentJoiner.newLine(this.asComponents(resolver));
    }

    /**
     * Converts the feedback to a list of components.
     *
     * @param resolver the tag resolvers to use
     * @return the list of component representation of the feedback
     * @throws IllegalStateException if the feedback cannot be converted to components
     */
    @NotNull
    List<Component> asComponents(TagResolver @NotNull ... resolver) throws IllegalStateException;

    /**
     * Creates a feedback that sends a component message to the audience.
     *
     * @param message the message to send
     * @return the created feedback
     */
    static @NotNull Feedback plain(final @NotNull Component message) {
        return new Feedback() {

            @Override
            public void send(final @NotNull Audience audience, final TagResolver @NotNull ... resolver) {
                audience.sendMessage(message);
            }

            @Override
            public @NotNull List<Component> asComponents(final TagResolver @NotNull ... resolver)
                    throws IllegalStateException {
                return List.of(message);
            }
        };
    }

    /**
     * Creates a feedback that sends a component message to the audience.
     *
     * @param message the message to send
     * @return the created feedback
     */
    static @NotNull Feedback plain(final @NotNull String message) {
        return plain(Component.text(message));
    }

    /**
     * Gets a feedback from the messages of a plugin.
     *
     * @param plugin the plugin that owns the message
     * @param path the path to get the feedback from
     * @return the feedback, or one that shows the path if the plugin does not have it
     */
    static @NotNull Feedback path(final @NotNull WinterPlugin plugin, final @NotNull String path) {
        return FeedbackResourceManager.instance().getFeedback(plugin, path);
    }

    /**
     * Gets a feedback from the messages of the calling plugin. If it does not have the path, looks at the plugins that
     * called it, and then at the rest by name.
     *
     * @param path the path to get the feedback from
     * @return the feedback, or one that shows the path if no plugin has it
     */
    static @NotNull Feedback path(final @NotNull String path) {
        return FeedbackResourceManager.instance().getFeedback(path);
    }
}
