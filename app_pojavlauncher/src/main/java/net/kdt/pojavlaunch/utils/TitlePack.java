package net.kdt.pojavlaunch.utils;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * The Svadblock start screen: a resource pack that replaces the title panorama, the logo, the splash and two
 * texts. Only the game's asset files are replaced, the game jar itself is not touched.
 * Plain Java on purpose, with no Android classes, so it can be tested on a desktop JVM.
 */
public final class TitlePack {
    /** File name of the pack inside the game's resourcepacks folder */
    public static final String FILE_NAME = "svadblock-title.zip";
    /** How options.txt names the pack */
    public static final String OPTION_ENTRY = "file/" + FILE_NAME;
    /** Text on the footer, where the game shows its copyright line */
    public static final String CREDITS_TEXT = "Voiz INC Do not Mojang AB!";
    /** Text on the Realms button */
    public static final String REALMS_TEXT = "Voiz INC Realms";

    /** Language files that get the two texts: the codes GameLanguage can pick, plus English */
    static final String[] LANGUAGES = {"en_us", "th_th", "ja_jp", "vi_vn", "zh_cn", "zh_tw"};

    private static final String TITLE_DIR = "assets/minecraft/textures/gui/title/";
    private static final String PACKS_KEY = "resourcePacks:";
    private static final String VANILLA = "vanilla";
    /** A wide range, so the game accepts the pack whatever its exact resource format version is */
    private static final String PACK_MCMETA =
            "{\"pack\":{\"description\":\"Svadblock title screen\",\"min_format\":1,\"max_format\":999}}\n";

    private TitlePack() {}

    /**
     * @param panorama the panorama image, used for all six faces
     * @param logo the title logo image
     * @param edition the edition strip image, blank so the game shows no edition text
     * @param splashes the splash list
     * @return the pack's files, zip entry name to content
     */
    public static Map<String, byte[]> buildEntries(byte[] panorama, byte[] logo, byte[] edition, byte[] splashes) {
        Map<String, byte[]> entries = new LinkedHashMap<>();
        entries.put("pack.mcmeta", bytes(PACK_MCMETA));
        for (int face = 0; face < 6; face++) {
            entries.put(TITLE_DIR + "background/panorama_" + face + ".png", panorama);
        }
        entries.put(TITLE_DIR + "minecraft.png", logo);
        entries.put(TITLE_DIR + "edition.png", edition);
        entries.put("assets/minecraft/texts/splashes.txt", splashes);
        byte[] lang = bytes(languageJson());
        for (String code : LANGUAGES) {
            entries.put("assets/minecraft/lang/" + code + ".json", lang);
        }
        return entries;
    }

    /** @return the lang file: the footer text and the Realms button text. Keys the game does not know are ignored */
    public static String languageJson() {
        return "{\n"
                + "  \"title.credits\": \"" + CREDITS_TEXT + "\",\n"
                + "  \"menu.online\": \"" + REALMS_TEXT + "\"\n"
                + "}\n";
    }

    /**
     * @param entries the pack's files, zip entry name to content, in the order they should be written
     * @return the pack as zip file bytes
     */
    public static byte[] buildZip(Map<String, byte[]> entries) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            for (Map.Entry<String, byte[]> entry : entries.entrySet()) {
                zip.putNextEntry(new ZipEntry(entry.getKey()));
                zip.write(entry.getValue());
                zip.closeEntry();
            }
        }
        return bytes.toByteArray();
    }

    /**
     * Lists the pack in the resourcePacks line of options.txt text. The other packs keep their order and
     * "vanilla" stays first. The pack always goes last, so it wins over the others, even when options.txt
     * already lists it higher up. Calling it again changes nothing.
     * @param optionsText the options.txt text, may be empty
     * @param entry the pack's name in the list, such as file/svadblock-title.zip
     * @return the options.txt text to write
     */
    public static String withPackEnabled(String optionsText, String entry) {
        List<String> packs = new ArrayList<>();
        List<String> kept = new ArrayList<>();
        int packsIndex = -1;
        for (String raw : optionsText.split("\n")) {
            String line = raw.endsWith("\r") ? raw.substring(0, raw.length() - 1) : raw;
            if (line.isEmpty()) continue;
            if (line.startsWith(PACKS_KEY)) {
                // Keep the position of the first such line, and merge any repeated ones into it
                if (packsIndex < 0) {
                    packsIndex = kept.size();
                    kept.add("");
                }
                for (String pack : parseList(line.substring(PACKS_KEY.length()))) {
                    if (!packs.contains(pack)) packs.add(pack);
                }
            } else {
                kept.add(line);
            }
        }
        if (!packs.contains(VANILLA)) packs.add(0, VANILLA);
        // Moved to the end even when it is already listed, so a pack the game put after it cannot hide its texts
        packs.remove(entry);
        packs.add(entry);

        String packsLine = PACKS_KEY + formatList(packs);
        if (packsIndex < 0) kept.add(packsLine);
        else kept.set(packsIndex, packsLine);

        StringBuilder out = new StringBuilder();
        for (String line : kept) out.append(line).append('\n');
        return out.toString();
    }

    /** @return the items of a list such as ["vanilla","file/a.zip"], without the quotes */
    static List<String> parseList(String value) {
        String inner = value.trim();
        if (inner.startsWith("[")) inner = inner.substring(1);
        if (inner.endsWith("]")) inner = inner.substring(0, inner.length() - 1);
        List<String> items = new ArrayList<>();
        for (String part : inner.split(",")) {
            String item = part.trim();
            if (item.length() >= 2 && item.startsWith("\"") && item.endsWith("\"")) {
                item = item.substring(1, item.length() - 1);
            }
            if (!item.isEmpty()) items.add(item);
        }
        return items;
    }

    /** @return the list in the form the game writes, such as ["vanilla","file/a.zip"] */
    static String formatList(List<String> items) {
        StringBuilder out = new StringBuilder("[");
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) out.append(',');
            out.append('"').append(items.get(i)).append('"');
        }
        return out.append(']').toString();
    }

    private static byte[] bytes(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }
}
