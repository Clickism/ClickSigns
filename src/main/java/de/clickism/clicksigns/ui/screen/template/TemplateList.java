package de.clickism.clicksigns.ui.screen.template;

import de.clickism.clicksigns.ClickSignsClient;
import de.clickism.clicksigns.ClickSignsUiConfig;
import de.clickism.clicksigns.registry.SignRegistries;
import de.clickism.clicksigns.sign.template.LocalTemplateManager;
import de.clickism.clicksigns.sign.template.Template;
import de.clickism.clicksigns.ui.components.CollapseState;
import de.clickism.clicksigns.ui.components.CollapsibleList;
import de.clickism.clicksigns.ui.components.CommonComponents;
import de.clickism.clicksigns.ui.components.sign.SignView;
import de.clickism.clicksigns.ui.editable.EditableRoadSign;
import de.clickism.clicksigns.util.Util;
import de.clickism.clickui.State;
import de.clickism.clickui.UiColor;
import de.clickism.clickui.UiComponent;
import de.clickism.clickui.UiElement;
import de.clickism.clickui.style.Border;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import static de.clickism.clicksigns.util.ComponentUtil.t;

public class TemplateList extends UiComponent<TemplateList> implements CommonComponents {
    private static final Comparator<Template> TEMPLATE_NAME_ORDER =
        Comparator.comparing(template -> template.meta().name().getString(), String.CASE_INSENSITIVE_ORDER);

    private final State<Boolean> showLocal = state(false);
    private final State<String> searchQuery = state("");
    private final List<Template> templates = new ArrayList<>();
    private final CollapseState collapseState = CollapseState.ofConfig(
        ClickSignsUiConfig.CONFIG,
        ClickSignsUiConfig.COLLAPSED_TEMPLATE_GROUPS
    );

    private Consumer<Template> onTemplateSelected = template -> {};
    private @Nullable Template selected = null;

    @Override
    protected void build() {
        var sections = showLocal.get() ? buildLocalSections() : buildResourceSections();
        templates.clear();
        for (var section : sections) {
            section.collectItems(templates);
        }

        add(new CollapsibleList<>(sections)
            .filter(searchQuery.get())
            .collapseState(collapseState)
            .itemMatcher(this::matchesQuery)
            .itemsRenderer(this::entriesColumn)
            .grow());
    }

    private List<CollapsibleList.Section<Template>> buildLocalSections() {
        var localTemplates = ClickSignsClient.LOCAL_TEMPLATE_MANAGER.templates().stream()
            .sorted(TEMPLATE_NAME_ORDER)
            .toList();
        var section = new CollapsibleList.Section<>(
            "local",
            t("clicksigns.template.category.local"),
            null,
            null,
            header -> header.add(
                button(t("📥", "clicksigns.template.category.local.openDirectory"))
                    .defaultBackground(false)
                    .height(12)
                    .padding(3, 4)
                    .buttonColor(UiColor.DARK_GRAY)
                    .style(style()
                        .fontScale(0.825f)
                        .backgroundColor(UiColor.WHITE_A20))
                    .onClick(event -> {
                        event.consume();
                        Util.openPath(LocalTemplateManager.localTemplateDirectory());
                    })
            ),
            localTemplates,
            List.of()
        );
        return List.of(section);
    }

    private List<CollapsibleList.Section<Template>> buildResourceSections() {
        var allTemplates = SignRegistries.RESOURCE_TEMPLATES.all().stream()
            .sorted(TEMPLATE_NAME_ORDER)
            .toList();
        return CollapsibleList.groupByPackAndCategory(
            allTemplates,
            template -> template.identifier().getNamespace(),
            Template::resolveCategory,
            Map.of()
        );
    }

    private boolean matchesQuery(Template template, String lowerQuery) {
        var meta = template.meta();
        return CollapsibleList.containsLower(meta.name(), lowerQuery)
            || CollapsibleList.containsLower(meta.author(), lowerQuery)
            || CollapsibleList.containsLower(template.identifier().toString(), lowerQuery)
            || CollapsibleList.containsLower(packDisplayNameOf(template), lowerQuery);
    }

    private UiElement<?> entriesColumn(List<Template> entries) {
        var column = box()
            .growWidth()
            .childGap(2);
        for (var template : entries) {
            column.add(entry(template));
        }
        return column;
    }

    private UiElement<?> entry(Template template) {
        var name = packDisplayNameOf(template);
        return box()
            .horizontal()
            .childGap(2)
            .padding(4, 6, 3, 6)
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

    public List<Template> templates() {
        return templates;
    }

    public TemplateList filter(@Nullable String searchQuery) {
        this.searchQuery.update(searchQuery == null ? "" : searchQuery);
        return this;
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
