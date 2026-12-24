package com.thewinterframework.configurate.serializer.common;

import com.thewinterframework.component.ComponentUtils;
import java.lang.reflect.Type;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.serialize.SerializationException;
import org.spongepowered.configurate.serialize.TypeSerializer;

/** A {@link TypeSerializer} for {@link Component}s. */
public class ComponentSerializer implements TypeSerializer<Component> {
    @Override
    public @Nullable Component deserialize(@NotNull final Type type, final @NotNull ConfigurationNode node) {
        final var stringValue = node.getString();
        if (stringValue == null) {
            return null;
        }

        return ComponentUtils.miniMessage(stringValue);
    }

    @Override
    public void serialize(
            @NotNull final Type type, @Nullable final Component obj, @NotNull final ConfigurationNode node)
            throws SerializationException {
        if (obj == null) {
            node.set(null);
            return;
        }

        node.set(String.class, ComponentUtils.miniMessage(obj));
    }
}
