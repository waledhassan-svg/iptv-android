package tv.iptv.player;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.View;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

final class QrView extends View {
    private final Paint dark = new Paint();
    private final Paint light = new Paint();
    private boolean[][] modules;

    QrView(Context c) {
        super(c);
        dark.setColor(Color.BLACK);
        light.setColor(Color.WHITE);
    }

    void setText(String text) {
        modules = (text == null || text.isEmpty()) ? null : QrEncoder.encode(text);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas c) {
        c.drawRect(0, 0, getWidth(), getHeight(), light);
        if (modules == null) return;
        int n = modules.length;
        int quiet = 2;
        float cell = Math.min(getWidth(), getHeight()) / (float) (n + quiet * 2);
        float ox = (getWidth() - cell * n) / 2f;
        float oy = (getHeight() - cell * n) / 2f;
        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                if (modules[y][x]) {
                    c.drawRect(ox + x * cell, oy + y * cell, ox + (x + 1) * cell + 0.5f, oy + (y + 1) * cell + 0.5f, dark);
                }
            }
        }
    }

    private static final class QrEncoder {
        private static final int[] EXP = new int[512];
        private static final int[] LOG = new int[256];
        // Versions 1..6, EC Level L: {totalDataCodewords, ecCodewordsPerBlock, numBlocks}
        private static final int[][] PARAMS = {
                null,
                {19, 7, 1},
                {34, 10, 1},
                {55, 15, 1},
                {80, 20, 1},
                {108, 26, 1},
                {136, 18, 2}
        };
        private static final int[][] ALIGN = {
                null, {}, {6, 18}, {6, 22}, {6, 26}, {6, 30}, {6, 34}
        };

        static {
            int x = 1;
            for (int i = 0; i < 255; i++) {
                EXP[i] = x;
                LOG[x] = i;
                x <<= 1;
                if ((x & 0x100) != 0) x ^= 0x11D;
            }
            for (int i = 255; i < 512; i++) EXP[i] = EXP[i - 255];
        }

        static boolean[][] encode(String text) {
            byte[] raw = text.getBytes(StandardCharsets.UTF_8);
            int ver = 1;
            while (ver <= 6 && raw.length + 2 > PARAMS[ver][0]) ver++;
            if (ver > 6) return null;

            int dataCap = PARAMS[ver][0];
            int ecLen = PARAMS[ver][1];
            int blocks = PARAMS[ver][2];

            List<Integer> bits = new ArrayList<>();
            appendBits(bits, 0b0100, 4);
            appendBits(bits, raw.length, 8);
            for (byte b : raw) appendBits(bits, b & 0xFF, 8);
            int term = Math.min(4, dataCap * 8 - bits.size());
            appendBits(bits, 0, term);
            while (bits.size() % 8 != 0) bits.add(0);

            byte[] data = new byte[dataCap];
            for (int i = 0; i < bits.size() / 8; i++) {
                int v = 0;
                for (int j = 0; j < 8; j++) v = (v << 1) | bits.get(i * 8 + j);
                data[i] = (byte) v;
            }
            for (int i = bits.size() / 8, p = 0; i < dataCap; i++, p++) {
                data[i] = (byte) ((p & 1) == 0 ? 0xEC : 0x11);
            }

            int blockData = dataCap / blocks;
            byte[][] dBlocks = new byte[blocks][blockData];
            byte[][] eBlocks = new byte[blocks][ecLen];
            for (int b = 0; b < blocks; b++) {
                System.arraycopy(data, b * blockData, dBlocks[b], 0, blockData);
                eBlocks[b] = reedSolomon(dBlocks[b], ecLen);
            }

            List<Integer> stream = new ArrayList<>();
            for (int i = 0; i < blockData; i++)
                for (int b = 0; b < blocks; b++) appendBits(stream, dBlocks[b][i] & 0xFF, 8);
            for (int i = 0; i < ecLen; i++)
                for (int b = 0; b < blocks; b++) appendBits(stream, eBlocks[b][i] & 0xFF, 8);

            int size = 17 + ver * 4;
            boolean[][] m = new boolean[size][size];
            boolean[][] fn = new boolean[size][size];

            drawFinder(m, fn, 0, 0);
            drawFinder(m, fn, size - 7, 0);
            drawFinder(m, fn, 0, size - 7);
            for (int i = 8; i < size - 8; i++) {
                setFn(m, fn, i, 6, (i & 1) == 0);
                setFn(m, fn, 6, i, (i & 1) == 0);
            }
            int[] ap = ALIGN[ver];
            for (int ay : ap) {
                for (int ax : ap) {
                    if ((ax == 6 && ay == 6) || (ax == 6 && ay == size - 7) || (ax == size - 7 && ay == 6)) continue;
                    for (int dy = -2; dy <= 2; dy++)
                        for (int dx = -2; dx <= 2; dx++)
                            setFn(m, fn, ax + dx, ay + dy, Math.max(Math.abs(dx), Math.abs(dy)) != 1);
                }
            }
            setFn(m, fn, 8, size - 8, true);
            reserveFormat(fn, size);

            int idx = 0;
            boolean up = true;
            for (int right = size - 1; right >= 1; right -= 2) {
                if (right == 6) right = 5;
                for (int i = 0; i < size; i++) {
                    int y = up ? (size - 1 - i) : i;
                    for (int dx = 0; dx < 2; dx++) {
                        int x = right - dx;
                        if (!fn[y][x]) {
                            boolean bit = idx < stream.size() && stream.get(idx++) == 1;
                            if (((x + y) & 1) == 0) bit = !bit;
                            m[y][x] = bit;
                        }
                    }
                }
                up = !up;
            }

            // Format info for EC Level L (01) + Mask 0 (000) -> 0x77C4
            int fmt = 0x77C4;
            for (int i = 0; i <= 5; i++) m[8][i] = ((fmt >> (14 - i)) & 1) == 1;
            m[8][7] = ((fmt >> 8) & 1) == 1;
            m[8][8] = ((fmt >> 7) & 1) == 1;
            m[7][8] = ((fmt >> 6) & 1) == 1;
            for (int i = 9; i < 15; i++) m[14 - i][8] = ((fmt >> (14 - i)) & 1) == 1;
            for (int i = 0; i < 8; i++) m[8][size - 1 - i] = ((fmt >> i) & 1) == 1;
            for (int i = 8; i < 15; i++) m[size - 15 + i][8] = ((fmt >> i) & 1) == 1;
            return m;
        }

        private static void setFn(boolean[][] m, boolean[][] fn, int x, int y, boolean dark) {
            m[y][x] = dark;
            fn[y][x] = true;
        }

        private static void drawFinder(boolean[][] m, boolean[][] fn, int ox, int oy) {
            int size = m.length;
            for (int dy = -1; dy <= 7; dy++) {
                for (int dx = -1; dx <= 7; dx++) {
                    int x = ox + dx, y = oy + dy;
                    if (x < 0 || y < 0 || x >= size || y >= size) continue;
                    boolean inside = dx >= 0 && dx <= 6 && dy >= 0 && dy <= 6;
                    boolean dark = inside && (dx == 0 || dx == 6 || dy == 0 || dy == 6 || (dx >= 2 && dx <= 4 && dy >= 2 && dy <= 4));
                    setFn(m, fn, x, y, dark);
                }
            }
        }

        private static void reserveFormat(boolean[][] fn, int size) {
            for (int i = 0; i <= 8; i++) {
                fn[8][i] = true;
                fn[i][8] = true;
            }
            for (int i = 0; i < 8; i++) fn[8][size - 1 - i] = true;
            for (int i = 0; i < 7; i++) fn[size - 7 + i][8] = true;
        }

        private static void appendBits(List<Integer> bits, int val, int count) {
            for (int i = count - 1; i >= 0; i--) bits.add((val >> i) & 1);
        }

        private static byte[] reedSolomon(byte[] data, int ecLen) {
            int[] gen = new int[ecLen + 1];
            gen[0] = 1;
            for (int i = 0; i < ecLen; i++) {
                int root = EXP[i];
                for (int j = i + 1; j >= 1; j--) {
                    gen[j] ^= mul(gen[j - 1], root);
                }
            }
            int[] rem = new int[ecLen];
            for (byte b : data) {
                int factor = (b & 0xFF) ^ rem[0];
                System.arraycopy(rem, 1, rem, 0, ecLen - 1);
                rem[ecLen - 1] = 0;
                for (int j = 0; j < ecLen; j++) rem[j] ^= mul(gen[j + 1], factor);
            }
            byte[] out = new byte[ecLen];
            for (int i = 0; i < ecLen; i++) out[i] = (byte) rem[i];
            return out;
        }

        private static int mul(int a, int b) {
            return (a == 0 || b == 0) ? 0 : EXP[LOG[a] + LOG[b]];
        }
    }
}
