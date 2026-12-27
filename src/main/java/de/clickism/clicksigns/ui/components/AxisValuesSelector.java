package de.clickism.clicksigns.ui.components;

import de.clickism.clicksigns.sign.RoadSign;
import de.clickism.clicksigns.util.AxisValues;
import de.clickism.clickui.State;
import de.clickism.clickui.UiColor;
import de.clickism.clickui.UiComponent;
import de.clickism.clickui.UiElement;
import de.clickism.clickui.layout.Rect;
import de.clickism.clickui.render.RenderContext;
import net.minecraft.network.chat.Component;

import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.ToIntFunction;

import static de.clickism.clicksigns.util.ComponentUtil.l;
import static de.clickism.clicksigns.util.ComponentUtil.t;

/**
 * A UI component that allows the user to adjust {@link AxisValues} along three axes.
 */
public class AxisValuesSelector extends UiComponent<AxisValuesSelector> implements CommonComponents {
    private static final String ZERO_ICON = "↔";
    private static final String POSITIVE_ICON = "→";
    private static final String NEGATIVE_ICON = "←";
    private static final int HEADER_SIZE = 14;
    private static final int WIDTH = 84;

    private final State<AxisValues> value = state(AxisValues.ZERO);
    private Consumer<AxisValues> onValueChange = value -> {};

    private final AxisConfig firstAxis;
    private final AxisConfig secondAxis;
    private final AxisConfig thirdAxis;
    private final int minValue;
    private final int maxValue;
    private final int changeAmount;
    private final int fineChangeAmount;
    private final int fastChangeAmount;
    private final Component unit;

    private AxisValuesSelector(
        AxisConfig firstAxis,
        AxisConfig secondAxis,
        AxisConfig thirdAxis,
        int minValue,
        int maxValue,
        int changeAmount,
        int fineChangeAmount,
        int fastChangeAmount,
        Component unit
    ) {
        this.firstAxis = firstAxis;
        this.secondAxis = secondAxis;
        this.thirdAxis = thirdAxis;
        this.minValue = minValue;
        this.maxValue = maxValue;
        this.changeAmount = changeAmount;
        this.fineChangeAmount = fineChangeAmount;
        this.fastChangeAmount = fastChangeAmount;
        this.unit = unit;
    }

    /**
     * Creates a selector configured for road sign pixel offsets.
     */
    public static AxisValuesSelector forOffsets() {
        return new AxisValuesSelector(
            new AxisConfig(0, UiColor.RED, t("clicksigns.overview.offsets.x"), AxisValues::x, AxisValues::withX),
            new AxisConfig(-90, UiColor.LIME, t("clicksigns.overview.offsets.y"), AxisValues::y, AxisValues::withY),
            new AxisConfig(135, UiColor.AQUA, t("clicksigns.overview.offsets.z"), AxisValues::z, AxisValues::withZ),
            RoadSign.MIN_OFFSET,
            RoadSign.MAX_OFFSET,
            1,
            0,
            4,
            l("px")
        );
    }

    /**
     * Creates a selector configured for road sign 3D rotation in degrees.
     */
    public static AxisValuesSelector forRotation() {
        return new AxisValuesSelector(
            new AxisConfig(0, UiColor.LIME, t("clicksigns.overview.rotation.y"), AxisValues::y, AxisValues::withY),
            new AxisConfig(-90, UiColor.RED, t("clicksigns.overview.rotation.x"), AxisValues::x, AxisValues::withX),
            new AxisConfig(135, UiColor.AQUA, t("clicksigns.overview.rotation.z"), AxisValues::z, AxisValues::withZ),
            RoadSign.MIN_ROTATION,
            RoadSign.MAX_ROTATION,
            15,
            1,
            0,
            l("°")
        );
    }

    /**
     * Returns the current value.
     *
     * @return the current value
     */
    public AxisValues value() {
        return value.get();
    }

    /**
     * Sets the current value and updates the UI.
     *
     * @param value the new value
     * @return this AxisValuesSelector for method chaining
     */
    public AxisValuesSelector value(AxisValues value) {
        this.value.update(value);
        return this;
    }

    /**
     * Sets a listener that will be called whenever the value changes.
     *
     * @param listener the listener to call when the value changes
     * @return this AxisValuesSelector for method chaining
     */
    public AxisValuesSelector onValueChange(Consumer<AxisValues> listener) {
        this.onValueChange = listener;
        return this;
    }

    @Override
    protected void build() {
        var current = value.get();
        this.vertical()
            .width(WIDTH)
            .childGap(4)
            .children(
                axisControl(firstAxis, current),
                axisControl(secondAxis, current),
                axisControl(thirdAxis, current),
                tinyButton(t("⏪", "clicksigns.overview.reset"))
                    .growWidth()
                    .buttonColor(UiColor.MAROON)
                    .disabled(current.isZero())
                    .onClick(event -> {
                        value.update(AxisValues.ZERO);
                        onValueChange.accept(AxisValues.ZERO);
                    })
            );
    }

    private UiElement<?> axisControl(AxisConfig axis, AxisValues current) {
        int axisValue = axis.getter.applyAsInt(current);
        return box()
            .horizontal()
            .growWidth()
            .childGap(4)
            .children(
                box()
                    .size(HEADER_SIZE)
                    .tooltip(axis.tooltip)
                    .style(style()
                        .borderColorRight(axis.accentColor.alpha(0.8f))
                        .backgroundColor(axis.accentColor.alpha(0.15f))
                        .addPostRenderHook((context, el) -> {
                            renderAxisIcon(context, el.bounds(), axisValue, axis.iconDegrees);
                        })),
                new NumberControl()
                    .value(axisValue)
                    .minValue(minValue)
                    .maxValue(maxValue)
                    .changeAmount(changeAmount)
                    .fineChangeAmount(fineChangeAmount)
                    .fastChangeAmount(fastChangeAmount)
                    .unit(unit)
                    .onValueChanged(newValue -> {
                        var updated = axis.updater.apply(current, newValue);
                        value.update(updated);
                        onValueChange.accept(updated);
                    })
            );
    }

    private void renderAxisIcon(RenderContext context, Rect bounds, int axisValue, float degrees) {
        var icon = axisValue == 0
            ? ZERO_ICON
            : axisValue > 0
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
        var xOffset = axisValue > 0 ? 1 : 0;
        graphics.text(
            icon,
            centerX - iconWidth / 2 + xOffset,
            centerY - iconHeight / 2,
            UiColor.WHITE.alpha(0.9f).color(),
            false
        );
        graphics.pop();
    }

    private record AxisConfig(
        float iconDegrees,
        UiColor accentColor,
        Component tooltip,
        ToIntFunction<AxisValues> getter,
        BiFunction<AxisValues, Integer, AxisValues> updater
    ) {}
}
