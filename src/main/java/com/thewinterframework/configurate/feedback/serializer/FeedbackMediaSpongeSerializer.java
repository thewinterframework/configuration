package com.thewinterframework.configurate.feedback.serializer;

import com.thewinterframework.configurate.feedback.media.FeedbackMedia;
import com.thewinterframework.configurate.feedback.media.MediaType;
import com.thewinterframework.configurate.feedback.media.impl.ActionBarMedia;
import com.thewinterframework.configurate.feedback.media.impl.BossBarMedia;
import com.thewinterframework.configurate.feedback.media.impl.ChatMedia;
import com.thewinterframework.configurate.feedback.media.impl.SoundMedia;
import com.thewinterframework.configurate.feedback.media.impl.TitleMedia;
import com.thewinterframework.configurate.serializer.ConfigurateSerializer;
import java.lang.reflect.Type;
import java.util.List;
import java.util.Map;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.serialize.SerializationException;
import org.spongepowered.configurate.serialize.TypeSerializer;

@ConfigurateSerializer
public class FeedbackMediaSpongeSerializer implements TypeSerializer<FeedbackMedia> {

    private static final @NotNull Map<MediaType, TypeSerializer<FeedbackMedia>> CHILD_SERIALIZERS = Map.of(
            MediaType.CHAT, new ChatMedia.ChatMediaSerializer(),
            MediaType.BOSSBAR, new BossBarMedia.BossBarMediaSerializer(),
            MediaType.ACTIONBAR, new ActionBarMedia.ActionBarMediaSerializer(),
            MediaType.TITLE, new TitleMedia.TitleMediaSerializer(),
            MediaType.SOUND, new SoundMedia.SoundMediaSerializer());

    @Override
    public @NotNull FeedbackMedia deserialize(final @NotNull Type type, final @NotNull ConfigurationNode node)
            throws SerializationException {
        final var typeNode = node.node("type");
        if (typeNode.empty() || typeNode.virtual()) {
            if (node.isList()) {
                return new ChatMedia(node.getList(String.class));
            }

            return new ChatMedia(node.getString(node.path().toString()));
        }

        final var typeName = typeNode.getString(MediaType.CHAT.toString());
        for (final var mediaType : MediaType.values()) {
            if (mediaType.name().equalsIgnoreCase(typeName)) {
                return CHILD_SERIALIZERS.get(mediaType).deserialize(type, node);
            }
        }
        throw new SerializationException(node, type, "Unknown media type \"" + typeName + "\"");
    }

    @Override
    public void serialize(
            final @NotNull Type type, @Nullable final FeedbackMedia obj, final @NotNull ConfigurationNode node)
            throws SerializationException {
        if (obj == null) {
            return;
        }

        final var mediaType = obj.type();
        final var parent = node.parent();
        if (obj instanceof ChatMedia(List<String> messages)
                && (parent == null || !parent.isList())) { // simple format - node: "message"
            if (messages.size() == 1) {
                node.set(messages.get(0));
                return;
            }

            node.setList(String.class, messages);
            return;
        }

        CHILD_SERIALIZERS.get(mediaType).serialize(type, obj, node);
    }
}
