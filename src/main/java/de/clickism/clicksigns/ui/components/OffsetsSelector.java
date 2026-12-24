package de.clickism.clicksigns.ui.components;

import de.clickism.clicksigns.sign.RoadSign;
import de.clickism.clicksigns.util.Offsets;
import de.clickism.clickui.State;
import de.clickism.clickui.UiColor;
import de.clickism.clickui.UiComponent;
import de.clickism.clickui.UiElement;
import de.clickism.clickui.layout.Rect;
import de.clickism.clickui.render.RenderContext;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;
import java.util.function.IntFunction;

import static de.clickism.clicksigns.util.ComponentUtil.t;

/**
 * A UI component that allows the user to adjust 3D offsets along the X, Y, and Z axes.
 */
public class OffsetsSelector extends UiComponent<OffsetsSelector> implements CommonComponents {
    private static final String ZERO_ICON = "↔";
    private static final String POSITIVE_ICON = "→";
    private static final String NEGATIVE_ICON = "←";
    private static final int HEADER_SIZE = 14;
    private static final int WIDTH = 76;

    private final State<Offsets> offsets = state(Offsets.ZERO);
    private Consumer<Offsets> onOffsetsChange = offsets -> {};

    /**
     * Returns the current offsets.
     *
     * @return the current offsets
     */
    public Offsets offsets() {
        return offsets.get();
    }

    /**
     * Sets the current offsets and updates the UI.
     *
     * @param offsets the new offsets
     * @return this OffsetsSelector for method chaining
     */
    public OffsetsSelector offsets(Offsets offsets) {
        this.offsets.update(offsets);
        return this;
    }

    /**
     * Sets a listener that will be called whenever the offsets change.
     *
     * @param listener the listener to call when the offsets change
     * @return this OffsetsSelector for method chaining
     */
    public OffsetsSelector onOffsetsChange(Consumer<Offsets> listener) {
        this.onOffsetsChange = listener;
        return this;
    }

    @Override
    protected void build() {
        var current = offsets.get();
        this.vertical()
            .width(WIDTH)
            .childGap(4)
            .children(
                axisControl(0, UiColor.RED, t("clicksigns.overview.offsets.x"), current.x(), current::withX),
                axisControl(-90, UiColor.LIME, t("clicksigns.overview.offsets.y"), current.y(), current::withY),
                axisControl(135, UiColor.AQUA, t("clicksigns.overview.offsets.z"), current.z(), current::withZ),
                tinyButton(t("⏪", "clicksigns.overview.offsets.reset"))
                    .growWidth()
                    .buttonColor(UiColor.MAROON)
                    .disabled(current.isZero())
                    .onClick(event -> {
                        offsets.update(Offsets.ZERO);
                        onOffsetsChange.accept(Offsets.ZERO);
                    })
            );
    }

    private UiElement<?> axisControl(
        float iconDegrees,
        UiColor accentColor,
        Component tooltip,
        int value,
        IntFunction<Offsets> updater
    ) {
        return box()
            .horizontal()
            .growWidth()
            .childGap(4)
            .children(
                box()
                    .size(HEADER_SIZE)
                    .tooltip(tooltip)
                    .style(style()
                        .borderColorRight(accentColor.alpha(0.8f))
                        .backgroundColor(accentColor.alpha(0.15f))
                        .addPostRenderHook((context, el) -> {
                            renderAxisIcon(context, el.bounds(), value, iconDegrees);
                        })),
                new NumberControl()
                    .value(value)
                    .minValue(RoadSign.MIN_OFFSET)
                    .maxValue(RoadSign.MAX_OFFSET)
                    .changeAmount(1)
                    .fastChangeAmount(4)
                    .onValueChanged(newValue -> {
                        var updated = updater.apply(newValue);
                        offsets.update(updated);
                        onOffsetsChange.accept(updated);
                    })
            );
    }

    private void renderAxisIcon(RenderContext context, Rect bounds, int value, float degrees) {
        var icon = value == 0
            ? ZERO_ICON
            : value > 0
                ? POSITIVE_ICON
                : NEGATIVE_ICON;
        var centerX = bounds.x() + bounds.width() / 2;
        var centerY = bounds.y() + bounds.height() / 2;

        var graphics = context.graphics();
        graphics.push();
        graphics.rotateDegreesAbout(centerX, centerY, degrees);
        var font = context.font();
        var iconWidth = font.width(icon);
        var iconHeight = font.lineHeight;
        // Shift positive arrow by +1px so its head aligns pixel-for-pixel with ↔ (which is 8px vs →'s 7px)
        var xOffset = value > 0 ? 1 : 0;
        graphics.text(
            icon,
            centerX - iconWidth / 2 + xOffset,
            centerY - iconHeight / 2,
            UiColor.WHITE.alpha(0.9f).color(),
            false
        );
        graphics.pop();
    }
}
