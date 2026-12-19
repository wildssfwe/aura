package client.aura;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class AuraClient implements ClientModInitializer {
    private static KeyBinding toggleKey, menuKey;

    @Override
    public void onInitializeClient() {
        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.auraclient.killaura", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R, "category.auraclient"));
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.auraclient.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "category.auraclient"));

        Esp.init();
        PearlTarget.init();
        Friends.init();

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (toggleKey.wasPressed()) {
                KillAura.enabled = !KillAura.enabled;
                if (mc.player != null) {
                    mc.player.sendMessage(Text.literal("KillAura: " + (KillAura.enabled ? "ON" : "OFF")
                            + " [" + KillAura.mode + "]"), true);
                }
            }
            while (menuKey.wasPressed()) {
                if (mc.currentScreen == null) mc.setScreen(new AuraMenu());
            }
            KillAura.tick(mc);
            PearlFollow.tick(mc);
        });
    }
}
