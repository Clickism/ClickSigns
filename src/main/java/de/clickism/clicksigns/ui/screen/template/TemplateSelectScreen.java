package de.clickism.clicksigns.ui.screen.template;

import de.clickism.clicksigns.ClickSignsClient;
import de.clickism.clicksigns.sign.template.Template;
import de.clickism.clicksigns.ui.UiConstants;
import de.clickism.clicksigns.ui.components.SearchBar;
import de.clickism.clicksigns.ui.components.sign.SignTextField;
import de.clickism.clicksigns.ui.components.sign.SignView;
import de.clickism.clicksigns.ui.editable.EditableRoadSign;
import de.clickism.clickui.*;
import de.clickism.clickui.layout.Align;
import de.clickism.clickui.style.Border;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

import static de.clickism.clicksigns.util.ComponentUtil.t;

public class TemplateSelectScreen extends UiScreen<TemplateSelectScreen> {
    private final State<Boolean> showLocal = state(false);
    private final Ref<TemplateList> listRef = ref();

    private Consumer<Template> onTemplateSelected = template -> {};
    private boolean reloadedLocal = false;

    public TemplateSelectScreen onTemplateSelected(Consumer<Template> onTemplateSelected) {
        this.onTemplateSelected = onTemplateSelected;
        return this;
    }

    @Override
    public void build() {
        Ref<TemplatePreview> previewRef = ref();
        var searchBar = memo("search-bar", () -> new SearchBar()
            .onQueryChanged(query -> listRef.get().filter(query)));

        if (showLocal.get() && !reloadedLocal) {
            reloadedLocal = true;
            // Reload local templates to ensure they are up to date
            ClickSignsClient.LOCAL_TEMPLATE_MANAGER.reload();
        }

        this.grow()
            .children(
                // Top Bar
                box()
                    .padding(8, 8)
                    .style(style()
                        .borderPositionBottom(Border.Position.INSIDE)
                        .borderColorBottom(UiColor.LIGHT_GRAY)
                        .backgroundColor(UiColor.BLACK_A50))
                    .horizontal()
                    .growWidth()
                    .children(
                        box()
                            .horizontal()
                            .growWidth()
                            .childGap(8)
                            .children(
                                button(t("📦", "clicksigns.template.category.resource"))
                                    .tooltip(t("clicksigns.template.category.resource.tooltip"))
                                    .grow()
                                    .style(style()
                                        .when(context -> showLocal.get(), style()
                                            .alpha(UiConstants.INACTIVE_ALPHA)))
                                    .onClick(event -> {
                                        if (showLocal.get()) {
                                            showLocal.update(false);
                                        } else {
                                            listRef.get().selected(null);
                                            previewRef.get().select(null);
                                        }
                                    }),
                                button(t("💾", "clicksigns.template.category.local"))
                                    .tooltip(t("clicksigns.template.category.local.tooltip"))
                                    .grow()
                                    .style(style()
                                        .when(context -> !showLocal.get(), style()
                                            .alpha(UiConstants.INACTIVE_ALPHA)))
                                    .onClick(event -> {
                                        if (!showLocal.get()) {
                                            showLocal.update(true);
                                        } else {
                                            listRef.get().selected(null);
                                            previewRef.get().select(null);
                                        }
                                    })
                            ),

                        box()
                            .growWidth()
                            .crossAlign(Align.END)
                            .children(
                                button(t("📥", "clicksigns.template.installedPacks"))
                                    .tooltip(t("clicksigns.template.installedPacks.tooltip"))
                                    .onClick(event -> {
                                        // Open installed packs screen
                                        new InstalledPacksScreen().open();
                                    })
                            )
                    ),

                box()
                    .horizontal()
                    .grow()
                    .children(
                        // Template List
                        box()
                            .grow()
                            .style(style()
                                .backgroundColor(UiColor.BLACK_A30))
                            .children(
                                box()
                                    .growWidth()
                                    .padding(6, 6, 0, 6)
                                    .children(searchBar),
                                new TemplateList()
                                    .ref(listRef)
                                    .showLocal(showLocal.get())
                                    .filter(searchBar.query())
                                    .grow()
                                    .onTemplateSelected(template -> previewRef.get().select(template))
                            ),

                        // Preview
                        new TemplatePreview(listRef)
                            .ref(previewRef)
                    )
            );
    }

    private class TemplatePreview extends UiComponent<TemplatePreview> {
        private final State<Template> selected = state(null);
        private final Ref<TemplateList> listRef;

        private TemplatePreview(Ref<TemplateList> listRef) {
            this.listRef = listRef;
        }

        public void select(@Nullable Template template) {
            selected.update(o -> template);
        }

        @Override
        protected void build() {
            var template = selected.get();
            grow()
                .padding(16)
                .children(
                    // Template info
                    new TemplateInfo(template),
                    // Spacer
                    box().grow(),
                    // Buttons
                    box()
                        .horizontal()
                        .growWidth()
                        .childGap(8)
                        .children(
                            // Delete button
                            showLocal.get() && template != null
                                ? button(t("🗑", "clicksigns.templateList.delete"))
                                .buttonColor(UiColor.MAROON)
                                .growWidth()
                                .onClick(event -> {
                                    // Delete template
                                    ClickSignsClient.LOCAL_TEMPLATE_MANAGER.deleteTemplate(template);
                                    // Find the next template to select
                                    var templateList = listRef.get();
                                    var templates = templateList.templates();
                                    var index = templates.indexOf(template);
                                    var nextIndex = index < templates.size() - 1
                                        ? index + 1
                                        : index - 1;
                                    var nextTemplate = nextIndex >= 0 && nextIndex < templates.size()
                                        ? templates.get(nextIndex)
                                        : null;
                                    templateList.selected(nextTemplate);
                                    templateList.invalidateTree(); // Invalidate list
                                    select(nextTemplate);
                                })
                                : box().growWidth(), // Spacer
                            // Apply button
                            button(t("🛠", "clicksigns.templateList.apply"))
                                .buttonColor(UiColor.LIME)
                                .growWidth()
                                .onClick(event -> {
                                    // Call callback and close screen
                                    if (template != null) {
                                        onTemplateSelected.accept(template);
                                    }
                                    close();
                                })
                        )
                );
        }
    }

    private static class TemplateInfo extends UiComponent<TemplateInfo> {
        private final @Nullable Template template;

        private TemplateInfo(@Nullable Template template) {
            this.template = template;
        }

        @Override
        protected void build() {
            childGap(8);
            if (template == null) {
                add(text(t("clicksigns.templateList.noneSelected"))
                    .style(style()
                        .alpha(0.5f)));
                return;
            }
            // Add preview
            add(new SignView(new EditableRoadSign(template.roadSign()))
                .elementConfig((uiElement, signElement) -> {
                    if (uiElement instanceof SignTextField textField) {
                        // Disable input for the preview
                        textField.allowInput(false);
                    }
                }));
            // Add template meta
            var meta = template.meta();
            add(box()
                .childGap(8)
                .children(
                    // Name
                    infoField(t("clicksigns.templateList.info.name"), meta.name()),
                    // Author
                    infoField(t("clicksigns.templateList.info.author"), meta.author())
                ));
        }

        private UiElement<?> infoField(Component label, @Nullable Component value) {
            if (value == null || value.getString().isEmpty()) {
                return null;
            }
            return box()
                .style(style()
                    .backgroundColor(UiColor.BLACK_A50))
                .padding(4)
                .childGap(2)
                .maxWidth(300)
                .children(
                    text(label.copy().withStyle(ChatFormatting.GRAY))
                        .style(style()
                            .fontScale(0.7f)),
                    text(value)
                );
        }
    }
}