package com.rotpthree;

import java.util.function.Supplier;

import com.github.standobyte.jojo.action.Action;
import com.github.standobyte.jojo.action.stand.StandAction;
import com.github.standobyte.jojo.init.power.stand.ModStandsInit;
import com.github.standobyte.jojo.power.impl.stand.stats.StandStats;
import com.github.standobyte.jojo.power.impl.stand.type.NoManifestationStandType;
import com.github.standobyte.jojo.power.impl.stand.type.StandType;

import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;

public class Stands {
    @SuppressWarnings("unchecked")
    public static final DeferredRegister<Action<?>> ACTIONS = DeferredRegister.create(
            (Class<Action<?>>) ((Class<?>) Action.class), Main.ID);
    @SuppressWarnings("unchecked")
    public static final DeferredRegister<StandType<?>> STANDS = DeferredRegister.create(
            (Class<StandType<?>>) ((Class<?>) StandType.class), Main.ID);

    private static StandAction.Builder b() {
        return new StandAction.Builder();
    }

    private static RegistryObject<StandAction> add(String name, Supplier<StandAction> action) {
        return ACTIONS.register(name, action);
    }

    // ===== Don't Stop Me =====
    static final RegistryObject<StandAction> BARRAGE = add("dsm_barrage",
            () -> new Move(b().holdType(), null, Abilities::barrage));
    static final RegistryObject<StandAction> KI_BLAST = add("dsm_ki_blast",
            () -> new Move(b().cooldown(12), Abilities::kiBlast, null));
    static final RegistryObject<StandAction> KI_WAVE = add("dsm_ki_wave",
            () -> new Move(b().holdToFire(30, false).cooldown(100).heldWalkSpeed(0.3F)
                    .shiftVariationOf(KI_BLAST), Abilities::kiWave, null));
    static final RegistryObject<StandAction> FAST_HEAL = add("dsm_heal",
            () -> new Move(b().holdType(), null, (u, p, t) -> Abilities.heal(u, p, t, 5)));
    static final RegistryObject<StandAction> FLIGHT = add("dsm_flight",
            () -> new Move(b().cooldown(5), (u, p, t) -> Abilities.toggle(u, "flight"), null));
    static final RegistryObject<StandAction> SPEED = add("dsm_speed",
            () -> new Move(b().cooldown(5), (u, p, t) -> Abilities.toggle(u, "speed"), null));
    static final RegistryObject<StandAction> LEAP = add("dsm_leap",
            () -> new Move(b().cooldown(40), Abilities::leap, null));

    // ===== Laminar Flow =====
    static final RegistryObject<StandAction> SLASH = add("lf_slash",
            () -> new Move(b().cooldown(6).swingHand(), Abilities::slash, null));
    static final RegistryObject<StandAction> INVISCID = add("lf_inviscid",
            () -> new Move(b().cooldown(80).shiftVariationOf(SLASH), Abilities::inviscid, null));
    static final RegistryObject<StandAction> VORTEX = add("lf_vortex",
            () -> new Move(b().cooldown(60), Abilities::vortex, null));
    static final RegistryObject<StandAction> SLOW_HEAL = add("lf_heal",
            () -> new Move(b().holdType(), null, (u, p, t) -> Abilities.heal(u, p, t, 20)));
    static final RegistryObject<StandAction> BOOST = add("lf_boost",
            () -> new Move(b().cooldown(40), Abilities::boost, null));

    // ===== Supersonic =====
    static final RegistryObject<StandAction> BEAMS = add("ss_beams",
            () -> new Move(b().holdType(), null, Abilities::beams));
    static final RegistryObject<StandAction> BIG_BEAM = add("ss_big_beam",
            () -> new Move(b().holdToFire(30, false).cooldown(80).heldWalkSpeed(0.3F)
                    .shiftVariationOf(BEAMS), Abilities::bigBeam, null));
    static final RegistryObject<StandAction> FAN_BEAM = add("ss_fan_beam",
            () -> new Move(b().cooldown(50), Abilities::fanBeam, null));
    static final RegistryObject<StandAction> RED_MODE = add("ss_red_mode",
            () -> new Move(b().cooldown(10), (u, p, t) -> Abilities.toggle(u, "red"), null));

    private static NoManifestationStandType.Builder<StandStats> stand(int color,
            double power, double speed, double range, double durability, double precision) {
        return new NoManifestationStandType.Builder<StandStats>()
                .color(color)
                .storyPartName(ModStandsInit.PART_3_NAME)
                .defaultStats(StandStats.class, new StandStats.Builder()
                        .tier(6).power(power).speed(speed).range(range, range)
                        .durability(durability).precision(precision).build());
    }

    public static final RegistryObject<WornStandType> DONT_STOP_ME = STANDS.register("dont_stop_me",
            () -> new WornStandType(stand(0x2F7BFF, 16, 24, 10, 4, 12)
                    .leftClickHotbar(BARRAGE.get(), KI_BLAST.get())
                    .rightClickHotbar(FAST_HEAL.get(), FLIGHT.get(), SPEED.get(), LEAP.get())));
    public static final RegistryObject<WornStandType> LAMINAR_FLOW = STANDS.register("laminar_flow",
            () -> new WornStandType(stand(0x34C759, 12, 14, 5, 10, 14)
                    .leftClickHotbar(SLASH.get(), VORTEX.get())
                    .rightClickHotbar(SLOW_HEAL.get(), BOOST.get())));
    public static final RegistryObject<WornStandType> SUPERSONIC = STANDS.register("supersonic",
            () -> new WornStandType(stand(0xFFD60A, 12, 16, 30, 8, 14)
                    .leftClickHotbar(BEAMS.get(), FAN_BEAM.get())
                    .rightClickHotbar(RED_MODE.get())));
}
