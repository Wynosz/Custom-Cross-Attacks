package pl.wynos.customizer.mixin;

import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.wynos.customizer.EditorScreen;

@Mixin(MinecraftClient.class)
public class ClientMixin {
    @Unique private boolean customizer$held;

    @Inject(method = "tick", at = @At("TAIL"))
    private void customizer$open(CallbackInfo ci) {
        MinecraftClient mc = (MinecraftClient) (Object) this;
        boolean down = GLFW.glfwGetKey(GLFW.glfwGetCurrentContext(), pl.wynos.customizer.Config.get().openKey) == GLFW.GLFW_PRESS;
        if (down && !customizer$held && mc.currentScreen == null && mc.player != null) mc.setScreen(Compat.createEditor(null));
        customizer$held = down;
    }
}
