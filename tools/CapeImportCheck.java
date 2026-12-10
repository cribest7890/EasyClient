import io.cribest7890.easyclient.cape.CapePng;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.util.Arrays;
import javax.imageio.ImageIO;

/** Run after build: java -cp common/build/classes/java/main tools/CapeImportCheck.java */
class CapeImportCheck {
    static byte[] png(int w, int h) throws IOException {
        var image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        image.setRGB(w / 2, h / 2, 0xff16a7b3);
        var bytes = new ByteArrayOutputStream();
        ImageIO.write(image, "png", bytes);
        return bytes.toByteArray();
    }
    public static void main(String[] args) throws Exception {
        Path dir = Files.createTempDirectory("easyclient-cape-check-");
        try {
            for (int w : new int[]{64, 512, 1024, 4096}) {
                byte[] original = png(w, w / 2);
                String name = CapePng.install(dir, "cape", CapePng.read(new ByteArrayInputStream(original)));
                Path installed = dir.resolve(name + ".png");
                if (!Arrays.equals(original, Files.readAllBytes(installed))) throw new AssertionError("Changed imported bytes");
                var decoded = ImageIO.read(installed.toFile());
                if (decoded.getWidth() != w || decoded.getHeight() != w / 2 || decoded.getRGB(w / 2, w / 4) != 0xff16a7b3) throw new AssertionError("Lost HD pixel");
            }
            try (var files = Files.list(dir)) { if (files.count() != 4) throw new AssertionError("Duplicate replaced a cape"); }
            for (byte[] invalid : new byte[][]{png(128, 128), new byte[33], new byte[16*1024*1024+1]}) {
                try { CapePng.read(new ByteArrayInputStream(invalid)); throw new AssertionError("Invalid cape accepted"); }
                catch (IOException expected) { }
            }
            System.out.println("Cape import: HD pixel and byte preservation, duplicate filenames, format, aspect and size limits passed.");
        } finally {
            try (var files = Files.list(dir)) { for (var p : files.toList()) Files.delete(p); }
            Files.delete(dir);
        }
    }
}
