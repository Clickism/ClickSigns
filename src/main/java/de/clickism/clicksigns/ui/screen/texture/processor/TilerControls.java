package de.clickism.clicksigns.ui.screen.texture.processor;

import de.clickism.clicksigns.sign.color.ColorResolver;
import de.clickism.clicksigns.sign.RoadSign;
import de.clickism.clicksigns.sign.texture.source.TextureProcessor;
import de.clickism.clicksigns.sign.texture.source.processors.Tiler;
import de.clickism.clicksigns.ui.components.NumberControl;
import de.clickism.clicksigns.ui.editable.Editable;
import de.clickism.clicksigns.ui.screen.texture.EditableTextureSource;
import de.clickism.clicksigns.util.Insets;
import de.clickism.clickui.UiElement;

import java.util.function.BiFunction;

import static de.clickism.clicksigns.util.ComponentUtil.t;

public class TilerControls extends ProcessorControls<Tiler, TilerControls> {
    public TilerControls(EditableTextureSource textureSource, ColorResolver colorResolver, Editable<TextureProcessor> processor) {
        super(textureSource, colorResolver, processor);
    }

    @Override
    protected UiElement<?> controls() {
        var tiler = processor.current();
        var insets = tiler.insets();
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
                            .onValueChanged(newValue -> {
                                textureSource.updateProcessor(
                                    processor.id(),
                                    p -> ((Tiler) p).withOutputSize(((Tiler) p).outputWidth(), newValue)
                                );
                            })
                    )
                ),
                withHeader(
                    t("Insets"),
                    row(
                        insetControl("clicksigns.texture.processor.tiler.left", insets.left(), Insets::withLeft),
                        insetControl("clicksigns.texture.processor.tiler.right", insets.right(), Insets::withRight),
                        insetControl("clicksigns.texture.processor.tiler.top", insets.top(), Insets::withTop),
                        insetControl("clicksigns.texture.processor.tiler.bottom", insets.bottom(), Insets::withBottom)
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

    private UiElement<?> insetControl(String translationKey, int value, BiFunction<Insets, Integer, Insets> updater) {
        return withHeader(
            t(translationKey),
            new NumberControl()
                .value(value)
                .minValue(0)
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
