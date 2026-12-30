package pl.wynos.customizer;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;

public final class Compat {
    private Compat() {}

    public static EditorScreen createEditor(Screen parent) {
        return new VersionedEditorScreen(parent);
    }

    public static void push(DrawContext c, float x, float y, float s) {
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(x, y);
        c.getMatrices().scale(s, s);
    }

    public static void pop(DrawContext c) { c.getMatrices().popMatrix(); }

    private static final class VersionedEditorScreen extends EditorScreen {
        private VersionedEditorScreen(Screen parent) { super(parent); }

        @Override
        public boolean keyPressed(KeyInput input) {
            return handleKeyPressed(input.key()) || super.keyPressed(input);
        }
    }
}
