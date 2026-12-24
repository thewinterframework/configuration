package com.thewinterframework.configurate.validation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Limits a number of a configuration class. A file with a value outside the limits does not load or reload.
 *
 * <p>Both limits are allowed values. A key that is missing from the file is not checked.
 */
@Documented
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Between {
    /**
     * The lowest allowed value.
     *
     * @return the minimum, without a limit by default
     */
    double min() default Double.NEGATIVE_INFINITY;

    /**
     * The highest allowed value.
     *
     * @return the maximum, without a limit by default
     */
    double max() default Double.POSITIVE_INFINITY;
}
