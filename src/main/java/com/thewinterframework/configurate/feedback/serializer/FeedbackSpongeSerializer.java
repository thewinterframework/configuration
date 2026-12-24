package com.thewinterframework.configurate.feedback.serializer;

import com.thewinterframework.configurate.feedback.Feedback;
import com.thewinterframework.configurate.feedback.FeedbackImpl;
import com.thewinterframework.configurate.feedback.FeedbackMediaContainer;
import com.thewinterframework.configurate.feedback.media.FeedbackMedia;
import com.thewinterframework.configurate.serializer.ConfigurateSerializer;
import java.lang.reflect.Type;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.serialize.SerializationException;
import org.spongepowered.configurate.serialize.TypeSerializer;

@ConfigurateSerializer
public class FeedbackSpongeSerializer implements TypeSerializer<Feedback> {

    @Override
    public @NotNull Feedback deserialize(final @NotNull Type type, final @NotNull ConfigurationNode node)
            throws SerializationException {
        return new FeedbackImpl(node.getList(FeedbackMedia.class));
    }

    @Override
    public void serialize(final @NotNull Type type, final @Nullable Feedback obj, final @NotNull ConfigurationNode node)
            throws SerializationException {
        if (obj instanceof final FeedbackMediaContainer container) {
            node.setList(FeedbackMedia.class, container.medias());
        } else {
            throw new SerializationException("Invalid feedback type");
        }
    }
}
