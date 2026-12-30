package pl.wynos.customizer;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

public final class Hud {
    private static int backgroundBrightness(MinecraftClient mc) {
        if (mc.world == null || mc.crosshairTarget == null) return 128;
        try {
            if (mc.crosshairTarget.getType() == net.minecraft.util.hit.HitResult.Type.BLOCK) {
                net.minecraft.util.hit.BlockHitResult hit = (net.minecraft.util.hit.BlockHitResult) mc.crosshairTarget;
                int rgb = mc.world.getBlockState(hit.getBlockPos()).getMapColor(mc.world, hit.getBlockPos()).color;
                return (int) (((rgb >> 16 & 255) * 0.299) + ((rgb >> 8 & 255) * 0.587) + ((rgb & 255) * 0.114));
            }
        } catch (Exception ignored) { }
        return 128;
    }

    /** Keeps the selected hue while shifting its brightness for contrast against the targeted block. */
    private static int adaptive(int rgb, int background) {
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
        double lum = r * .299 + g * .587 + b * .114;
        double targetLum = background > 145 ? 45 : 220;
        if (Math.abs(lum - background) < 105) {
            double factor = lum < 1 ? 1 : targetLum / lum;
            factor = Math.max(.25, Math.min(3.0, factor));
            r = (int)Math.max(0, Math.min(255, r * factor));
            g = (int)Math.max(0, Math.min(255, g * factor));
            b = (int)Math.max(0, Math.min(255, b * factor));
        }
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private static int color(MinecraftClient mc, int normal, int target, boolean adaptive) {
        boolean targeting = mc.crosshairTarget != null && mc.crosshairTarget.getType() != net.minecraft.util.hit.HitResult.Type.MISS;
        int selected = targeting ? target : normal;
        if (!adaptive || !targeting) return 0xFF000000 | selected;
        return adaptive(selected, backgroundBrightness(mc));
    }

    public static boolean render(MinecraftClient mc, DrawContext ctx) {
        Config cfg = Config.get();
        if (!cfg.enabled) return false;
        float cx = ctx.getScaledWindowWidth() / 2f, cy = ctx.getScaledWindowHeight() / 2f;
        double gs = mc.getWindow().getScaleFactor();
        int crossColor = color(mc, cfg.cross.color, cfg.targetCrossColor, cfg.adaptiveCross);
        int attackColor = color(mc, cfg.attack.color, cfg.targetAttackColor, cfg.adaptiveAttack);
        cfg.cross.draw(ctx, cx, cy, gs, 32, crossColor);
        float progress = mc.player.getAttackCooldownProgress(0f);
        if (cfg.indicator && progress < 1f) {
            cfg.attack.draw(ctx, cx, cy, gs, 32, (attackColor & 0x00FFFFFF) | 0x50000000);
            cfg.attack.draw(ctx, cx, cy, gs, (int) (progress * 32), attackColor);
        }
        return true;
    }
}
