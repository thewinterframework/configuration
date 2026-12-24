package com.thewinterframework.configurate.feedback.media.impl;

import com.thewinterframework.component.ComponentUtils;
import com.thewinterframework.configurate.feedback.media.FeedbackMedia;
import com.thewinterframework.configurate.feedback.media.MediaType;
import java.lang.reflect.Type;
import java.time.Duration;
import java.util.Locale;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.title.Title;
import net.kyori.adventure.title.Title.Times;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.serialize.SerializationException;
import org.spongepowered.configurate.serialize.TypeSerializer;

public record TitleMedia(
        @NotNull String title,
        @Nullable String subtitle,
        @NotNull Duration fadeIn,
        @NotNull Duration stay,
        @NotNull Duration fadeOut)
        implements FeedbackMedia {

    @Override
    public void sendMedia(final @NotNull Audience audience, final TagResolver @NotNull ... resolvers) {
        final var titleComponent = ComponentUtils.miniMessage(title, resolvers);
        final var subtitleComponent =
                subtitle != null ? ComponentUtils.miniMessage(subtitle, resolvers) : Component.text("");

        final var title = Title.title(titleComponent, subtitleComponent, Times.times(fadeIn, stay, fadeOut));
        audience.showTitle(title);
    }

    @Override
    public @NotNull MediaType type() {
        return MediaType.TITLE;
    }

    public static class TitleMediaSerializer implements TypeSerializer<FeedbackMedia> {

        @Override
        public @NotNull FeedbackMedia deserialize(final @NotNull Type type, final @NotNull ConfigurationNode node)
                throws SerializationException {
            return new TitleMedia(
                    MediaValues.required(node, "title"),
                    node.node("subtitle").getString(),
                    Duration.ofSeconds(node.node("fade-in").getLong(1)),
                    Duration.ofSeconds(node.node("stay").getLong(1)),
                    Duration.ofSeconds(node.node("fade-out").getLong(1)));
        }

        @Override
        public void serialize(
                final @NotNull Type type, @Nullable final FeedbackMedia obj, final @NotNull ConfigurationNode node)
                throws SerializationException {
            if (!(obj
                    instanceof
                    TitleMedia(String title1, String subtitle1, Duration in, Duration stay1, Duration out))) {
                throw new SerializationException("Invalid media type");
            }

            node.node("type").set(MediaType.TITLE.name().toLowerCase(Locale.ROOT));
            node.node("title").set(title1);
            node.node("subtitle").set(subtitle1);
            node.node("fade-in").set(in.getSeconds());
            node.node("stay").set(stay1.getSeconds());
            node.node("fade-out").set(out.getSeconds());
        }
    }
}
