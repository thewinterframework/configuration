package com.thewinterframework.configurate.serializer;

import com.thewinterframework.configurate.feedback.Feedback;
import com.thewinterframework.configurate.feedback.media.FeedbackMedia;
import com.thewinterframework.configurate.feedback.serializer.FeedbackMediaSpongeSerializer;
import com.thewinterframework.configurate.feedback.serializer.FeedbackSpongeSerializer;
import com.thewinterframework.configurate.serializer.common.ComponentSerializer;
import io.leangen.geantyref.TypeToken;
import java.lang.reflect.Type;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.SequencedMap;
import java.util.Set;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.configurate.serialize.TypeSerializer;
import org.spongepowered.configurate.serialize.TypeSerializerCollection;

/** A registry for {@link TypeSerializer}s. */
public class ConfigurateSerializersRegistry {

    private final @NotNull SequencedMap<Type, TypeSerializer<?>> serializers = new LinkedHashMap<>();
    private final @NotNull Set<TypeSerializerCollection> collections = new LinkedHashSet<>();

    public ConfigurateSerializersRegistry() {
        serializers.put(Feedback.class, new FeedbackSpongeSerializer());
        serializers.put(FeedbackMedia.class, new FeedbackMediaSpongeSerializer());
        serializers.put(Component.class, new ComponentSerializer());
    }

    /**
     * Registers a {@link TypeSerializer} for a type and its subtypes. The latest one that matches a type is used, so it
     * can replace a built-in serializer.
     *
     * @param clazz the class or generic type to register
     * @param serializer the serializer to register
     */
    public void registerSerializer(final @NotNull Type clazz, final @NotNull TypeSerializer<?> serializer) {
        serializers.remove(clazz);
        serializers.put(clazz, serializer);
    }

    /**
     * Registers a {@link TypeSerializerCollection} with all serializers.
     *
     * @param collection the collection to register
     */
    public void registerCollection(final @NotNull TypeSerializerCollection collection) {
        this.collections.add(collection);
    }

    /**
     * Gets the {@link TypeSerializerCollection} containing all registered serializers.
     *
     * @return the collection of serializers
     */
    @SuppressWarnings("unchecked")
    public @NotNull TypeSerializerCollection getSerializers() {
        final var collection = TypeSerializerCollection.defaults().childBuilder();
        for (final var entry : serializers.reversed().entrySet()) {
            collection.register(
                    (TypeToken<Object>) TypeToken.get(entry.getKey()), (TypeSerializer<Object>) entry.getValue());
        }
        for (final var child : collections) {
            collection.registerAll(child);
        }
        return collection.build();
    }
}
