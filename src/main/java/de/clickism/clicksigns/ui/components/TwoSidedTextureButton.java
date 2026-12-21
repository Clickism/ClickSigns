package de.clickism.clicksigns.ui.components;

import de.clickism.clicksigns.registry.SignRegistries;
import de.clickism.clicksigns.sign.RoadSign;
import de.clickism.clicksigns.sign.SignTexture;
import de.clickism.clicksigns.sign.color.ColorResolver;
import de.clickism.clicksigns.sign.texture.TextureType;
import de.clickism.clicksigns.sign.texture.source.TextureSource;
import de.clickism.clicksigns.util.Size;
import de.clickism.clickui.UiComponent;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.function.Consumer;

import static de.clickism.clicksigns.util.ComponentUtil.t;

/**
 * A UI component that displays two texture buttons side by side, one for the front texture and one for the back texture.
 */
public class TwoSidedTextureButton extends UiComponent<TwoSidedTextureButton> implements CommonComponents {
    private final ColorResolver colorResolver;
    private final Collection<TextureType> categories;
    private final TextureSource frontSource;
    private final TextureSource backSource;
    private Consumer<TextureSource> onFrontSelected = source -> {};
    private Consumer<TextureSource> onBackSelected = source -> {};
    private final Size desiredSize;
    private boolean maskBack = false;

    public TwoSidedTextureButton(
        TextureSource frontSource,
        TextureSource backSource,
        ColorResolver colorResolver,
        Collection<TextureType> categories,
        Size desiredSize
    ) {
        this.frontSource = frontSource;
        this.backSource = backSource;
        this.colorResolver = colorResolver;
        this.categories = categories;
        this.desiredSize = desiredSize;
    }

    public TwoSidedTextureButton onFrontSelected(Consumer<TextureSource> onFrontSelected) {
        this.onFrontSelected = onFrontSelected;
        this.invalidateTree();
        return this;
    }

    public TwoSidedTextureButton onBackSelected(Consumer<TextureSource> onBackSelected) {
        this.onBackSelected = onBackSelected;
        this.invalidateTree();
        return this;
    }

    public TwoSidedTextureButton maskBack() {
        this.maskBack = true;
        this.invalidateTree();
        return this;
    }

    @Override
    protected void build() {
        var frontPreview = frontSource.resizeAtLeast(TextureButton.TEXTURE_SIZE, TextureButton.TEXTURE_SIZE);
        var backButton = new TextureButton(backSource, null, colorResolver, categories)
            .onTextureSelected(textureSource ->
                onBackSelected.accept(textureSource.resize(desiredSize)))
            // Don't resize if edited
            .onTextureEdited(onBackSelected);
        if (maskBack) {
            backButton.previewSource(RoadSign.maskedBackOf(frontPreview, backSource, false));
        }
        this
            .growWidth()
            .children(box()
                .horizontal()
                .growWidth()
                .childGap(4)
                .children(
                    withHeader(
                        t("clicksigns.ui.textures.front"),
                        new TextureButton(frontSource, null, colorResolver, categories)
                            .previewSource(frontPreview)
                            .onTextureSelected(textureSource -> {
                                var resizedFront = textureSource.resize(desiredSize);
                                onFrontSelected.accept(resizedFront);
                                var preferredBack = resolvePreferredBack(resizedFront);
                                if (preferredBack != null) {
                                    onBackSelected.accept(preferredBack);
                                }
                            })
                            // Don't resize if edited
                            .onTextureEdited(onFrontSelected)
                    ),
                    withHeader(
                        t("clicksigns.ui.textures.back"),
                        backButton
                    )
                )
            );
    }

    private @Nullable TextureSource resolvePreferredBack(TextureSource front) {
        if (!(SignRegistries.TEXTURES.get(front.effectiveParentId()) instanceof SignTexture signTexture)) {
            return null;
        }
        var backId = signTexture.preferredBackId();
        if (backId == null) {
            return null;
        }
        if (backId.equals(signTexture.identifier())) {
            return front;
        }
        var back = SignRegistries.TEXTURES.get(backId);
        return back != null ? back.textureSource().resize(front.resolve(ColorResolver.empty())) : null;
    }
}
