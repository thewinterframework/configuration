package com.thewinterframework.configurate.module;

import com.google.inject.Binder;
import com.google.inject.Key;
import com.google.inject.Scopes;
import com.thewinterframework.component.ComponentModule;
import com.thewinterframework.component.annotation.SyncLoading;
import com.thewinterframework.configurate.Container;
import com.thewinterframework.configurate.feedback.resource.FeedbackResourceManager;
import com.thewinterframework.configurate.serializer.ConfigurateSerializer;
import com.thewinterframework.configurate.serializer.ConfigurateSerializersRegistry;
import com.thewinterframework.configurate.serializer.provider.ConfigurateSerializerProvider;
import com.thewinterframework.plugin.DataFolder;
import com.thewinterframework.plugin.WinterPlugin;
import com.thewinterframework.plugin.module.PluginModule;
import com.thewinterframework.processor.clazz.ClassWireProcessor;
import com.thewinterframework.processor.module.ProcessorModule;
import com.thewinterframework.processor.wire.ClassListWire;
import io.leangen.geantyref.GenericTypeReflector;
import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.configurate.serialize.TypeSerializer;
import org.spongepowered.configurate.serialize.TypeSerializerCollection;

/** A module that provides support for Configurate serializers using the new Wire system. */
@SyncLoading
public class ConfigurateModule implements ProcessorModule {

    private final @NotNull ConfigurateSerializersRegistry registry = new ConfigurateSerializersRegistry();

    private @NotNull String langFileName = "lang";

    @Override
    public @NotNull List<Class<? extends PluginModule>> depends(final @NotNull WinterPlugin plugin) {
        return List.of(ComponentModule.class);
    }

    @Override
    public void configure(final @NotNull Binder binder) {
        binder.bindScope(ConfigurateSerializer.class, Scopes.SINGLETON);
        binder.bindScope(ConfigurateSerializerProvider.class, Scopes.SINGLETON);
        binder.bind(ConfigurateSerializersRegistry.class).toInstance(registry);
    }

    @Override
    public boolean onLoad(final @NotNull WinterPlugin plugin) {
        final var start = System.currentTimeMillis();

        try {
            final var serializerWireClass = Class.forName(
                    ClassWireProcessor.canonicalWiredClassName(plugin, ConfigurateSerializer.class),
                    true,
                    plugin.getClass().getClassLoader());
            final var serializerWire = (ClassListWire) serializerWireClass.getConstructors()[0].newInstance();

            for (final var discoveredSerializer : serializerWire.getWiredClasses()) {
                final var instance =
                        discoveredSerializer.getDeclaredConstructor().newInstance();
                registry.registerSerializer(
                        serializedType(discoveredSerializer, discoveredSerializer.getName()),
                        (TypeSerializer<?>) instance);
            }

            final var providerWireClass = Class.forName(
                    ClassWireProcessor.canonicalWiredClassName(plugin, ConfigurateSerializerProvider.class),
                    true,
                    plugin.getClass().getClassLoader());
            final var providerWire = (ClassListWire) providerWireClass.getConstructors()[0].newInstance();

            for (final var provider : providerWire.getWiredClasses()) {
                final var instance = provider.getDeclaredConstructor().newInstance();
                for (final var method : provider.getDeclaredMethods()) {
                    if (method.isAnnotationPresent(ConfigurateSerializer.class)) {
                        method.setAccessible(true);
                        final var returnType = method.getReturnType();
                        if (TypeSerializer.class.isAssignableFrom(returnType)) {
                            final var serializer = (TypeSerializer<?>) method.invoke(instance);
                            this.registry.registerSerializer(
                                    serializedType(method.getGenericReturnType(), method.toString()), serializer);
                        } else if (TypeSerializerCollection.class.isAssignableFrom(returnType)) {
                            this.registry.registerCollection((TypeSerializerCollection) method.invoke(instance));
                        }
                    }
                }
            }
        } catch (final Exception e) {
            plugin.getSLF4JLogger().error("Failed to load Configurate components via Wire", e);
            throw new RuntimeException(e);
        }

        plugin.getSLF4JLogger().debug("Loaded Configurate serializers in {}ms", System.currentTimeMillis() - start);
        return true;
    }

    private static @NotNull Type serializedType(final @NotNull Type serializer, final @NotNull String source) {
        final var type = GenericTypeReflector.getTypeParameter(
                serializer, TypeSerializer.class.getTypeParameters()[0]);
        if (type == null) {
            throw new IllegalArgumentException(
                    "Declare the type that " + source + " serializes, as in TypeSerializer<Duration>");
        }
        return type;
    }

    @Override
    public boolean onEnable(final @NotNull WinterPlugin plugin) {
        final var path = plugin.getInjector().getInstance(Key.get(Path.class, DataFolder.class));
        final var reloads = plugin.getInjector().getInstance(ConfigurationReloads.class);

        if (existsInClassLoader(plugin, path.resolve(langFileName + ".yml"), langFileName + ".yml")) {
            final var fileName = langFileName;
            final ConfigurationReloads.Preparation load = () -> {
                final var feedbackNode = Container.loadNode(
                        plugin.getClass(),
                        plugin.getSLF4JLogger(),
                        path,
                        fileName,
                        options -> options.serializers(builder -> builder.registerAll(registry.getSerializers())));
                return () -> FeedbackResourceManager.instance().registerProvider(plugin, feedbackNode);
            };

            try {
                load.prepare().run();
            } catch (final Exception exception) {
                // loadNode has logged the cause; the plugin can run with its message keys until the file is fixed.
                plugin.getSLF4JLogger().warn("Messages are unavailable until {}.yml is fixed and reloaded", fileName);
            }
            reloads.register(fileName + ".yml", load);
        }

        return true;
    }

    @Override
    public boolean onDisable(final @NotNull WinterPlugin plugin) {
        FeedbackResourceManager.instance().unregisterProvider(plugin);
        return true;
    }

    public void setLangFileName(final @NotNull String langFileName) {
        this.langFileName = langFileName;
    }

    private boolean existsInClassLoader(
            final @NotNull WinterPlugin plugin, final @NotNull Path path, final @NotNull String name) {
        if (Files.exists(path)) {
            return true;
        }

        try (final var rsc = plugin.getClass().getClassLoader().getResourceAsStream(name)) {
            return rsc != null;
        } catch (final IOException e) {
            throw new RuntimeException("Failed to check if resource exists in class loader", e);
        }
    }

    public @NotNull ConfigurateSerializersRegistry registry() {
        return registry;
    }
}
