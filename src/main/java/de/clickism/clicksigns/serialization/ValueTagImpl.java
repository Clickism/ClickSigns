package de.clickism.clicksigns.serialization;

//? if >=26.1 {

import com.mojang.serialization.Codec;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.DynamicLike;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;

public class ValueTagImpl {
    private ValueTagImpl() {
    }

    public static ValueTagImpl.Writer writer(ValueOutput output) {
        return new Writer(output);
    }

    public static ValueTagImpl.Reader reader(ValueInput value) {
        return new Reader(value);
    }

    public record Writer(ValueOutput output) implements TagWriter {
        @Override
        public void putString(String key, String value) {
            if (value == null) {
                output.discard(key);
                return;
            }
            output.putString(key, value);
        }

        @Override
        public void putInt(String key, int value) {
            output.putInt(key, value);
        }

        @Override
        public void putFloat(String key, float value) {
            output.putFloat(key, value);
        }

        @Override
        public void putDouble(String key, double value) {
            output.putDouble(key, value);
        }

        @Override
        public void putLong(String key, long value) {
            output.putLong(key, value);
        }

        @Override
        public void putBoolean(String key, boolean value) {
            output.putBoolean(key, value);
        }

        @Override
        public <T> void putCollection(String key, @Nullable Iterable<T> collection, Writer<T> writer) {
            if (collection == null) {
                output.discard(key);
                return;
            }
            var list = output.childrenList(key);
            collection.forEach(element -> {
                var elementOutput = list.addChild();
                writer.write(new ValueTagImpl.Writer(elementOutput), element);
            });
        }

        @Override
        public void putTag(String key, @Nullable Consumer<TagWriter> writer) {
            if (writer == null) {
                output.discard(key);
                return;
            }
            var childOutput = output.child(key);
            writer.accept(new ValueTagImpl.Writer(childOutput));
        }
    }

    public record Reader(ValueInput value) implements TagReader {
        @Override
        public boolean contains(String key) {
            return value.read(key, Codec.PASSTHROUGH).isPresent();
        }

        @Override
        public Result<String> getString(String key) {
            return read(key, d -> d.asString().result(), "string");
        }

        @Override
        public Result<Integer> getInt(String key) {
            return getNumber(key).map(Number::intValue);
        }

        @Override
        public Result<Float> getFloat(String key) {
            return getNumber(key).map(Number::floatValue);
        }

        @Override
        public Result<Double> getDouble(String key) {
            return getNumber(key).map(Number::doubleValue);
        }

        @Override
        public Result<Long> getLong(String key) {
            return getNumber(key).map(Number::longValue);
        }

        @Override
        public Result<Boolean> getBoolean(String key) {
            return read(key, d -> d.asBoolean().result(), "boolean");
        }

        @Override
        public <T> Result<Collection<T>> getCollection(String key, Reader<T> reader) {
            var dynamic = value.read(key, Codec.PASSTHROUGH).orElse(null);
            if (dynamic == null || dynamic.asListOpt(DynamicLike::asMapOpt).isError()) {
                return Result.failure("Key '" + key + "' is not a list of tags or does not exist.");
            }
            var values = new ArrayList<T>();
            int i = 0;
            for (var input : value.childrenListOrEmpty(key)) {
                var result = reader.readResult(reader(input));
                if (result.isFailure()) {
                    return Result.failure(new RuntimeException(
                        "Failed to read element at index " + i + " of collection '" + key + "'", result.exception()
                    ));
                }
                values.add(result.orElseThrow());
                i++;
            }
            return Result.success(values);
        }

        @Override
        public Result<TagReader> getTag(String key) {
            var dynamic = value.read(key, Codec.PASSTHROUGH).orElse(null);
            if (dynamic == null || dynamic.asMapOpt().isError()) {
                return Result.failure("Key '" + key + "' is not a compound tag or does not exist.");
            }
            return Result.ofOptional(value.child(key).map(ValueTagImpl::reader), "Key '" + key + "' is not a compound tag.");
        }

        private Result<Number> getNumber(String key) {
            return read(key, d -> d.asNumber().result(), "number");
        }

        private <T> Result<T> read(String key, Function<Dynamic<?>, Optional<T>> extractor, String type) {
            var dynamic = value.read(key, Codec.PASSTHROUGH).orElse(null);
            if (dynamic == null) {
                return Result.failure("Key '" + key + "' does not exist.");
            }
            return Result.ofOptional(extractor.apply(dynamic), "Key '" + key + "' is not a " + type + ".");
        }
    }
}

//?}
