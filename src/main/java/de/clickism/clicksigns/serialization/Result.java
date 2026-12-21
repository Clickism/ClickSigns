package de.clickism.clicksigns.serialization;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

public class Result<T> {
    private final T value;
    private final Exception exception;

    public Result(T value, Exception exception) {
        this.value = value;
        this.exception = exception;
    }

    public static <T> Result<T> success(T value) {
        return new Result<>(value, null);
    }

    public static <T> Result<T> failure(Exception exception) {
        return new Result<>(null, exception);
    }

    public static <T> Result<T> failure(String message) {
        return new Result<>(null, new Exception(message));
    }

    public static <T> Result<T> ofOptional(Optional<T> optional, String failureMessage) {
        return optional.map(Result::success)
            .orElseGet(() -> Result.failure(failureMessage));
    }

    public static <T> Result<T> ofOptional(Optional<T> optional, Exception exception) {
        return optional.map(Result::success)
            .orElseGet(() -> Result.failure(exception));
    }

    public boolean isSuccess() {
        return exception == null;
    }

    public boolean isFailure() {
        return exception != null;
    }

    public Exception exception() {
        if (isSuccess()) {
            throw new IllegalStateException("Cannot get exception from a successful result");
        }
        return exception;
    }

    public T orElseThrow() {
        if (isFailure()) {
            throw new RuntimeException(exception);
        }
        return value;
    }

    public T orElseThrow(String message) {
        if (isFailure()) {
            throw new RuntimeException(message, exception);
        }
        return value;
    }

    public T orElse(T other) {
        return isSuccess() ? value : other;
    }

    public T orElseGet(Supplier<? extends T> supplier) {
        return isSuccess() ? value : supplier.get();
    }

    public Result<T> or(Supplier<? extends Result<T>> supplier) {
        return isSuccess() ? this : supplier.get();
    }

    public <R> Result<R> map(Function<? super T, ? extends R> mapper) {
        if (isSuccess()) {
            try {
                R mapped = mapper.apply(value);
                if (mapped == null) {
                    return Result.failure("Mapped value is null");
                }
                return Result.success(mapped);
            } catch (Exception e) {
                return Result.failure(e);
            }
        } else {
            return Result.failure(exception);
        }
    }

    public <R> Result<R> flatMap(Function<? super T, ? extends Result<R>> mapper) {
        if (isSuccess()) {
            try {
                Result<R> mapped = mapper.apply(value);
                return Objects.requireNonNullElseGet(mapped, () -> Result.failure("Mapped result is null"));
            } catch (Exception e) {
                return Result.failure(e);
            }
        } else {
            return Result.failure(exception);
        }
    }
}
