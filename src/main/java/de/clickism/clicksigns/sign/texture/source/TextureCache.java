package de.clickism.clicksigns.sign.texture.source;

import de.clickism.clicksigns.ClickSigns;
import de.clickism.clicksigns.sign.color.ColorResolver;
import de.clickism.clicksigns.sign.texture.Texture;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.function.BooleanSupplier;

/**
 * Caches generated textures, images, color resolvers, and error logs for {@link TextureSource}.
 */
public final class TextureCache {
    private static final Map<String, Texture> TEXTURE_CACHE = new HashMap<>();
    private static final Map<String, Image> IMAGE_CACHE = new HashMap<>();
    private static final Map<String, Boolean> HORIZONTAL_ASYMMETRY_CACHE = new HashMap<>();
    private static final Map<String, Identifier> RESOURCE_LOCATIONS = new HashMap<>();
    private static final Set<String> ERROR_CACHE = new HashSet<>();
    private static final Map<Identifier, ColorResolver> DYNAMIC_COLOR_RESOLVERS = new HashMap<>();

    private TextureCache() {
        // Static class
    }

    /**
     * Clears all texture caches. Called on resource reload.
     */
    public static void clear() {
        TEXTURE_CACHE.clear();
        IMAGE_CACHE.clear();
        HORIZONTAL_ASYMMETRY_CACHE.clear();
        RESOURCE_LOCATIONS.clear();
        ERROR_CACHE.clear();
        DYNAMIC_COLOR_RESOLVERS.clear();
    }

    /**
     * Gets a cached texture by identity, or {@code null} if not cached.
     */
    public static @Nullable Texture getTexture(String identity) {
        return TEXTURE_CACHE.get(identity);
    }

    /**
     * Caches a texture under the given identity.
     */
    public static void putTexture(String identity, Texture texture) {
        TEXTURE_CACHE.put(identity, texture);
    }

    /**
     * Gets a cached image by identity, or generates and caches it using {@code supplier}.
     */
    public static Image getOrComputeImage(String identity, ImageSupplier supplier) throws Exception {
        var cached = IMAGE_CACHE.get(identity);
        if (cached != null) {
            return cached;
        }
        var image = supplier.get();
        IMAGE_CACHE.put(identity, image);
        return image;
    }

    /**
     * Gets or computes whether the image for {@code identity} is horizontally asymmetric.
     */
    public static boolean isHorizontallyAsymmetric(String identity, BooleanSupplier supplier) {
        return HORIZONTAL_ASYMMETRY_CACHE.computeIfAbsent(identity, k -> supplier.getAsBoolean());
    }

    /**
     * Gets the generated resource location for {@code key}, or assigns a new one.
     */
    public static Identifier getOrAssignIdentifier(String key) {
        return RESOURCE_LOCATIONS.computeIfAbsent(
            key,
            k -> ClickSigns.identifier("generated/" + UUID.randomUUID())
        );
    }

    /**
     * Gets the cached dynamic color resolver for {@code id}, or {@code null}.
     */
    public static @Nullable ColorResolver getDynamicColorResolver(Identifier id) {
        return DYNAMIC_COLOR_RESOLVERS.get(id);
    }

    /**
     * Caches a dynamic color resolver for {@code id}.
     */
    public static void putDynamicColorResolver(Identifier id, ColorResolver resolver) {
        DYNAMIC_COLOR_RESOLVERS.put(id, resolver);
    }

    /**
     * Logs an error once per identity so broken textures don't spam the log.
     */
    public static void logErrorOnce(String identity, String message, Exception e) {
        if (!ERROR_CACHE.add(identity)) {
            return;
        }
        ClickSigns.LOGGER.error("{}: {}", message, e.getMessage());
    }

    @FunctionalInterface
    public interface ImageSupplier {
        Image get() throws Exception;
    }
}
