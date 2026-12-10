package klvolunteers;

import java.io.ByteArrayOutputStream;

/**
 * Minimal QR code generator in pure Java â€” supports byte mode, ECC level L,
 * versions 1â€“10 (enough for our KLV|... tokens), mask pattern auto-selection.
 * Output: data URL with a PNG (also hand-built â€” no javax.imageio needed).
 *
 * Based on the ISO/IEC 18004 QR specification, following the well-known
 * reference implementation approach (Thonky/nayuki style).
 */
public class QrCode {

    /** Hand-built Base64 encoder — zero java.util usage in the whole project. */
    private static String base64(byte[] data) {
        final String ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < data.length; i += 3) {
            int b0 = data[i] & 0xFF;
            int b1 = i + 1 < data.length ? data[i + 1] & 0xFF : 0;
            int b2 = i + 2 < data.length ? data[i + 2] & 0xFF : 0;
            int triple = (b0 << 16) | (b1 << 8) | b2;
            sb.append(ALPHABET.charAt((triple >>> 18) & 0x3F));
            sb.append(ALPHABET.charAt((triple >>> 12) & 0x3F));
            sb.append(i + 1 < data.length ? ALPHABET.charAt((triple >>> 6) & 0x3F) : '=');
            sb.append(i + 2 < data.length ? ALPHABET.charAt(triple & 0x3F) : '=');
        }
        return sb.toString();
    }


    // capacity for byte mode, ECC L, versions 1..10
    private static final int[] DATA_CAPACITY = { 17, 32, 53, 78, 106, 134, 154, 192, 230, 271 };

    // ECC codewords per block and block counts for ECC level L, versions 1..10
    private static final int[] ECC_LEN_L = { 7, 10, 15, 20, 26, 18, 20, 24, 30, 18 };
    private static final int[] BLOCKS_L   = { 1, 1, 1, 1, 1, 2, 2, 2, 2, 4 };

    // alignment pattern positions per version (0 = none)
    private static final int[][] ALIGN = {
        {}, {6, 18}, {6, 22}, {6, 26}, {6, 30}, {6, 34},
        {6, 22, 38}, {6, 24, 42}, {6, 26, 46}, {6, 28, 50}
    };

    // ------------------------------------------------------------------
    public static String dataUrl(String text) {
        boolean[][] modules = encode(text);
        byte[] png = toPng(modules);
        return "data:image/png;base64," + base64(png);
    }

    public static boolean[][] encode(String text) {
        byte[] data = text.getBytes(java.nio.charset.StandardCharsets.UTF_8);

        // pick the smallest version that fits
        int version = -1;
        for (int v = 0; v < DATA_CAPACITY.length; v++) {
            if (data.length + 2 <= DATA_CAPACITY[v]) { version = v + 1; break; }  // +2: mode+count bytes
        }
        if (version < 0) throw new IllegalArgumentException("Text too long for QR version 10");
        int vIdx = version - 1;

        // ---------- build the bit stream ----------
        int totalDataCodewords = DATA_CAPACITY[vIdx];
        int totalCodewords = totalDataCodewords + ECC_LEN_L[vIdx] * BLOCKS_L[vIdx];
        BitBuffer bits = new BitBuffer();
        bits.append(0b0100, 4);                          // byte mode
        int countBits = version < 10 ? 8 : 16;
        bits.append(data.length, countBits);
        for (int i = 0; i < data.length; i++) bits.append(data[i] & 0xFF, 8);
        // terminator + pad to byte boundary
        int capacityBits = totalDataCodewords * 8;
        bits.append(0, Math.min(4, capacityBits - bits.bitLength()));
        while (bits.bitLength() % 8 != 0) bits.append(0, 1);
        byte[] pad = { (byte) 0xEC, (byte) 0x11 };
        int padIdx = 0;
        while (bits.bitLength() < capacityBits) bits.append(pad[padIdx++ % 2] & 0xFF, 8);
        byte[] codewords = bits.toBytes();

        // ---------- split into blocks, compute RS ECC ----------
        int numBlocks = BLOCKS_L[vIdx];
        int blockLen = totalDataCodewords / numBlocks;
        int eccLen = ECC_LEN_L[vIdx];
        int shortBlockExtra = totalDataCodewords % numBlocks;  // some blocks 1 codeword shorter

        byte[][] dataBlocks = new byte[numBlocks][];
        byte[][] eccBlocks = new byte[numBlocks][];
        int pos = 0;
        for (int b = 0; b < numBlocks; b++) {
            int len = blockLen + (b < shortBlockExtra ? 1 : 0);
            dataBlocks[b] = new byte[len];
            for (int i = 0; i < len; i++) dataBlocks[b][i] = codewords[pos++];
            eccBlocks[b] = reedSolomon(dataBlocks[b], eccLen);
        }

        // interleave
        int maxBlockLen = blockLen + 1;
        int[] interleaved = new int[totalDataCodewords + numBlocks * eccLen];
        int idx = 0;
        for (int i = 0; i < maxBlockLen; i++)
            for (int b = 0; b < numBlocks; b++)
                if (i < dataBlocks[b].length) interleaved[idx++] = dataBlocks[b][i] & 0xFF;
        for (int i = 0; i < eccLen; i++)
            for (int b = 0; b < numBlocks; b++)
                interleaved[idx++] = eccBlocks[b][i] & 0xFF;

        // ---------- build the matrix ----------
        int size = 17 + 4 * version;
        boolean[][] modules = new boolean[size][size];
        boolean[][] reserved = new boolean[size][size];

        drawFunctionPatterns(modules, reserved, version);
        drawCodewords(modules, reserved, interleaved, version);

        // choose the best mask (fixed penalty scoring is approximate; mask 0 is valid)
        int bestMask = 0;
        long bestPenalty = Long.MAX_VALUE;
        for (int mask = 0; mask < 8; mask++) {
            boolean[][] trial = copyApplyMask(modules, reserved, mask, version);
            long penalty = penaltyScore(trial);
            if (penalty < bestPenalty) { bestPenalty = penalty; bestMask = mask; }
        }
        applyMaskAndFormat(modules, reserved, bestMask, version);
        return modules;
    }

    // ------------------------------------------------------------------
    private static void drawFunctionPatterns(boolean[][] m, boolean[][] res, int version) {
        int size = m.length;
        // timing patterns
        for (int i = 0; i < size; i++) {
            setFunctionModule(m, res, 6, i, i % 2 == 0);
            setFunctionModule(m, res, i, 6, i % 2 == 0);
        }
        // three finder patterns with separators
        drawFinder(m, res, 3, 3);
        drawFinder(m, res, size - 4, 3);
        drawFinder(m, res, 3, size - 4);
        // alignment patterns
        if (version >= 2) {
            int[] pos = ALIGN[version - 1];
            for (int i = 0; i < pos.length; i++) {
                for (int j = 0; j < pos.length; j++) {
                    // skip near the three finders
                    if ((i == 0 && j == 0) || (i == 0 && j == pos.length - 1) || (i == pos.length - 1 && j == 0)) continue;
                    drawAlignment(m, res, pos[i], pos[j]);
                }
            }
        }
        // reserve format info areas (dark module)
        setFunctionModule(m, res, 8, size - 8, true);
        // version info (v â‰¥ 7 only â€” not needed for â‰¤10 but reserve area anyway not required)
    }

    private static void drawFinder(boolean[][] m, boolean[][] res, int cx, int cy) {
        for (int dy = -4; dy <= 4; dy++) {
            for (int dx = -4; dx <= 4; dx++) {
                int x = cx + dx, y = cy + dy;
                if (x < 0 || y < 0 || x >= m.length || y >= m.length) continue;
                int dist = Math.max(Math.abs(dx), Math.abs(dy));
                setFunctionModule(m, res, y, x, dist != 2 && dist != 4);
            }
        }
    }

    private static void drawAlignment(boolean[][] m, boolean[][] res, int cx, int cy) {
        for (int dy = -2; dy <= 2; dy++)
            for (int dx = -2; dx <= 2; dx++) {
                int dist = Math.max(Math.abs(dx), Math.abs(dy));
                setFunctionModule(m, res, cy + dy, cx + dx, dist != 1);
            }
    }

    private static void setFunctionModule(boolean[][] m, boolean[][] res, int row, int col, boolean dark) {
        m[row][col] = dark;
        res[row][col] = true;
    }

    private static void drawCodewords(boolean[][] m, boolean[][] res, int[] codewords, int version) {
        int size = m.length;
        int i = 0; // bit index into codewords
        int total = codewords.length * 8;
        boolean upward = true;
        for (int right = size - 1; right >= 1; right -= 2) {
            if (right == 6) right = 5;   // skip timing column
            for (int vert = 0; vert < size; vert++) {
                for (int c = 0; c < 2; c++) {
                    int col = right - c;
                    int row = upward ? size - 1 - vert : vert;
                    if (!res[row][col] && i < total) {
                        m[row][col] = ((codewords[i / 8] >>> (7 - (i % 8))) & 1) != 0;
                        i++;
                    }
                }
            }
            upward = !upward;
        }
    }

    private static boolean[][] copyApplyMask(boolean[][] m, boolean[][] res, int mask, int version) {
        int size = m.length;
        boolean[][] out = new boolean[size][size];
        for (int r = 0; r < size; r++) for (int c = 0; c < size; c++) out[r][c] = m[r][c];
        applyMask(out, res, mask);
        return out;
    }

    private static void applyMaskAndFormat(boolean[][] m, boolean[][] res, int mask, int version) {
        applyMask(m, res, mask);
        drawFormatBits(m, res, mask);
    }

    private static void applyMask(boolean[][] m, boolean[][] res, int mask) {
        int size = m.length;
        for (int r = 0; r < size; r++) {
            for (int c = 0; c < size; c++) {
                if (res[r][c]) continue;
                boolean invert;
                switch (mask) {
                    case 0: invert = (r + c) % 2 == 0; break;
                    case 1: invert = r % 2 == 0; break;
                    case 2: invert = c % 3 == 0; break;
                    case 3: invert = (r + c) % 3 == 0; break;
                    case 4: invert = (r / 2 + c / 3) % 2 == 0; break;
                    case 5: invert = r * c % 2 + r * c % 3 == 0; break;
                    case 6: invert = (r * c % 2 + r * c % 3) % 2 == 0; break;
                    default: invert = ((r + c) % 2 + r * c % 3) % 2 == 0; break;
                }
                if (invert) m[r][c] = !m[r][c];
            }
        }
    }

    private static void drawFormatBits(boolean[][] m, boolean[][] res, int mask) {
        // ECC level L (01) + mask â†’ 5 bits, then BCH(15,5) with generator 0x537
        int data = (1 << 3) | mask;   // L = "01" in 2 bits â†’ value 1
        int rem = data;
        for (int i = 0; i < 10; i++) rem = (rem << 1) ^ ((rem >>> 9) * 0x537);
        int bits = ((data << 10) | rem) ^ 0x5412;   // 15 bits + XOR mask
        int size = m.length;
        // first copy: around the top-left finder
        for (int i = 0; i <= 5; i++) setFunctionModule(m, res, 8, i, getBit(bits, i));
        setFunctionModule(m, res, 8, 7, getBit(bits, 6));
        setFunctionModule(m, res, 8, 8, getBit(bits, 7));
        setFunctionModule(m, res, 7, 8, getBit(bits, 8));
        for (int i = 9; i < 15; i++) setFunctionModule(m, res, 14 - i, 8, getBit(bits, i));
        // second copy: split around the other two finders
        // bits 0..6 go down the right column beside the top-right finder
        for (int i = 0; i < 7; i++) setFunctionModule(m, res, size - 1 - i, 8, getBit(bits, i));
        // bits 7..14 go across the bottom row beside the bottom-left finder
        for (int i = 7; i < 15; i++) setFunctionModule(m, res, 8, size - 15 + i, getBit(bits, i));
        setFunctionModule(m, res, size - 8, 8, true); // dark module â€” always black
    }

    private static boolean getBit(int x, int i) { return ((x >>> i) & 1) != 0; }

    private static long penaltyScore(boolean[][] m) {
        long penalty = 0;
        int size = m.length;
        // rule 1: runs of same color in rows/cols
        for (int r = 0; r < size; r++) {
            int run = 1;
            for (int c = 1; c < size; c++) {
                if (m[r][c] == m[r][c - 1]) { run++; if (run == 5) penalty += 3; else if (run > 5) penalty += 1; }
                else run = 1;
            }
        }
        for (int c = 0; c < size; c++) {
            int run = 1;
            for (int r = 1; r < size; r++) {
                if (m[r][c] == m[r - 1][c]) { run++; if (run == 5) penalty += 3; else if (run > 5) penalty += 1; }
                else run = 1;
            }
        }
        // rule 3: finder-like 2x2 blocks
        for (int r = 0; r < size - 1; r++)
            for (int c = 0; c < size - 1; c++) {
                boolean color = m[r][c];
                if (color == m[r][c + 1] && color == m[r + 1][c] && color == m[r + 1][c + 1]) penalty += 3;
            }
        return penalty;
    }

    // ------------------------------------------------------------------
    // Reedâ€“Solomon ECC over GF(256)
    // ------------------------------------------------------------------
    private static final int[] EXP = new int[512];
    private static final int[] LOG = new int[256];
    static {
        int x = 1;
        for (int i = 0; i < 255; i++) {
            EXP[i] = x;
            LOG[x] = i;
            x <<= 1;
            if ((x & 0x100) != 0) x ^= 0x11D;   // primitive polynomial
        }
        for (int i = 255; i < 512; i++) EXP[i] = EXP[i - 255];
    }

    private static byte[] reedSolomon(byte[] data, int eccLen) {
        int[] generator = rsGenerator(eccLen);
        int[] rem = new int[eccLen];
        for (int i = 0; i < data.length; i++) {
            int factor = (data[i] & 0xFF) ^ rem[0];
            for (int j = 0; j < eccLen - 1; j++) rem[j] = rem[j + 1];
            rem[eccLen - 1] = 0;
            if (factor != 0) {
                for (int j = 0; j < eccLen; j++) {
                    rem[j] ^= EXP[(LOG[generator[j]] + LOG[factor]) % 255];
                }
            }
        }
        byte[] out = new byte[eccLen];
        for (int i = 0; i < eccLen; i++) out[i] = (byte) rem[i];
        return out;
    }

    private static int[] rsGenerator(int degree) {
        int[] poly = { 1 };
        for (int i = 0; i < degree; i++) {
            int[] next = new int[poly.length + 1];
            for (int j = 0; j < poly.length; j++) {
                next[j] ^= poly[j];
                next[j + 1] ^= EXP[(LOG[poly[j]] + i) % 255];
            }
            poly = next;
        }
        return poly;
    }

    // ------------------------------------------------------------------
    // bit buffer
    // ------------------------------------------------------------------
    static class BitBuffer {
        private byte[] bytes = new byte[512];
        private int bitLen = 0;

        void append(int value, int len) {
            for (int i = len - 1; i >= 0; i--) {
                int bit = (value >>> i) & 1;
                if (bit == 1) bytes[bitLen / 8] |= (byte) (0x80 >>> (bitLen % 8));
                bitLen++;
                if (bitLen / 8 == bytes.length) {
                    byte[] bigger = new byte[bytes.length * 2];
                    for (int j = 0; j < bytes.length; j++) bigger[j] = bytes[j];
                    bytes = bigger;
                }
            }
        }

        int bitLength() { return bitLen; }
        byte[] toBytes() {
            int n = (bitLen + 7) / 8;
            byte[] out = new byte[n];
            for (int i = 0; i < n; i++) out[i] = bytes[i];
            return out;
        }
    }

    // ------------------------------------------------------------------
    // minimal PNG writer (no image libraries) â€” 1-bit black/white with 4x quiet zone
    // ------------------------------------------------------------------
    private static byte[] toPng(boolean[][] modules) {
        int scale = 8;                       // module pixel size
        int quiet = 4;                       // quiet zone modules
        int size = (modules.length + quiet * 2) * scale;
        int rowBytes = (size + 7) / 8;

        ByteArrayOutputStream idat = new ByteArrayOutputStream();
        for (int y = 0; y < size; y++) {
            byte filter = 0;
            idat.write(filter);
            for (int bx = 0; bx < rowBytes; bx++) {
                int bits = 0, filled = 0;
                for (int sub = 0; sub < 8; sub++) {
                    int x = bx * 8 + sub;
                    bits <<= 1;
                    if (x < size) {
                        int mr = y / scale - quiet, mc = x / scale - quiet;
                        boolean dark = mr >= 0 && mc >= 0 && mr < modules.length && mc < modules.length && modules[mr][mc];
                        if (dark) bits |= 1;
                    }
                    filled++;
                }
                idat.write(bits & 0xFF);
            }
        }
        byte[] raw = idat.toByteArray();
        byte[] compressed = storeDeflate(raw); // hand-built "stored" deflate blocks — no java.util.zip

        ByteArrayOutputStream png = new ByteArrayOutputStream();
        png.write(new byte[]{ (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n' }, 0, 8);

        // IHDR: width, height, bitDepth 1, colorType 0 (grayscale)
        byte[] ihdr = new byte[13];
        putInt(ihdr, 0, size);
        putInt(ihdr, 4, size);
        ihdr[8] = 1;   // bit depth
        ihdr[9] = 0;   // grayscale
        writeChunk(png, "IHDR", ihdr);
        writeChunk(png, "IDAT", compressed);
        writeChunk(png, "IEND", new byte[0]);
        return png.toByteArray();
    }

    private static void writeChunk(ByteArrayOutputStream out, String type, byte[] data) {
        byte[] len = new byte[4];
        putInt(len, 0, data.length);
        out.write(len, 0, 4);
        byte[] typeBytes = type.getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        out.write(typeBytes, 0, 4);
        out.write(data, 0, data.length);
        int crc = crc32(typeBytes, data);
        byte[] crcBytes = new byte[4];
        putInt(crcBytes, 0, crc);
        out.write(crcBytes, 0, 4);
    }

    private static void putInt(byte[] b, int off, int v) {
        b[off] = (byte) (v >>> 24); b[off + 1] = (byte) (v >>> 16);
        b[off + 2] = (byte) (v >>> 8); b[off + 3] = (byte) v;
    }

    /** CRC-32 (IEEE 802.3) with a hand-built table — no java.util.zip.CRC32. */
    private static int crc32(byte[] a, byte[] b) {
        int[] table = new int[256];
        for (int n = 0; n < 256; n++) {
            int c = n;
            for (int k = 0; k < 8; k++) c = ((c & 1) != 0) ? (0xEDB88320 ^ (c >>> 1)) : (c >>> 1);
            table[n] = c;
        }
        int crc = 0xFFFFFFFF;
        for (int i = 0; i < a.length; i++) crc = table[(crc ^ a[i]) & 0xFF] ^ (crc >>> 8);
        for (int i = 0; i < b.length; i++) crc = table[(crc ^ b[i]) & 0xFF] ^ (crc >>> 8);
        return crc ^ 0xFFFFFFFF;
    }

    /**
     * zlib stream of deflate "stored" (uncompressed) blocks — valid DEFLATE that
     * every PNG decoder accepts, written without java.util.zip. Adler-32 by hand.
     */
    private static byte[] storeDeflate(byte[] raw) {
        int blocks = (raw.length + 32766) / 32767;
        int maxLen = 2 + raw.length + blocks * 5 + 4;
        byte[] out = new byte[maxLen];
        int p = 0;
        out[p++] = 0x78; out[p++] = 0x01;
        int off = 0;
        while (off < raw.length) {
            int chunk = Math.min(32767, raw.length - off);
            boolean last = off + chunk >= raw.length;
            out[p++] = (byte) (last ? 1 : 0);
            out[p++] = (byte) (chunk & 0xFF);
            out[p++] = (byte) ((chunk >> 8) & 0xFF);
            out[p++] = (byte) ((~chunk) & 0xFF);
            out[p++] = (byte) (((~chunk) >> 8) & 0xFF);
            for (int i = 0; i < chunk; i++) out[p++] = raw[off + i];
            off += chunk;
        }
        int a = 1, b2 = 0;
        for (int i = 0; i < raw.length; i++) {
            a = (a + (raw[i] & 0xFF)) % 65521;
            b2 = (b2 + a) % 65521;
        }
        int adler = (b2 << 16) | a;
        out[p++] = (byte) ((adler >>> 24) & 0xFF);
        out[p++] = (byte) ((adler >>> 16) & 0xFF);
        out[p++] = (byte) ((adler >>> 8) & 0xFF);
        out[p++] = (byte) (adler & 0xFF);
        byte[] exact = new byte[p];
        for (int i = 0; i < p; i++) exact[i] = out[i];
        return exact;
    }
}
