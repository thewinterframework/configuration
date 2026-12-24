package com.thewinterframework.configurate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.thewinterframework.configurate.feedback.Feedback;
import com.thewinterframework.service.ReloadServiceManager;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaFileObject;
import javax.tools.ToolProvider;
import net.kyori.adventure.text.TextComponent;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Compiles plugins with the real processors and runs them. */
class PluginConfigurationTest {

    private static final @NotNull String SETTINGS = config("Settings", "settings");
    private static final @NotNull String MENUS = config("Menus", "my-menus.yml");
    private static final @NotNull String READER = """
            @com.thewinterframework.component.annotation.Component
            public class AReader {
              private final com.thewinterframework.configurate.Container<Settings> settings;
              public int seen;
              @com.google.inject.Inject
              public AReader(com.thewinterframework.configurate.Container<Settings> settings) { this.settings = settings; }
              @com.thewinterframework.service.annotation.lifecycle.OnReload
              public void reload() { seen = settings.get().value; }
            }
            """;

    @TempDir
    @NotNull
    Path directory;

    private final @NotNull List<TestWinterPlugin> plugins = new ArrayList<>();
    private final @NotNull List<URLClassLoader> loaders = new ArrayList<>();

    @AfterEach
    void stopPlugins() throws Exception {
        plugins.forEach(TestWinterPlugin::stop);
        for (final var loader : loaders) {
            loader.close();
        }
    }

    @Test
    void expressionsFollowReloadsAndCanUseFilesWithDashes() throws Exception {
        final var plugin = start("shop", "Hi", SETTINGS, MENUS);
        assertEquals(1, plugin.getExpressionResolver().resolve("settings.value", Integer.class));
        assertEquals(1, plugin.getExpressionResolver().resolve("my_menus.value", Integer.class));

        write(plugin, "settings.yml", "value: 2");
        write(plugin, "my-menus.yml", "value: 3");
        assertTrue(reload(plugin).result());

        assertEquals(2, plugin.getExpressionResolver().resolve("settings.value", Integer.class));
        assertEquals(3, plugin.getExpressionResolver().resolve("my_menus.value", Integer.class));
    }

    @Test
    void componentsReloadAfterTheirConfiguration() throws Exception {
        final var plugin = start("shop", "Hi", SETTINGS, READER);
        write(plugin, "settings.yml", "value: 2");
        assertTrue(reload(plugin).result());

        final var type = plugin.getClass().getClassLoader().loadClass("test.AReader");
        assertEquals(2, type.getField("seen").getInt(plugin.getInjector().getInstance(type)));
    }

    @Test
    void anInvalidFileRejectsTheWholeReloadAndIsNamed() throws Exception {
        final var plugin = start("shop", "Hi", SETTINGS, MENUS);
        write(plugin, "settings.yml", "value: 2");
        write(plugin, "my-menus.yml", "value: not a number");
        write(plugin, "lang.yml", "greeting: [unclosed");

        final var result = reload(plugin);
        assertFalse(result.result());
        final var message = result.throwable().getCause().getMessage();
        assertTrue(message.contains("my-menus.yml") && message.contains("lang.yml"), message);
        assertFalse(message.contains("settings.yml"), message);
        assertEquals(1, plugin.getExpressionResolver().resolve("settings.value", Integer.class));
        assertEquals("Hi", greet(plugin));

        write(plugin, "my-menus.yml", "value: 3");
        write(plugin, "lang.yml", "greeting: Bye");
        assertTrue(reload(plugin).result());
        assertEquals(2, plugin.getExpressionResolver().resolve("settings.value", Integer.class));
        assertEquals("Bye", greet(plugin));
    }

    @Test
    void eachPluginReadsItsOwnMessages() throws Exception {
        final var first = start("aaa", "From aaa");
        final var second = start("zzz", "From zzz");
        write(second, "lang.yml", "greeting: From zzz\nonly: Shared");
        assertTrue(reload(second).result());

        assertEquals("From aaa", greet(first));
        assertEquals("From zzz", greet(second));
        assertEquals("From aaa", text(Feedback.path(first, "greeting")));
        assertEquals("From zzz", text(Feedback.path(second, "greeting")));
        assertEquals("Shared", text(Feedback.path("only")));
        assertEquals("only", text(Feedback.path(first, "only")));

        assertTrue(second.stop());
        assertEquals("only", text(Feedback.path("only")));
    }

    @Test
    void twoConfigurationsForOneFileFailToCompile() {
        final var failure = assertThrows(
                AssertionError.class, () -> start("shop", "Hi", SETTINGS, config("Other", "settings.yml")));

        assertTrue(failure.getMessage().contains("@Configurate files must be different"), failure.getMessage());
    }

    @Test
    void serializerFactoriesMayReturnTheInterface() throws Exception {
        final var plugin = start("shop", "Hi", """
                @com.thewinterframework.configurate.serializer.provider.ConfigurateSerializerProvider
                public class Serializers {
                  @com.thewinterframework.configurate.serializer.ConfigurateSerializer
                  org.spongepowered.configurate.serialize.TypeSerializer<StringBuilder> builder() {
                    return new org.spongepowered.configurate.serialize.TypeSerializer<>() {
                      public StringBuilder deserialize(java.lang.reflect.Type type, org.spongepowered.configurate.ConfigurationNode node) {
                        return new StringBuilder("custom");
                      }
                      public void serialize(java.lang.reflect.Type type, StringBuilder value, org.spongepowered.configurate.ConfigurationNode node) { }
                    };
                  }
                }
                """);
        final var registry = plugin.getInjector()
                .getInstance(com.thewinterframework.configurate.serializer.ConfigurateSerializersRegistry.class);

        assertNotNull(registry.getSerializers().get(StringBuilder.class));
    }

    private static com.thewinterframework.service.decorator.lifecycle.LifeCycleDecoratorHandler.@NotNull LifeCycleResult
            reload(final @NotNull TestWinterPlugin plugin) {
        return plugin.getInjector().getInstance(ReloadServiceManager.class).reload();
    }

    /** Calls Feedback.path from a class of the plugin. */
    private static @NotNull String greet(final @NotNull TestWinterPlugin plugin) throws Exception {
        return text((Feedback) plugin.getClass().getMethod("greeting").invoke(plugin));
    }

    private static @NotNull String text(final @NotNull Feedback feedback) {
        return ((TextComponent) feedback.asComponents().getFirst()).content();
    }

    private static void write(
            final @NotNull TestWinterPlugin plugin, final @NotNull String file, final @NotNull String yaml)
            throws Exception {
        Files.writeString(plugin.folder.resolve(file), yaml);
    }

    private static @NotNull String config(final @NotNull String type, final @NotNull String file) {
        return """
                @com.thewinterframework.configurate.config.Configurate("%s")
                @org.spongepowered.configurate.objectmapping.ConfigSerializable
                public class %s { public int value = 0; }
                """.formatted(file, type);
    }

    private @NotNull TestWinterPlugin start(
            final @NotNull String name, final @NotNull String greeting, final String @NotNull ... sources)
            throws Exception {
        final var root = Files.createDirectories(directory.resolve(name));
        final var output = Files.createDirectories(root.resolve("classes"));
        final var all = new ArrayList<>(Arrays.asList(sources));
        all.add("""
                @com.thewinterframework.plugin.WinterBootPlugin
                public class TestPlugin extends com.thewinterframework.configurate.TestWinterPlugin {
                  public com.thewinterframework.configurate.feedback.Feedback greeting() {
                    return com.thewinterframework.configurate.feedback.Feedback.path("greeting");
                  }
                }
                """);
        final var files = new ArrayList<Path>();
        for (final var source : all) {
            final var type = source.replaceAll("(?s).*?public class (\\w+).*", "$1");
            files.add(Files.writeString(root.resolve(type + ".java"), "package test;\n" + source));
        }

        final var classpath = System.getProperty("configuration.test.classpath");
        final var diagnostics = new DiagnosticCollector<JavaFileObject>();
        final var compiler = ToolProvider.getSystemJavaCompiler();
        try (final var manager = compiler.getStandardFileManager(diagnostics, null, null)) {
            final var compiled = compiler.getTask(
                            null,
                            manager,
                            diagnostics,
                            List.of("-classpath", classpath, "-processorpath", classpath, "-d", output.toString()),
                            null,
                            manager.getJavaFileObjectsFromPaths(files))
                    .call();
            assertTrue(compiled, () -> diagnostics.getDiagnostics().toString());
        }

        final var loader = new URLClassLoader(
                new URL[] {output.toUri().toURL()}, getClass().getClassLoader());
        loaders.add(loader);
        final var plugin = (TestWinterPlugin)
                loader.loadClass("test.TestPlugin").getDeclaredConstructor().newInstance();
        plugin.name = name;
        plugin.folder = Files.createDirectories(root.resolve("data"));
        write(plugin, "settings.yml", "value: 1");
        write(plugin, "my-menus.yml", "value: 1");
        write(plugin, "lang.yml", "greeting: " + greeting);
        plugins.add(plugin);
        assertTrue(plugin.start());
        return plugin;
    }
}
