import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;

import javax.imageio.ImageIO;

/// Draws the application icon: the head of the CA-53W-1 seen from the front, with the black case,
/// the grey LCD showing the time and the black keyboard with its grey keys and the orange `=` key.
///
/// Run from the project root with `java tools/IconGenerator.java`. Every size is drawn on its own
/// with Java2D; small sizes get fewer keys and no digits.
public final class IconGenerator {

    private static final Path WINDOW_ICONS = Path.of("src/main/resources/name/ulbricht/casio/ca53w/icons");
    private static final Path WINDOWS_ICON = Path.of("src/packaging/windows/casio-ca53w.ico");
    private static final Path LINUX_ICON = Path.of("src/packaging/linux/casio-ca53w.png");
    private static final Path MACOS_ICON = Path.of("src/packaging/macos/casio-ca53w.icns");

    private static final int[] WINDOW_SIZES = {16, 20, 24, 32, 40, 48, 64, 128, 256};
    private static final int[] ICO_SIZES = {16, 20, 24, 32, 40, 48, 64, 256};
    private static final int[] ICNS_SIZES = {16, 32, 64, 128, 256, 512, 1024};
    private static final String[] ICNS_TYPES = {"icp4", "icp5", "icp6", "ic07", "ic08", "ic09", "ic10"};
    private static final int LINUX_SIZE = 256;

    // Colours of the watch, taken from the product photo
    private static final Color RESIN = new Color(0x2B2C2E);
    private static final Color RESIN_EDGE = new Color(0x141516);
    private static final Color GLASS = new Color(0x0E0F10);
    private static final Color LCD = new Color(0xB9BCAE);
    private static final Color SEGMENT = new Color(0x26282A);
    private static final Color KEY = new Color(0x5A5C60);
    private static final Color ORANGE = new Color(0xE0882A);

    /// The seven segments a to g of each digit shown on the LCD: 1, 0, 5, 8.
    private static final boolean[][] DIGITS = {
        {false, true, true, false, false, false, false},
        {true, true, true, true, true, true, false},
        {true, false, true, true, false, true, true},
        {true, true, true, true, true, true, true},
    };

    private IconGenerator() {
    }

    /// Writes all icon files; existing files are overwritten.
    ///
    /// @param args not used
    /// @throws IOException if a file cannot be written
    public static void main(final String[] args) throws IOException {
        for (final var size : WINDOW_SIZES) {
            writePng(WINDOW_ICONS.resolve("app-" + size + ".png"), size);
        }
        writeIco(WINDOWS_ICON, ICO_SIZES);
        writePng(LINUX_ICON, LINUX_SIZE);
        writeIcns(MACOS_ICON);
    }

    /// The motif: the watch head without the strap, filling the height of the icon.
    private static void draw(final Graphics2D g, final int size) {
        final var small = size <= 24;
        final var medium = size <= 48;

        // The resin case: about 43 × 34 mm, a bit wider in small icons so that the keys stay visible
        final var height = size * 0.96;
        final var width = height * (small ? 0.9 : 0.82);
        final var left = (size - width) / 2;
        final var top = (size - height) / 2;
        final var corner = width * 0.22;
        g.setColor(RESIN_EDGE);
        g.fill(new RoundRectangle2D.Double(left, top, width, height, corner, corner));
        final var rim = Math.max(1.0, size / 48.0);
        g.setColor(RESIN);
        g.fill(new RoundRectangle2D.Double(left + rim, top + rim, width - 2 * rim, height - 2 * rim, corner,
                corner));

        // The black glass over the display and the keyboard
        final var glassLeft = left + width * 0.08;
        final var glassWidth = width * 0.84;
        final var glassTop = top + height * 0.07;
        final var glassHeight = height * 0.86;
        final var glassCorner = glassWidth * 0.1;
        g.setColor(GLASS);
        g.fill(new RoundRectangle2D.Double(glassLeft, glassTop, glassWidth, glassHeight, glassCorner,
                glassCorner));

        // The LCD in the upper half
        final var lcdLeft = glassLeft + glassWidth * 0.08;
        final var lcdTop = glassTop + glassHeight * (small ? 0.08 : 0.16);
        final var lcdWidth = glassWidth * 0.84;
        final var lcdHeight = glassHeight * (small ? 0.36 : 0.3);
        g.setColor(LCD);
        g.fill(new Rectangle2D.Double(lcdLeft, lcdTop, lcdWidth, lcdHeight));
        if (!small) {
            drawDigits(g, lcdLeft, lcdTop, lcdWidth, lcdHeight, medium);
        }

        // The keyboard: four rows of four grey keys, the = key orange like its label
        final var columns = small ? 3 : 4;
        final var rows = small ? 2 : medium ? 3 : 4;
        final var padX = glassWidth * 0.08;
        final var keysTop = lcdTop + lcdHeight + glassHeight * 0.08;
        final var keysBottom = glassTop + glassHeight - glassHeight * 0.06;
        final var cellWidth = (glassWidth - 2 * padX) / columns;
        final var cellHeight = (keysBottom - keysTop) / rows;
        final var gapX = Math.max(1.0, cellWidth * (small ? 0.25 : 0.3));
        final var gapY = Math.max(1.0, cellHeight * (small ? 0.35 : 0.45));
        for (var row = 0; row < rows; row++) {
            for (var column = 0; column < columns; column++) {
                final var last = row == rows - 1;
                g.setColor(last && column == columns - 2 ? ORANGE : KEY);
                final var x = glassLeft + padX + column * cellWidth + gapX / 2;
                final var y = keysTop + row * cellHeight + gapY / 2;
                final var w = cellWidth - gapX;
                final var h = cellHeight - gapY;
                g.fill(new RoundRectangle2D.Double(x, y, w, h, h, h));
            }
        }
    }

    /// Draws the time 10:58 centred in seven segments, like the main line of the LCD.
    private static void drawDigits(final Graphics2D g, final double left, final double top, final double width,
            final double height, final boolean medium) {
        final var digitHeight = height * 0.62;
        final var digitWidth = digitHeight * 0.5;
        final var thickness = Math.max(1.0, digitHeight * (medium ? 0.16 : 0.12));
        final var spacing = digitWidth * 0.4;
        final var colon = digitWidth * 0.6;
        final var y = top + (height - digitHeight) / 2;
        final var total = DIGITS.length * digitWidth + (DIGITS.length - 2) * spacing + colon;
        var x = left + (width - total) / 2;
        g.setColor(SEGMENT);
        for (var i = 0; i < DIGITS.length; i++) {
            final var segments = DIGITS[i];
            final var middle = y + digitHeight / 2 - thickness / 2;
            final var bottom = y + digitHeight - thickness;
            final var right = x + digitWidth - thickness;
            final var halfHeight = digitHeight / 2;
            fillIf(g, segments[0], x, y, digitWidth, thickness);
            fillIf(g, segments[1], right, y, thickness, halfHeight);
            fillIf(g, segments[2], right, y + halfHeight, thickness, halfHeight);
            fillIf(g, segments[3], x, bottom, digitWidth, thickness);
            fillIf(g, segments[4], x, y + halfHeight, thickness, halfHeight);
            fillIf(g, segments[5], x, y, thickness, halfHeight);
            fillIf(g, segments[6], x, middle, digitWidth, thickness);
            if (i == 1) {
                // The colon between hours and minutes
                final var dot = thickness;
                final var dotX = x + digitWidth + (colon - dot) / 2;
                g.fill(new Rectangle2D.Double(dotX, y + digitHeight * 0.28 - dot / 2, dot, dot));
                g.fill(new Rectangle2D.Double(dotX, y + digitHeight * 0.72 - dot / 2, dot, dot));
                x += digitWidth + colon;
            } else {
                x += digitWidth + spacing;
            }
        }
    }

    private static void fillIf(final Graphics2D g, final boolean on, final double x, final double y,
            final double width, final double height) {
        if (on) {
            g.fill(new Rectangle2D.Double(x, y, width, height));
        }
    }

    private static byte[] render(final int size) throws IOException {
        final var image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        final var g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        draw(g, size);
        g.dispose();
        final var bytes = new ByteArrayOutputStream();
        ImageIO.write(image, "png", bytes);
        return bytes.toByteArray();
    }

    private static void writePng(final Path file, final int size) throws IOException {
        Files.createDirectories(file.getParent());
        Files.write(file, render(size));
    }

    /// Writes a Windows icon whose entries are PNG images (supported since Windows Vista).
    private static void writeIco(final Path file, final int... sizes) throws IOException {
        final var pngs = new ArrayList<byte[]>();
        for (final var size : sizes) {
            pngs.add(render(size));
        }
        final var headerSize = 6 + 16 * sizes.length;
        final var total = headerSize + pngs.stream().mapToInt(png -> png.length).sum();
        final var buffer = ByteBuffer.allocate(total).order(ByteOrder.LITTLE_ENDIAN);
        buffer.putShort((short) 0).putShort((short) 1).putShort((short) sizes.length);
        var offset = headerSize;
        for (var i = 0; i < sizes.length; i++) {
            final var dimension = (byte) (sizes[i] >= 256 ? 0 : sizes[i]);
            buffer.put(dimension).put(dimension).put((byte) 0).put((byte) 0);
            buffer.putShort((short) 1).putShort((short) 32);
            buffer.putInt(pngs.get(i).length).putInt(offset);
            offset += pngs.get(i).length;
        }
        pngs.forEach(buffer::put);
        Files.createDirectories(file.getParent());
        Files.write(file, buffer.array());
    }

    /// Writes a macOS icon whose entries are PNG images.
    private static void writeIcns(final Path file) throws IOException {
        final var entries = new ByteArrayOutputStream();
        for (var i = 0; i < ICNS_SIZES.length; i++) {
            final var png = render(ICNS_SIZES[i]);
            entries.write(ICNS_TYPES[i].getBytes(StandardCharsets.US_ASCII));
            entries.write(ByteBuffer.allocate(4).putInt(8 + png.length).array());
            entries.write(png);
        }
        final var icns = new ByteArrayOutputStream();
        icns.write("icns".getBytes(StandardCharsets.US_ASCII));
        icns.write(ByteBuffer.allocate(4).putInt(8 + entries.size()).array());
        entries.writeTo(icns);
        Files.createDirectories(file.getParent());
        Files.write(file, icns.toByteArray());
    }
}
