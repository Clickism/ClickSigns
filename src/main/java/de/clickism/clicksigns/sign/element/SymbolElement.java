package de.clickism.clicksigns.sign.element;

import de.clickism.clicksigns.ClickSigns;
import de.clickism.clicksigns.registry.SignRegistries;
import de.clickism.clicksigns.sign.Alignment;
import de.clickism.clicksigns.sign.Symbol;
import de.clickism.clicksigns.sign.color.ColorResolver;
import de.clickism.clicksigns.sign.texture.source.TextureSource;
import de.clickism.clicksigns.util.Scale;

import java.util.Objects;

/**
 * Symbol element on a road sign.
 *
 * @param x             local X coordinate
 * @param y             local Y coordinate
 * @param alignment     alignment of the symbol
 * @param textureSource texture of the symbol, can diverge from the root via texture overrides, etc.
 * @param scale         scale of the symbol, where (1.0, 1.0) is the default size
 */
public record SymbolElement(
    int x,
    int y,
    Alignment alignment,
    TextureSource textureSource,
    Scale scale
) implements SignElement {
    public static final float MIN_SCALE = 0.1f;
    public static final float MAX_SCALE = 10.0f;

    /**
     * Type key
     */
    public static final String TYPE = "symbol";

    /**
     * Creates a new symbol element with default properties.
     *
     * @return the default symbol element
     */
    public static SymbolElement createDefault() {
        var symbolId = ClickSigns.signAsset("symbols/arrows/street/right_curvy.png");
        if (!(SignRegistries.TEXTURES.get(symbolId) instanceof Symbol symbol)) {
            throw new IllegalStateException("Default symbol not found in registry: " + symbolId);
        }
        return new SymbolElement(0, 0,
            Alignment.CENTER,
            symbol.textureSource(),
            Scale.ONE
        );
    }

    /**
     * Constructs a new symbol element with the given properties.
     *
     * @param x             local X coordinate
     * @param y             local Y coordinate
     * @param alignment     alignment of the symbol
     * @param textureSource texture of the symbol, can diverge from the root via texture overrides, etc.
     * @param scale         scale of the symbol, where (1.0, 1.0) is the default size
     */
    public SymbolElement {
        Objects.requireNonNull(alignment, "alignment cannot be null");
        Objects.requireNonNull(textureSource, "textureSource cannot be null");
        Objects.requireNonNull(scale, "scale cannot be null");
        if (scale.x() < MIN_SCALE || scale.x() > MAX_SCALE || scale.y() < MIN_SCALE || scale.y() > MAX_SCALE) {
            throw new IllegalArgumentException("scale must be between " + MIN_SCALE + " and " + MAX_SCALE);
        }
    }

    @Override
    public String typeKey() {
        return TYPE;
    }

    /**
     * Resolves the symbol from the registry using the texture source's effective parent ID.
     *
     * @return the resolved symbol, or {@link Symbol#ERROR_SYMBOL} if not found
     */
    public Symbol resolveSymbol() {
        if (SignRegistries.TEXTURES.get(textureSource.effectiveParentId()) instanceof Symbol symbol) {
            return symbol;
        }
        return Symbol.ERROR_SYMBOL;
    }

    @Override
    public float width() {
        return scale.x() * textureSource.resolve(ColorResolver.empty()).width();
    }

    @Override
    public float height() {
        return scale.y() * textureSource.resolve(ColorResolver.empty()).height();
    }

    /**
     * Creates a new symbol element with the given texture source, keeping the other properties the same.
     *
     * @param textureSource new texture source for the symbol
     * @return a new symbol element with the given texture source, keeping the other properties the same
     */
    public SymbolElement withTextureSource(TextureSource textureSource) {
        return new SymbolElement(x(), y(), alignment(), textureSource, scale);
    }

    /**
     * Creates a new symbol element with the given texture source and sets the scale to the default scale of the
     * resolved symbol.
     *
     * @param textureSource new texture source for the symbol
     * @return a new symbol element with the given texture source and default scale, keeping the other properties the same
     */
    public SymbolElement withTextureSourceAndDefaultScale(TextureSource textureSource) {
        var withSource = withTextureSource(textureSource);
        var defaultScale = withSource.resolveSymbol().defaultScale();
        return withSource.withScale(defaultScale);
    }

    /**
     * Creates a new symbol element with the given position, keeping the other properties the same.
     *
     * @param x local X coordinate
     * @param y local Y coordinate
     * @return a new symbol element with the given position, keeping the other properties the same
     */
    public SymbolElement withPosition(int x, int y) {
        return new SymbolElement(x, y, alignment(), textureSource, scale);
    }

    /**
     * Creates a new symbol element with the given alignment, keeping the other properties the same.
     *
     * @param alignment alignment of the symbol
     * @return a new symbol element with the given alignment, keeping the other properties the same
     */
    public SymbolElement withAlignment(Alignment alignment) {
        return new SymbolElement(x(), y(), alignment, textureSource, scale);
    }

    /**
     * Creates a new symbol element with the given scale, keeping the other properties the same.
     *
     * @param scale scale of the symbol, where (1.0, 1.0) is the default size
     * @return a new symbol element with the given scale, keeping the other properties the same
     */
    public SymbolElement withScale(Scale scale) {
        return new SymbolElement(x(), y(), alignment(), textureSource, scale);
    }
}
