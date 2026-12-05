package de.clickism.clicksigns.util;

import java.nio.file.Path;

/**
 * Utility class for various helper methods.
 */
public final class Util {
    private Util() {
        // Utility class, no instances allowed
    }

    /**
     * Capitalizes the first letter of the given string.
     *
     * @param str the string to capitalize
     * @return the capitalized string, or the original string if it's null or empty
     */
    public static String capitalize(String str) {
        if (str == null || str.isEmpty()) return str;
        return str.substring(0, 1).toUpperCase() + str.substring(1);
    }

    /**
     * Opens the given path in the system's file explorer.
     *
     * @param path the path to open
     */
    public static void openPath(Path path) {
        //? if >= 26.3 {
        com.mojang.blaze3d.Blaze3D.openPath(path);
        //?} elif >= 26.1 {
        //net.minecraft.util.Util.getPlatform().openUri(path.toUri());
        //?} else
        //net.minecraft.Util.getPlatform().openUri(path.toUri());
    }
}
