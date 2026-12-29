package tn.iit.stages.web.api;

import org.springframework.boot.jackson.JacksonComponent;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.deser.jdk.StringDeserializer;

/**
 * Cleans the text of the JSON bodies like the page forms: no spaces around it, and an
 * empty text becomes null.
 */
@JacksonComponent
class TextDeserializer extends StringDeserializer {

	@Override
	public String deserialize(JsonParser parser, DeserializationContext context) {
		String text = super.deserialize(parser, context);
		return text == null || text.isBlank() ? null : text.strip();
	}

}
