package com.rotpthree;

import java.util.List;

import com.github.standobyte.jojo.power.impl.stand.IStandPower;
import com.github.standobyte.jojo.util.mc.damage.StandEntityDamageSource;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.particles.IParticleData;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.particles.RedstoneParticleData;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.math.RayTraceContext;
import net.minecraft.util.math.vector.Vector3d;

public class Abilities {
    // --- helpers ---
    static boolean requiem(PlayerEntity user, String stand) {
        return user.getPersistentData().getCompound(PlayerEntity.PERSISTED_NBT_TAG).getBoolean("rotpthree_req_" + stand);
    }

    static boolean flag(PlayerEntity user, String name) {
        return user.getPersistentData().getBoolean("rotpthree_" + name);
    }

    static void toggle(ServerPlayerEntity user, String name) {
        user.getPersistentData().putBoolean("rotpthree_" + name, !flag(user, name));
        sound(user, SoundEvents.BEACON_ACTIVATE, 1.6F);
    }

    static boolean drain(ServerPlayerEntity user, IStandPower power, float amount) {
        if (user.abilities.instabuild) return true;
        if (power.getResolve() < amount) return false;
        power.getResolveCounter().setResolveValue(power.getResolve() - amount, 0);
        return true;
    }

    static void sound(ServerPlayerEntity user, SoundEvent sound, float pitch) {
        user.level.playSound(null, user.getX(), user.getY(), user.getZ(), sound, SoundCategory.PLAYERS, 0.8F, pitch);
    }

    static void particle(ServerPlayerEntity user, IParticleData type, Vector3d pos, int count, double spread) {
        user.getLevel().sendParticles(type, pos.x, pos.y, pos.z, count, spread, spread, spread, 0);
    }

    static boolean hit(ServerPlayerEntity user, IStandPower power, LivingEntity target, float damage) {
        target.invulnerableTime = 0;
        return target.hurt(new StandEntityDamageSource("player", user, power), damage);
    }

    static List<LivingEntity> near(ServerPlayerEntity user, double range) {
        return user.level.getEntitiesOfClass(LivingEntity.class, user.getBoundingBox().inflate(range),
                e -> e != user && e.isAlive() && !e.isSpectator());
    }

    /** Living entities in a cone in front of the user. minDot: 1 = straight ahead, -1 = all around. */
    static void cone(ServerPlayerEntity user, IStandPower power, double range, double minDot, float damage) {
        Vector3d eye = user.getEyePosition(1);
        for (LivingEntity e : near(user, range)) {
            Vector3d to = e.getBoundingBox().getCenter().subtract(eye);
            if (to.length() <= range && to.normalize().dot(user.getLookAngle()) >= minDot && user.canSee(e)) {
                hit(user, power, e, damage);
            }
        }
    }

    /** Hitscan beam. Stops at blocks and never breaks them. */
    static void ray(ServerPlayerEntity user, IStandPower power, Vector3d dir, double range, double width,
            float damage, IParticleData particle, boolean fire) {
        Vector3d start = user.getEyePosition(1).add(0, -0.25, 0);
        Vector3d end = user.level.clip(new RayTraceContext(start, start.add(dir.scale(range)),
                RayTraceContext.BlockMode.COLLIDER, RayTraceContext.FluidMode.NONE, user)).getLocation();
        double length = end.distanceTo(start);
        for (double d = 1; d < length; d += 0.5) {
            particle(user, particle, start.add(dir.scale(d)), width > 0.5 ? 8 : 1, width > 0.5 ? width / 2 : 0);
        }
        for (LivingEntity e : near(user, range)) {
            if (e.getBoundingBox().inflate(width).clip(start, end).isPresent()
                    || e.getBoundingBox().inflate(width).contains(start)) {
                if (hit(user, power, e, damage)) {
                    if (fire) e.setSecondsOnFire(5);
                    // Supersonic requiem: land a beam from 5+ blocks away
                    if (power.getType() == Stands.SUPERSONIC.get() && user.distanceTo(e) >= 5) {
                        Events.grantRequiem(user, "supersonic");
                    }
                }
            }
        }
    }

    // --- Don't Stop Me ---
    static void barrage(ServerPlayerEntity user, IStandPower power, int ticks) {
        float damage = requiem(user, "dont_stop_me") ? 2.4F : 1.6F; // every tick = 20 hits a second
        Vector3d eye = user.getEyePosition(1);
        for (LivingEntity e : near(user, 4)) {
            Vector3d to = e.getBoundingBox().getCenter().subtract(eye);
            if (to.length() <= 4 && to.normalize().dot(user.getLookAngle()) > 0.6 && user.canSee(e)) {
                Vector3d motion = e.getDeltaMovement();
                hit(user, power, e, damage);
                e.setDeltaMovement(motion); // no knockback, so the target stays in the barrage
            }
        }
        for (int i = 0; i < 3; i++) {
            particle(user, ParticleTypes.CRIT, eye.add(user.getLookAngle().scale(1.6)), 2, 0.5);
        }
        user.swing(ticks % 2 == 0 ? net.minecraft.util.Hand.MAIN_HAND : net.minecraft.util.Hand.OFF_HAND, true);
        if (ticks % 2 == 0) sound(user, SoundEvents.PLAYER_ATTACK_WEAK, 1.8F);
    }

    static void kiBlast(ServerPlayerEntity user, IStandPower power, int t) {
        ray(user, power, user.getLookAngle(), 24, 0.4, requiem(user, "dont_stop_me") ? 9 : 6,
                new RedstoneParticleData(0.3F, 0.6F, 1F, 1.5F), false);
        sound(user, SoundEvents.FIREWORK_ROCKET_BLAST, 1.2F);
    }

    static void kiWave(ServerPlayerEntity user, IStandPower power, int t) {
        ray(user, power, user.getLookAngle(), 32, 1.5, requiem(user, "dont_stop_me") ? 30 : 20,
                new RedstoneParticleData(0.3F, 0.6F, 1F, 4F), false);
        sound(user, SoundEvents.GENERIC_EXPLODE, 1.4F);
    }

    /** Heals the entity being looked at, or the user if there is none or the user is sneaking. */
    static void heal(ServerPlayerEntity user, IStandPower power, int ticks, int interval) {
        boolean fast = interval < 10;
        if (requiem(user, fast ? "dont_stop_me" : "laminar_flow")) interval = Math.max(2, interval * 2 / 3);
        if (ticks % interval != 0) return;
        LivingEntity target = user;
        if (!user.isShiftKeyDown()) {
            Vector3d start = user.getEyePosition(1);
            Vector3d end = start.add(user.getLookAngle().scale(5));
            double best = 6;
            for (LivingEntity e : near(user, 5)) {
                if (e.getBoundingBox().inflate(0.3).clip(start, end).isPresent() && user.distanceTo(e) < best && user.canSee(e)) {
                    best = user.distanceTo(e);
                    target = e;
                }
            }
        }
        if (target.getHealth() < target.getMaxHealth()) {
            target.heal(1);
            particle(user, ParticleTypes.HAPPY_VILLAGER, target.getBoundingBox().getCenter(), 6, 0.4);
        }
    }

    static void push(ServerPlayerEntity user, Vector3d motion) {
        user.setDeltaMovement(motion);
        user.hurtMarked = true; // sends the new velocity to the client
    }

    static void leap(ServerPlayerEntity user, IStandPower power, int t) {
        Vector3d look = user.getLookAngle();
        push(user, new Vector3d(look.x * 1.2, Math.max(look.y, 0) + 1.0, look.z * 1.2));
        sound(user, SoundEvents.FIREWORK_ROCKET_LAUNCH, 0.8F);
    }

    // --- Laminar Flow ---
    static float lf(ServerPlayerEntity user, float damage) {
        return requiem(user, "laminar_flow") ? damage * 1.5F : damage;
    }

    static void slash(ServerPlayerEntity user, IStandPower power, int t) {
        cone(user, power, 4, 0.4, lf(user, 6));
        particle(user, ParticleTypes.SWEEP_ATTACK, user.getEyePosition(1).add(user.getLookAngle().scale(2)), 1, 0);
        sound(user, SoundEvents.PLAYER_ATTACK_SWEEP, 1.3F);
    }

    static void inviscid(ServerPlayerEntity user, IStandPower power, int t) {
        cone(user, power, 10, 0.6, lf(user, 16));
        for (int d = 2; d <= 10; d += 2) {
            particle(user, ParticleTypes.SWEEP_ATTACK, user.getEyePosition(1).add(user.getLookAngle().scale(d)), 3, d * 0.15);
        }
        sound(user, SoundEvents.PLAYER_ATTACK_SWEEP, 0.6F);
    }

    static void vortex(ServerPlayerEntity user, IStandPower power, int t) {
        cone(user, power, 4.5, -1, lf(user, 8));
        for (int a = 0; a < 360; a += 45) {
            double r = Math.toRadians(a);
            particle(user, ParticleTypes.SWEEP_ATTACK, user.position().add(Math.cos(r) * 2.5, 1, Math.sin(r) * 2.5), 1, 0);
        }
        sound(user, SoundEvents.PLAYER_ATTACK_SWEEP, 0.9F);
    }

    static void boost(ServerPlayerEntity user, IStandPower power, int t) {
        Vector3d look = user.getLookAngle();
        Vector3d flat = new Vector3d(look.x, 0, look.z).normalize().scale(requiem(user, "laminar_flow") ? 4 : 3);
        push(user, new Vector3d(flat.x, 0.35, flat.z));
        particle(user, ParticleTypes.CLOUD, user.position(), 20, 0.3);
        sound(user, SoundEvents.FIREWORK_ROCKET_LAUNCH, 1.4F);
    }

    // --- Supersonic ---
    /** Returns the beam particle, charging resolve for red (fire) mode. */
    static boolean red(ServerPlayerEntity user, IStandPower power, float cost) {
        return flag(user, "red") && drain(user, power, cost);
    }

    static IParticleData beam(boolean red, float size) {
        return new RedstoneParticleData(1F, red ? 0.05F : 1F, red ? 0.05F : 1F, size);
    }

    static float ss(ServerPlayerEntity user, boolean red, float damage) {
        return damage * (red ? 2 : 1) * (requiem(user, "supersonic") ? 1.5F : 1);
    }

    static void beams(ServerPlayerEntity user, IStandPower power, int ticks) {
        Events.firing(user);
        if (ticks % 4 != 0) return;
        boolean red = red(user, power, 8);
        Vector3d spread = new Vector3d(user.getRandom().nextGaussian(), user.getRandom().nextGaussian(),
                user.getRandom().nextGaussian()).scale(0.02);
        ray(user, power, user.getLookAngle().add(spread).normalize(), 30, 0.2, ss(user, red, 3), beam(red, 0.8F), red);
        sound(user, SoundEvents.FIREWORK_ROCKET_BLAST, 2F);
    }

    static void bigBeam(ServerPlayerEntity user, IStandPower power, int t) {
        Events.firing(user);
        boolean red = red(user, power, 60);
        ray(user, power, user.getLookAngle(), 40, 1.2, ss(user, red, 16), beam(red, 3F), red);
        sound(user, SoundEvents.GENERIC_EXPLODE, 1.6F);
    }

    static void fanBeam(ServerPlayerEntity user, IStandPower power, int t) {
        Events.firing(user);
        boolean red = red(user, power, 30);
        for (int a = -30; a <= 30; a += 10) {
            ray(user, power, user.getLookAngle().yRot((float) Math.toRadians(a)), 20, 0.3,
                    ss(user, red, 5), beam(red, 1F), red);
        }
        sound(user, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 1.5F);
    }
}
