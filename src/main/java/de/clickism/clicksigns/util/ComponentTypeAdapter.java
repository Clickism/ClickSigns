package de.clickism.clicksigns.util;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;
import com.mojang.serialization.JsonOps;
import net.minecraft.network.chat.Component;
//? if >=1.21.1
import net.minecraft.network.chat.ComponentSerialization;

import java.io.IOException;

public class ComponentTypeAdapter extends TypeAdapter<Component> {
    private static final Gson ELEMENT_GSON = new Gson();

    @Override
    public void write(JsonWriter out, Component value) throws IOException {
        if (value == null) {
            out.nullValue();
            return;
        }
        //? if >=1.21.1 {
        var element = ComponentSerialization.CODEC
            .encodeStart(JsonOps.INSTANCE, value)
            .getOrThrow(JsonParseException::new);
        //?} else {
        //var element = Component.Serializer.toJsonTree(value);
        //?}
        ELEMENT_GSON.toJson(element, out);
    }

    @Override
    public Component read(JsonReader in) throws IOException {
        if (in.peek() == JsonToken.NULL) {
            in.nextNull();
            return null;
        }
        var element = JsonParser.parseReader(in);
        //? if >=1.21.1 {
        return ComponentSerialization.CODEC
            .parse(JsonOps.INSTANCE, element)
            .getOrThrow(JsonParseException::new);
        //?} else {
        //return Component.Serializer.fromJson(element);
        //?}
    }
}
