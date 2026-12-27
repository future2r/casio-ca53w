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

    /// How much detail fits into an icon.
    private enum Detail {
        /// Few large keys, no digits.
        SMALL(2, 3),
        /// Digits with thick segments.
        MEDIUM(3, 4),
        /// The whole keyboard.
        LARGE(4, 4);

        private final int keyRows;
        private final int keyColumns;

        Detail(final int keyRows, final int keyColumns) {
            this.keyRows = keyRows;
            this.keyColumns = keyColumns;
        }

        static Detail of(final int size) {
            if (size <= 24) {
                return SMALL;
            }
            return size <= 48 ? MEDIUM : LARGE;
        }
    }

    /// The motif: the watch head without the strap, filling the height of the icon.
    private static void draw(final Graphics2D g, final int size) {
        final var detail = Detail.of(size);
        final var small = detail == Detail.SMALL;

        // The resin case: about 43 × 34 mm, a bit wider in small icons so that the keys stay visible
        final var height = size * 0.96;
        final var width = height * (small ? 0.9 : 0.82);
        final var head = new Rectangle2D.Double((size - width) / 2, (size - height) / 2, width, height);
        drawCase(g, head, Math.max(1.0, size / 48.0));

        // The black glass over the display and the keyboard
        final var glass = new Rectangle2D.Double(head.x + width * 0.08, head.y + height * 0.07, width * 0.84,
                height * 0.86);
        fillRounded(g, GLASS, glass, glass.width * 0.1);

        // The LCD in the upper half
        final var lcd = new Rectangle2D.Double(glass.x + glass.width * 0.08,
                glass.y + glass.height * (small ? 0.08 : 0.16), glass.width * 0.84,
                glass.height * (small ? 0.36 : 0.3));
        g.setColor(LCD);
        g.fill(lcd);
        if (!small) {
            drawDigits(g, lcd, detail);
        }

        final var padding = glass.width * 0.08;
        final var keysTop = lcd.y + lcd.height + glass.height * 0.08;
        final var keysBottom = glass.y + glass.height - glass.height * 0.06;
        drawKeys(g, new Rectangle2D.Double(glass.x + padding, keysTop, glass.width - 2 * padding,
                keysBottom - keysTop), detail);
    }

    private static void drawCase(final Graphics2D g, final Rectangle2D.Double head, final double rim) {
        final var corner = head.width * 0.22;
        fillRounded(g, RESIN_EDGE, head, corner);
        fillRounded(g, RESIN, new Rectangle2D.Double(head.x + rim, head.y + rim, head.width - 2 * rim,
                head.height - 2 * rim), corner);
    }

    /// Draws the grey keys, the `=` key orange like its label.
    private static void drawKeys(final Graphics2D g, final Rectangle2D.Double area, final Detail detail) {
        final var small = detail == Detail.SMALL;
        final var cellWidth = area.width / detail.keyColumns;
        final var cellHeight = area.height / detail.keyRows;
        final var gapX = Math.max(1.0, cellWidth * (small ? 0.25 : 0.3));
        final var gapY = Math.max(1.0, cellHeight * (small ? 0.35 : 0.45));
        for (var row = 0; row < detail.keyRows; row++) {
            for (var column = 0; column < detail.keyColumns; column++) {
                final var equalsKey = row == detail.keyRows - 1 && column == detail.keyColumns - 2;
                final var key = new Rectangle2D.Double(area.x + column * cellWidth + gapX / 2,
                        area.y + row * cellHeight + gapY / 2, cellWidth - gapX, cellHeight - gapY);
                fillRounded(g, equalsKey ? ORANGE : KEY, key, key.height);
            }
        }
    }

    private static void fillRounded(final Graphics2D g, final Color color, final Rectangle2D.Double shape,
            final double corner) {
        g.setColor(color);
        g.fill(new RoundRectangle2D.Double(shape.x, shape.y, shape.width, shape.height, corner, corner));
    }

    /// Draws the time 10:58 centred in seven segments, like the main line of the LCD.
    private static void drawDigits(final Graphics2D g, final Rectangle2D.Double lcd, final Detail detail) {
        final var digitHeight = lcd.height * 0.62;
        final var digitWidth = digitHeight * 0.5;
        final var thickness = Math.max(1.0, digitHeight * (detail == Detail.MEDIUM ? 0.16 : 0.12));
        final var spacing = digitWidth * 0.4;
        final var colon = digitWidth * 0.6;
        final var y = lcd.y + (lcd.height - digitHeight) / 2;
        final var total = DIGITS.length * digitWidth + (DIGITS.length - 2) * spacing + colon;
        var x = lcd.x + (lcd.width - total) / 2;
        g.setColor(SEGMENT);
        for (var i = 0; i < DIGITS.length; i++) {
            drawDigit(g, DIGITS[i], new Rectangle2D.Double(x, y, digitWidth, digitHeight), thickness);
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

    private static void drawDigit(final Graphics2D g, final boolean[] segments, final Rectangle2D.Double cell,
            final double thickness) {
        final var middle = cell.y + cell.height / 2 - thickness / 2;
        final var bottom = cell.y + cell.height - thickness;
        final var right = cell.x + cell.width - thickness;
        final var halfHeight = cell.height / 2;
        fillIf(g, segments[0], cell.x, cell.y, cell.width, thickness);
        fillIf(g, segments[1], right, cell.y, thickness, halfHeight);
        fillIf(g, segments[2], right, cell.y + halfHeight, thickness, halfHeight);
        fillIf(g, segments[3], cell.x, bottom, cell.width, thickness);
        fillIf(g, segments[4], cell.x, cell.y + halfHeight, thickness, halfHeight);
        fillIf(g, segments[5], cell.x, cell.y, thickness, halfHeight);
        fillIf(g, segments[6], cell.x, middle, cell.width, thickness);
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
