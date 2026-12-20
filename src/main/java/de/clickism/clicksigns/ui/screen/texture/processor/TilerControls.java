package de.clickism.clicksigns.ui.screen.texture.processor;

import de.clickism.clicksigns.sign.color.ColorResolver;
import de.clickism.clicksigns.sign.RoadSign;
import de.clickism.clicksigns.sign.texture.source.TextureProcessor;
import de.clickism.clicksigns.sign.texture.source.processors.Tiler;
import de.clickism.clicksigns.ui.components.ImageWithPicker;
import de.clickism.clicksigns.ui.components.NumberControl;
import de.clickism.clicksigns.ui.editable.Editable;
import de.clickism.clicksigns.ui.screen.texture.EditableTextureSource;
import de.clickism.clicksigns.util.Insets;
import de.clickism.clickui.State;
import de.clickism.clickui.UiElement;

import java.util.function.BiFunction;

import static de.clickism.clicksigns.util.ComponentUtil.t;

public class TilerControls extends ProcessorControls<Tiler, TilerControls> {
    private final State<Boolean> tileHorizontal;
    private final State<Boolean> tileVertical;

    public TilerControls(EditableTextureSource textureSource, ColorResolver colorResolver, Editable<TextureProcessor> processor) {
        super(textureSource, colorResolver, processor);
        this.tileHorizontal = state(this.processor.current().tileHorizontal());
        this.tileVertical = state(this.processor.current().tileVertical());
    }

    @Override
    protected UiElement<?> controls() {
        var current = textureSource.processor(processor.id());
        var tiler = current != null
            ? (Tiler) current.current()
            : processor.current();
        var insets = tiler.insets();
        boolean horizontal = tileHorizontal.get();
        boolean vertical = tileVertical.get();
        return box()
            .growWidth()
            .childGap(4)
            .children(
                row(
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
                ),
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
                    controls(
                        box()
                            .growWidth()
                            .childGap(4)
                            .children(
                                row(
                                    insetControl("clicksigns.texture.processor.tiler.left", insets.left(), horizontal, Insets::withLeft),
                                    insetControl("clicksigns.texture.processor.tiler.right", insets.right(), horizontal, Insets::withRight)
                                ),
                                row(
                                    insetControl("clicksigns.texture.processor.tiler.top", insets.top(), vertical, Insets::withTop),
                                    insetControl("clicksigns.texture.processor.tiler.bottom", insets.bottom(), vertical, Insets::withBottom)
                                )
                            ),

                        // Preview
                        new ImageWithPicker(textureSource.beforeProcessor(processor.id()), colorResolver, PREVIEW_SIZE)
                            .size(PREVIEW_SIZE)
                    )
                )
            );
    }

    private UiElement<?> row(UiElement<?>... elements) {
        return box()
            .growWidth()
            .horizontal()
            .childGap(4)
            .children(elements);
    }

    private UiElement<?> insetControl(String translationKey, int value, boolean allowInput, BiFunction<Insets, Integer, Insets> updater) {
        return withHeader(
            t(translationKey),
            new NumberControl()
                .value(value)
                .minValue(0)
                .allowInput(allowInput)
                .onValueChanged(newValue -> {
                    textureSource.updateProcessor(
                        processor.id(),
                        p -> {
                            var tiler = (Tiler) p;
                            return tiler.withInsets(updater.apply(tiler.insets(), newValue));
                        }
                    );
                })
        );
    }
}
