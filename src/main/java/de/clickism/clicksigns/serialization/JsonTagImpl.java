package de.clickism.clicksigns.serialization;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;

/**
 * Implementation of TagReader and TagWriter using GSON's JsonObject.
 */
public record JsonTagImpl(JsonObject jsonObject) implements TagReader, TagWriter {
    @Override
    public boolean contains(String key) {
        JsonElement element = jsonObject.get(key);
        return element != null && !element.isJsonNull();
    }

    @Override
    public Result<String> getString(String key) {
        JsonElement element = jsonObject.get(key);
        if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
            return Result.failure("Key '" + key + "' is not a string or does not exist.");
        }
        return Result.success(element.getAsString());
    }

    @Override
    public Result<Integer> getInt(String key) {
        JsonElement element = jsonObject.get(key);
        if (!isNumber(element)) {
            return Result.failure("Key '" + key + "' is not a number or does not exist.");
        }
        return Result.success(element.getAsInt());
    }

    @Override
    public Result<Float> getFloat(String key) {
        JsonElement element = jsonObject.get(key);
        if (!isNumber(element)) {
            return Result.failure("Key '" + key + "' is not a number or does not exist.");
        }
        return Result.success(element.getAsFloat());
    }

    @Override
    public Result<Double> getDouble(String key) {
        JsonElement element = jsonObject.get(key);
        if (!isNumber(element)) {
            return Result.failure("Key '" + key + "' is not a number or does not exist.");
        }
        return Result.success(element.getAsDouble());
    }

    @Override
    public Result<Long> getLong(String key) {
        JsonElement element = jsonObject.get(key);
        if (!isNumber(element)) {
            return Result.failure("Key '" + key + "' is not a number or does not exist.");
        }
        return Result.success(element.getAsLong());
    }

    @Override
    public Result<Boolean> getBoolean(String key) {
        JsonElement element = jsonObject.get(key);
        if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isBoolean()) {
            return Result.failure("Key '" + key + "' is not a boolean or does not exist.");
        }
        return Result.success(element.getAsBoolean());
    }

    @Override
    public <T> Result<Collection<T>> getCollection(String key, Reader<T> reader) {
        JsonElement element = jsonObject.get(key);
        if (element == null || !element.isJsonArray()) {
            return Result.failure("Key '" + key + "' is not a collection or does not exist.");
        }

        JsonArray array = element.getAsJsonArray();
        List<T> collection = new ArrayList<>(array.size());
        for (int i = 0; i < array.size(); i++) {
            JsonElement item = array.get(i);
            if (!item.isJsonObject()) {
                return Result.failure("Collection item " + i + " for key '" + key + "' is not an object.");
            }
            var result = reader.readResult(new JsonTagImpl(item.getAsJsonObject()));
            if (result.isFailure()) {
                return Result.failure(new RuntimeException(
                    "Failed to read collection item " + i + " for key '" + key + "'", result.exception()
                ));
            }
            collection.add(result.orElseThrow());
        }

        return Result.success(collection);
    }

    @Override
    public Result<TagReader> getTag(String key) {
        JsonElement element = jsonObject.get(key);
        if (element == null || !element.isJsonObject()) {
            return Result.failure("Key '" + key + "' is not a tag or does not exist.");
        }
        return Result.success(new JsonTagImpl(element.getAsJsonObject()));
    }

    @Override
    public void putString(String key, String value) {
        if (value == null) {
            jsonObject.remove(key);
            return;
        }
        jsonObject.addProperty(key, value);
    }

    @Override
    public void putInt(String key, int value) {
        jsonObject.addProperty(key, value);
    }

    @Override
    public void putFloat(String key, float value) {
        jsonObject.addProperty(key, value);
    }

    @Override
    public void putDouble(String key, double value) {
        jsonObject.addProperty(key, value);
    }

    @Override
    public void putLong(String key, long value) {
        jsonObject.addProperty(key, value);
    }

    @Override
    public void putBoolean(String key, boolean value) {
        jsonObject.addProperty(key, value);
    }

    @Override
    public <T> void putCollection(
        String key,
        @Nullable Iterable<T> collection,
        Writer<T> writer
    ) {
        if (collection == null) {
            jsonObject.remove(key);
            return;
        }

        var array = new JsonArray();

        for (T item : collection) {
            var itemObject = new JsonObject();
            writer.write(new JsonTagImpl(itemObject), item);
            array.add(itemObject);
        }

        jsonObject.add(key, array);
    }

    @Override
    public void putTag(String key, @Nullable Consumer<TagWriter> writer) {
        if (writer == null) {
            jsonObject.remove(key);
            return;
        }
        var childObject = new JsonObject();
        writer.accept(new JsonTagImpl(childObject));
        jsonObject.add(key, childObject);
    }

    /**
     * Checks if the given JsonElement is a number (int, float, double, long).
     *
     * @param element the JsonElement to check
     * @return true if the element is a number, false otherwise
     */
    private boolean isNumber(@Nullable JsonElement element) {
        return element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber();
    }
}