package com.thewinterframework.configurate;

import com.google.inject.Injector;
import com.google.inject.Module;
import com.google.inject.Stage;
import com.thewinterframework.component.ComponentInjector;
import com.thewinterframework.expression.ExpressionResolver;
import com.thewinterframework.expression.JexlExpressionResolver;
import com.thewinterframework.plugin.DataFolder;
import com.thewinterframework.plugin.WinterPlugin;
import com.thewinterframework.plugin.module.PluginModuleManager;
import com.thewinterframework.plugin.platform.PlatformPluginManager;
import com.thewinterframework.scheduler.PluginScheduler;
import java.nio.file.Path;
import java.util.ArrayList;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.helpers.NOPLogger;

/** Runs a compiled plugin without a server. */
public abstract class TestWinterPlugin implements WinterPlugin {

    public @NotNull Path folder;
    public @NotNull String name;

    private final @NotNull PluginModuleManager modules = new PluginModuleManager(this);
    private @NotNull ExpressionResolver expressions = new JexlExpressionResolver();
    private @Nullable Injector injector;

    public final boolean start() {
        if (!modules.scanModules() || !modules.loadModules()) {
            return false;
        }
        final var guiceModules = new ArrayList<Module>();
        guiceModules.add(binder -> {
            binder.bind(WinterPlugin.class).toInstance(this);
            binder.bind(Logger.class).toInstance(getSLF4JLogger());
            binder.bind(Path.class).annotatedWith(DataFolder.class).toInstance(folder);
        });
        guiceModules.addAll(modules.asGuiceModules());
        injector = ComponentInjector.create(this, Stage.PRODUCTION, guiceModules);
        return modules.injectModules() && modules.enableModules();
    }

    public final boolean stop() {
        return modules.disableModules();
    }

    @Override
    public @Nullable Injector getInjector() {
        return injector;
    }

    @Override
    public @NotNull Logger getSLF4JLogger() {
        return NOPLogger.NOP_LOGGER;
    }

    @Override
    public @NotNull PluginModuleManager getModuleManager() {
        return modules;
    }

    @Override
    public @NotNull ExpressionResolver getExpressionResolver() {
        return expressions;
    }

    @Override
    public void setExpressionResolver(final @NotNull ExpressionResolver resolver) {
        expressions = resolver;
    }

    @Override
    public @NotNull PluginScheduler getScheduler() {
        throw new UnsupportedOperationException();
    }

    @Override
    public @NotNull PlatformPluginManager getPlatformManager() {
        throw new UnsupportedOperationException();
    }

    @Override
    public @NotNull String namespace() {
        return name;
    }
}
