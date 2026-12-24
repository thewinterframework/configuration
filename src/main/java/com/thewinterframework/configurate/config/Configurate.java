package com.thewinterframework.configurate.config;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** An annotation that specifies the path to the configuration file. */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface Configurate {
    /**
     * The file in the plugin's data folder, with or without {@code .yml}. Expressions use the same name, with an
     * underscore in place of each character that a variable cannot have.
     *
     * @return the file
     */
    String value();
}
