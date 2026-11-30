package de.clickism.clicksigns.ui.screen.template;

import de.clickism.clicksigns.registry.CategorizedRegistry;
import de.clickism.clicksigns.registry.SignRegistries;
import de.clickism.clicksigns.sign.template.Pack;
import de.clickism.clicksigns.ui.components.CommonComponents;
import de.clickism.clickui.UiColor;
import de.clickism.clickui.UiElement;
import de.clickism.clickui.UiScreen;
import de.clickism.clickui.layout.Align;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;

import static de.clickism.clicksigns.util.ComponentUtil.l;
import static de.clickism.clicksigns.util.ComponentUtil.t;

// TODO: Maybe show statistics, how many templates, symbols, textures, etc. are in each pack
public class InstalledPacksScreen extends UiScreen<InstalledPacksScreen> implements CommonComponents {
    @Override
    protected void build() {
        var packs = findInstalledPacks();
        var entries = packs.stream()
            .sorted((a, b) -> a.name().getString().compareToIgnoreCase(b.name().getString()))
            .map(this::entry)
            .toArray(UiElement<?>[]::new);

        this.alignCenter()
            .grow()
            .padding(8)
            .childGap(8)
            .children(
                islandHeader(t("clicksigns.template.installedPacks.title")),
                darkBoxOutlined()
                    .grow()
                    .scrollable(true)
                    .maxHeight(400)
                    .crossAlign(Align.CENTER)
                    .maxWidth(300)
                    .padding(8)
                    .childGap(8)
                    .children(entries)
            );
    }

    private UiElement<?> entry(Pack pack) {
        return box()
            .growWidth()
            .padding(4)
            .childGap(6)
            .horizontal()
            .style(style()
                .whenHovered(style()
                    .borderColor(UiColor.WHITE))
                .backgroundColor(UiColor.WHITE_A10)
                .borderColor(UiColor.GRAY))
            .children(
                // Pack name and icon
                box()
                    .padding(2)
                    .style(style()
                        .borderColor(UiColor.GRAY)
                        .backgroundColor(UiColor.BLACK_A60))
                    .children(
                        packIcon(pack)
                    ),
                // Pack name and description
                box()
                    .childGap(2)
                    .children(
                        text(pack.name()),
                        pack.description() != null
                            ? text(pack.description())
                            .style(style().textColor(UiColor.GRAY))
                            : null,
                        // Version and author boxes
                        box()
                            .horizontal()
                            .childGap(4)
                            .children(
                                infoBox(pack.version() != null
                                    ? "v" + pack.version()
                                    : null),
                                infoBox("👤 " + pack.author())
                            )
                    )
            );
    }

    private UiElement<?> infoBox(@Nullable String text) {
        if (text == null) {
            return null;
        }
        return box()
            .padding(3, 3, 2, 4)
            .style(style()
                .backgroundColor(UiColor.BLACK_A50))
            .children(
                text(text)
                    .style(style()
                        .fontScale(0.7f)
                        .textColor(UiColor.LIGHT_GRAY))
            );
    }

    private UiElement<?> packIcon(Pack pack) {
        if (pack.icon() != null) {
            return image(pack.icon(), 32, 32);
        }
        // Placeholder
        return box()
            .width(32)
            .height(32)
            .alignCenter()
            .children(
                text("?")
                    .style(style()
                        .fontScale(1.5f)
                        .textColor(UiColor.GRAY))
            );
    }

    private List<Pack> findInstalledPacks() {
        var packs = new HashMap<>(SignRegistries.PACKS);
        findPacksFrom(SignRegistries.RESOURCE_TEMPLATES, packs);
        findPacksFrom(SignRegistries.STATIC_TEXTURES, packs);
        findPacksFrom(SignRegistries.TILE_SETS, packs);
        findPacksFrom(SignRegistries.SYMBOLS, packs);
        return packs.values().stream().toList();
    }

    private void findPacksFrom(CategorizedRegistry<?> registry, HashMap<String, Pack> packs) {
        registry.all().forEach(entry -> {
            var packId = entry.identifier().getNamespace();
            packs.computeIfAbsent(packId, id -> new Pack(l(packId)));
        });
    }
}
