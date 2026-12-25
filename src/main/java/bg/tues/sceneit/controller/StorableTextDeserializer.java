package bg.tues.sceneit.controller;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.deser.std.StdScalarDeserializer;
import com.fasterxml.jackson.databind.deser.std.StringDeserializer;
import org.springframework.boot.jackson.JsonComponent;

import java.io.IOException;

/**
 * Rejects request text with a zero character. JSON allows it but PostgreSQL cannot store it, so without this check
 * such a request would end as a server error.
 */
@JsonComponent
public class StorableTextDeserializer extends StdScalarDeserializer<String> {

    private static final char ZERO_CHARACTER = '\0';

    public StorableTextDeserializer() {
        super(String.class);
    }

    @Override
    public String deserialize(JsonParser parser, DeserializationContext context) throws IOException {
        String text = StringDeserializer.instance.deserialize(parser, context);
        if (text != null && text.indexOf(ZERO_CHARACTER) >= 0) {
            context.reportInputMismatch(this, "Text cannot contain a zero character");
        }
        return text;
    }
}
