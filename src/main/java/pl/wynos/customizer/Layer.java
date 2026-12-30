package pl.wynos.customizer;

import java.io.*;
import java.util.*;
import java.util.zip.*;
import net.minecraft.client.gui.DrawContext;

/** Jeden obrazek n x n (celownik albo wskaznik ataku). */
public class Layer {
    public static final String[] PRESETS = {"Cross", "Cross + Dot", "Dot", "Ring",
            "Ring + Dot", "Arrow", "Square", "Bar"};
    public int n = 32, color = 0x00FF66, size = 16, offX = 0, offY = 0, preset = 1;
    public boolean radial = false;
    public int thickness = 2, length = 12, gap = 4;
    public String data;
    transient boolean[] px;
    private transient List<int[]>[] cache;

    static Layer of(int preset, int color, int size, int offY, boolean radial) {
        Layer l = new Layer();
        l.preset = preset; l.color = color; l.size = size; l.offY = offY; l.radial = radial;
        l.stamp();
        return l;
    }

    @SuppressWarnings("unchecked")
    void dirty() { cache = new List[34]; }

    void stamp() {
        px = new boolean[n * n];
        double c = (n - 1) / 2.0, t = Math.max(0.5, thickness * n / 32.0), r = Math.max(t + 1, length * n / 32.0);
        for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) {
            double dx = x - c, dy = y - c, ax = Math.abs(dx), ay = Math.abs(dy), d = Math.hypot(dx, dy);
            boolean cross = ((ax <= t && ay <= r && ay >= gap * n / 32.0) || (ay <= t && ax <= r && ax >= gap * n / 32.0));
            boolean ring = Math.abs(d - (r - t)) <= t;
            boolean dot = d <= t * 1.5;
            px[y * n + x] = switch (preset) {
                case 0 -> cross;
                case 1 -> (cross && d > n / 6.0) || dot;
                case 2 -> d <= n / 6.0;
                case 3 -> ring;
                case 4 -> ring || dot;
                // grot w gore z wierzcholkiem na srodku ekranu
                case 5 -> dy >= -t && dy <= r * 0.7 && Math.abs(ax - dy) <= t * 1.5;
                case 6 -> Math.max(ax, ay) <= r && Math.max(ax, ay) >= r - 2 * t;
                default -> ay <= n / 12.0;
            };
        }
        dirty();
    }

    void resize(int m) {
        boolean[] out = new boolean[m * m];
        for (int y = 0; y < m; y++)
            for (int x = 0; x < m; x++) out[y * m + x] = px[(y * n / m) * n + x * n / m];
        n = m; px = out; dirty();
    }

    /** Poziome odcinki {x1, y, x2}; step 32 = calosc, mniej = czesc wg postepu. */
    List<int[]> runs(int step) {
        if (cache[step] != null) return cache[step];
        List<int[]> list = new ArrayList<>();
        double c = (n - 1) / 2.0, p = step / 32.0;
        for (int y = 0; y < n; y++) {
            int start = -1;
            for (int x = 0; x <= n; x++) {
                boolean on = x < n && px[y * n + x];
                if (on && step < 32) {
                    double v = radial
                            ? (Math.atan2(x - c, c - y) / (2 * Math.PI) + 1) % 1
                            : (x + 0.5) / n;
                    on = v < p;
                }
                if (on && start < 0) start = x;
                if (!on && start >= 0) { list.add(new int[]{start, y, x}); start = -1; }
            }
        }
        return cache[step] = list;
    }

    void paintRuns(DrawContext ctx, int step, int argb) {
        for (int[] r : runs(step)) ctx.fill(r[0], r[1], r[2], r[1] + 1, argb);
    }

    /** Rysuje warstwe wysrodkowana w (cx, cy), wyrownana do prawdziwych pikseli. */
    void draw(DrawContext ctx, float cx, float cy, double guiScale, int step, int argb) {
        float x = (float) (Math.round((cx + offX - size / 2f) * guiScale) / guiScale);
        float y = (float) (Math.round((cy + offY - size / 2f) * guiScale) / guiScale);
        Compat.push(ctx, x, y, (float) size / n);
        paintRuns(ctx, step, argb);
        Compat.pop(ctx);
    }

    void pack() {
        byte[] raw = new byte[n * n];
        for (int i = 0; i < raw.length; i++) raw[i] = (byte) (px[i] ? 1 : 0);
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            try (GZIPOutputStream gz = new GZIPOutputStream(bytes)) { gz.write(raw); }
            data = Base64.getEncoder().encodeToString(bytes.toByteArray());
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }

    void unpack() {
        if (n < 16 || n > 512) n = 32;
        try (GZIPInputStream gz = new GZIPInputStream(
                new ByteArrayInputStream(Base64.getDecoder().decode(data)))) {
            byte[] raw = gz.readNBytes(n * n);
            px = new boolean[n * n];
            for (int i = 0; i < raw.length; i++) px[i] = raw[i] != 0;
            dirty();
        } catch (Exception e) { stamp(); }
    }
}
