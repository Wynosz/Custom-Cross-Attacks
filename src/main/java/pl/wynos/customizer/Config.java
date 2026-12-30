package pl.wynos.customizer;

import com.google.gson.Gson;
import java.nio.file.*;
import net.fabricmc.loader.api.FabricLoader;

public class Config {
    public boolean enabled = true, indicator = true, adaptiveCross = false, adaptiveAttack = false;
    public int openKey = org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT_SHIFT;
    public int targetCrossColor = 0xFF3333, targetAttackColor = 0xFF3333;
    public Layer cross = Layer.of(1, 0x00FF66, 16, 0, false);
    public Layer attack = Layer.of(3, 0xFFFFFF, 28, 0, true);

    private static Config instance;
    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("customizer.json"); }

    public static Config get() {
        if (instance != null) return instance;
        try {
            instance = new Gson().fromJson(Files.readString(file()), Config.class);
            instance.cross.unpack();
            instance.attack.unpack();
        } catch (Exception e) {
            instance = new Config();
        }
        return instance;
    }

    public void save() {
        cross.pack();
        attack.pack();
        try { Files.writeString(file(), new Gson().toJson(this)); }
        catch (Exception e) { System.err.println("[Customizer] Nie zapisano: " + e); }
    }
}
