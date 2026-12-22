package de.clickism.clicksigns.serialization.codec;

import com.google.gson.*;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import de.clickism.clicksigns.serialization.JsonTagImpl;
import de.clickism.clicksigns.serialization.TagReader;
import de.clickism.clicksigns.serialization.TagWriter;


public interface TagCodec<T> {
    static <T> TagCodec<T> of(TagWriter.Writer<T> writer, TagReader.Reader<T> reader) {
        return new TagCodec<>() {
            @Override
            public TagWriter.Writer<T> tagWriter() {
                return writer;
            }

            @Override
            public TagReader.Reader<T> tagReader() {
                return reader;
            }
        };
    }

    TagWriter.Writer<T> tagWriter();

    TagReader.Reader<T> tagReader();

    default TypeAdapter<T> asTypeAdapter() {
        return new TypeAdapter<>() {
            @Override
            public void write(JsonWriter out, T value) {
                try {
                    var json = new JsonObject();
                    tagWriter().write(new JsonTagImpl(json), value);
                    out.jsonValue(json.toString());
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public T read(JsonReader in) {
                try {
                    var json = JsonParser.parseReader(in).getAsJsonObject();
                    return tagReader().read(new JsonTagImpl(json));
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        };
    }
}
