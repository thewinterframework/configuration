package com.thewinterframework.configurate.feedback.media.impl;

import com.thewinterframework.component.ComponentUtils;
import com.thewinterframework.configurate.feedback.media.FeedbackMedia;
import com.thewinterframework.configurate.feedback.media.MediaType;
import java.lang.reflect.Type;
import java.util.Locale;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.serialize.SerializationException;
import org.spongepowered.configurate.serialize.TypeSerializer;

public record ActionBarMedia(@NotNull String message) implements FeedbackMedia {

    @Override
    public void sendMedia(final @NotNull Audience audience, final TagResolver @NotNull ... resolvers) {
        audience.sendActionBar(ComponentUtils.miniMessage(message, resolvers));
    }

    @Override
    public @NotNull MediaType type() {
        return MediaType.ACTIONBAR;
    }

    public static class ActionBarMediaSerializer implements TypeSerializer<FeedbackMedia> {
        @Override
        public @NotNull FeedbackMedia deserialize(final @NotNull Type type, final @NotNull ConfigurationNode node)
                throws SerializationException {
            return new ActionBarMedia(MediaValues.required(node, "message"));
        }

        @Override
        public void serialize(
                final @NotNull Type type, @Nullable final FeedbackMedia obj, final @NotNull ConfigurationNode node)
                throws SerializationException {
            if (!(obj instanceof ActionBarMedia(final String message1))) {
                throw new SerializationException("Invalid media type");
            }

            node.node("type").set(MediaType.ACTIONBAR.name().toLowerCase(Locale.ROOT));
            node.node("message").set(message1);
        }
    }
}
