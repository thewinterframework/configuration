package com.thewinterframework.configurate;

import io.leangen.geantyref.TypeToken;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.ConfigurationOptions;
import org.spongepowered.configurate.yaml.NodeStyle;
import org.spongepowered.configurate.yaml.YamlConfigurationLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.UnaryOperator;

/**
 * A container for a configuration file.
 *
 * <p>String values support {@code ${VARIABLE}} environment references and
 * {@code ${VARIABLE:-default}} fallbacks for missing or empty variables.
 * Use {@code $${VARIABLE}} for a literal reference. Resolution happens before
 * deserialization on load and reload, including nested maps and lists.
 * Missing variables without a fallback fail the load. Values are resolved
 * once and are never parsed as YAML.</p>
 *
 * <p>The backing node retains the original references. Saving or updating
 * unrelated fields preserves them; explicitly changing a referenced field
 * through {@link #update(UnaryOperator)} replaces its reference.</p>
 *
 * @param <C> the type of the configuration object
 */
public final class Container<C> {
	private final AtomicReference<C> config;
	private final YamlConfigurationLoader loader;
	private final ConfigurationNode node;
	private final Class<C> clazz;
	private final TypeToken<C> typeToken;
	private final Logger logger;
	private final Path configPath;

	private Container(
			final C config,
			final Class<C> clazz,
			final TypeToken<C> typeToken,
			final YamlConfigurationLoader loader,
			final ConfigurationNode node,
			final Logger logger,
			final Path configPath
	) {
		this.config = new AtomicReference<>(config);
		this.loader = loader;
		this.clazz = clazz;
		this.typeToken = typeToken;
		this.node = node;
		this.logger = logger;
		this.configPath = configPath;
	}

	/**
	 * Reloads the configuration file.
	 * @return {@code true} if the reload was successful, {@code false} otherwise
	 */
	public boolean reload() {
		try {
			prepareReload().run();
			return true;
		} catch (final Exception exception) {
			// prepareReload has already logged the failure.
			return false;
		}
	}

	/**
	 * Reads and validates the configuration file without changing the current configuration. Use it to reload several
	 * files together, applying them only once all of them are valid.
	 * @return the action that makes the new configuration current
	 * @throws Exception if the file cannot be read or is not valid; the failure is logged
	 */
	public @NotNull Runnable prepareReload() throws Exception {
		try {
			final ConfigurationNode reloadedNode = loader.load();
			final C newConfig = deserialize(reloadedNode, typeToken);
			return () -> {
				synchronized (this) {
					node.from(reloadedNode);
					config.set(newConfig);
				}
			};
		} catch (final Exception exception) {
			logger.error("Could not reload {}", configPath.getFileName(), exception);
			throw exception;
		}
	}

	/** Gets the configuration object. */
	public @NotNull C get() {
		return this.config.get();
	}

	/**
	 * Gets the configuration node, retaining environment references for saving.
	 * @return the configuration node
	 */
	public ConfigurationNode getNode() {
		return this.node;
	}

	/**
	 * Updates the configuration object using the provided updater function and saves the values that changed.
	 * The new configuration becomes current only once it has been saved.
	 * @param updater the function to apply to the current config
	 * @return {@code true} if the update and save were successful, {@code false} otherwise
	 */
	public synchronized boolean update(final UnaryOperator<C> updater) {
		try {
			final var previousNode = node.copy();
			previousNode.set(typeToken, config.get());
			final C newConfig = Objects.requireNonNull(updater.apply(config.get()), "The updater returned null");
			final var updatedNode = node.copy();
			updatedNode.set(typeToken, newConfig);
			EnvironmentVariables.preserveExpressions(node, previousNode, updatedNode);
			write(updatedNode, previousNode);
			config.set(newConfig);
			return true;
		} catch (final Exception exception) {
			logger.error("Could not update {} configuration", clazz.getSimpleName(), exception);
			return false;
		}
	}

	/**
	 * Saves the values of the configuration node to the file, keeping its comments, custom keys and formatting.
	 * @return {@code true} if the save was successful, {@code false} otherwise
	 */
	public synchronized boolean save() {
		try {
			write(node, null);
			return true;
		} catch (final IOException exception) {
			logger.error("Could not save {} configuration file", clazz.getSimpleName(), exception);
			return false;
		}
	}

	private void write(final ConfigurationNode target, final @Nullable ConfigurationNode previous) throws IOException {
		if (Files.exists(configPath)) {
			YamlCommentWriter.write(configPath, loader.load(), target, previous);
		} else {
			loader.save(target);
		}
		node.from(loader.load());
	}

	/**
	 * Loads a configuration file.
	 * @param logger the logger
	 * @param path the path to the configuration file
	 * @param clazz the class of the configuration object
	 * @param file the name of the configuration file
	 * @param options the configuration options
	 * @return the container
	 * @param <C> the type of the configuration object
	 * @throws IOException if an I/O error occurs
	 */
	public static <C> Container<C> load(
			final Logger logger,
			final Path path,
			final Class<C> clazz,
			final String file,
			final UnaryOperator<ConfigurationOptions> options
	) throws IOException {
		return open(logger, path, clazz, file, clazz, options);
	}

	/**
	 * Loads a configuration node.
	 * Environment references in string values are resolved in the returned node.
	 * @param logger the logger
	 * @param path the path to the configuration file
	 * @param file the name of the configuration file
	 * @param options the configuration options
	 * @return the configuration node
	 * @throws IOException if an I/O error occurs
	 */
	public static ConfigurationNode loadNode(
			final Class<?> clazz,
			final Logger logger,
			final Path path,
			final String file,
			final UnaryOperator<ConfigurationOptions> options
	) throws IOException {
		try {
			return EnvironmentVariables.resolve(loader(generateFile(clazz, path, file), options).load());
		} catch (final IOException exception) {
			logger.error("Could not load configuration file {}", file, exception);
			throw exception;
		}
	}

	/**
	 * Loads a configuration file.
	 * @param logger the logger
	 * @param path the path to the configuration file
	 * @param clazz the class of the configuration object
	 * @param file the name of the configuration file
	 * @return the container
	 * @param <C> the type of the configuration object
	 * @throws IOException if an I/O error occurs
	 */
	public static <C> Container<C> load(
			final Logger logger,
			final Path path,
			final Class<C> clazz,
			final String file
	) throws IOException {
		return load(logger, path, clazz, file, opts -> opts.shouldCopyDefaults(false));
	}

	/**
	 * Loads a configuration file.
	 * @param logger the logger
	 * @param path the path to the configuration file
	 * @param clazz the class of the configuration object
	 * @param file the name of the configuration file
	 * @param clazzLoader the class loader
	 * @return the container
	 * @param <C> the type of the configuration object
     */
	public static <C> Container<C> load(
			final Logger logger,
			final Path path,
			final Class<C> clazz,
			final String file,
			final Class<?> clazzLoader
	) throws IOException {
		return open(logger, path, clazz, file, clazzLoader, UnaryOperator.identity());
	}

	private static <C> Container<C> open(
			final Logger logger,
			final Path path,
			final Class<C> clazz,
			final String file,
			final Class<?> resourceClass,
			final UnaryOperator<ConfigurationOptions> options
	) throws IOException {
		try {
			final var typeToken = TypeToken.get(clazz);
			final var configPath = generateFile(resourceClass, path, file);
			final var loader = loader(configPath, options);
			final var node = loader.load();
			return new Container<>(deserialize(node, typeToken), clazz, typeToken, loader, node, logger, configPath);
		} catch (final IOException exception) {
			logger.error("Could not load {} configuration file", clazz.getSimpleName(), exception);
			throw exception;
		}
	}

	private static <C> C deserialize(final ConfigurationNode node, final TypeToken<C> typeToken) throws IOException {
		final C value = EnvironmentVariables.resolve(node).get(typeToken);
		if (value == null) {
			throw new IOException("The file has no value for " + typeToken.getType().getTypeName());
		}
		return value;
	}

	private static YamlConfigurationLoader loader(
			final Path configPath,
			final UnaryOperator<ConfigurationOptions> options
	) {
		return YamlConfigurationLoader.builder()
				.defaultOptions(options)
				.nodeStyle(NodeStyle.BLOCK)
				.path(configPath)
				.build();
	}

	private static Path generateFile(final Class<?> clazz, final Path folder, final String file) throws IOException {
		final var name = file.endsWith(".yml") ? file : file + ".yml";
		final var path = folder.resolve(name);
		if (Files.exists(path)) {
			return path;
		}

		Files.createDirectories(path.getParent());
		try (final var resource = clazz.getClassLoader().getResourceAsStream(name)) {
			if (resource == null) {
				throw new IOException("Could not find resource " + name);
			}
			Files.copy(resource, path);
			return path;
		}
	}
}
