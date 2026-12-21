package de.clickism.clicksigns.ui.screen.template;

import com.mojang.blaze3d.Blaze3D;
import de.clickism.clicksigns.ClickSignsClient;
import de.clickism.clicksigns.registry.Category;
import de.clickism.clicksigns.registry.SignRegistries;
import de.clickism.clicksigns.sign.template.LocalTemplateManager;
import de.clickism.clicksigns.sign.template.Template;
import de.clickism.clicksigns.ui.components.CommonComponents;
import de.clickism.clicksigns.ui.components.sign.SignView;
import de.clickism.clicksigns.ui.editable.EditableRoadSign;
import de.clickism.clicksigns.util.Util;
import de.clickism.clickui.State;
import de.clickism.clickui.UiColor;
import de.clickism.clickui.UiComponent;
import de.clickism.clickui.UiElement;
import de.clickism.clickui.layout.Align;
import de.clickism.clickui.style.Border;
import de.clickism.clickui.style.Style;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

import static de.clickism.clicksigns.util.ComponentUtil.t;

public class TemplateList extends UiComponent<TemplateList> implements CommonComponents {

    private final State<Boolean> showLocal = state(false);
    private final List<Template> templates = new ArrayList<>();
    private Consumer<Template> onTemplateSelected = template -> {};
    private @Nullable Template selected = null;

    @Override
    protected void build() {
        // Scrollable box
        var box = box()
            .grow()
            .scrollable(true);
        add(box);

        templates.clear();
        if (showLocal.get()) {
            // Add local templates
            var localTemplates = ClickSignsClient.LOCAL_TEMPLATE_MANAGER.templates().stream()
                .sorted(Comparator.comparing(template -> template.meta().name().getString()))
                .toList();
            // Category header with button
            box.add(
                category(
                    t("clicksigns.template.category.local"),
                    // Add directory button
                    button(t("📥", "clicksigns.template.category.local.openDirectory"))
                        .defaultBackground(false)
                        .height(12)
                        .padding(3, 4)
                        .buttonColor(UiColor.DARK_GRAY)
                        .style(style()
                            .fontScale(0.825f)
                            .backgroundColor(UiColor.WHITE_A20))
                        .onClick(event -> Util.openPath(
                            LocalTemplateManager.localTemplateDirectory()
                        ))
                )
            );
            if (!localTemplates.isEmpty()) {
                localTemplates.forEach(template -> {
                    box.add(entry(template));
                    templates.add(template);
                });
            }
        } else {
            // Add resource templates
            SignRegistries.RESOURCE_TEMPLATES.allCategories().stream()
                .sorted(Category.ORDER)
                .forEach(category -> {
                    var entries = category.resolveEntries().stream()
                        .sorted(Comparator.comparing(template -> template.meta().name().getString()))
                        .toList();
                    if (entries.isEmpty()) return;
                    if (!category.isNameless()) {
                        box.add(category(category.displayName()));
                    }
                    entries.forEach(template -> {
                        box.add(entry(template));
                        templates.add(template);
                    });
                });
        }
    }

    public List<Template> templates() {
        return templates;
    }

    private UiElement<?> category(Component name, UiElement<?>... children) {
        return box()
            .padding(8, 24)
            .childGap(4)
            .growWidth()
            .horizontal()
            .alignCenter()
            .children(
                box()
                    .padding(2, 4, 3, 4)
                    .childGap(8)
                    .growWidth()
                    .alignCenter()
                    .horizontal()
                    .overrideStyle(Style.empty()
                        .borderColor(UiColor.LIGHT_GRAY)
                        .backgroundColor(UiColor.BLACK_A50))
                    .children(
                        text(name)
                            .padding(1, 0, 0, 0)
                    )
                    .children(
                        children
                    )
            )
            ;
    }

    private UiElement<?> entry(Template template) {
        var name = packDisplayNameOf(template);
        return box()
            .horizontal()
            .childGap(2)
            .padding(4, 12, 3, 24)
            .growWidth()
            .children(
                text(name.copy())
                    .padding(3, 3, 1, 3)
                    .style(style()
                        .fontScale(0.825f)
                        .textColor(UiColor.LIGHT_GRAY)
                        .backgroundColor(UiColor.BLACK_A50)
                    ),
                // Separator
                box()
                    .growHeight()
                    .width(2)
                    .style(style()
                        .backgroundColor(UiColor.WHITE_A20)
                    ),
                // Template name
                text(template.meta().name())
                    .padding(2, 0, 0, 4)
            )
            .tooltip(box()
                .padding(4)
                .childGap(4)
                .children(
                    smallHeader(template.meta().name()).padding(0),
                    new SignView(new EditableRoadSign(template.roadSign()))
                ))
            .style(style()
                .whenHovered(style()
                    .backgroundColor(UiColor.WHITE_A30))
                .when(context -> selected == template, style()
                    .borderColor(UiColor.WHITE)
                    .borderPosition(Border.Position.INSIDE)
                    .backgroundColor(UiColor.WHITE_A30)))
            .onClick(event -> {
                selected = template;
                onTemplateSelected.accept(template);
            });
    }

    /**
     * Returns a display name for the given template, based on its category or namespace.
     *
     * @param template the template for which to get the display name
     * @return a Component representing the display name of the template's category or namespace
     */
    private Component packDisplayNameOf(Template template) {
        if (template.isLocal()) {
            return t("clicksigns.template.category.local.name");
        }
        var namespace = template.identifier().getNamespace();
        var pack = SignRegistries.PACKS.get(namespace);
        if (pack != null) {
            return pack.name();
        }
        return Component.literal(Util.capitalize(namespace));
    }

    public TemplateList onTemplateSelected(Consumer<Template> onTemplateSelected) {
        this.onTemplateSelected = onTemplateSelected;
        return this;
    }

    public TemplateList showLocal(boolean showLocal) {
        this.showLocal.update(showLocal);
        return this;
    }

    public TemplateList selected(@Nullable Template template) {
        this.selected = template;
        return this;
    }
}
