package de.clickism.clicksigns.ui.components;

import de.clickism.clicksigns.sign.color.ColorResolver;
import de.clickism.clicksigns.sign.texture.Texture;
import de.clickism.clicksigns.sign.texture.source.Image;
import de.clickism.clicksigns.sign.texture.source.TextureSource;
import de.clickism.clicksigns.ui.UiUtil;
import de.clickism.clickui.UiColor;
import de.clickism.clickui.UiComponent;
import de.clickism.clickui.UiElement;
import de.clickism.clickui.layout.Rect;
import de.clickism.clickui.render.RenderContext;
import de.clickism.clickui.style.Border;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

import static de.clickism.clicksigns.util.ComponentUtil.l;

/**
 * A UI component that displays an image with a color picker functionality.
 * When the user hovers over the image, it shows the color of the pixel under the cursor.
 * Clicking on the image copies the color to the clipboard.
 */
public class ImageWithPicker extends UiComponent<ImageWithPicker> implements CommonComponents {
    private final Texture texture;
    private final Image image;
    private final int size;
    private @Nullable de.clickism.clickui.elements.Image imageElement;
    private @Nullable Integer cachedTooltipPixel = null;
    private @Nullable UiElement<?> cachedTooltipElement = null;

    private @Nullable UiElement<?> extraTooltip = null;
    private @Nullable Overlay overlay = null;

    /**
     * Constructs an ImageWithPicker component.
     *
     * @param source        the texture source to display
     * @param colorResolver the color resolver to apply to the texture
     * @param imageSize     the size of the image to display
     */
    public ImageWithPicker(TextureSource source, ColorResolver colorResolver, int imageSize) {
        this.texture = source.resolve(colorResolver);
        this.image = source.resolveImage(colorResolver);
        this.size = imageSize;
        this.tooltip(this::resolveTooltip);
        this.onClick(event -> {
            if (!event.isLeftClick()) return;
            var pixel = pixelAt(event.x(), event.y());
            if (pixel != null) {
                var colorHex = String.format("#%06x", (0xFFFFFF & pixel));
                UiUtil.copyToClipboard(colorHex);
                event.playSound();
            }
        });
    }

    public ImageWithPicker extraTooltip(@Nullable UiElement<?> extraTooltip) {
        this.extraTooltip = extraTooltip;
        this.cachedTooltipElement = null;
        return this;
    }

    public ImageWithPicker overlay(@Nullable Overlay overlay) {
        this.overlay = overlay;
        this.invalidateTree();
        return this;
    }

    @Override
    protected void build() {
        this.imageElement = UiUtil.imageOf(texture)
            .grow()
            .maxWidth(size)
            .maxHeight(size)
            .keepAspectRatio(true);
        if (overlay != null && image != null) {
            var currentOverlay = overlay;
            var currentImageElement = imageElement;
            this.imageElement.style(style().addPostRenderHook((context, el) -> {
                var bounds = currentImageElement.imageBounds();
                if (!bounds.isEmpty()) {
                    currentOverlay.render(context, bounds, image);
                }
            }));
        }
        this
            .alignCenter()
            .padding(2)
            .style(style()
                .borderPosition(Border.Position.INSIDE)
                .borderColor(UiColor.LIGHT_GRAY.alpha(0.2f))
                .backgroundColor(UiColor.BLACK)
                .whenHovered(style()
                    .borderColor(UiColor.LIGHT_GRAY.alpha(1f))))
            .children(imageElement);
    }

    private @Nullable Integer pixelAt(int mouseX, int mouseY) {
        if (imageElement == null || image == null) return null;
        var bounds = imageElement.imageRenderBounds();
        if (bounds.isEmpty()) return null;
        int imageX = Mth.floor((mouseX - bounds.x()) * (image.width() / (float) bounds.width()));
        int imageY = Mth.floor((mouseY - bounds.y()) * (image.height() / (float) bounds.height()));
        if (imageX >= 0 && imageX < image.width() && imageY >= 0 && imageY < image.height()) {
            return image.pixelAt(imageX, imageY);
        }
        return null;
    }

    private @Nullable UiElement<?> resolveTooltip(RenderContext context) {
        var pixel = pixelAt(context.mouseX(), context.mouseY());
        if (pixel == null) {
            cachedTooltipPixel = null;
            cachedTooltipElement = null;
            return null;
        }
        if (!Objects.equals(cachedTooltipPixel, pixel) || cachedTooltipElement == null) {
            cachedTooltipPixel = pixel;
            cachedTooltipElement = buildTooltip(pixel);
        }
        return cachedTooltipElement;
    }

    private UiElement<?> buildTooltip(int pixel) {
        var colorHex = l(String.format("#%06x", (0xFFFFFF & pixel)));
        var colorBox = box()
            .horizontal()
            .childGap(2)
            .alignCenter()
            .children(
                box()
                    .size(10)
                    .style(style().backgroundColor(UiColor.rgba(pixel))),
                text(colorHex).padding(1, 0, 0, 0)
            );
        return box()
            .childGap(2)
            .children(
                colorBox,
                box().height(1).growWidth()
                    .style(style().backgroundColor(UiColor.LIGHT_GRAY.alpha(0.3f))),
                describeLeftClick(l("Copy Color")),
                extraTooltip
            );
    }

    @FunctionalInterface
    public interface Overlay {
        void render(RenderContext context, Rect imageBounds, Image image);
    }
}
