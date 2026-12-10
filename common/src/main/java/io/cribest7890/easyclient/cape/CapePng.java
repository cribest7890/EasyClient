package io.cribest7890.easyclient.cape;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.file.*;
import javax.imageio.ImageIO;

/** Validate dimensions before allocating the image; retain the original PNG bytes. */
public final class CapePng {
    private static final int LIMIT = 16 * 1024 * 1024;
    private CapePng() {}

    public static byte[] read(InputStream input) throws IOException {
        byte[] bytes = input.readNBytes(LIMIT + 1);
        if (bytes.length > LIMIT) throw new IOException("PNG exceeds 16 MiB");
        if (bytes.length < 33) throw new IOException("Incomplete PNG");
        var header = ByteBuffer.wrap(bytes);
        if (header.getLong() != 0x89504E470D0A1A0AL || header.getInt() != 13 || header.getInt() != 0x49484452)
            throw new IOException("Not a PNG image");
        int w = header.getInt(), h = header.getInt();
        if (w < 64 || w > 4096 || w % 64 != 0 || h != w / 2)
            throw new IOException("Use a scaled 64×32 atlas, up to 4096×2048");
        return bytes;
    }

    public static String install(Path directory, String proposedName, byte[] bytes) throws IOException {
        // Callers supply header-checked bytes; reject truncated image data before publishing.
        if (ImageIO.read(new ByteArrayInputStream(bytes)) == null) throw new IOException("Unreadable PNG");
        String base = proposedName.replaceAll("[^A-Za-z0-9_-]", "_");
        if (base.isBlank()) base = "cape";
        base = base.substring(0, Math.min(80, base.length()));
        Path temp = Files.createTempFile(directory, ".cape-import-", ".part");
        try {
            Files.write(temp, bytes);
            for (int n = 1; ; n++) {
                String name = n == 1 ? base : base + "_" + n;
                try { Files.move(temp, directory.resolve(name + ".png")); return name; }
                catch (FileAlreadyExistsException ignored) { /* preserve the installed cape */ }
            }
        } finally { Files.deleteIfExists(temp); }
    }
}
