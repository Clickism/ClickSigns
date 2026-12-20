package de.clickism.clicksigns.sign.texture.source;

import de.clickism.clicksigns.ClickSigns;
import de.clickism.clicksigns.registry.SignRegistries;
import de.clickism.clicksigns.serialization.codec.CommonCodec;
import de.clickism.clicksigns.serialization.codec.PacketCodec;
import de.clickism.clicksigns.serialization.codec.TagCodec;
import de.clickism.clicksigns.sign.color.ColorResolver;
import de.clickism.clicksigns.sign.texture.Texture;
import de.clickism.clicksigns.sign.texture.source.processors.Tiler;
import de.clickism.clicksigns.ui.UiUtil;
import de.clickism.clicksigns.util.PixelSized;
import de.clickism.clicksigns.util.Size;
import de.clickism.clickui.UiColor;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.*;

/**
 * Represents a source for a texture, consisting of a base resource location and a list of texture processors to apply.
 *
 * @param base       the base resource location for the texture source
 * @param processors the list of texture processors to apply to the base image
 */
public record TextureSource(
    Identifier base,
    List<TextureProcessor> processors
) {
    /**
     * The error texture to use when loading or generating a texture fails.
     */
    public static final Texture ERROR_TEXTURE = new Texture(ClickSigns.identifier("error.png"), 16, 16);
    public static final Image ERROR_IMAGE = new Image(16, 16);

    static {
        ERROR_IMAGE.fill(0xFFFF00FF); // Fill with magenta color to indicate error
    }

    private static final Map<String, Texture> TEXTURE_CACHE = new HashMap<>();
    private static final Map<String, Image> IMAGE_CACHE = new HashMap<>();
    private static final Map<String, Identifier> RESOURCE_LOCATIONS = new HashMap<>();
    private static final HashSet<String> ERROR_CACHE = new HashSet<>();

    private static final Map<Identifier, ColorResolver> DYNAMIC_COLOR_RESOLVERS = new HashMap<>();

    public static final int MAX_PROCESSOR_COUNT = 20;

    public TextureSource {
        if (processors.size() > MAX_PROCESSOR_COUNT) {
            throw new IllegalArgumentException(
                "Too many texture processors: " + processors.size() + " (max " + MAX_PROCESSOR_COUNT + ")"
            );
        }
        processors = List.copyOf(processors);
    }

    /**
     * Clears all caches used for texture sources, including texture cache, image cache, resource locations, error cache, and dynamic color resolvers.
     * <p>
     * This method is useful for freeing up memory or resetting the state of the texture source system.
     */
    public static void clearCaches() {
        TEXTURE_CACHE.clear();
        IMAGE_CACHE.clear();
        RESOURCE_LOCATIONS.clear();
        ERROR_CACHE.clear();
        DYNAMIC_COLOR_RESOLVERS.clear();
    }

    /**
     * Returns a unique resource location for the given key, generating a new one if it doesn't exist.
     *
     * @param key the key to get or assign a resource location for
     * @return the resource location associated with the key
     */
    private static Identifier getOrAssignIdentifier(String key) {
        var prefix = "generated/";
        var uuid = UUID.randomUUID();
        return RESOURCE_LOCATIONS.computeIfAbsent(key, k -> ClickSigns.identifier(prefix + uuid));
    }

    /**
     * Creates a new texture source with the given base resource location and no processors.
     *
     * @param base the base resource location for the texture source
     * @return a new texture source with the given base and no processors
     */
    public static TextureSource ofStatic(Identifier base) {
        return new TextureSource(base, List.of());
    }

    /**
     * Creates a new texture source with the given base resource location and a list of processors.
     *
     * @param base       the base resource location for the texture source
     * @param processors the list of processors to apply to the base image
     * @return a new texture source with the given base and processors
     */
    public static TextureSource of(Identifier base, List<TextureProcessor> processors) {
        return new TextureSource(base, processors);
    }

    public static CommonCodec<TextureSource> codec() {
        return CommonCodec.of(
            TagCodec.of(
                (writer, value) -> {
                    writer.putIdentifier("base", value.base());
                    writer.putCollection("processors", value.processors, TextureProcessor.codec()::writeTag);
                },
                reader -> new TextureSource(
                    reader.getIdentifier("base").orElseThrow(),
                    reader.getCollection("processors", TextureProcessor.codec()::readTag).orElseThrow().stream()
                        .toList()
                )
            ),
            PacketCodec.of(
                (buf, value) -> {
                    buf.writeIdentifier(value.base());
                    PacketCodec.writeCollection(buf, value.processors(), TextureProcessor.codec()::writePacket);
                },
                buf -> {
                    return new TextureSource(
                        buf.readIdentifier(),
                        PacketCodec.readList(buf, TextureProcessor.codec()::readPacket)
                    );
                }
            )
        );
    }

    /**
     * Returns the color resolver associated with the base resource location of this texture source.
     *
     * @return the color resolver for the base resource location, or a default resolver if none is registered
     */
    public ColorResolver colorResolver() {
        // Check if registered
        if (SignRegistries.TILE_SET_COLOR_RESOLVERS.containsKey(base)) {
            return SignRegistries.TILE_SET_COLOR_RESOLVERS.getOrDefault(base, ColorResolver.withDefault());
        }
        if (SignRegistries.STATIC_TEXTURE_COLOR_RESOLVERS.containsKey(base)) {
            return SignRegistries.STATIC_TEXTURE_COLOR_RESOLVERS.getOrDefault(base, ColorResolver.withDefault());
        }
        // Check if a dynamic resolver is available
        if (DYNAMIC_COLOR_RESOLVERS.containsKey(base)) {
            return DYNAMIC_COLOR_RESOLVERS.get(base);
        }
        // Create with default colors based on primary color
        var defaultResolver = ColorResolver.withDefault();
        try {
            var primaryColor = UiUtil.primaryColorOf(baseImage());
            var foregroundColor = primaryColor.pickBetterContrasting(
                UiColor.rgba(defaultResolver.resolve("black")),
                UiColor.rgba(defaultResolver.resolve("white"))
            );
            var colorResolver = ColorResolver.withDefault()
                .define("foreground", foregroundColor.color());
            DYNAMIC_COLOR_RESOLVERS.put(base, colorResolver);
            return colorResolver;
        } catch (Exception e) {
            return defaultResolver;
        }
    }

    /**
     * Resolves the texture source into a texture by loading the base image and applying all processors in order.
     *
     * @param colorResolver the color resolver to use for processing
     * @return the resolved texture, or the error texture if loading or processing fails
     */
    public @NotNull Texture resolve(ColorResolver colorResolver) {
        var context = new TextureContext(colorResolver);
        var identity = identity(context);
        // Check cache
        if (TEXTURE_CACHE.containsKey(identity)) {
            return TEXTURE_CACHE.get(identity);
        }
        // Generate texture
        Image image;
        try {
            image = generateAndCache(context);
        } catch (Exception e) {
            // Only send error message once per unique texture source, to avoid spamming the log
            sendErrorOnce(identity, "Failed to resolve texture source " + identity, e);
            return errorTexture();
        }
        // Upload texture to Minecraft and cache it
        var location = getOrAssignIdentifier(identity);
        MinecraftImages.upload(location, image);
        var texture = new Texture(location, image.width(), image.height());
        TEXTURE_CACHE.put(identity, texture);
        return texture;
    }

    /**
     * Resolves the texture source into an image by loading the base image and applying all processors in order.
     *
     * @param colorResolver the color resolver to use for processing
     * @return the resolved image, or the error image if loading or processing fails
     */
    public @NotNull Image resolveImage(ColorResolver colorResolver) {
        var context = new TextureContext(colorResolver);
        // Generate image
        try {
            return generateAndCache(context);
        } catch (Exception e) {
            // Only send error message once per unique texture source, to avoid spamming the log
            var identity = identity(context);
            sendErrorOnce(identity, "Failed to resolve image for texture source " + identity, e);
            return ERROR_IMAGE;
        }
    }

    private Image generateAndCache(TextureContext context) throws Exception {
        var identity = identity(context);
        if (IMAGE_CACHE.containsKey(identity)) {
            return IMAGE_CACHE.get(identity);
        }
        // Generate image
        var image = generate(context);
        IMAGE_CACHE.put(identity, image);
        return image;
    }

    /**
     * Tiles the error texture to have the same final size as the texture source
     *
     * @return the tiled error texture
     */
    private Texture errorTexture() {
        var width = processors.stream()
            .filter(p -> p instanceof Tiler)
            .mapToInt(p -> ((Tiler) p).outputWidth())
            .max()
            .orElse(-1);
        var height = processors.stream()
            .filter(p -> p instanceof Tiler)
            .mapToInt(p -> ((Tiler) p).outputHeight())
            .max()
            .orElse(-1);
        if (width <= 0 || height <= 0) {
            return ERROR_TEXTURE;
        }
        return new Texture(ERROR_TEXTURE.location(), width, height);
    }

    /**
     * Resolves the texture source into an image by loading the base image and applying all processors in order.
     *
     * @param context the texture context containing additional information for processing
     * @return the resolved image, or null if loading or processing fails
     */
    private Image generate(TextureContext context) throws Exception {
        var image = baseImage();
        for (var processor : processors) {
            try {
                image = processor.process(image, context);
                if (image == null) {
                    throw new RuntimeException("Processor " + processor.identity(context) + " returned null image");
                }
            } catch (Exception e) {
                throw new RuntimeException("Failed to process image with processor " + processor.identity(context), e);
            }
        }
        return image;
    }

    /**
     * Loads the base image from the resource location.
     *
     * @return the loaded base image
     * @throws IOException if the base image cannot be loaded
     */
    private Image baseImage() throws Exception {
        var image = MinecraftImages.open(base);
        if (image == null) {
            throw new IOException("Failed to open base image at location " + base);
        }
        return image;
    }

    private void sendErrorOnce(String identity, String message, Exception e) {
        if (ERROR_CACHE.contains(identity)) {
            return;
        }
        ERROR_CACHE.add(identity);
        ClickSigns.LOGGER.error("{}: {}", message, e.getMessage());
    }

    /**
     * Returns a unique identity string for this texture source and its parameters, used for caching.
     *
     * @param context the texture context containing additional information for processing
     * @return a unique identity string for this texture source
     */
    private String identity(TextureContext context) {
        var sb = new StringBuilder();
        sb.append(base.toString());
        for (var processor : processors) {
            sb.append("+").append(processor.identity(context));
        }
        return sb.toString();
    }

    /**
     * Checks if this texture source can be resized along either axis.
     *
     * @return true if the texture source has at least one resizable processor
     */
    public boolean isResizable() {
        return isHorizontallyResizable() || isVerticallyResizable();
    }

    /**
     * Checks if this texture source can be resized horizontally.
     *
     * @return true if the texture source can be resized horizontally
     */
    public boolean isHorizontallyResizable() {
        return isResizable(true);
    }

    /**
     * Checks if this texture source can be resized vertically.
     *
     * @return true if the texture source can be resized vertically
     */
    public boolean isVerticallyResizable() {
        return isResizable(false);
    }

    /**
     * Checks if this texture source can be resized along the specified axis.
     *
     * @param horizontal true to check horizontal resizability, false for vertical
     * @return true if the texture source has at least one resizable processor that supports the axis
     */
    public boolean isResizable(boolean horizontal) {
        return processors.stream()
            .anyMatch(p -> p instanceof ResizableTextureProcessor r && r.isResizable(horizontal));
    }

    /**
     * Returns a new texture source with the given width and height, if this texture source is resizable.
     * <p>
     * For each axis, only the last resizable processor that supports that axis is resized.
     * If this texture source is not resizable, returns the same texture source without any changes.
     *
     * @param width  the desired width of the new texture source
     * @param height the desired height of the new texture source
     * @return a new texture source with the given width and height, or the same texture source if not resizable
     */
    public TextureSource resize(int width, int height) {
        int lastHorizontal = -1;
        int lastVertical = -1;
        for (int i = processors.size() - 1; i >= 0; i--) {
            if (processors.get(i) instanceof ResizableTextureProcessor resizable) {
                if (lastHorizontal == -1 && resizable.isHorizontallyResizable()) {
                    lastHorizontal = i;
                }
                if (lastVertical == -1 && resizable.isVerticallyResizable()) {
                    lastVertical = i;
                }
                if (lastHorizontal != -1 && lastVertical != -1) {
                    break;
                }
            }
        }
        if (lastHorizontal == -1 && lastVertical == -1) {
            return this;
        }
        var newProcessors = new ArrayList<>(processors);
        if (lastHorizontal == lastVertical) {
            var resizable = (ResizableTextureProcessor) newProcessors.get(lastHorizontal);
            newProcessors.set(lastHorizontal, resizable.resize(width, height));
        } else {
            if (lastHorizontal != -1) {
                var resizable = (ResizableTextureProcessor) newProcessors.get(lastHorizontal);
                newProcessors.set(lastHorizontal, resizable.resize(width, resizable.outputHeight()));
            }
            if (lastVertical != -1) {
                var resizable = (ResizableTextureProcessor) newProcessors.get(lastVertical);
                newProcessors.set(lastVertical, resizable.resize(resizable.outputWidth(), height));
            }
        }
        return new TextureSource(base, newProcessors);
    }

    /**
     * Returns a new texture source with the given pixel size, if this texture source is resizable.
     * <p>
     * If this texture source is not resizable, returns the same texture source without any changes.
     *
     * @param pixelSized the desired pixel size of the new texture source
     * @return a new texture source with the given pixel size, or the same texture source if not resizable
     */
    public TextureSource resize(PixelSized pixelSized) {
        return resize(pixelSized.width(), pixelSized.height());
    }

    /**
     * Returns the declared size of this texture source, if it has a resizable processor.
     * <p>
     * If this texture source does not have a resizable processor, returns null.
     *
     * @return the declared size of this texture source, or null if it does not have a resizable processor
     */
    public @Nullable Size declaredSize() {
        // Reversed so that the last resizable processor is used, in case there are multiple
        for (int i = processors.size() - 1; i >= 0; i--) {
            var processor = processors.get(i);
            if (processor instanceof ResizableTextureProcessor resizable) {
                return new Size(resizable.outputWidth(), resizable.outputHeight());
            }
        }
        return null;
    }

    /**
     * Returns a new texture source with the given list of processors, replacing the existing processors.
     *
     * @param newProcessors the new list of processors to apply to the base image
     * @return a new texture source with the given processors
     */
    public TextureSource withProcessors(List<TextureProcessor> newProcessors) {
        return new TextureSource(base, newProcessors);
    }

    /**
     * Returns a new texture source with the given processor added to the end of the existing processors.
     *
     * @param processor the processor to add to the texture source
     * @return a new texture source with the given processor added
     */
    public TextureSource addProcessor(TextureProcessor processor) {
        var newProcessors = new ArrayList<>(processors);
        newProcessors.add(processor);
        return new TextureSource(base, newProcessors);
    }
}
