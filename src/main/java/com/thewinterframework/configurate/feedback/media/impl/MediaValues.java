package com.thewinterframework.configurate.feedback.media.impl;

import org.jetbrains.annotations.NotNull;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.serialize.SerializationException;

/** Reads the values of a media with errors that name the path. */
final class MediaValues {

    private MediaValues() {
    }

    static @NotNull String required(final @NotNull ConfigurationNode node, final @NotNull String key)
            throws SerializationException {
        final var value = node.node(key).getString();
        if (value == null) {
            throw new SerializationException(node, String.class, "Missing \"" + key + "\"");
        }
        return value;
    }
}
