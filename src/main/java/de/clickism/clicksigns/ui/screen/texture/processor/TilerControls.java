package de.clickism.clicksigns.ui.screen.texture.processor;

import com.demonwav.mcdev.annotations.Translatable;
import de.clickism.clicksigns.sign.color.ColorResolver;
import de.clickism.clicksigns.sign.RoadSign;
import de.clickism.clicksigns.sign.texture.source.Image;
import de.clickism.clicksigns.sign.texture.source.TextureProcessor;
import de.clickism.clicksigns.sign.texture.source.processors.Tiler;
import de.clickism.clicksigns.ui.components.ImageWithPicker;
import de.clickism.clicksigns.ui.components.NumberControl;
import de.clickism.clicksigns.ui.editable.Editable;
import de.clickism.clicksigns.ui.screen.texture.EditableTextureSource;
import de.clickism.clicksigns.util.Insets;
import de.clickism.clickui.State;
import de.clickism.clickui.UiColor;
import de.clickism.clickui.UiElement;
import de.clickism.clickui.layout.Rect;
import de.clickism.clickui.render.RenderContext;
import net.minecraft.util.Mth;

import java.util.function.BiFunction;

import static de.clickism.clicksigns.ui.UiConstants.INACTIVE_ALPHA;
import static de.clickism.clicksigns.util.ComponentUtil.t;

public class TilerControls extends ProcessorControls<Tiler, TilerControls> {
    public static final UiColor LEFT_INSET_COLOR = UiColor.RED;
    public static final UiColor RIGHT_INSET_COLOR = UiColor.TEAL;
    public static final UiColor TOP_INSET_COLOR = UiColor.LIME;
    public static final UiColor BOTTOM_INSET_COLOR = UiColor.ORANGE;

    private final State<Boolean> tileHorizontal;
    private final State<Boolean> tileVertical;
    private final State<Boolean> advancedControls = state(false);

    public TilerControls(EditableTextureSource textureSource, ColorResolver colorResolver, Editable<TextureProcessor> processor) {
        super(textureSource, colorResolver, processor);
        this.tileHorizontal = state(this.processor.current().tileHorizontal());
        this.tileVertical = state(this.processor.current().tileVertical());
    }

    @Override
    protected UiElement<?> controls() {
        var tiler = currentTiler();
        boolean horizontal = tileHorizontal.get();
        boolean vertical = tileVertical.get();
        return box()
            .growWidth()
            .childGap(4)
            .children(
                row(
                    withHeader(
                        t("clicksigns.texture.processor.width"),
                        new NumberControl()
                            .value(tiler.outputWidth())
                            .changeAmount(8)
                            .fineChangeAmount(1)
                            .minValue(RoadSign.MIN_SIGN_SIZE.width())
                            .maxValue(RoadSign.MAX_SIGN_SIZE.width())
                            .allowInput(horizontal)
                            .onValueChanged(newValue -> {
                                textureSource.updateProcessor(
                                    processor.id(),
                                    p -> ((Tiler) p).withOutputSize(newValue, ((Tiler) p).outputHeight())
                                );
                            })
                    ),
                    withHeader(
                        t("clicksigns.texture.processor.height"),
                        new NumberControl()
                            .value(tiler.outputHeight())
                            .changeAmount(8)
                            .fineChangeAmount(1)
                            .minValue(RoadSign.MIN_SIGN_SIZE.height())
                            .maxValue(RoadSign.MAX_SIGN_SIZE.height())
                            .allowInput(vertical)
                            .onValueChanged(newValue -> {
                                textureSource.updateProcessor(
                                    processor.id(),
                                    p -> ((Tiler) p).withOutputSize(((Tiler) p).outputWidth(), newValue)
                                );
                            })
                    )
                ),
                withHeader(
                    t("clicksigns.texture.processor.tiler.insets"),
                    header -> row(
                        header,
                        button(t("✎", "clicksigns.ui.textures.edit"))
                            .style(style()
                                .fontScale(0.75f)
                                .alpha(advancedControls.get()
                                    ? 1f
                                    : INACTIVE_ALPHA))
                            .height(13)
                            .onClick(event -> advancedControls.update(!advancedControls.get()))
                    ),
                    advancedControls.get()
                        ? insetControls(tiler, horizontal, vertical)
                        : null
                )
            );
    }

    private Tiler currentTiler() {
        var current = textureSource.processor(processor.id());
        return current != null
            ? (Tiler) current.current()
            : processor.current();
    }

    private UiElement<?> axisControls(boolean horizontal, boolean vertical) {
        return row(
            checkboxWithText(
                t("clicksigns.texture.processor.tiler.horizontal"),
                horizontal,
                checked -> {
                    textureSource.updateProcessor(
                        processor.id(),
                        p -> ((Tiler) p).withTileHorizontal(checked)
                    );
                    tileHorizontal.update(checked);
                }
            ),
            checkboxWithText(
                t("clicksigns.texture.processor.tiler.vertical"),
                vertical,
                checked -> {
                    textureSource.updateProcessor(
                        processor.id(),
                        p -> ((Tiler) p).withTileVertical(checked)
                    );
                    tileVertical.update(checked);
                }
            )
        );
    }

    private UiElement<?> insetControls(Tiler tiler, boolean horizontal, boolean vertical) {
        var insets = tiler.insets();
        var beforeSource = textureSource.beforeProcessor(processor.id());
        var inputImage = beforeSource.resolveImage(colorResolver);
        int inputWidth = inputImage.width();
        int inputHeight = inputImage.height();

        var maxInsetLeft = maxInset(inputWidth, insets.right());
        var maxInsetRight = maxInset(inputWidth, insets.left());
        var maxInsetTop = maxInset(inputHeight, insets.bottom());
        var maxInsetBottom = maxInset(inputHeight, insets.top());

        return column(
            row(
                box()
                    .growWidth()
                    .childGap(4)
                    .children(
                        row(
                            insetControl("clicksigns.texture.processor.tiler.left", insets.left(), maxInsetLeft, horizontal, LEFT_INSET_COLOR, Insets::withLeft),
                            insetControl("clicksigns.texture.processor.tiler.right", insets.right(), maxInsetRight, horizontal, RIGHT_INSET_COLOR, Insets::withRight)
                        ),
                        row(
                            insetControl("clicksigns.texture.processor.tiler.top", insets.top(), maxInsetTop, vertical, TOP_INSET_COLOR, Insets::withTop),
                            insetControl("clicksigns.texture.processor.tiler.bottom", insets.bottom(), maxInsetBottom, vertical, BOTTOM_INSET_COLOR, Insets::withBottom)
                        )
                    ),
                // Tile Base Preview
                new ImageWithPicker(beforeSource, colorResolver, PREVIEW_SIZE)
                    .size(PREVIEW_SIZE)
                    .overlay((context, bounds, image) -> renderInsetsOverlay(context, bounds, image, currentTiler()))
            ),
            // Axis controls
            axisControls(horizontal, vertical)
        );
    }

    private static int maxInset(int imageSize, int oppositeInset) {
        return imageSize >= 0
            ? Math.max(0, imageSize - Math.max(0, oppositeInset))
            : Integer.MAX_VALUE;
    }

    private UiElement<?> insetControl(
        @Translatable String translationKey,
        int value,
        int maxValue,
        boolean allowInput,
        UiColor accentColor,
        BiFunction<Insets, Integer, Insets> updater
    ) {
        var header = box()
            .padding(3, 0, 2, 0)
            .growWidth()
            .alignCenter()
            .style(style()
                .borderColorBottom(accentColor.alpha(allowInput
                    ? 0.85f
                    : 0.25f))
                .backgroundColor(accentColor.alpha(allowInput
                    ? 0.15f
                    : 0.05f)))
            .children(
                text(t(translationKey))
                    .style(style()
                        .fontScale(0.75f)
                        .alpha(allowInput
                            ? 0.9f
                            : 0.45f))
            );
        return box()
            .growWidth()
            .childGap(4)
            .children(
                header,
                new NumberControl()
                    .value(value)
                    .minValue(0)
                    .maxValue(maxValue)
                    .allowInput(allowInput)
                    .onValueChanged(newValue -> {
                        textureSource.updateProcessor(
                            processor.id(),
                            p -> {
                                var tiler = (Tiler) p;
                                return tiler.withInsets(updater.apply(tiler.insets(), newValue));
                            }
                        );
                        invalidateTree();
                    })
            );
    }

    public static void renderInsetsOverlay(RenderContext context, Rect bounds, Image image, Tiler tiler) {
        if (bounds.isEmpty() || image.width() <= 0 || image.height() <= 0) {
            return;
        }
        var graphics = context.graphics();
        var insets = tiler.insets();
        int x = bounds.x();
        int y = bounds.y();
        int w = bounds.width();
        int h = bounds.height();

        if (tiler.tileHorizontal()) {
            int imgW = image.width();
            int leftPx = Mth.clamp(insets.left(), 0, imgW);
            int rightPx = Mth.clamp(insets.right(), 0, imgW);
            if (leftPx > 0) {
                int x2 = Math.max(x + 1, x + Math.round(w * (leftPx / (float) imgW)));
                graphics.fill(x, y, x2, y + h, LEFT_INSET_COLOR.alpha(0.3f).color());
                graphics.fill(x2 - 1, y, x2, y + h, LEFT_INSET_COLOR.alpha(0.9f).color());
            }
            if (rightPx > 0) {
                int x1 = Math.min(x + w - 1, x + Math.round(w * ((imgW - rightPx) / (float) imgW)));
                graphics.fill(x1, y, x + w, y + h, RIGHT_INSET_COLOR.alpha(0.3f).color());
                graphics.fill(x1, y, x1 + 1, y + h, RIGHT_INSET_COLOR.alpha(0.9f).color());
            }
        }

        if (tiler.tileVertical()) {
            int imgH = image.height();
            int topPx = Mth.clamp(insets.top(), 0, imgH);
            int bottomPx = Mth.clamp(insets.bottom(), 0, imgH);
            if (topPx > 0) {
                int y2 = Math.max(y + 1, y + Math.round(h * (topPx / (float) imgH)));
                graphics.fill(x, y, x + w, y2, TOP_INSET_COLOR.alpha(0.3f).color());
                graphics.fill(x, y2 - 1, x + w, y2, TOP_INSET_COLOR.alpha(0.9f).color());
            }
            if (bottomPx > 0) {
                int y1 = Math.min(y + h - 1, y + Math.round(h * ((imgH - bottomPx) / (float) imgH)));
                graphics.fill(x, y1, x + w, y + h, BOTTOM_INSET_COLOR.alpha(0.3f).color());
                graphics.fill(x, y1, x + w, y1 + 1, BOTTOM_INSET_COLOR.alpha(0.9f).color());
            }
        }
    }
}
