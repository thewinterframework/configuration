package com.thewinterframework.configurate;

import com.google.inject.Guice;
import com.google.inject.Injector;
import com.google.inject.Module;
import com.google.inject.Stage;
import com.thewinterframework.expression.ExpressionResolver;
import com.thewinterframework.expression.JexlExpressionResolver;
import com.thewinterframework.plugin.DataFolder;
import com.thewinterframework.plugin.WinterPlugin;
import com.thewinterframework.plugin.module.PluginModuleManager;
import com.thewinterframework.plugin.platform.PlatformPluginManager;
import com.thewinterframework.scheduler.PluginScheduler;
import org.slf4j.Logger;
import org.slf4j.helpers.NOPLogger;

import java.nio.file.Path;
import java.util.ArrayList;

/** Runs a compiled plugin without a server. */
public abstract class TestWinterPlugin implements WinterPlugin {

    public Path folder;
    public String name;

    private final PluginModuleManager modules = new PluginModuleManager(this);
    private ExpressionResolver expressions = new JexlExpressionResolver();
    private Injector injector;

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
        injector = Guice.createInjector(Stage.PRODUCTION, guiceModules);
        return modules.injectModules() && modules.enableModules();
    }

    public final boolean stop() {
        return modules.disableModules();
    }

    @Override
    public Injector getInjector() {
        return injector;
    }

    @Override
    public Logger getSLF4JLogger() {
        return NOPLogger.NOP_LOGGER;
    }

    @Override
    public PluginModuleManager getModuleManager() {
        return modules;
    }

    @Override
    public ExpressionResolver getExpressionResolver() {
        return expressions;
    }

    @Override
    public void setExpressionResolver(final ExpressionResolver resolver) {
        expressions = resolver;
    }

    @Override
    public PluginScheduler getScheduler() {
        throw new UnsupportedOperationException();
    }

    @Override
    public PlatformPluginManager getPlatformManager() {
        throw new UnsupportedOperationException();
    }

    @Override
    public String namespace() {
        return name;
    }
}
