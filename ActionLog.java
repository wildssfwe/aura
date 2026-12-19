package client.aura;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.network.ClientPlayerEntity;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Locale;

/** Writes every automated action to aura-actions.csv in the game folder, for comparing with anticheat logs. */
public class ActionLog {
    public static boolean enabled = false;
    private static BufferedWriter out;

    public static void log(String event, ClientPlayerEntity p, String detail) {
        if (!enabled || p == null) return;
        try {
            if (out == null) {
                Path f = FabricLoader.getInstance().getGameDir().resolve("aura-actions.csv");
                boolean fresh = !Files.exists(f);
                out = Files.newBufferedWriter(f, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
                if (fresh) out.write("time_ms,event,yaw,pitch,x,y,z,detail\n");
            }
            out.write(String.format(Locale.ROOT, "%d,%s,%.2f,%.2f,%.2f,%.2f,%.2f,%s%n",
                    System.currentTimeMillis(), event, p.getYaw(), p.getPitch(),
                    p.getX(), p.getY(), p.getZ(), detail.replace(',', ';')));
            out.flush();
        } catch (IOException e) {
            enabled = false;
            out = null;
        }
    }
}
