package client.aura;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.text.Text;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.joml.Matrix4f;

import java.util.HashSet;
import java.util.Set;

/** Tracks thrown ender pearls: draws the flight path and landing spot through walls. */
public class PearlTarget {
    public static boolean enabled = true;
    public static boolean includeOwn = false;  // also show your own pearls
    public static boolean notify = true;       // action-bar message when someone throws a pearl

    private static final Set<Integer> announced = new HashSet<>();

    public static void init() {
        WorldRenderEvents.LAST.register(PearlTarget::render);
    }

    private static void render(WorldRenderContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!enabled || mc.world == null || mc.player == null) return;

        Vec3d cam = ctx.camera().getPos();
        Matrix4f m = ctx.matrixStack().peek().getPositionMatrix();

        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);
        RenderSystem.lineWidth(2f);

        BufferBuilder b = Tessellator.getInstance().begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
        Set<Integer> alive = new HashSet<>();
        boolean any = false;

        for (Entity e : mc.world.getEntities()) {
            if (!(e instanceof EnderPearlEntity pearl)) continue;
            alive.add(e.getId());
            Entity owner = pearl.getOwner();
            if (!includeOwn && owner == mc.player) continue;

            Vec3d pos = pearl.getPos(), vel = pearl.getVelocity(), land = null;
            for (int i = 0; i < 200; i++) {
                Vec3d next = pos.add(vel);
                BlockHitResult hit = mc.world.raycast(new RaycastContext(pos, next,
                        RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, pearl));
                if (hit.getType() != HitResult.Type.MISS) {
                    next = hit.getPos();
                    seg(m, b, pos.subtract(cam), next.subtract(cam), 255, 80, 255, 255);
                    land = next;
                    break;
                }
                seg(m, b, pos.subtract(cam), next.subtract(cam), 255, 80, 255, 200);
                pos = next;
                vel = vel.multiply(0.99).add(0, -0.03, 0);   // pearl drag and gravity
                if (pos.y < mc.world.getBottomY() - 16) break;
            }
            if (land == null) land = pos;

            // small cross at the landing spot
            Vec3d c = land.subtract(cam);
            float s = 0.4f;
            seg(m, b, c.add(-s, 0, 0), c.add(s, 0, 0), 255, 255, 80, 255);
            seg(m, b, c.add(0, -s, 0), c.add(0, s, 0), 255, 255, 80, 255);
            seg(m, b, c.add(0, 0, -s), c.add(0, 0, s), 255, 255, 80, 255);
            any = true;

            if (notify && announced.add(e.getId())) {
                String who = owner instanceof PlayerEntity pl ? pl.getName().getString() : "unknown";
                double dist = mc.player.getPos().distanceTo(land);
                mc.player.sendMessage(Text.literal(String.format("Pearl: %s lands %.0f blocks away", who, dist)), true);
            }
        }

        if (any) BufferRenderer.drawWithGlobalProgram(b.end());
        announced.retainAll(alive);

        RenderSystem.lineWidth(1f);
        RenderSystem.disableBlend();
        RenderSystem.enableDepthTest();
    }

    private static void seg(Matrix4f m, BufferBuilder b, Vec3d a, Vec3d c, int r, int g, int bl, int al) {
        b.vertex(m, (float) a.x, (float) a.y, (float) a.z).color(r, g, bl, al);
        b.vertex(m, (float) c.x, (float) c.y, (float) c.z).color(r, g, bl, al);
    }
}
