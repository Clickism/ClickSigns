package de.clickism.clicksigns.ui.screen.editor;

import de.clickism.clicksigns.sign.Alignment;
import de.clickism.clicksigns.sign.element.*;
import de.clickism.clicksigns.sign.texture.TextureType;
import de.clickism.clicksigns.ui.UiConstants;
import de.clickism.clicksigns.ui.components.*;
import de.clickism.clicksigns.util.Scale;
import de.clickism.clicksigns.util.Size;
import de.clickism.clickui.UiColor;
import de.clickism.clickui.UiComponent;
import de.clickism.clickui.UiElement;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import static de.clickism.clicksigns.util.ComponentUtil.l;
import static de.clickism.clicksigns.util.ComponentUtil.t;

/**
 * The element controls, meant for editing the selected element.
 */
class SignElementControls extends UiComponent<SignElementControls> implements CommonComponents {
    private final SignEditorContext context;

    public SignElementControls(SignEditorContext context) {
        this.context = context;
    }

    @Override
    protected void build() {
        childGap(4);

        var editableElement = context.selected();
        if (editableElement == null) {
            addInfo();
            return;
        }
        add(fancyHeader(t("clicksigns.editor.element.header")));

        // Text controls
        var element = editableElement.current();
        var id = editableElement.id();
        if (element instanceof TextElement text) {
            addTextControls(text, id);
        }
        if (element instanceof PlateElement plate) {
            addPlateControls(plate, id);
        }
        if (element instanceof SymbolElement symbol) {
            addSymbolControls(symbol, id);
        }

        add(box().growHeight()); // Spacer

        addCommonControls(element, id);
    }

    private void addInfo() {
        add(fancyHeader(t("clicksigns.editor.info.header")));
        add(box()
            .grow()
            .childGap(4)
            .children(
                box(), // Spacer
                // None selected
                box()
                    .growWidth()
                    .padding(8)
                    .style(style()
                        .backgroundColor(UiColor.BLACK_A20))
                    .children(
                        paragraph(t("clicksigns.editor.info.noneSelected"))
                            .alignTextCenter()
                    ),
                box(), // Spacer
                box()
                    .growWidth()
                    .padding(8)
                    .style(style()
                        .backgroundColor(UiColor.BLACK_A20))
                    .children(
                        paragraph(t("clicksigns.editor.info.noneSelected.description"))
                    ),
                box().grow(), // Spacer
                // Controls
                smallHeader(t("clicksigns.editor.info.controls.header")),
                box()
                    .growWidth()
                    .padding(4)
                    .childGap(4)
                    .style(style()
                        .backgroundColor(UiColor.BLACK_A20))
                    .children(
                        describeLeftClick(t("clicksigns.editor.info.controls.select")),
                        describeAction(action(t("clicksigns.ui.drag")),
                            t("clicksigns.editor.info.controls.move")),
                        describeAction(action(t("clicksigns.ui.ctrl"), l("C")),
                            t("clicksigns.editor.info.controls.copy")),
                        describeAction(action(t("clicksigns.ui.ctrl"), l("V")),
                            t("clicksigns.editor.info.controls.paste")),
                        describeAction(action(t("clicksigns.ui.ctrl"), l("D")),
                            t("clicksigns.editor.info.controls.duplicate")),
                        describeAction(action(t("clicksigns.ui.ctrl"), l("A")),
                            t("clicksigns.editor.info.controls.selectAll")),
                        describeAction(action(t("clicksigns.ui.delete")),
                            t("clicksigns.editor.info.controls.delete"))
                    ),
                smallHeader(l("Tips")),
                box()
                    .childGap(4)
                    .growWidth()
                    .children(
                        tip(t("clicksigns.editor.info.tips.numberControls")),
                        tip(t("clicksigns.editor.info.tips.multipleElements"))
                    )
            ));
    }

    private UiElement<?> tip(Component text) {
        return box()
            .growWidth()
            .padding(8)
            .style(style()
                .backgroundColor(UiColor.BLACK_A20))
            .children(
                smallParagraph(text)
            );
    }

    private void addTextControls(TextElement text, UUID id) {
        add(smallHeader(t("clicksigns.editor.element.text.textColor")));
        var colorResolver = context.roadSign().colorResolver();
        // Foreground color
        var style = text.style();
        add(memo(
            id + "-text-color",
            () -> new ColorField(colorResolver)
                .value(style.color()))
            .onColorChanged(newColor -> {
                context.roadSign().updateTextElement(id, element ->
                    element.withStyle(s -> s.withColor(newColor)));
            }));

        // Background color
        add(smallHeader(t("clicksigns.editor.element.text.backgroundColor")).padding(0));
        add(memo(
            id + "-bg-color",
            () -> new ColorField(colorResolver)
                .value(style.backgroundColor().orElse("")))
            .onColorChanged(newColor -> {
                context.roadSign().updateTextElement(id, element ->
                    element.withStyle(s -> s.withBackgroundColor(newColor)));
            }));
        add(smallHeader(t("clicksigns.editor.element.text.outlineColor")));
        // Outline color
        add(memo(
            id + "-outline-color",
            () -> new ColorField(colorResolver)
                .value(style.outlineColor().orElse("")))
            .onColorChanged(newColor -> {
                context.roadSign().updateTextElement(id, element ->
                    element.withStyle(s -> s.withOutlineColor(newColor)));
            }));

        // Outline Width
        if (style.outlineColor().isPresent()) {
            add(smallHeader(t("clicksigns.editor.element.text.outlineWidth")).padding(0));
            add(memo(id + "-outline-width", () -> new NumberControl()
                .value(style.outlineWidth())
                .unit(l("pt"))
                .minValue(1) // Don't allow 0
                .maxValue(TextStyle.MAX_OUTLINE_WIDTH)
                .onValueChanged(newWidth -> {
                    context.roadSign().updateTextElement(id, element ->
                        element.withStyle(s -> s.withOutlineWidth(newWidth)));
                })
            ));
        }

        // Padding
        if (style.isPaddingShown()) {
            add(smallHeader(t("clicksigns.editor.element.text.padding")));
            add(memo(id + "-padding", () -> new SizeControls(new Size(style.paddingX(), style.paddingY()))
                .minSize(new Size(0, 0))
                .maxSize(new Size(TextStyle.MAX_PADDING, TextStyle.MAX_PADDING))
                .widthHeader(t("clicksigns.editor.element.text.padding.horizontal"))
                .heightHeader(t("clicksigns.editor.element.text.padding.vertical"))
                .unit(l("pt"))
                .changeAmount(1)
                .fineChangeAmount(0)
                .onSizeChanged(newPadding -> {
                    context.roadSign().updateTextElement(id,
                        element -> element.withStyle(s -> s
                            .withPaddingX(newPadding.width())
                            .withPaddingY(newPadding.height())));
                })));
        }

        // Scale
        add(smallHeader(t("clicksigns.editor.element.text.fontSize")));
        add(memo(id + "-font-size", () -> new NumberControl()
            .unit(l("pt"))
            .changeAmount(1)
            .fastChangeAmount(4)
            .minValue(TextElement.MIN_TEXT_PT)
            .maxValue(TextElement.MAX_TEXT_PT)
            .value((int) TextElement.scaleToPt(text.scale())) // Convert scale to pt
            .onValueChanged(newPt -> {
                var newScale = TextElement.scaleFromPt(newPt); // Convert pt to scale
                context.roadSign().updateTextElement(id, element ->
                    element.withScale(newScale));
            })
        ));

        if (text.lines().size() > 1) {
            // Line Controls
            add(smallHeader(t("clicksigns.editor.element.text.lineAlignment")).padding(0));
            add(memo(id + "-line-alignment", () -> new AlignmentSelector()
                .alignment(switch (text.style().textAlignment()) {
                    case LEFT -> Alignment.TEXT_LEFT;
                    case CENTER -> Alignment.TEXT_CENTER;
                    case RIGHT -> Alignment.TEXT_RIGHT;
                })
                .textOnly(true)
                .onAlignmentChange(newAlignment -> {
                    context.roadSign().updateTextElement(id, element ->
                        element.withStyle(s -> s
                            .withTextAlignment(switch (newAlignment) {
                                case TOP_LEFT -> TextStyle.TextAlignment.LEFT;
                                case TOP_CENTER -> TextStyle.TextAlignment.CENTER;
                                case TOP_RIGHT -> TextStyle.TextAlignment.RIGHT;
                                default -> s.textAlignment();
                            })));
                })
            ));

            add(smallHeader(t("clicksigns.editor.element.text.lineGap")).padding(0));
            add(memo(id + "-line-gap", () -> new NumberControl()
                .unit(l("pt"))
                .changeAmount(1)
                .fastChangeAmount(4)
                .minValue(0)
                .maxValue(20)
                .value(text.style().lineGap())
                .onValueChanged(newGap -> {
                    context.roadSign().updateTextElement(id, element ->
                        element.withStyle(s -> s.withLineGap(newGap)));
                })
            ));
        }

        // Formattings
        add(smallHeader(t("clicksigns.editor.element.text.formatting")));
        children(
            checkboxWithText(
                t("clicksigns.editor.element.text.formatting.bold"),
                text.style().isBold(),
                checked -> {
                    context.roadSign().updateTextElement(id, element ->
                        element.withStyle(s -> s.setFormatting(TextStyle.Formatting.BOLD, checked)));
                }
            ),
            checkboxWithText(
                t("clicksigns.editor.element.text.formatting.italic"),
                text.style().isItalic(),
                checked -> {
                    context.roadSign().updateTextElement(id, element ->
                        element.withStyle(s -> s.setFormatting(TextStyle.Formatting.ITALIC, checked)));
                }
            ),
            checkboxWithText(
                t("clicksigns.editor.element.text.formatting.underline"),
                text.style().isUnderline(),
                checked -> {
                    context.roadSign().updateTextElement(id, element ->
                        element.withStyle(s -> s.setFormatting(TextStyle.Formatting.UNDERLINE, checked)));
                }
            ),
            checkboxWithText(
                t("clicksigns.editor.element.text.formatting.strikethrough"),
                text.style().isStrikethrough(),
                checked -> {
                    context.roadSign().updateTextElement(id, element ->
                        element.withStyle(s -> s.setFormatting(TextStyle.Formatting.STRIKETHROUGH, checked)));
                }
            )
        );
    }

    private void addPlateControls(PlateElement plate, UUID id) {
        add(smallHeader(t("clicksigns.editor.element.plate.textures")));

        var roadSign = context.roadSign();
        add(checkboxWithText(
            t("clicksigns.editor.element.plate.matchSignTextures"),
            plate.matchSignTextures(),
            checked -> {
                roadSign.updatePlateElement(id, element ->
                    element
                        // Make sure textures match again
                        .withFrontSource(roadSign.frontSource().resize(element.size()))
                        .withBackSource(roadSign.backSource().resize(element.size()))
                        .withMatchSignTextures(checked));
            }
        ));

        if (!plate.matchSignTextures()) {
            // Show texture options
            add(new TwoSidedTextureButton(
                plate.frontSource(),
                plate.backSource(),
                roadSign.colorResolver(),
                TextureType.SIGN_TEXTURES,
                plate.size()
            )
                .onFrontSelected(source -> {
                    roadSign.updatePlateElement(id, element ->
                        element.withFrontSource(source));
                })
                .onBackSelected(source -> {
                    roadSign.updatePlateElement(id, element ->
                        element.withBackSource(source));
                })
                .maskBack());
        }

        add(smallHeader(t("clicksigns.editor.element.plate.size")));
        boolean canResizeWidth = plate.frontSource().isHorizontallyResizable();
        boolean canResizeHeight = plate.frontSource().isVerticallyResizable();
        add(memo(id + "-plate-size-" + canResizeWidth + "-" + canResizeHeight, () -> new SizeControls(plate.size())
            .minSize(PlateElement.MIN_PLATE_SIZE)
            .maxSize(PlateElement.MAX_PLATE_SIZE)
            .changeAmount(8)
            .fineChangeAmount(1)
            .allowInput(canResizeWidth, canResizeHeight)
            .onSizeChanged(newSize -> {
                context.roadSign().updatePlateElement(id,
                    element -> {
                        var newFront = element.frontSource().resize(newSize);
                        var frontTexture = newFront.resolve(roadSign.colorResolver());
                        var newBack = element.backSource().resize(frontTexture.width(), frontTexture.height());
                        return element.withFrontSource(newFront).withBackSource(newBack);
                    });
            })
        ));

        if (!plate.matchSignTextures() && plate.frontSource().isHorizontallyAsymmetric(roadSign.colorResolver())) {
            add(button(t("⇄", "clicksigns.ui.textures.flip"))
                .buttonColor(UiColor.TEAL)
                .growWidth()
                .height(14)
                .style(style()
                    .fontScale(0.8f))
                .onClick(event -> {
                    roadSign.updatePlateElement(id, element ->
                        element.withFrontSource(element.frontSource().flippedHorizontally()));
                }));
        }
    }

    private void addSymbolControls(SymbolElement symbol, UUID id) {
        var roadSign = context.roadSign();
        var colorResolver = roadSign.colorResolver();

        // Texture selection
        add(smallHeader(t("clicksigns.editor.element.symbol.symbol")));
        var symbolBox = box()
            .childGap(4)
            .alignCenter()
            .children(
                new TextureButton(
                    symbol.textureSource(),
                    roadSign.frontSource(),
                    colorResolver,
                    List.of(TextureType.SYMBOL)
                )
                    .onTextureSelected(texture -> {
                        roadSign.updateSymbolElement(
                            id,
                            element -> element.withTextureSourceAndDefaultScale(texture)
                        );
                    })
                    .onTextureEdited(texture -> {
                        roadSign.updateSymbolElement(
                            id,
                            element -> element.withTextureSource(texture)
                        );
                    })
            );
        if (symbol.textureSource().isHorizontallyAsymmetric(colorResolver)) {
            symbolBox.add(button(t("⇄", "clicksigns.ui.textures.flip"))
                .buttonColor(UiColor.TEAL)
                .growWidth()
                .height(14)
                .style(style()
                    .fontScale(0.8f))
                .onClick(event -> {
                    roadSign.updateSymbolElement(
                        id,
                        element -> element.withTextureSource(element.textureSource().flippedHorizontally())
                    );
                }));
        }
        add(symbolBox);

        // Scale
        var lockScale = memo(id + "-lock-scale", () -> state(symbol.scale().isUniform()));
        if (!symbol.scale().isUniform() && lockScale.get()) {
            lockScale.update(false);
        }
        boolean locked = lockScale.get();

        add(withHeader(
            t("clicksigns.editor.element.symbol.scale"),
            header -> row(
                header,
                button(locked
                    ? t("🖇", "clicksigns.editor.element.symbol.scale.unlink")
                    : t("🖇", "clicksigns.editor.element.symbol.scale.link"))
                    .style(style()
                        .fontScale(0.75f)
                        .alpha(locked
                            ? UiConstants.INACTIVE_ALPHA
                            : 1f))
                    .height(13)
                    .onClick(event -> {
                        if (locked) {
                            lockScale.update(false);
                        } else {
                            lockScale.update(true);
                            // Enforce uniform scale by setting both x and y to the current x scale
                            if (!symbol.scale().isUniform()) {
                                roadSign.updateSymbolElement(id, element ->
                                    element.withScale(Scale.uniform(element.scale().x())));
                            }
                        }
                    })
            ),
            locked
                ? memo(
                id + "-symbol-scale",
                () -> scaleControl(newScale ->
                    roadSign.updateSymbolElement(id, element ->
                        element.withScale(Scale.uniform(newScale))))
            )
                // Update value on every render to reflect changes from other sources (e.g., symbol change)
                .value(scaleToPercentage(symbol.scale().x()))
                : row(
                    withHeader(
                        t("clicksigns.editor.element.symbol.scale.horizontal"),
                        memo(
                            id + "-symbol-scale-x",
                            () -> scaleControl(newScale ->
                                roadSign.updateSymbolElement(id, element ->
                                    element.withScale(element.scale().withX(newScale))))
                        ).value(scaleToPercentage(symbol.scale().x()))
                    ),
                    withHeader(
                        t("clicksigns.editor.element.symbol.scale.vertical"),
                        memo(
                            id + "-symbol-scale-y",
                            () -> scaleControl(newScale ->
                                roadSign.updateSymbolElement(id, element ->
                                    element.withScale(element.scale().withY(newScale))))
                        ).value(scaleToPercentage(symbol.scale().y()))
                    )
                )
        ).padding(8, 0, 0, 0));
    }

    private NumberControl scaleControl(Consumer<Float> onScaleChanged) {
        return new NumberControl()
            .unit(l("%"))
            .changeAmount(10)
            .fastChangeAmount(50)
            .minValue((int) (SymbolElement.MIN_SCALE * 100))
            .maxValue((int) (SymbolElement.MAX_SCALE * 100))
            .onValueChanged(newPercentage -> {
                var newScale = ((float) newPercentage) / 100f; // Convert percentage to scale
                onScaleChanged.accept(newScale);
            });
    }

    private static int scaleToPercentage(float scale) {
        // Round to nearest 10 to avoid jittering
        return Math.round(scale * 10f) * 10;
    }

    private void addCommonControls(SignElement element, UUID id) {
        // Add Alignment
        add(smallHeader(t("clicksigns.editor.element.general.alignment")));
        add(memo(id + "-alignment", () -> new AlignmentSelector()
            .alignment(element.alignment())
            .onAlignmentChange(newAlignment -> {
                context.roadSign().updateElement(id,
                    el -> el.withAlignment(newAlignment));
            })));

        add(smallHeader(t("clicksigns.editor.element.layer.header")));

        add(row(
            // Push up button
            button(t("↑", "clicksigns.editor.element.text.pushUp"))
                .buttonColor(UiColor.LIGHT_GRAY)
                .growWidth()
                .onClick(event -> {
                    context.roadSign().pushElementUp(id);
                }),
            // Push down button
            button(t("↓", "clicksigns.editor.element.text.pushDown"))
                .buttonColor(UiColor.LIGHT_GRAY)
                .growWidth()
                .onClick(event -> {
                    context.roadSign().pushElementDown(id);
                })
        ));

        add(smallHeader(t("clicksigns.editor.element.other.header")));

        // Delete button
        add(button(t("🗑", "clicksigns.editor.element.other.removeElement"))
            .growWidth()
            .buttonColor(UiColor.MAROON)
            .onClick(event -> {
                context.roadSign().removeElement(id);
            }));
    }
}
