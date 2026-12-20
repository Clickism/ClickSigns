package de.clickism.clicksigns.sign.texture.source;

/**
 * Represents an image axis.
 */
public enum Axis {
    HORIZONTAL,
    VERTICAL;

    public Axis opposite() {
        return this == HORIZONTAL
            ? VERTICAL
            : HORIZONTAL;
    }
}
