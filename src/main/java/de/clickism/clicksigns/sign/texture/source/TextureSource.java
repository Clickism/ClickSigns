package de.clickism.clicksigns.sign.texture.source;

import de.clickism.clicksigns.ClickSigns;
import de.clickism.clicksigns.registry.SignRegistries;
import de.clickism.clicksigns.serialization.codec.CommonCodec;
import de.clickism.clicksigns.serialization.codec.PacketCodec;
import de.clickism.clicksigns.serialization.codec.TagCodec;
import de.clickism.clicksigns.sign.SignTexture;
import de.clickism.clicksigns.sign.color.ColorResolver;
import de.clickism.clicksigns.sign.texture.Texture;
import de.clickism.clicksigns.sign.texture.source.processors.Flip;
import de.clickism.clicksigns.sign.texture.source.processors.Tiler;
import de.clickism.clicksigns.ui.UiUtil;
import de.clickism.clicksigns.util.PixelSized;
import de.clickism.clicksigns.util.Size;
import de.clickism.clickui.UiColor;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.*;

/**
 * Represents a source for a texture, consisting of a base resource location, a list of texture processors to apply,
 * and an optional parent identifier referencing the {@link de.clickism.clicksigns.sign.DefinedTexture} it originated from.
 *
 * @param base       the base resource location for the texture source
 * @param processors the list of texture processors to apply to the base image
 * @param parentId   optional identifier of the defined texture this source originated from
 */
public record TextureSource(
    Identifier base,
    List<TextureProcessor> processors,
    @Nullable Identifier parentId
) {
    /**
     * The error texture to use when loading or generating a texture fails.
     */
    public static final Texture ERROR_TEXTURE = new Texture(ClickSigns.identifier("error.png"), 16, 16);
    public static final Image ERROR_IMAGE = new Image(16, 16);

    static {
        ERROR_IMAGE.fill(0xFFFF00FF); // Fill with magenta color to indicate error
    }

    public static final int MAX_PROCESSOR_COUNT = 20;

    public TextureSource {
        if (processors.size() > MAX_PROCESSOR_COUNT) {
            throw new IllegalArgumentException(
                "Too many texture processors: " + processors.size() + " (max " + MAX_PROCESSOR_COUNT + ")"
            );
        }
        processors = List.copyOf(processors);
        if (base.equals(parentId)) {
            parentId = null;
        }
    }

    public TextureSource(Identifier base, List<TextureProcessor> processors) {
        this(base, processors, null);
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

    /**
     * Creates a new texture source with the given base resource location, processors, and parent identifier.
     *
     * @param base       the base resource location for the texture source
     * @param processors the list of processors to apply to the base image
     * @param parentId   optional identifier of the defined texture this source originated from
     * @return a new texture source
     */
    public static TextureSource of(
        Identifier base,
        List<TextureProcessor> processors,
        @Nullable Identifier parentId
    ) {
        return new TextureSource(base, processors, parentId);
    }

    /**
     * Returns the identifier of the defined texture this source originates from,
     * falling back to {@link #base()} if no explicit {@link #parentId()} is set.
     *
     * @return the effective parent identifier
     */
    public Identifier effectiveParentId() {
        return parentId != null
            ? parentId
            : base;
    }

    /**
     * Returns a new texture source with the given parent identifier, keeping the base and processors the same.
     *
     * @param parentId the new parent identifier, or {@code null} to clear it
     * @return a new texture source with the updated parent identifier
     */
    public TextureSource withParentId(@Nullable Identifier parentId) {
        return new TextureSource(base, processors, parentId);
    }

    public static CommonCodec<TextureSource> codec() {
        return CommonCodec.of(
            TagCodec.of(
                (writer, value) -> {
                    writer.putIdentifier("base", value.base());
                    writer.putCollection("processors", value.processors, TextureProcessor.codec()::writeTag);
                    if (value.parentId() != null && !value.parentId().equals(value.base())) {
                        writer.putIdentifier("parent", value.parentId());
                    }
                },
                reader -> new TextureSource(
                    reader.getIdentifier("base").orElseThrow(),
                    reader.getCollection("processors", TextureProcessor.codec()::readTag).orElseThrow().stream()
                        .toList(),
                    reader.getIdentifier("parent").orElse(null)
                )
            ),
            PacketCodec.of(
                (buf, value) -> {
                    buf.writeIdentifier(value.base());
                    PacketCodec.writeCollection(buf, value.processors(), TextureProcessor.codec()::writePacket);
                    buf.writeNullable(value.parentId(), FriendlyByteBuf::writeIdentifier);
                },
                buf -> {
                    return new TextureSource(
                        buf.readIdentifier(),
                        PacketCodec.readList(buf, TextureProcessor.codec()::readPacket),
                        buf.readNullable(FriendlyByteBuf::readIdentifier)
                    );
                }
            )
        );
    }

    /**
     * Returns the color resolver associated with this texture source's parent or base identifier.
     *
     * @return the color resolver for this texture source, or a default resolver if none is registered
     */
    public ColorResolver colorResolver() {
        var lookupId = effectiveParentId();
        // Check unified texture registry first
        if (SignRegistries.TEXTURES.get(lookupId) instanceof SignTexture signTexture
            && signTexture.colorResolver() != null) {
            return signTexture.colorResolver();
        }
        // Check if a dynamic resolver is available
        var cachedResolver = TextureCache.getDynamicColorResolver(lookupId);
        if (cachedResolver != null) {
            return cachedResolver;
        }
        // Create with default colors based on primary color
        var defaultResolver = ColorResolver.withDefault();
        try {
            var image = processors.isEmpty()
                ? baseImage()
                : generateAndCache(new TextureContext(defaultResolver));
            var primaryColor = UiUtil.primaryColorOf(image);
            var foregroundColor = primaryColor.pickBetterContrasting(
                UiColor.rgba(defaultResolver.resolve("black")),
                UiColor.rgba(defaultResolver.resolve("white"))
            );
            var colorResolver = ColorResolver.withDefault()
                .define("foreground", foregroundColor.color());
            TextureCache.putDynamicColorResolver(lookupId, colorResolver);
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
        var cached = TextureCache.getTexture(identity);
        if (cached != null) {
            return cached;
        }
        // Generate texture
        Image image;
        try {
            image = generateAndCache(context);
        } catch (Exception e) {
            // Only send error message once per unique texture source, to avoid spamming the log
            TextureCache.logErrorOnce(identity, "Failed to resolve texture source " + identity, e);
            return errorTexture();
        }
        // Upload texture to Minecraft and cache it
        var location = TextureCache.getOrAssignIdentifier(identity);
        MinecraftImages.upload(location, image);
        var texture = new Texture(location, image.width(), image.height());
        TextureCache.putTexture(identity, texture);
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
            TextureCache.logErrorOnce(identity, "Failed to resolve image for texture source " + identity, e);
            return ERROR_IMAGE;
        }
    }

    private Image generateAndCache(TextureContext context) throws Exception {
        var identity = identity(context);
        return TextureCache.getOrComputeImage(identity, () -> generate(context));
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
     * If no raw PNG exists at {@link #base()} (e.g. a legacy PNG replaced by a generated variant),
     * falls back to getting the base image from {@link SignRegistries#TEXTURES}.
     *
     * @return the loaded base image
     * @throws IOException if the base image cannot be loaded
     */
    private Image baseImage() throws Exception {
        var image = MinecraftImages.open(base);
        if (image != null) {
            return image;
        }
        // Fallback for old saved signs whose PNG was replaced by a generated DefinedTexture
        var defined = SignRegistries.TEXTURES.get(base);
        if (defined != null && !defined.textureSource().base().equals(base)) {
            var baseProcessors = defined.textureSource().processors().stream()
                .filter(processor -> !(processor instanceof Tiler))
                .toList();
            var fallbackResolver = defined instanceof SignTexture signTexture && signTexture.colorResolver() != null
                ? signTexture.colorResolver()
                : ColorResolver.withDefault();
            return TextureSource.of(defined.textureSource().base(), baseProcessors)
                .generateAndCache(new TextureContext(fallbackResolver))
                .copy();
        }
        throw new IOException("Failed to open base image at location " + base);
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
        return isResizable(Axis.HORIZONTAL);
    }

    /**
     * Checks if this texture source can be resized vertically.
     *
     * @return true if the texture source can be resized vertically
     */
    public boolean isVerticallyResizable() {
        return isResizable(Axis.VERTICAL);
    }

    /**
     * Checks if this texture source can be resized along the specified axis.
     *
     * @param axis the axis to check
     * @return true if the texture source has at least one resizable processor that supports the axis
     */
    public boolean isResizable(Axis axis) {
        return findResizeTarget(axis) != null;
    }

    /**
     * Returns the minimum size along the specified axis that preserves non-resizable regions
     * (such as edge insets) with a non-empty center, or {@code 0} if this texture source
     * is not resizable along that axis.
     *
     * @param axis the axis to query
     * @return the minimum size along the specified axis, or {@code 0} if not resizable
     */
    public int minSize(Axis axis) {
        var target = findResizeTarget(axis);
        if (target == null) {
            return 0;
        }
        var resizable = (ResizableTextureProcessor) processors.get(target.index());
        return resizable.minSize(target.axis());
    }

    /**
     * Returns a new texture source resized to at least the given width and height,
     * clamping each axis up to {@link #minSize(Axis)} so non-resizable regions are preserved
     * with a non-empty center.
     *
     * @param width  the desired minimum width
     * @param height the desired minimum height
     * @return a new resized texture source, or the same texture source if not resizable
     */
    public TextureSource resizeAtLeast(int width, int height) {
        return resize(
            Math.max(width, minSize(Axis.HORIZONTAL)),
            Math.max(height, minSize(Axis.VERTICAL))
        );
    }

    /**
     * Returns a new texture source with the given width and height, if this texture source is resizable.
     * <p>
     * For each axis, only the last resizable processor that supports that axis is resized,
     * accounting for any axis transformations performed by subsequent processors.
     * If this texture source is not resizable, returns the same texture source without any changes.
     *
     * @param width  the desired width of the new texture source
     * @param height the desired height of the new texture source
     * @return a new texture source with the given width and height, or the same texture source if not resizable
     */
    public TextureSource resize(int width, int height) {
        var horizontal = findResizeTarget(Axis.HORIZONTAL);
        var vertical = findResizeTarget(Axis.VERTICAL);
        if (horizontal == null && vertical == null) {
            return this;
        }
        var newProcessors = new ArrayList<>(processors);
        if (horizontal != null) {
            var resizable = (ResizableTextureProcessor) newProcessors.get(horizontal.index());
            newProcessors.set(horizontal.index(), resizable.resize(horizontal.axis(), width));
        }
        if (vertical != null) {
            var resizable = (ResizableTextureProcessor) newProcessors.get(vertical.index());
            newProcessors.set(vertical.index(), resizable.resize(vertical.axis(), height));
        }
        return new TextureSource(base, newProcessors, parentId);
    }

    /**
     * A record representing a target for resizing.
     */
    private record ResizeTarget(int index, Axis axis) {}

    private @Nullable ResizeTarget findResizeTarget(Axis axis) {
        for (int i = processors.size() - 1; i >= 0; i--) {
            var processor = processors.get(i);
            if (processor instanceof ResizableTextureProcessor resizable && resizable.isResizable(axis)) {
                return new ResizeTarget(i, axis);
            }
            axis = processor.mapAxis(axis);
            if (axis == null) {
                return null;
            }
        }
        return null;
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
        return new TextureSource(base, newProcessors, parentId);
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
        return new TextureSource(base, newProcessors, parentId);
    }

    /**
     * Checks whether the resolved image of this texture source is horizontally asymmetric,
     * meaning flipping it horizontally produces a visually different texture.
     *
     * @param colorResolver the color resolver to use when resolving the image
     * @return true if the resolved image is not horizontally symmetric
     */
    public boolean isHorizontallyAsymmetric(ColorResolver colorResolver) {
        var context = new TextureContext(colorResolver);
        var identity = identity(context);
        return TextureCache.isHorizontallyAsymmetric(
            identity,
            () -> !resolveImage(colorResolver).isHorizontallySymmetric()
        );
    }

    /**
     * Returns a new texture source flipped horizontally.
     * <p>
     * If the last processor is already a {@link Flip}, its horizontal flip flag is toggled
     * (and the processor is removed if both axes become unflipped). Otherwise, a new horizontal
     * {@link Flip} processor is appended.
     *
     * @return a new texture source flipped horizontally
     */
    public TextureSource flippedHorizontally() {
        var newProcessors = new ArrayList<>(processors);
        if (!newProcessors.isEmpty() && newProcessors.get(newProcessors.size() - 1) instanceof Flip lastFlip) {
            var toggled = lastFlip.withFlipX(!lastFlip.flipX());
            if (!toggled.flipX() && !toggled.flipY()) {
                newProcessors.remove(newProcessors.size() - 1);
            } else {
                newProcessors.set(newProcessors.size() - 1, toggled);
            }
        } else {
            if (newProcessors.size() >= MAX_PROCESSOR_COUNT) {
                return this;
            }
            newProcessors.add(new Flip(true, false));
        }
        return new TextureSource(base, newProcessors, parentId);
    }
}
