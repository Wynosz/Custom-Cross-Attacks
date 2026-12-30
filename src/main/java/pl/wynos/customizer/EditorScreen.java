package pl.wynos.customizer;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class EditorScreen extends Screen {
    private static final int[] SIZES = {16, 32, 64, 128, 256, 512};
    private static final int[] COLORS = {0xFFFFFF, 0x00FF66, 0xFF3333, 0x33CCFF, 0xFFDD00, 0xFF55FF, 0x000000};
    private static final int LEFT = 180, TOP = 24;
    private final Config cfg = Config.get();
    private boolean editAttack;
    private int brush = 1, lastX = -1, lastY = -1, dragX, dragY;
    private float zoom, ox, oy;
    private boolean panning;
    private boolean waitingForKey;

    private final Screen parent;

    public EditorScreen() { this(null); }

    public EditorScreen(Screen parent) {
        super(Text.literal("Customizer (Cross & Attack)"));
        this.parent = parent;
    }

    private Layer layer() { return editAttack ? cfg.attack : cfg.cross; }

    private void button(int col, int row, int w, String label, Runnable action) {
        addDrawableChild(ButtonWidget.builder(Text.literal(label), b -> { action.run(); clearAndInit(); })
                .dimensions(8 + col * 82, TOP + row * 20, w, 18).build());
    }

    private void fit() {
        float s = Math.min(width - LEFT - 8, height - TOP - 8);
        zoom = s / layer().n;
        ox = LEFT;
        oy = TOP;
    }

    @Override
    protected void init() {
        Layer l = layer();
        if (zoom == 0) fit();
        button(0, 0, 162, editAttack ? "Editing: ATTACK" : "Editing: CROSSHAIR", () -> { editAttack = !editAttack; fit(); });
        button(0, 1, 80, Layer.PRESETS[l.preset], () -> l.preset = (l.preset + 1) % Layer.PRESETS.length);
        button(1, 1, 80, "Apply preset", l::stamp);
        button(0, 2, 80, "Grid " + l.n + "x", () -> {
            int i = 0;
            while (i < SIZES.length - 1 && SIZES[i] != l.n) i++;
            l.resize(SIZES[(i + 1) % SIZES.length]);
            fit();
        });
        button(1, 2, 80, "Brush " + brush, () -> brush = brush >= 32 ? 1 : brush * 2);
        button(0, 3, 80, "Size -", () -> l.size = Math.max(4, l.size - 2));
        button(1, 3, 80, "Size +", () -> l.size = Math.min(128, l.size + 2));
        button(0, 4, 80, "Thickness " + l.thickness, () -> { l.thickness = l.thickness >= 8 ? 1 : l.thickness + 1; l.stamp(); });
        button(1, 4, 80, "Length " + l.length, () -> { l.length = l.length >= 16 ? 4 : l.length + 2; l.stamp(); });
        button(0, 5, 80, "Gap " + l.gap, () -> { l.gap = l.gap >= 12 ? 0 : l.gap + 2; l.stamp(); });
        button(1, 5, 80, "Clear", () -> { l.px = new boolean[l.n * l.n]; l.dirty(); });
        if (editAttack) {
            String[] arrows = {"←", "→", "↑", "↓"};
            for (int i = 0; i < 4; i++) {
                int dir = i;
                addDrawableChild(ButtonWidget.builder(Text.literal(arrows[i]), b -> {
                    int step = key(GLFW.GLFW_KEY_LEFT_SHIFT) ? 10 : 1;
                    if (dir < 2) l.offX += dir == 0 ? -step : step;
                    else l.offY += dir == 2 ? -step : step;
                }).dimensions(8 + i * 41, TOP + 100, 39, 18).build());
            }
            button(0, 6, 80, l.radial ? "Radial" : "Left to right", () -> { l.radial = !l.radial; l.dirty(); });
            button(1, 6, 80, cfg.indicator ? "Attack: ON" : "Attack: OFF", () -> cfg.indicator = !cfg.indicator);
        }
        for (int i = 0; i < COLORS.length; i++) {
            int c = COLORS[i];
            addDrawableChild(ButtonWidget.builder(Text.literal("■").styled(s -> s.withColor(c)),
                    b -> { l.color = c; clearAndInit(); })
                    .dimensions(8 + i * 23, TOP + 140, 22, 18).build());
        }
        TextFieldWidget hex = new TextFieldWidget(textRenderer, 8, TOP + 160, 80, 18, Text.literal("HEX"));
        hex.setMaxLength(6);
        hex.setText(String.format("%06X", l.color));
        hex.setChangedListener(s -> {
            if (s.matches("[0-9a-fA-F]{6}")) l.color = Integer.parseInt(s, 16);
        });
        addDrawableChild(hex);
        TextFieldWidget targetHex = new TextFieldWidget(textRenderer, 96, TOP + 160, 74, 18, Text.literal("Target HEX"));
        targetHex.setMaxLength(6);
        targetHex.setText(String.format("%06X", editAttack ? cfg.targetAttackColor : cfg.targetCrossColor));
        targetHex.setChangedListener(s -> {
            if (s.matches("[0-9a-fA-F]{6}")) {
                if (editAttack) cfg.targetAttackColor = Integer.parseInt(s, 16);
                else cfg.targetCrossColor = Integer.parseInt(s, 16);
            }
        });
        addDrawableChild(targetHex);
        button(0, 9, 162, "Keybinds: Customizer (Cross & Attack) - " + keyLabel(cfg.openKey), () -> waitingForKey = true);
        button(0, 10, 80, cfg.adaptiveCross ? "Cross: Adaptive ON" : "Cross: Adaptive OFF", () -> cfg.adaptiveCross = !cfg.adaptiveCross);
        button(1, 10, 80, cfg.adaptiveAttack ? "Attack: Adaptive ON" : "Attack: Adaptive OFF", () -> cfg.adaptiveAttack = !cfg.adaptiveAttack);
        button(0, 11, 80, cfg.enabled ? "Mod: ON" : "Mod: OFF", () -> cfg.enabled = !cfg.enabled);
        button(1, 11, 80, "Save & Close", this::close);
    }

    /** Handles the version-independent part of key input. */
    boolean handleKeyPressed(int keyCode) {
        if (!waitingForKey) return false;
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) waitingForKey = false;
        else { cfg.openKey = keyCode; waitingForKey = false; }
        clearAndInit();
        return true;
    }

    private static String keyLabel(int key) {
        String name = GLFW.glfwGetKeyName(key, 0);
        return name == null ? "Key " + key : name;
    }

    private static boolean key(int k) { return GLFW.glfwGetKey(GLFW.glfwGetCurrentContext(), k) == GLFW.GLFW_PRESS; }
    private static boolean mouse(int b) { return GLFW.glfwGetMouseButton(GLFW.glfwGetCurrentContext(), b) == GLFW.GLFW_PRESS; }

    /** Mouse input: left click draws, right click erases, middle click pans. */
    private void handleMouse(int mx, int my) {
        boolean inside = mx >= LEFT && my >= TOP && mx < width - 4 && my < height - 4;
        boolean middle = mouse(GLFW.GLFW_MOUSE_BUTTON_MIDDLE);
        if (middle && panning) { ox += mx - dragX; oy += my - dragY; }
        panning = middle && (panning || inside);
        dragX = mx;
        dragY = my;

        boolean left = mouse(GLFW.GLFW_MOUSE_BUTTON_LEFT), right = mouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
        if (!inside || (!left && !right)) { lastX = -1; return; }
        Layer l = layer();
        int x = (int) Math.floor((mx - ox) / zoom), y = (int) Math.floor((my - oy) / zoom);
        int x0 = lastX < 0 ? x : lastX, y0 = lastX < 0 ? y : lastY;
        if (x == lastX && y == lastY) return;
        int steps = Math.max(1, Math.max(Math.abs(x - x0), Math.abs(y - y0)));
        for (int i = 0; i <= steps; i++) {
            int cx = x0 + (x - x0) * i / steps - brush / 2, cy = y0 + (y - y0) * i / steps - brush / 2;
            for (int py = Math.max(0, cy); py < Math.min(l.n, cy + brush); py++)
                for (int qx = Math.max(0, cx); qx < Math.min(l.n, cx + brush); qx++)
                    l.px[py * l.n + qx] = left;
        }
        lastX = x;
        lastY = y;
        l.dirty();
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        if (mx < LEFT || vertical == 0) return false;
        float old = zoom;
        zoom = Math.max(0.25f, Math.min(48f, zoom * (vertical > 0 ? 1.25f : 0.8f)));
        ox = (float) (mx - (mx - ox) * zoom / old);
        oy = (float) (my - (my - oy) * zoom / old);
        return true;
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        handleMouse(mx, my);
        if (waitingForKey) ctx.drawCenteredTextWithShadow(textRenderer, "Press a key (Esc to cancel)", width / 2, height - 24, 0xFFFFFF00);
        Layer l = layer();
        ctx.drawTextWithShadow(textRenderer, "Customizer (Cross & Attack)  |  Left click: draw, right click: erase, scroll: zoom", 8, 8, 0xFFFFFFFF);
        ctx.drawTextWithShadow(textRenderer, "Normal HEX / Target HEX (used while aiming at a block or entity)", 8, TOP + 150, 0xFFAAAAAA);

        ctx.enableScissor(LEFT, TOP, width - 4, height - 4);
        Compat.push(ctx, ox, oy, zoom);
        ctx.fill(0, 0, l.n, l.n, 0xFF303038);
        l.paintRuns(ctx, 32, 0xFF000000 | l.color);
        Compat.pop(ctx);
        if (zoom >= 4) {
            int x1 = (int) ox, y1 = (int) oy, x2 = (int) (ox + l.n * zoom), y2 = (int) (oy + l.n * zoom);
            for (int i = 0; i <= l.n; i++) {
                int x = (int) (ox + i * zoom), y = (int) (oy + i * zoom);
                int color = i == l.n / 2 ? 0x90FF4444 : 0x30FFFFFF;
                if (x >= LEFT && x < width) ctx.fill(x, y1, x + 1, y2, color);
                if (y >= TOP && y < height) ctx.fill(x1, y, x2, y + 1, color);
            }
        }
        ctx.disableScissor();

        // podglad w rzeczywistym rozmiarze
        int top = TOP + 248;
        ctx.drawTextWithShadow(textRenderer, "Preview  " + l.size + "px  X:" + l.offX + " Y:" + l.offY, 8, top, 0xFFAAAAAA);
        double gs = client.getWindow().getScaleFactor();
        cfg.cross.draw(ctx, 88, top + 34, gs, 32, 0xFF000000 | cfg.cross.color);
        if (cfg.indicator) cfg.attack.draw(ctx, 88, top + 34, gs, 24, 0xFF000000 | cfg.attack.color);
    }

    @Override
    public void close() {
        cfg.save();
        client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() { return false; }
}
