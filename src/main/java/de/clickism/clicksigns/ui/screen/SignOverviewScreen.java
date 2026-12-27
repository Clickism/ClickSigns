package de.clickism.clicksigns.ui.screen;

import de.clickism.clicksigns.entity.RoadSignBlockEntity;
import de.clickism.clicksigns.entity.RoadSignBlockEntityRenderer;
import de.clickism.clicksigns.network.RoadSignUpdatePacket;
import de.clickism.clicksigns.platform.Platform;
import de.clickism.clicksigns.sign.RoadSign;
import de.clickism.clicksigns.sign.element.PlateElement;
import de.clickism.clicksigns.sign.element.SymbolElement;
import de.clickism.clicksigns.sign.element.TextElement;
import de.clickism.clicksigns.ui.components.AlignmentSelector;
import de.clickism.clicksigns.ui.components.CommonComponents;
import de.clickism.clicksigns.ui.components.AxisValuesSelector;
import de.clickism.clicksigns.ui.components.sign.SignView;
import de.clickism.clicksigns.ui.components.sign.SymbolView;
import de.clickism.clicksigns.ui.editable.EditableRoadSign;
import de.clickism.clicksigns.ui.screen.editor.SignEditorScreen;
import de.clickism.clicksigns.ui.screen.template.TemplateSelectScreen;
import de.clickism.clickui.Ref;
import de.clickism.clickui.State;
import de.clickism.clickui.UiColor;
import de.clickism.clickui.UiScreen;
import de.clickism.clickui.elements.Box;
import de.clickism.clickui.layout.Align;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

import static de.clickism.clicksigns.ui.UiConstants.UI_SCALE;
import static de.clickism.clicksigns.util.ComponentUtil.confirmWithIcon;
import static de.clickism.clicksigns.util.ComponentUtil.t;
import static de.clickism.clicksigns.util.Constants.BLOCK_PIXELS;

/**
 * Road sign overview screen.
 * <p>
 * Provides an easy way to edit the texts of a road sign, its alignment,
 * change its template, and open the editor.
 */
public class SignOverviewScreen extends UiScreen<SignOverviewScreen> implements CommonComponents {
    public static final int PANEL_HEIGHT = 92;

    private final BlockPos blockPos;
    private final EditableRoadSign roadSign;
    private final State<Boolean> showRotation = state(false);

    /**
     * Creates a new road sign overview screen for the given block entity.
     *
     * @param entity the road sign block entity to edit
     */
    public SignOverviewScreen(RoadSignBlockEntity entity) {
        this.blockPos = entity.getBlockPos();
        // Use entity road sign or default if null
        var roadSign = entity.roadSign();
        if (roadSign == null) {
            roadSign = RoadSign.createDefault();
        }
        this.roadSign = new EditableRoadSign(roadSign);
        this.roadSign.onSignChanged(this::updatePreview);
    }

    private void updatePreview() {
        RoadSignBlockEntityRenderer.setPreview(blockPos, roadSign.build());
    }

    @Override
    public void handleClose() {
        RoadSignBlockEntityRenderer.clearPreview();
        super.handleClose();
    }

    @Override
    public void build() {
        Ref<SignView> signViewRef = ref();

        this.alignCenter()
            .childGap(8)
            .grow()
            .children(
                // Sign view
                new SignView(roadSign)
                    .ref(signViewRef)
                    // Set up element logic
                    .elementConfig((uiElement, editableSignElement) -> {
                        var signElement = editableSignElement.current();
                        if (!(signElement instanceof PlateElement)) {
                            // No hover style for plate
                            uiElement.style(style()
                                .whenHovered(style()
                                    .borderColor(UiColor.RED)));
                        }
                        // Element specific config
                        if (signElement instanceof TextElement) {
                            uiElement.tooltip(
                                describeLeftClick(t("clicksigns.overview.text.tooltip.leftClick"))
                            );
                        } else if (signElement instanceof SymbolElement) {
                            uiElement
                                .tooltip(descriptions(
                                    describeLeftClick(t("clicksigns.overview.symbol.tooltip.leftClick")),
                                    describeRightClick(t("clicksigns.overview.symbol.tooltip.rightClick"))
                                ))
                                .onClick(event -> {
                                    event.playSound();
                                    SymbolView.handleSymbolChange(roadSign, editableSignElement, event);
                                });
                        }
                    }),

                // Container
                box()
                    .horizontal()
                    .childGap(8)
                    .growWidth()
                    .children(
                        // Transform container (Offsets / Rotation)
                        box()
                            .growWidth()
                            .crossAlign(Align.END)
                            .children(
                                box()
                                    .padding(4)
                                    .childGap(4)
                                    .style(style()
                                        .backgroundColor(UiColor.BLACK_A50))
                                    .children(
                                        // Headers
                                        row(
                                            tabHeader(t("clicksigns.overview.offsets"), !showRotation.get(), () -> showRotation.update(false)),
                                            tabHeader(t("clicksigns.overview.rotation"), showRotation.get(), () -> showRotation.update(true))
                                        ).childGap(2),
                                        // Selector
                                        showRotation.get()
                                            ? AxisValuesSelector.forRotation()
                                                .value(roadSign.rotation())
                                                .onValueChange(roadSign::rotation)
                                            : AxisValuesSelector.forOffsets()
                                                .value(roadSign.offsets())
                                                .onValueChange(roadSign::offsets)
                                    )
                            ),

                        // Button container
                        box()
                            .alignCenter()
                            .childGap(4)
                            .height(PANEL_HEIGHT)
                            .width((int) (2 * BLOCK_PIXELS * UI_SCALE)) // 2 Blocks
                            .padding(4)
                            .style(style()
                                .backgroundColor(UiColor.BLACK_A50))
                            .children(
                                // Spacer
                                smallHeader(t("clicksigns.overview.signOptions")).padding(0),
                                // Buttons
                                // Confirm button
                                button(confirmWithIcon())
                                    .growWidth()
                                    .buttonColor(UiColor.LIME)
                                    .onClick(event -> {
                                        // Send packet
                                        Platform.network().sendToServer(
                                            new RoadSignUpdatePacket(blockPos, roadSign.build())
                                        );
                                        // Clear preview and close screen
                                        RoadSignBlockEntityRenderer.clearPreview();
                                        this.close();
                                    }),
                                // Template button
                                button(t("📝", "clicksigns.overview.templates"))
                                    .growWidth()
                                    .buttonColor(UiColor.ORANGE)
                                    .onClick(event -> {
                                        new TemplateSelectScreen()
                                            .onTemplateSelected(template -> {
                                                // Change template
                                                roadSign.copyFrom(template.roadSign());
                                            })
                                            .open();
                                    }),
                                // Edit button
                                button(t("✎", "clicksigns.overview.edit"))
                                    .buttonColor(UiColor.TEAL)
                                    .growWidth()
                                    .onClick(e -> {
                                        new SignEditorScreen(roadSign.build())
                                            .onSignChange(roadSign::copyFrom)
                                            .onSignPreview(preview -> RoadSignBlockEntityRenderer.setPreview(blockPos, preview))
                                            .open();
                                    })
                            ),

                        // Alignment
                        box()
                            .growWidth()
                            .children(
                                box()
                                    .padding(4)
                                    .childGap(4)
                                    .style(style()
                                        .backgroundColor(UiColor.BLACK_A50))
                                    .children(
                                        // Header
                                        smallHeader(t("clicksigns.overview.alignment")).padding(0),
                                        // Selector
                                        new AlignmentSelector()
                                            .alignment(roadSign.alignment())
                                            .onAlignmentChange(roadSign::alignment)
                                    )
                            )
                    )
            );
    }

    private Box tabHeader(Component text, boolean active, Runnable onClick) {
        return box()
            .padding(3, 2, 2, 2)
            .growWidth()
            .alignCenter()
            .style(style()
                .borderColorBottom(active ? UiColor.WHITE_A60 : UiColor.WHITE_A20)
                .backgroundColor(UiColor.WHITE.alpha(active ? 0.12f : 0.03f))
                .when(context -> !active, style()
                    .whenHovered(style()
                        .backgroundColor(UiColor.WHITE.alpha(0.08f))
                        .borderColorBottom(UiColor.WHITE_A40))))
            .onClick(event -> {
                if (!active) {
                    event.playSound();
                    onClick.run();
                }
            })
            .children(
                text(text)
                    .style(style()
                        .fontScale(0.75f)
                        .alpha(active ? 0.95f : 0.5f))
            );
    }
}
