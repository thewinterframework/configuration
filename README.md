# Winter Configuration

Part of [The Winter Framework](https://github.com/thewinterframework/winter/tree/4.0.0). For Winter 3, use the [`master` branch](https://github.com/thewinterframework/configuration/tree/master).

Configuration `4.0.0` integrates Configurate `4.2.0` with Winter `4.0.0` on Java 21. Both are in development; the latest release is `3.0.0`. It provides typed YAML containers, serializers, configurable Adventure feedback, environment variable expansion, and Winter reload callbacks.

## Installation

Use the same version for compilation and annotation processing. The plugin also needs the appropriate Winter Paper or Velocity dependency and processor.

```kotlin
dependencies {
    implementation("com.thewinterframework:configuration:4.0.0")
    annotationProcessor("com.thewinterframework:configuration:4.0.0")
    implementation("org.spongepowered:configurate-yaml:4.2.0")
}

tasks.processResources {
    exclude("winter.properties")
}
```

Package or load the runtime dependencies with the plugin. Keep module-specific Winter compiler settings in `src/main/resources/winter.properties`.

## Typed configuration and reload

Annotate a public Configurate-mapped class with `@Configurate("settings")` and inject `Container<Settings>`. Call `get()` each time you need a value, so you always read the current one.

```java
@ConfigSerializable
@Configurate("settings")
public final class Settings {
    private int maxHomes = 3;

    public int maxHomes() {
        return maxHomes;
    }
}

@Component
public final class HomeService {
    private final Container<Settings> settings;

    @Inject
    public HomeService(final Container<Settings> settings) {
        this.settings = settings;
    }

    public boolean canCreate(final int homes) {
        return homes < settings.get().maxHomes();
    }
}
```

The processor generates a singleton provider for `settings.yml`; include its default resource in the plugin JAR. Custom serializers use `@ConfigurateSerializer`, and serializer factory classes use `@ConfigurateSerializerProvider`.

Expressions such as `@RequiresExpr("settings.enabled()")` use the file name as their variable and always read the current value. Characters that a variable cannot have become underscores: `my-settings.yml` is `my_settings`. Two classes cannot use the same file.

`ReloadServiceManager.reload()` validates every container and `lang.yml` first, and applies them only if all of them are valid. Otherwise nothing changes, the `@OnReload` methods of other components do not run, and the result is a failure that names the invalid files. Configuration reloads before other components, so their `@OnReload` methods read the new values. Register your own files with `ConfigurationReloads.register(name, container::prepareReload)`; it is cleared during disable.

`Container.update(...)` saves the values that changed, including lists and new or removed map entries, and leaves every other line of the file as it is. The new configuration becomes current only once it is saved. Keys that the user removed from the file are not restored.

A serializer registered with `@ConfigurateSerializer` or `ConfigurateSerializersRegistry` also applies to subtypes and takes precedence over the built-in ones. The configuration module unregisters its feedback provider when stopped. `ConfigurateModule` runs synchronously on the lifecycle thread and depends on Winter's `ComponentModule`.

Use `Feedback.path("feature.message").send(audience, resolvers)` for configured feedback. It reads the `lang.yml` of the plugin that calls it. If that plugin does not have the message, it looks at the plugins that called it, and then at the rest by name. Use `Feedback.path(plugin, "feature.message")` to read only one plugin, for example from a task that runs shared code. `Feedback.asComponent` and `asComponents` render it for other text destinations.

String values support `${VARIABLE}`, `${VARIABLE:-default}`, and escaped `$${VARIABLE}` references. Expansion occurs during load and reload without parsing substituted values as YAML. Missing variables without a fallback fail the load. Saving preserves the original references unless the corresponding value is explicitly changed.

## Validation

A file with an invalid value does not load, and a reload or `Container.update` with one changes nothing. The error names the key. Annotate the fields of the configuration class:

```java
@ConfigSerializable
@Configurate("settings")
public final class Settings {
    @Between(min = 1, max = 50)
    private int maxHomes = 3;

    @Required
    private String world;

    @Matches(value = "[a-z_]+", failureMessage = "%s is not a valid name")
    private String defaultHome = "home";

    private int minPlayers = 1;
    private int maxPlayers = 10;

    @PostProcess
    private void checkPlayers() throws SerializationException {
        if (minPlayers > maxPlayers) {
            throw new SerializationException("min-players is higher than max-players");
        }
    }
}
```

`@Between` is part of this addon and checks numbers, including those of nested classes and records. `@Required`, `@Matches`, and `@PostProcess` come from Configurate. Loading stops at the first problem in each file. Keys that are missing from the file keep their default value, which is not checked against `@Between`.

## Migration from 3.x

- Upgrade Winter and its annotation processor to `4.0.0`; Configuration `4.0.0` does not work with Winter 3.
- A reload with an invalid file now fails as a whole. It used to succeed while keeping the old values of that file. Check `ReloadServiceManager.reload().result()` in your reload command.
- `Feedback.path` no longer returns the message of another plugin when the calling plugin has its own.
- Two `@Configurate` classes for one file are now a compile error. Winter used to ignore one of them.
- Rebuild plugins so that their expressions follow reloads.
- `Container.update` returns `false` when the result would not load again, instead of saving it.

## Migration from 2.x

- Upgrade both Winter and its annotation processor to `3.0.0`, and Configuration to `3.0.0`.
- Replace removed `Feedback.sendFeedback(...)` calls with `Feedback.send(...)`.
- Custom processors use `WinterProcessorExtension` with annotation names and `process`/round callbacks. Configuration no longer implements or registers the deprecated `WinterAnnotationProcessor` adapter or subclasses its class-wire processor.
- Continue using `Container<T>`, `@Configurate`, serializer annotations, and `ReloadServiceManager`; generated bindings now use the unified component reload path.

## Build

Run `./gradlew spotlessApply build` with JDK 21 (`gradlew.bat` on Windows). The build fails if code is not formatted with Palantir Java Format. While Winter 4 is unpublished, add `--include-build ../winter` to use a sibling checkout of its `4.0.0` branch. Shared build settings live in `build-logic`, and versions in `gradle/libs.versions.toml`. Tests cover environment expansion, saving, validation, feedback, and compiled plugins that start, reload and stop.
