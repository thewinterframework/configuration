package com.thewinterframework.configurate;

import com.thewinterframework.configurate.feedback.Feedback;
import com.thewinterframework.configurate.feedback.FeedbackImpl;
import com.thewinterframework.configurate.feedback.media.FeedbackMedia;
import com.thewinterframework.configurate.feedback.media.MediaType;
import com.thewinterframework.configurate.serializer.ConfigurateSerializersRegistry;
import org.junit.jupiter.api.Test;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.serialize.TypeSerializer;
import org.spongepowered.configurate.yaml.YamlConfigurationLoader;

import java.lang.reflect.Type;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;

class FeedbackSerializerTest {

	@Test
	void readsASingleMediaWithoutAList() throws ConfigurateException {
		assertEquals(List.of(MediaType.TITLE), types("{type: title, title: Hello}"));
		assertEquals(List.of(MediaType.CHAT), types("{message: Hello}"));
		assertEquals(List.of(MediaType.CHAT), types("Hello"));
		assertEquals(List.of(MediaType.CHAT, MediaType.ACTIONBAR), types("[Hello, {type: actionbar, message: Hi}]"));
	}

	@Test
	void doesNotDependOnTheServerLanguage() throws ConfigurateException {
		final var previous = Locale.getDefault();
		Locale.setDefault(Locale.forLanguageTag("tr"));
		try {
			assertEquals(List.of(MediaType.TITLE), types("[{type: title, title: Hello}]"));
		} finally {
			Locale.setDefault(previous);
		}
	}

	@Test
	void namesTheMissingOrUnknownValue() {
		assertTrue(assertThrows(ConfigurateException.class, () -> types("[{type: title}]"))
				.getMessage().contains("title"));
		assertTrue(assertThrows(ConfigurateException.class, () -> types("[{type: hologram}]"))
				.getMessage().contains("hologram"));
	}

	@Test
	void customSerializersWinOverBuiltInOnesAndAcceptGenericTypes() throws Exception {
		final var registry = new ConfigurateSerializersRegistry();
		final var feedback = Feedback.plain("custom");
		registry.registerSerializer(Feedback.class, constant(feedback));
		final var listType = Holder.class.getDeclaredField("names").getGenericType();
		registry.registerSerializer(listType, constant(List.of("custom")));

		final var node = node("x", registry);
		assertSame(feedback, node.get(Feedback.class));
		assertEquals(List.of("custom"), node.get(listType));
	}

	private static List<MediaType> types(final String yaml) throws ConfigurateException {
		final var feedback = (FeedbackImpl) node(yaml, new ConfigurateSerializersRegistry()).get(Feedback.class);
		assertNotNull(feedback);
		return feedback.medias().stream().map(FeedbackMedia::type).toList();
	}

	private static ConfigurationNode node(final String yaml, final ConfigurateSerializersRegistry registry)
			throws ConfigurateException {
		return YamlConfigurationLoader.builder()
				.defaultOptions(options -> options.serializers(builder -> builder.registerAll(registry.getSerializers())))
				.buildAndLoadString("value: " + yaml).node("value");
	}

	private static <T> TypeSerializer<T> constant(final T value) {
		return new TypeSerializer<>() {
			@Override
			public T deserialize(final Type type, final ConfigurationNode node) {
				return value;
			}

			@Override
			public void serialize(final Type type, final T object, final ConfigurationNode node) {
			}
		};
	}

	private static final class Holder {
		private List<String> names;
	}
}
