package com.thewinterframework.configurate.feedback.media.impl;

import com.thewinterframework.component.ComponentUtils;
import com.thewinterframework.configurate.feedback.media.FeedbackMedia;
import com.thewinterframework.configurate.feedback.media.MediaType;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.serialize.SerializationException;
import org.spongepowered.configurate.serialize.TypeSerializer;

import java.lang.reflect.Type;
import java.util.Locale;

public record ActionBarMedia(String message) implements FeedbackMedia {

    @Override
    public void sendMedia(final Audience audience, final TagResolver... resolvers) {
        audience.sendActionBar(ComponentUtils.miniMessage(message, resolvers));
    }

    @Override
    public MediaType type() {
        return MediaType.ACTIONBAR;
    }

    public static class ActionBarMediaSerializer implements TypeSerializer<FeedbackMedia> {
        @Override
        public FeedbackMedia deserialize(final Type type, final ConfigurationNode node) throws SerializationException {
            return new ActionBarMedia(MediaValues.required(node, "message"));
        }

        @Override
        public void serialize(final Type type, @Nullable final FeedbackMedia obj, final ConfigurationNode node) throws SerializationException {
            if (!(obj instanceof ActionBarMedia(final String message1))) {
                throw new SerializationException("Invalid media type");
            }

            node.node("type").set(MediaType.ACTIONBAR.name().toLowerCase(Locale.ROOT));
            node.node("message").set(message1);
        }
    }

}
