package net.kdt.pojavlaunch.utils;

import java.util.Locale;

/**
 * Picks the Minecraft language that matches the phone, and reads and writes the lang line of options.txt.
 * Plain Java on purpose, with no Android classes, so it can be tested on a desktop JVM.
 */
public final class GameLanguage {
    /** English, used when the phone language is not one of the supported ones */
    public static final String FALLBACK = "en_us";
    private static final String LANG_KEY = "lang:";

    private GameLanguage() {}

    /**
     * @param locale the phone's language, may be null
     * @return the Minecraft code: th_th, ja_jp, zh_cn, zh_tw, vi_vn, or en_us for any other language
     */
    public static String fromLocale(Locale locale) {
        if (locale == null) return FALLBACK;
        switch (locale.getLanguage()) {
            case "th": return "th_th";
            case "ja": return "ja_jp";
            case "vi": return "vi_vn";
            case "zh": return isTraditional(locale) ? "zh_tw" : "zh_cn";
            default: return FALLBACK;
        }
    }

    /** Taiwan, Hong Kong and Macau read Traditional Chinese, and so does any Hant locale */
    private static boolean isTraditional(Locale locale) {
        String country = locale.getCountry();
        return locale.toLanguageTag().contains("Hant")
                || "TW".equals(country) || "HK".equals(country) || "MO".equals(country);
    }

    /** @return the value of the lang line in options.txt text, or null when there is no lang line */
    public static String readLanguage(String optionsText) {
        for (String line : optionsText.split("\n")) {
            if (line.startsWith(LANG_KEY)) return line.substring(LANG_KEY.length()).trim();
        }
        return null;
    }

    /**
     * @return the options.txt text with its lang line set to the given code. A missing lang line is
     * added at the end, and repeated ones are merged into the first.
     */
    public static String withLanguage(String optionsText, String language) {
        StringBuilder out = new StringBuilder();
        boolean written = false;
        for (String line : optionsText.split("\n")) {
            if (line.isEmpty()) continue;
            if (line.startsWith(LANG_KEY)) {
                if (!written) out.append(LANG_KEY).append(language).append('\n');
                written = true;
            } else {
                out.append(line).append('\n');
            }
        }
        if (!written) out.append(LANG_KEY).append(language).append('\n');
        return out.toString();
    }

    /**
     * Decides whether options.txt should get a new language, and which one.
     * @param current the lang value in options.txt now, or null when there is none
     * @param lastWritten the value the launcher wrote for this game folder last time, or null if it never wrote one
     * @param wanted the code for the phone's language
     * @return the code to write, or null to leave the file as it is
     */
    public static String languageToWrite(String current, String lastWritten, String wanted) {
        if (current == null) return wanted;
        if (current.equalsIgnoreCase(wanted)) return null;
        if (lastWritten == null) {
            // The launcher never set it, so only the English default is replaced; any other value came from the player
            return FALLBACK.equalsIgnoreCase(current) ? wanted : null;
        }
        // The launcher set it last time: follow the phone, unless the player picked another language in game
        return current.equalsIgnoreCase(lastWritten) ? wanted : null;
    }
}
