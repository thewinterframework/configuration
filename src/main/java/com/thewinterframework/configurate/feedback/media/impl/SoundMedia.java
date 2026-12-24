package com.thewinterframework.configurate.feedback.media.impl;

import com.thewinterframework.configurate.feedback.media.FeedbackMedia;
import com.thewinterframework.configurate.feedback.media.MediaType;
import java.lang.reflect.Type;
import java.util.Locale;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.sound.Sound.Emitter;
import net.kyori.adventure.sound.Sound.Source;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.serialize.SerializationException;
import org.spongepowered.configurate.serialize.TypeSerializer;

public record SoundMedia(@NotNull Sound sound) implements FeedbackMedia {
    @Override
    public void sendMedia(final @NotNull Audience audience, final TagResolver @NotNull ... resolvers) {
        audience.playSound(sound, Emitter.self());
    }

    @Override
    public @NotNull MediaType type() {
        return MediaType.SOUND;
    }

    public static class SoundMediaSerializer implements TypeSerializer<FeedbackMedia> {
        @Override
        @SuppressWarnings("all")
        public @NotNull FeedbackMedia deserialize(@NotNull Type type, @NotNull ConfigurationNode node)
                throws SerializationException {
            ;
            return new SoundMedia(Sound.sound(
                    Key.key(MediaValues.required(node, "name")),
                    Source.valueOf(node.node("source")
                            .getString(Source.MASTER.toString())
                            .toUpperCase(Locale.ROOT)),
                    node.node("volume").getFloat(1.0f),
                    node.node("pitch").getFloat(1.0f)));
        }

        @Override
        public void serialize(
                final @NotNull Type type, @Nullable final FeedbackMedia obj, final @NotNull ConfigurationNode node)
                throws SerializationException {
            if (!(obj instanceof SoundMedia(Sound sound1))) {
                throw new SerializationException("Invalid media type");
            }

            node.node("type").set(MediaType.SOUND.name().toLowerCase(Locale.ROOT));
            node.node("name").set(sound1.name().asString());
            node.node("source").set(sound1.source().name().toLowerCase(Locale.ROOT));
            node.node("volume").set(sound1.volume());
            node.node("pitch").set(sound1.pitch());
        }
    }
}
