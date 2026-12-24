package de.clickism.clicksigns.ui.screen.texture;

import de.clickism.clicksigns.registry.Category;
import de.clickism.clicksigns.registry.SignRegistries;
import de.clickism.clicksigns.sign.DefinedTexture;
import de.clickism.clicksigns.sign.Symbol;
import de.clickism.clicksigns.sign.color.ColorResolver;
import de.clickism.clicksigns.sign.texture.TextureType;
import de.clickism.clicksigns.ui.components.CollapsibleList;
import de.clickism.clicksigns.util.Scale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;

import static de.clickism.clicksigns.ui.components.TextureButton.TEXTURE_SIZE;
import static de.clickism.clicksigns.util.ComponentUtil.t;

/**
 * Builds {@link CollapsibleList.Section} trees for registered sign pack textures,
 * grouped by sign pack, main category, and subcategories.
 */
final class TextureTree {
    private TextureTree() {}

    static List<CollapsibleList.Section<TextureList.Item>> build(
        Collection<TextureType> types,
        ColorResolver colorResolver,
        float textureScale
    ) {
        var categorySubtitles = new HashMap<Category<?>, Component>();
        var items = new ArrayList<TextureList.Item>();
        var categories = new HashMap<TextureList.Item, Category<?>>();

        for (var type : types) {
            var subtitle = subtitleFor(type);
            for (var texture : SignRegistries.TEXTURES.all()) {
                if (texture.type() != type) continue;
                var category = texture.resolveCategory();
                if (subtitle != null) {
                    for (var c = category; c != null; c = c.parent()) {
                        categorySubtitles.putIfAbsent(c, subtitle);
                    }
                }
                var item = toItem(texture, colorResolver, textureScale);
                items.add(item);
                categories.put(item, category);
            }
        }

        return CollapsibleList.groupByPackAndCategory(
            items,
            item -> item.identifier().getNamespace(),
            categories::get,
            categorySubtitles
        );
    }

    private static TextureList.Item toItem(
        DefinedTexture texture,
        ColorResolver colorResolver,
        float textureScale
    ) {
        var displayScale = (texture instanceof Symbol symbol
            ? symbol.defaultScale()
            : Scale.ONE)
            .multiplied(textureScale);
        return new TextureList.Item(
            texture.identifier(),
            null,
            () -> texture.textureSource()
                .resizeAtLeast(TEXTURE_SIZE, TEXTURE_SIZE)
                .resolve(colorResolver),
            ignored -> displayScale,
            () -> texture.textureSource().resize(TEXTURE_SIZE, TEXTURE_SIZE)
        );
    }

    private static @Nullable Component subtitleFor(TextureType type) {
        return switch (type) {
            case TILESET -> t("clicksigns.ui.textures.tileset").copy()
                .withStyle(ChatFormatting.DARK_GRAY);
            case STATIC -> t("clicksigns.ui.textures.static").copy()
                .withStyle(ChatFormatting.DARK_GRAY);
            default -> null;
        };
    }
}
