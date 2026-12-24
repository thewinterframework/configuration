package com.thewinterframework.configurate.serializer.processor;

import com.thewinterframework.processor.WinterProcessor;
import com.thewinterframework.processor.context.ProcessorContext;
import com.thewinterframework.processor.extension.WinterProcessorExtension;
import java.lang.annotation.Annotation;
import java.util.Set;
import java.util.TreeSet;
import javax.lang.model.element.Element;
import javax.lang.model.element.TypeElement;
import org.jetbrains.annotations.NotNull;

/** Collects deterministic serializer wires using Winter's processor SPI. */
public abstract class SerializerWireProcessor implements WinterProcessorExtension {
    private final @NotNull Set<String> classes = new TreeSet<>();

    protected abstract @NotNull Class<? extends Annotation> wiredAnnotation();

    @Override
    public final @NotNull Set<String> supportedAnnotationNames() {
        return Set.of(wiredAnnotation().getCanonicalName());
    }

    protected boolean filter(
            final @NotNull TypeElement annotation,
            final @NotNull Element element,
            final @NotNull ProcessorContext context) {
        return true;
    }

    @Override
    public final void process(
            final @NotNull TypeElement annotation,
            final @NotNull Set<? extends Element> elements,
            final @NotNull ProcessorContext context) {
        elements.stream()
                .filter(element -> element.getKind().isClass())
                .filter(element -> filter(annotation, element, context))
                .map(element -> ((TypeElement) element).getQualifiedName() + ".class")
                .forEach(classes::add);
    }

    @Override
    public final void onProcessingFinished(final @NotNull ProcessorContext context) {
        WinterProcessor.writeClassWire(
                context,
                wiredAnnotation().getSimpleName() + "ListWire",
                context.getWinterModulePackageString(),
                classes);
    }
}
