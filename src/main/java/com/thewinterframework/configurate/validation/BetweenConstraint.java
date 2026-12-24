package com.thewinterframework.configurate.validation;

import java.lang.reflect.Type;
import java.math.BigDecimal;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.configurate.objectmapping.meta.Constraint;
import org.spongepowered.configurate.serialize.SerializationException;

/** Checks {@link Between}. */
@ApiStatus.Internal
public final class BetweenConstraint implements Constraint<Number> {
    private final @NotNull Between limits;

    private BetweenConstraint(final @NotNull Between limits) {
        this.limits = limits;
    }

    /**
     * Creates the constraint of a field.
     *
     * @param limits the annotation
     * @param type the field type
     * @return the constraint
     */
    public static @NotNull Constraint<Number> create(final @NotNull Between limits, final @NotNull Type type) {
        return new BetweenConstraint(limits);
    }

    @Override
    public void validate(final @Nullable Number value) throws SerializationException {
        if (value == null) {
            return;
        }
        final var number = value.doubleValue();
        // Written so that NaN, which is not lower or higher than anything, is rejected.
        if (!(number >= limits.min() && number <= limits.max())) {
            throw new SerializationException("must be " + describeLimits() + ", but is " + value);
        }
    }

    private @NotNull String describeLimits() {
        if (Double.isInfinite(limits.max())) {
            return "at least " + format(limits.min());
        }
        if (Double.isInfinite(limits.min())) {
            return "at most " + format(limits.max());
        }
        return "between " + format(limits.min()) + " and " + format(limits.max());
    }

    private static @NotNull String format(final double limit) {
        return Double.isInfinite(limit)
                ? String.valueOf(limit)
                : BigDecimal.valueOf(limit).stripTrailingZeros().toPlainString();
    }
}
