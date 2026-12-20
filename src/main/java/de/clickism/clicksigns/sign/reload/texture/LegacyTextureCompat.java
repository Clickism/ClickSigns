package de.clickism.clicksigns.sign.reload.texture;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.clickism.clicksigns.sign.texture.TextureType;
import de.clickism.clicksigns.sign.texture.source.processors.Tiler;

/**
 * Isolated backward-compatibility adapter for legacy ClickSigns resource pack texture definitions.
 * <p>
 * Normalizes legacy JSON objects into the new {@link TextureDefinition} format before deserialization.
 */
final class LegacyTextureCompat {
    private LegacyTextureCompat() {
        // Static utility
    }

    /**
     * Returns the legacy file extension associated with the given {@link TextureType}.
     *
     * @param type texture type
     * @return legacy suffix (e.g. {@code ".tileset.json"})
     */
    static String legacyExtensionFor(TextureType type) {
        return switch (type) {
            case TILESET -> ".tileset.json";
            case STATIC -> ".static.json";
            case SYMBOL -> ".symbol.json";
        };
    }

    /**
     * Normalizes a category JSON object in place so its {@code "default"} definition uses the new schema.
     *
     * @param categoryJson parsed {@code _category.json} object
     * @return the normalized category JSON object
     */
    static JsonObject normalizeCategory(JsonObject categoryJson) {
        if (categoryJson.has("default") && categoryJson.get("default").isJsonObject()) {
            normalizeDefinition(categoryJson.getAsJsonObject("default"), false);
        }
        return categoryJson;
    }

    /**
     * Normalizes a texture definition JSON object in place into the new {@link TextureDefinition} format.
     *
     * @param json         the parsed JSON object to normalize
     * @param isLegacyFile whether the JSON came from a legacy-extension file ({@code .tileset.json}, etc.)
     * @return the normalized JSON object
     */
    static JsonObject normalizeDefinition(JsonObject json, boolean isLegacyFile) {
        // Legacy empty {} files were used to opt out of category defaults
        if (isLegacyFile && json.entrySet().isEmpty()) {
            json.add("processors", new JsonArray());
            json.addProperty("defaultScale", 1.0f);
            return json;
        }

        // Legacy symbols nested processors inside "texture": { "processors": [...] }
        if (!json.has("processors") && json.has("texture") && json.get("texture").isJsonObject()) {
            var textureObj = json.getAsJsonObject("texture");
            if (textureObj.has("processors") && textureObj.get("processors").isJsonArray()) {
                json.add("processors", textureObj.getAsJsonArray("processors"));
            }
        }

        // Legacy tilesets defined insets/cornerSize at top level instead of as a tiler processor
        if (json.has("insets") || json.has("cornerSize")) {
            var tiler = new JsonObject();
            tiler.addProperty("type", Tiler.TYPE);
            if (json.has("insets")) {
                tiler.add("insets", json.get("insets"));
            }
            if (json.has("cornerSize")) {
                tiler.add("cornerSize", json.get("cornerSize"));
            }
            if (json.has("tileHorizontal")) {
                tiler.add("tileHorizontal", json.get("tileHorizontal"));
            }
            if (json.has("tileVertical")) {
                tiler.add("tileVertical", json.get("tileVertical"));
            }
            JsonArray processors = json.has("processors") && json.get("processors").isJsonArray()
                ? json.getAsJsonArray("processors")
                : new JsonArray();
            processors.add(tiler);
            json.add("processors", processors);
        }

        return json;
    }
}
