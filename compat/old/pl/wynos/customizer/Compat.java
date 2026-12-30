package pl.wynos.customizer;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

public final class Compat {
    private Compat() {}

    public static EditorScreen createEditor(Screen parent) {
        return new VersionedEditorScreen(parent);
    }

    public static void push(DrawContext c, float x, float y, float s) {
        c.getMatrices().push();
        c.getMatrices().translate(x, y, 0);
        c.getMatrices().scale(s, s, 1);
    }

    public static void pop(DrawContext c) { c.getMatrices().pop(); }

    private static final class VersionedEditorScreen extends EditorScreen {
        private VersionedEditorScreen(Screen parent) { super(parent); }

        @Override
        public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
            return handleKeyPressed(keyCode) || super.keyPressed(keyCode, scanCode, modifiers);
        }
    }
}
