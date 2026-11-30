package de.clickism.clicksigns.util;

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
}
