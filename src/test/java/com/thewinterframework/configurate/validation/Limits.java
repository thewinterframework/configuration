package com.thewinterframework.configurate.validation;

import com.thewinterframework.configurate.config.Configurate;
import java.util.Map;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.configurate.objectmapping.ConfigSerializable;
import org.spongepowered.configurate.objectmapping.meta.PostProcess;
import org.spongepowered.configurate.serialize.SerializationException;

@Configurate("limits")
@ConfigSerializable
public final class Limits {
    @Between(min = 1, max = 50)
    private int maxHomes = 3;

    @Between(min = 0.5)
    private double multiplier = 1;

    private int minPlayers;
    private int maxPlayers = 10;
    private @NotNull Map<String, Tier> tiers = Map.of();

    public int maxHomes() {
        return maxHomes;
    }

    public @NotNull Limits withMaxHomes(final int homes) {
        final var copy = new Limits();
        copy.maxHomes = homes;
        copy.multiplier = multiplier;
        copy.minPlayers = minPlayers;
        copy.maxPlayers = maxPlayers;
        copy.tiers = tiers;
        return copy;
    }

    @PostProcess
    private void checkPlayers() throws SerializationException {
        if (minPlayers > maxPlayers) {
            throw new SerializationException("min-players is higher than max-players");
        }
    }

    @ConfigSerializable
    public record Tier(@Between(max = 5) int homes) {}
}
