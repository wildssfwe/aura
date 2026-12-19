package client.aura;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.Random;

public class KillAura {
    public enum Mode { LEGIT, HVH }
    public enum Priority { DISTANCE, HEALTH, ANGLE }

    public static boolean enabled = false;
    public static Mode mode = Mode.LEGIT;

    // Core settings
    public static double range = 3.0;
    public static boolean targetPlayers = true;
    public static boolean targetHostiles = true;
    public static boolean rotate = true;
    public static boolean waitCooldown = true;
    public static boolean requireLineOfSight = true;
    public static float rotationSpeed = 25f;
    public static Priority priority = Priority.DISTANCE;  // which target to pick first
    public static float fov = 360f;                        // only targets inside this total view angle
    public static boolean critsOnly = false;               // only hit while falling (critical hits)

    // Humanize settings: natural-looking aim and timing
    public static boolean humanize = true;
    public static float aimJitter = 1.5f;   // degrees of random wobble per tick
    public static int maxExtraDelay = 2;    // random 0..N ticks added after each hit

    private static final Random rng = new Random();
    private static int cooldownLeft = 0;
    private static LivingEntity lastTarget = null;
    private static Vec3d aimOffset = Vec3d.ZERO;
    private static int offsetTicks = 0;

    public static void applyMode(Mode m) {
        mode = m;
        if (m == Mode.LEGIT) {
            range = 3.0; waitCooldown = true; requireLineOfSight = true; rotationSpeed = 25f; humanize = true;
        } else {
            range = 6.0; waitCooldown = false; requireLineOfSight = false; rotationSpeed = 180f; humanize = false;
        }
    }

    private static void refreshAimOffset(LivingEntity t) {
        double w = t.getWidth() * 0.25;
        aimOffset = new Vec3d((rng.nextDouble() * 2 - 1) * w,
                t.getHeight() * (0.4 + rng.nextDouble() * 0.45),
                (rng.nextDouble() * 2 - 1) * w);
        offsetTicks = 8 + rng.nextInt(8);
    }

    public static void tick(MinecraftClient mc) {
        if (!enabled || mc.player == null || mc.world == null || mc.interactionManager == null) return;
        ClientPlayerEntity p = mc.player;

        if (cooldownLeft > 0) cooldownLeft--;

        LivingEntity target = null;
        double bestScore = Double.MAX_VALUE, r2 = range * range;
        for (Entity e : mc.world.getEntities()) {
            if (!(e instanceof LivingEntity le) || e == p || !le.isAlive()) continue;
            boolean ok = (targetPlayers && e instanceof PlayerEntity) || (targetHostiles && e instanceof HostileEntity);
            if (!ok) continue;
            if (e instanceof PlayerEntity && Friends.isFriend(e.getName().getString())) continue;
            if (requireLineOfSight && !p.canSee(e)) continue;
            double d = p.squaredDistanceTo(e);
            if (d > r2) continue;
            float toYaw = (float) (Math.toDegrees(Math.atan2(e.getZ() - p.getZ(), e.getX() - p.getX())) - 90.0);
            float off = Math.abs(MathHelper.wrapDegrees(toYaw - p.getYaw()));
            if (off > fov / 2f) continue;
            double score = priority == Priority.HEALTH ? le.getHealth() : priority == Priority.ANGLE ? off : d;
            if (score < bestScore) { bestScore = score; target = le; }
        }
        if (target == null) { lastTarget = null; return; }

        if (target != lastTarget || --offsetTicks <= 0) {
            if (humanize) refreshAimOffset(target); else aimOffset = new Vec3d(0, target.getHeight() * 0.5, 0);
            lastTarget = target;
        }

        float yawLeft = 0f;
        if (rotate) {
            Vec3d to = target.getPos().add(aimOffset).subtract(p.getEyePos());
            double flat = Math.sqrt(to.x * to.x + to.z * to.z);
            float wantYaw = (float) (Math.toDegrees(Math.atan2(to.z, to.x)) - 90.0);
            float wantPitch = (float) -Math.toDegrees(Math.atan2(to.y, flat));

            float yawDiff = MathHelper.wrapDegrees(wantYaw - p.getYaw());
            float pitchDiff = wantPitch - p.getPitch();

            float stepYaw, stepPitch;
            if (humanize) {
                // ease toward target (fast when far, slow when close) plus small random wobble
                stepYaw = yawDiff * 0.4f + (float) rng.nextGaussian() * aimJitter * 0.5f;
                stepPitch = pitchDiff * 0.4f + (float) rng.nextGaussian() * aimJitter * 0.3f;
            } else {
                stepYaw = yawDiff;
                stepPitch = pitchDiff;
            }
            stepYaw = MathHelper.clamp(stepYaw, -rotationSpeed, rotationSpeed);
            stepPitch = MathHelper.clamp(stepPitch, -rotationSpeed, rotationSpeed);

            p.setYaw(p.getYaw() + stepYaw);
            p.setPitch(MathHelper.clamp(p.getPitch() + stepPitch, -90f, 90f));
            yawLeft = yawDiff - stepYaw;
        }

        if (mode == Mode.LEGIT && rotate && Math.abs(yawLeft) > 8f) return;
        if (waitCooldown && p.getAttackCooldownProgress(0.5f) < 0.95f) return;
        if (critsOnly && !(p.fallDistance > 0f && !p.isOnGround() && !p.isClimbing() && !p.isTouchingWater() && !p.hasVehicle())) return;
        if (cooldownLeft > 0) return;

        mc.interactionManager.attackEntity(p, target);
        p.swingHand(Hand.MAIN_HAND);
        ActionLog.log("attack", p, String.format(java.util.Locale.ROOT, "target=%s dist=%.2f mode=%s",
                target.getName().getString(), Math.sqrt(p.squaredDistanceTo(target)), mode));
        cooldownLeft = humanize ? rng.nextInt(maxExtraDelay + 1) : 0;
    }
}
