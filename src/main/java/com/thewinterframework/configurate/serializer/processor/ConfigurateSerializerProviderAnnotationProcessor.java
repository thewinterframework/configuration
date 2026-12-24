package com.thewinterframework.configurate.serializer.processor;

import com.google.auto.service.AutoService;
import com.thewinterframework.configurate.serializer.ConfigurateSerializer;
import com.thewinterframework.configurate.serializer.provider.ConfigurateSerializerProvider;
import com.thewinterframework.processor.extension.WinterProcessorExtension;
import java.lang.annotation.Annotation;
import org.jetbrains.annotations.NotNull;

/** An annotation processor that registry all serializers from methods annotated with {@link ConfigurateSerializer}. */
@AutoService(WinterProcessorExtension.class)
public class ConfigurateSerializerProviderAnnotationProcessor extends SerializerWireProcessor {
    @Override
    protected @NotNull Class<? extends Annotation> wiredAnnotation() {
        return ConfigurateSerializerProvider.class;
    }
}
