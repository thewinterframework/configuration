package <PACKAGE_NAME>;

import com.google.inject.AbstractModule;
import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.ProvisionException;
import com.google.inject.TypeLiteral;
import com.thewinterframework.configurate.Container;
import com.thewinterframework.configurate.module.ConfigurateModule;
import com.thewinterframework.configurate.serializer.ConfigurateSerializersRegistry;
import com.thewinterframework.plugin.DataFolder;
import com.thewinterframework.plugin.WinterPlugin;
import com.thewinterframework.plugin.module.PluginModule;
import org.slf4j.Logger;

import java.nio.file.Path;
import java.util.List;

public class ConfigurationsModule extends AbstractModule implements PluginModule {

    @Override
    public List<Class<? extends PluginModule>> depends(WinterPlugin plugin) {
        return List.of(com.thewinterframework.configurate.module.ConfigurateModule.class);
    }

    @Override
    protected void configure() {
        <EACH_BINDING>bind(new TypeLiteral<Container<<CONFIG_OBJECT>>>() {}).toProvider(<PROVIDER>.class).asEagerSingleton();
        </EACH_BINDING>
    }
    <EACH_PROVIDER_CLASS>
    private static class <PROVIDER> implements Provider<Container<<CONFIG_OBJECT>>> {

        private final WinterPlugin plugin;
        private final Logger logger;
        private final Path dataFolder;
        private final ConfigurateSerializersRegistry registry;
        private final com.thewinterframework.configurate.module.ConfigurationReloads reloads;

        @Inject
        public <PROVIDER>(WinterPlugin plugin, Logger logger, @DataFolder Path dataFolder, ConfigurateSerializersRegistry registry, com.thewinterframework.configurate.module.ConfigurationReloads reloads) {
            this.plugin = plugin;
            this.logger = logger;
            this.dataFolder = dataFolder;
            this.registry = registry;
            this.reloads = reloads;
        }

        @Override
        public Container<<CONFIG_OBJECT>> get() {
            try {
                final var container = Container.load(
                        logger,
                        dataFolder,
                        <CONFIG_OBJECT>.class, <FILE>,
                        options -> options.serializers(builder -> builder.registerAll(registry.getSerializers()))
                );

                reloads.register(<FILE>, container::prepareReload);
                plugin.getExpressionResolver().addContextSupplier("<EXPRESSION_NAME>", container::get);
                return container;
            } catch (Exception e) {
                throw new ProvisionException("Error while loading " + <FILE>, e);
            }
        }
    }
    </EACH_PROVIDER_CLASS>
}
