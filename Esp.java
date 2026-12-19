package client.aura;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

public class Esp {
    public enum ColorMode { HEALTH, RAINBOW, TYPE }

    public static boolean enabled = true;
    public static boolean tracers = false;
    public static boolean players = true;
    public static boolean hostiles = true;
    public static boolean otherMobs = false;
    public static ColorMode colorMode = ColorMode.HEALTH;
    public static double maxDistance = 96;

    public static void init() {
        WorldRenderEvents.LAST.register(Esp::render);
    }

    private static void render(WorldRenderContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!enabled || mc.world == null || mc.player == null) return;

        float td = ctx.tickCounter().getTickDelta(false);
        Vec3d cam = ctx.camera().getPos();
        Matrix4f m = ctx.matrixStack().peek().getPositionMatrix();

        RenderSystem.disableDepthTest();   // draw through walls
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);
        RenderSystem.lineWidth(2f);

        BufferBuilder b = Tessellator.getInstance().begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);

        int idx = 0;
        boolean any = false;
        for (Entity e : mc.world.getEntities()) {
            if (!(e instanceof LivingEntity le) || e == mc.player || !le.isAlive()) continue;
            boolean isPlayer = e instanceof PlayerEntity, isHostile = e instanceof HostileEntity;
            if (isPlayer ? !players : isHostile ? !hostiles : !otherMobs) continue;
            if (mc.player.squaredDistanceTo(e) > maxDistance * maxDistance) continue;

            double ix = MathHelper.lerp(td, e.prevX, e.getX()) - e.getX();
            double iy = MathHelper.lerp(td, e.prevY, e.getY()) - e.getY();
            double iz = MathHelper.lerp(td, e.prevZ, e.getZ()) - e.getZ();
            Box bb = e.getBoundingBox().offset(ix, iy, iz).offset(-cam.x, -cam.y, -cam.z);

            int rgb = color(le, isPlayer, isHostile, idx++);
            int r = rgb >> 16 & 255, g = rgb >> 8 & 255, bl = rgb & 255;
            box(m, b, bb, r, g, bl, 255);
            any = true;

            if (tracers) {
                Vec3d look = Vec3d.fromPolar(ctx.camera().getPitch(), ctx.camera().getYaw()).multiply(0.6);
                Vec3d c = bb.getCenter();
                line(m, b, (float) look.x, (float) look.y, (float) look.z, (float) c.x, (float) c.y, (float) c.z, r, g, bl, 180);
            }
        }

        if (any) BufferRenderer.drawWithGlobalProgram(b.end());

        RenderSystem.lineWidth(1f);
        RenderSystem.disableBlend();
        RenderSystem.enableDepthTest();
    }

    private static int color(LivingEntity e, boolean player, boolean hostile, int idx) {
        switch (colorMode) {
            case RAINBOW:
                float h = ((System.currentTimeMillis() % 3000L) / 3000f + idx * 0.07f) % 1f;
                return MathHelper.hsvToRgb(h, 0.75f, 1f);
            case TYPE:
                return player ? 0xFF4040 : hostile ? 0xFFA030 : 0x40FF70;
            default:
                float ratio = MathHelper.clamp(e.getHealth() / Math.max(1f, e.getMaxHealth()), 0f, 1f);
                return ((int) ((1f - ratio) * 255) << 16) | ((int) (ratio * 255) << 8) | 40;
        }
    }

    private static void line(Matrix4f m, BufferBuilder b, float x1, float y1, float z1, float x2, float y2, float z2,
                             int r, int g, int bl, int a) {
        b.vertex(m, x1, y1, z1).color(r, g, bl, a);
        b.vertex(m, x2, y2, z2).color(r, g, bl, a);
    }

    private static void box(Matrix4f m, BufferBuilder b, Box bb, int r, int g, int bl, int a) {
        float x1 = (float) bb.minX, y1 = (float) bb.minY, z1 = (float) bb.minZ;
        float x2 = (float) bb.maxX, y2 = (float) bb.maxY, z2 = (float) bb.maxZ;
        // bottom
        line(m, b, x1, y1, z1, x2, y1, z1, r, g, bl, a); line(m, b, x2, y1, z1, x2, y1, z2, r, g, bl, a);
        line(m, b, x2, y1, z2, x1, y1, z2, r, g, bl, a); line(m, b, x1, y1, z2, x1, y1, z1, r, g, bl, a);
        // top
        line(m, b, x1, y2, z1, x2, y2, z1, r, g, bl, a); line(m, b, x2, y2, z1, x2, y2, z2, r, g, bl, a);
        line(m, b, x2, y2, z2, x1, y2, z2, r, g, bl, a); line(m, b, x1, y2, z2, x1, y2, z1, r, g, bl, a);
        // verticals
        line(m, b, x1, y1, z1, x1, y2, z1, r, g, bl, a); line(m, b, x2, y1, z1, x2, y2, z1, r, g, bl, a);
        line(m, b, x2, y1, z2, x2, y2, z2, r, g, bl, a); line(m, b, x1, y1, z2, x1, y2, z2, r, g, bl, a);
    }
}
