package net.kdt.pojavlaunch.utils;

import android.content.Context;
import android.util.Log;

import net.kdt.pojavlaunch.Tools;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;

/** Puts the Svadblock title pack into a game folder and turns it on in options.txt, before the game starts */
public final class TitlePackInstaller {
    private static final String ASSET_DIR = "svadblock/";

    private TitlePackInstaller() {}

    /**
     * Writes the pack into the game folder and lists it in options.txt. A failure is logged, and the game
     * starts without the pack.
     * @param ctx the context, to read the pack's images and text from the app's assets
     * @param gameDirPath the game folder that is about to start
     */
    public static void install(Context ctx, String gameDirPath) {
        try {
            Map<String, byte[]> entries = TitlePack.buildEntries(
                    readAsset(ctx, "panorama.png"),
                    readAsset(ctx, "logo.png"),
                    readAsset(ctx, "edition.png"),
                    readAsset(ctx, "splashes.txt"));
            byte[] zip = TitlePack.buildZip(entries);

            File packsDir = new File(gameDirPath, "resourcepacks");
            if (!packsDir.isDirectory() && !packsDir.mkdirs()) {
                throw new IOException("Cannot create " + packsDir);
            }
            writeReplacing(new File(packsDir, TitlePack.FILE_NAME), zip);

            File optionFile = new File(gameDirPath, "options.txt");
            String text = optionFile.isFile() ? Tools.read(optionFile.getAbsolutePath()) : "";
            String updated = TitlePack.withPackEnabled(text, TitlePack.OPTION_ENTRY);
            if (!updated.equals(text)) Tools.write(optionFile.getAbsolutePath(), updated);
        } catch (IOException | RuntimeException e) {
            Log.w(Tools.APP_NAME, "Could not install the title pack", e);
        }
    }

    private static byte[] readAsset(Context ctx, String name) throws IOException {
        try (InputStream in = ctx.getAssets().open(ASSET_DIR + name)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[16 * 1024];
            int count;
            while ((count = in.read(buffer)) != -1) out.write(buffer, 0, count);
            return out.toByteArray();
        }
    }

    /** Writes through a temporary file, so a half-written pack is never left in place */
    private static void writeReplacing(File target, byte[] data) throws IOException {
        File temp = new File(target.getParentFile(), target.getName() + ".tmp");
        try (FileOutputStream out = new FileOutputStream(temp)) {
            out.write(data);
        }
        if (target.exists() && !target.delete()) throw new IOException("Cannot replace " + target);
        if (!temp.renameTo(target)) throw new IOException("Cannot move the pack into place");
    }
}
