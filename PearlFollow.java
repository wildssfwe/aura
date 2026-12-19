package client.aura;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

/** When another player throws an ender pearl, throw your own so it lands at the same spot. */
public class PearlFollow {
    public static boolean enabled = false;
    public static int maxReactionTicks = 8;      // with Humanize: random reaction delay 3..max ticks
    public static double maxDistance = 80;       // ignore pearls landing farther than this

    private enum State { IDLE, WAIT, AIM }
    private static State state = State.IDLE;
    private static final Random rng = new Random();
    private static final Set<Integer> handled = new HashSet<>();
    private static Vec3d goal;
    private static int delay, aimTicks;
    private static float wantYaw, wantPitch;

    /** Simulates pearl flight (drag 0.99, gravity 0.03) and returns where it hits a block. */
    static Vec3d simulate(ClientWorld w, Vec3d pos, Vec3d vel, Entity ctx) {
        for (int i = 0; i < 200; i++) {
            Vec3d next = pos.add(vel);
            BlockHitResult hit = w.raycast(new RaycastContext(pos, next,
                    RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, ctx));
            if (hit.getType() != HitResult.Type.MISS) return hit.getPos();
            pos = next;
            vel = vel.multiply(0.99).add(0, -0.03, 0);
            if (pos.y < w.getBottomY() - 16) break;
        }
        return pos;
    }

    /** Launch velocity of a pearl thrown by the player (speed 1.5 plus the player's own motion). */
    private static Vec3d launchVelocity(ClientPlayerEntity p, float yaw, float pitch) {
        double yr = Math.toRadians(yaw), pr = Math.toRadians(pitch);
        Vec3d dir = new Vec3d(-Math.sin(yr) * Math.cos(pr), -Math.sin(pr), Math.cos(yr) * Math.cos(pr)).multiply(1.5);
        Vec3d pv = p.getVelocity();
        return dir.add(pv.x, p.isOnGround() ? 0 : pv.y, pv.z);
    }

    private static boolean solve(MinecraftClient mc, Vec3d target) {
        ClientPlayerEntity p = mc.player;
        Vec3d start = new Vec3d(p.getX(), p.getEyeY() - 0.1, p.getZ());
        float yaw = (float) (Math.toDegrees(Math.atan2(target.z - start.z, target.x - start.x)) - 90.0);
        double bestErr = Double.MAX_VALUE; float bestPitch = 0;
        for (float pitch = -85f; pitch <= 45f; pitch += 0.5f) {
            Vec3d land = simulate(mc.world, start, launchVelocity(p, yaw, pitch), p);
            double err = land.squaredDistanceTo(target);
            if (err < bestErr) { bestErr = err; bestPitch = pitch; }
        }
        if (bestErr > 9.0) return false;   // no angle lands within ~3 blocks
        wantYaw = yaw; wantPitch = bestPitch;
        return true;
    }

    private static boolean hasPearl(ClientPlayerEntity p) {
        if (p.getOffHandStack().isOf(Items.ENDER_PEARL)) return true;
        for (int i = 0; i < 9; i++) if (p.getInventory().getStack(i).isOf(Items.ENDER_PEARL)) return true;
        return false;
    }

    private static void throwPearl(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p.getOffHandStack().isOf(Items.ENDER_PEARL)) {
            mc.interactionManager.interactItem(p, Hand.OFF_HAND);
            return;
        }
        int orig = p.getInventory().selectedSlot, slot = -1;
        for (int i = 0; i < 9; i++) if (p.getInventory().getStack(i).isOf(Items.ENDER_PEARL)) { slot = i; break; }
        if (slot < 0) return;
        p.getInventory().selectedSlot = slot;
        mc.interactionManager.interactItem(p, Hand.MAIN_HAND);
        p.getInventory().selectedSlot = orig;
        mc.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(orig));
    }

    public static void tick(MinecraftClient mc) {
        if (!enabled || mc.player == null || mc.world == null || mc.interactionManager == null) { state = State.IDLE; return; }
        ClientPlayerEntity p = mc.player;

        if (state == State.IDLE) {
            Set<Integer> alive = new HashSet<>();
            for (Entity e : mc.world.getEntities()) {
                if (!(e instanceof EnderPearlEntity pearl)) continue;
                alive.add(e.getId());
                if (!(pearl.getOwner() instanceof PlayerEntity) || pearl.getOwner() == p) continue;
                if (pearl.age > 4 || !handled.add(e.getId())) continue;       // only freshly thrown, once each
                if (!hasPearl(p) || p.getItemCooldownManager().isCoolingDown(Items.ENDER_PEARL)) continue;
                Vec3d land = simulate(mc.world, pearl.getPos(), pearl.getVelocity(), pearl);
                if (land.distanceTo(p.getPos()) > maxDistance) continue;
                goal = land;
                delay = KillAura.humanize ? 3 + rng.nextInt(Math.max(1, maxReactionTicks - 2)) : 1;
                state = State.WAIT;
                break;
            }
            handled.retainAll(alive);
            return;
        }

        if (state == State.WAIT) {
            if (--delay > 0) return;
            if (!solve(mc, goal)) { state = State.IDLE; return; }
            aimTicks = 0;
            state = State.AIM;
        }

        if (state == State.AIM) {
            float yd = MathHelper.wrapDegrees(wantYaw - p.getYaw());
            float pd = wantPitch - p.getPitch();
            float k = KillAura.humanize ? 0.5f : 1f;
            float j = KillAura.humanize ? KillAura.aimJitter * 0.3f : 0f;
            p.setYaw(p.getYaw() + MathHelper.clamp(yd * k + (float) rng.nextGaussian() * j, -40f, 40f));
            p.setPitch(MathHelper.clamp(p.getPitch() + MathHelper.clamp(pd * k + (float) rng.nextGaussian() * j * 0.5f, -40f, 40f), -90f, 90f));
            aimTicks++;
            if ((Math.abs(yd) < 2f && Math.abs(pd) < 1f) || aimTicks > 10) {
                p.setYaw(wantYaw);          // final correction so the throw is accurate
                p.setPitch(wantPitch);
                throwPearl(mc);
                ActionLog.log("pearl_throw", p, String.format(java.util.Locale.ROOT, "goal=%.1f;%.1f;%.1f", goal.x, goal.y, goal.z));
                state = State.IDLE;
            }
        }
    }
}
