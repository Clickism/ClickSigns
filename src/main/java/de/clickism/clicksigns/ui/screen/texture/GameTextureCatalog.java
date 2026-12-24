package de.clickism.clicksigns.ui.screen.texture;

import de.clickism.clicksigns.sign.color.ColorResolver;
import de.clickism.clicksigns.sign.texture.Texture;
import de.clickism.clicksigns.sign.texture.source.TextureSource;
import de.clickism.clicksigns.sign.texture.source.processors.Tiler;
import de.clickism.clicksigns.ui.components.CollapsibleList;
import de.clickism.clicksigns.util.Insets;
import de.clickism.clicksigns.util.Scale;
import de.clickism.clicksigns.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import org.jetbrains.annotations.Nullable;

import java.util.*;

import static de.clickism.clicksigns.util.ComponentUtil.l;
import static de.clickism.clicksigns.util.ComponentUtil.t;

/**
 * Discovers static in-game textures (items, blocks, status effects, paintings) from the active
 * {@link ResourceManager} and organizes them by Minecraft's {@link CreativeModeTabs}
 * plus an "Other" category for textures not covered by any creative tab.
 * <p>
 * Animated textures (those with an {@link AnimationMetadataSection}) are excluded.
 */
public final class GameTextureCatalog {
    private static final String PNG_EXTENSION = ".png";
    private static final float BASE_PREVIEW_SCALE = 2.0f;
    private static final int MAX_PREVIEW_EXTENT = 48;

    private static final List<String> BLOCK_FACE_SUFFIXES = List.of(
        "_front.png",
        "_side.png",
        "_top.png"
    );

    private static final Comparator<Identifier> RESOURCE_ORDER =
        Comparator.comparing((Identifier id) -> !id.getNamespace().equals("minecraft"))
            .thenComparing(Identifier::getNamespace)
            .thenComparing(Identifier::getPath);

    private static @Nullable ScannedResources cachedResources;
    private static @Nullable List<TabGroup> cachedGroups;
    private static @Nullable FeatureFlagSet cachedFeatures;
    private static boolean cachedHasPermissions;

    private GameTextureCatalog() {}

    /**
     * Clears cached resource scans and creative tab groupings.
     * Should be called on resource reload.
     */
    public static void clearCache() {
        cachedResources = null;
        cachedGroups = null;
        cachedFeatures = null;
        cachedHasPermissions = false;
    }

    /**
     * Returns all game texture groups as {@link CollapsibleList.Section}s ready for display in {@link TextureList}.
     */
    public static List<CollapsibleList.Section<TextureList.Item>> sections(ColorResolver colorResolver) {
        return groups().stream()
            .map(group -> toSection(group, colorResolver))
            .toList();
    }

    private static CollapsibleList.Section<TextureList.Item> toSection(TabGroup group, ColorResolver colorResolver) {
        var icon = group.icon();
        return new CollapsibleList.Section<>(
            group.key(),
            group.name(),
            null,
            icon != null
                ? () -> icon.previewTexture(colorResolver).location()
                : null,
            group.entries().stream().map(e -> toItem(e, colorResolver)).toList(),
            group.subGroups().stream()
                .map(sub -> new CollapsibleList.Section<>(
                    sub.key(),
                    sub.name(),
                    null,
                    null,
                    sub.entries().stream().map(e -> toItem(e, colorResolver)).toList(),
                    List.of()
                ))
                .toList()
        );
    }

    private static TextureList.Item toItem(Entry entry, ColorResolver colorResolver) {
        return new TextureList.Item(
            entry.identifier(),
            entry.displayName(),
            () -> entry.previewTexture(colorResolver),
            GameTextureCatalog::previewScaleFor,
            entry::toTextureSource
        );
    }

    private static Scale previewScaleFor(Texture texture) {
        int maxDimension = Math.max(texture.width(), texture.height());
        if (maxDimension <= 0) {
            return Scale.uniform(BASE_PREVIEW_SCALE);
        }
        float scaledMax = maxDimension * BASE_PREVIEW_SCALE;
        if (scaledMax <= MAX_PREVIEW_EXTENT) {
            return Scale.uniform(BASE_PREVIEW_SCALE);
        }
        return Scale.uniform((float) MAX_PREVIEW_EXTENT / maxDimension);
    }

    /**
     * Returns all game texture groups ordered by creative mode tabs followed by the "Other" category.
     */
    public static List<TabGroup> groups() {
        var minecraft = Minecraft.getInstance();
        var level = minecraft.level;
        var player = minecraft.player;
        var features = level != null
            ? level.enabledFeatures()
            : null;
        boolean hasPermissions = player != null && player.canUseGameMasterBlocks();

        if (cachedGroups != null
            && Objects.equals(cachedFeatures, features)
            && cachedHasPermissions == hasPermissions) {
            return cachedGroups;
        }

        if (level != null) {
            CreativeModeTabs.tryRebuildTabContents(features, hasPermissions, level.registryAccess());
        }

        var resources = scannedResources(minecraft.getResourceManager());
        var built = buildGroups(resources);
        cachedGroups = built;
        cachedFeatures = features;
        cachedHasPermissions = hasPermissions;
        return built;
    }

    private static ScannedResources scannedResources(ResourceManager manager) {
        if (cachedResources != null) {
            return cachedResources;
        }
        var itemPngs = listStaticPngs(manager, "textures/item");
        var blockPngs = listStaticPngs(manager, "textures/block");
        var mobEffectPngs = listStaticPngs(manager, "textures/mob_effect");
        var paintingPngs = listStaticPngs(manager, "textures/painting");

        cachedResources = new ScannedResources(itemPngs, blockPngs, mobEffectPngs, paintingPngs);
        return cachedResources;
    }

    private static Set<Identifier> listStaticPngs(ResourceManager manager, String directory) {
        var result = new HashSet<Identifier>();
        manager.listResources(directory, id -> id.getPath().endsWith(PNG_EXTENSION))
            .forEach((id, resource) -> {
                if (!isAnimated(resource)) {
                    result.add(id);
                }
            });
        return Set.copyOf(result);
    }

    private static boolean isAnimated(Resource resource) {
        try {
            //~ if >=26.1 'SERIALIZER' -> 'TYPE'
            return resource.metadata().getSection(AnimationMetadataSection.TYPE).isPresent();
        } catch (Exception ignored) {
            return false;
        }
    }

    private static List<TabGroup> buildGroups(ScannedResources resources) {
        var groups = new ArrayList<TabGroup>();
        var assignedTextures = new HashSet<Identifier>();

        int tabIndex = 0;
        for (var tab : CreativeModeTabs.allTabs()) {
            if (tab.getType() != CreativeModeTab.Type.CATEGORY) {
                continue;
            }
            var entries = new ArrayList<Entry>();
            var seenInTab = new HashSet<Identifier>();
            for (var stack : tab.getDisplayItems()) {
                if (stack.isEmpty()) continue;
                var itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
                var textureId = resolveItemTexture(itemId, resources.itemPngs(), resources.blockPngs());
                if (textureId == null || !seenInTab.add(textureId)) {
                    continue;
                }
                assignedTextures.add(textureId);
                entries.add(new Entry(textureId, stack.getHoverName(), false));
            }
            if (entries.isEmpty()) {
                tabIndex++;
                continue;
            }

            var tabId = BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab);
            var key = "game_tab:" + (tabId != null
                ? tabId.toString()
                : tabIndex);
            var icon = resolveTabIcon(tab, resources);
            groups.add(new TabGroup(key, tab.getDisplayName(), icon, List.copyOf(entries), List.of()));
            tabIndex++;
        }

        var otherGroup = buildOtherGroup(resources, assignedTextures);
        if (otherGroup != null) {
            groups.add(otherGroup);
        }
        return List.copyOf(groups);
    }

    private static @Nullable Entry resolveTabIcon(CreativeModeTab tab, ScannedResources resources) {
        var iconStack = tab.getIconItem();
        if (iconStack.isEmpty()) {
            return null;
        }
        var itemId = BuiltInRegistries.ITEM.getKey(iconStack.getItem());
        var textureId = resolveItemTexture(itemId, resources.itemPngs(), resources.blockPngs());
        if (textureId == null) {
            return null;
        }
        return new Entry(textureId, iconStack.getHoverName(), false);
    }

    private static @Nullable TabGroup buildOtherGroup(
        ScannedResources resources,
        Set<Identifier> assignedTextures
    ) {
        var subGroups = new ArrayList<SubGroup>();

        addSubGroup(
            subGroups,
            "game_tab:other/mob_effects",
            t("clicksigns.ui.textures.game.other.mobEffects"),
            resources.mobEffectPngs(),
            Set.of(),
            false
        );
        addSubGroup(
            subGroups,
            "game_tab:other/paintings",
            t("clicksigns.ui.textures.game.other.paintings"),
            resources.paintingPngs(),
            Set.of(),
            true
        );
        addSubGroup(
            subGroups,
            "game_tab:other/items",
            t("clicksigns.ui.textures.game.other.items"),
            resources.itemPngs(),
            assignedTextures,
            false
        );
        addSubGroup(
            subGroups,
            "game_tab:other/blocks",
            t("clicksigns.ui.textures.game.other.blocks"),
            resources.blockPngs(),
            assignedTextures,
            false
        );

        if (subGroups.isEmpty()) {
            return null;
        }
        return new TabGroup(
            "game_tab:other",
            t("clicksigns.ui.textures.game.other"),
            null,
            List.of(),
            List.copyOf(subGroups)
        );
    }

    private static void addSubGroup(
        List<SubGroup> out,
        String key,
        Component name,
        Set<Identifier> candidates,
        Set<Identifier> excluded,
        boolean resolveDimensions
    ) {
        var entries = candidates.stream()
            .filter(id -> !excluded.contains(id))
            .sorted(RESOURCE_ORDER)
            .map(id -> new Entry(id, l(displayNameFromPath(id)), resolveDimensions))
            .toList();
        if (!entries.isEmpty()) {
            out.add(new SubGroup(key, name, entries));
        }
    }

    private static @Nullable Identifier resolveItemTexture(
        Identifier itemId,
        Set<Identifier> itemPngs,
        Set<Identifier> blockPngs
    ) {
        var namespace = itemId.getNamespace();
        var path = itemId.getPath();

        var itemTex = tryFind(namespace, "textures/item/" + path + PNG_EXTENSION, itemPngs);
        if (itemTex != null) return itemTex;

        var blockTex = tryFind(namespace, "textures/block/" + path + PNG_EXTENSION, blockPngs);
        if (blockTex != null) return blockTex;

        for (var suffix : BLOCK_FACE_SUFFIXES) {
            var faceTex = tryFind(namespace, "textures/block/" + path + suffix, blockPngs);
            if (faceTex != null) return faceTex;
        }

        var indexedItem = tryFind(namespace, "textures/item/" + path + "_00" + PNG_EXTENSION, itemPngs);
        if (indexedItem != null) return indexedItem;

        return tryFind(namespace, "textures/block/" + path + "_0" + PNG_EXTENSION, blockPngs);
    }

    private static @Nullable Identifier tryFind(String namespace, String path, Set<Identifier> available) {
        var id = Identifier.tryBuild(namespace, path);
        return id != null && available.contains(id)
            ? id
            : null;
    }

    private static String displayNameFromPath(Identifier id) {
        var path = id.getPath();
        int lastSlash = path.lastIndexOf('/');
        var fileName = lastSlash >= 0
            ? path.substring(lastSlash + 1)
            : path;
        if (fileName.endsWith(PNG_EXTENSION)) {
            fileName = fileName.substring(0, fileName.length() - PNG_EXTENSION.length());
        }
        var parts = fileName.split("_");
        var sb = new StringBuilder();
        for (var part : parts) {
            if (part.isEmpty()) continue;
            if (!sb.isEmpty()) sb.append(' ');
            sb.append(Util.capitalize(part));
        }
        return sb.isEmpty()
            ? fileName
            : sb.toString();
    }

    private record ScannedResources(
        Set<Identifier> itemPngs,
        Set<Identifier> blockPngs,
        Set<Identifier> mobEffectPngs,
        Set<Identifier> paintingPngs
    ) {}

    /**
     * A single selectable in-game texture entry.
     *
     * @param identifier        resource location of the texture PNG
     * @param displayName       human-readable display name (item name or formatted filename)
     * @param resolveDimensions whether the preview must be resolved through {@link TextureSource}
     *                          to preserve non-square aspect ratios (e.g. paintings)
     */
    public record Entry(
        Identifier identifier,
        Component displayName,
        boolean resolveDimensions
    ) {
        /**
         * Returns whether this entry points to a block texture.
         */
        public boolean isBlockTexture() {
            return identifier.getPath().startsWith("textures/block/");
        }

        /**
         * Builds the {@link TextureSource} for this entry.
         * Block textures automatically include a {@link Tiler} with zero insets so they can tile freely.
         */
        public TextureSource toTextureSource() {
            if (isBlockTexture()) {
                return TextureSource.of(
                    identifier,
                    List.of(new Tiler(Insets.ZERO, Tiler.DEFAULT_OUTPUT_SIZE, Tiler.DEFAULT_OUTPUT_SIZE))
                );
            }
            return TextureSource.ofStatic(identifier);
        }

        /**
         * Returns the texture to display in the selection UI.
         * Square 16x16 textures are referenced directly to avoid decoding thousands of PNGs upfront.
         */
        public Texture previewTexture(ColorResolver colorResolver) {
            if (resolveDimensions) {
                return TextureSource.ofStatic(identifier).resolve(colorResolver);
            }
            return new Texture(identifier, 16, 16);
        }
    }

    /**
     * A subcategory within a {@link TabGroup} (used inside the "Other" category).
     */
    public record SubGroup(
        String key,
        Component name,
        List<Entry> entries
    ) {}

    /**
     * A top-level game texture group corresponding to a creative mode tab (or "Other").
     */
    public record TabGroup(
        String key,
        Component name,
        @Nullable Entry icon,
        List<Entry> entries,
        List<SubGroup> subGroups
    ) {}
}
