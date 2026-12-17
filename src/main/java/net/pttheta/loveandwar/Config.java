package net.pttheta.loveandwar;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.config.ModConfig.Type;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.ModConfigSpec.BooleanValue;
import net.neoforged.neoforge.common.ModConfigSpec.Builder;
import net.neoforged.neoforge.common.ModConfigSpec.DoubleValue;
import net.neoforged.neoforge.common.ModConfigSpec.EnumValue;
import net.neoforged.neoforge.common.ModConfigSpec.IntValue;

@EventBusSubscriber(
    modid = "createloveandwar"
)
public class Config {
    private static final Builder CLIENT_BUILDER = new Builder();
    private static final Builder COMMON_BUILDER = new Builder();
    private static final Builder BUILDER = new Builder();
    public static final EnumValue<Config.CrosshairMode> CROSSHAIR = CLIENT_BUILDER.comment(
            "When to hide the vanilla crosshair: VANILLA, HIDE_WITH_GUN, HIDE_ALWAYS."
        )
        .defineEnum("crosshair", Config.CrosshairMode.HIDE_WITH_GUN);
    public static final DoubleValue ADS_ZOOM = CLIENT_BUILDER.comment("Aim zoom strength. 1.0 = as authored (1.20.1), 0 = no zoom.")
        .defineInRange("ads_zoom", 1.0, 0.0, 1.0);
    public static final DoubleValue MUZZLE_SMOKE = CLIENT_BUILDER.comment("Muzzle smoke amount. 1.0 = as in 1.20.1, 0 = none.")
        .defineInRange("muzzle_smoke", 1.0, 0.0, 1.0);
    public static final BooleanValue SMOOTH_RECOIL_KICK = CLIENT_BUILDER.comment("Slide the gun back on firing instead of snapping. false = as in 1.20.1.")
        .define("smooth_recoil_kick", true);
    public static final DoubleValue AUTO_RECOIL = CLIENT_BUILDER.comment("Recoil animation strength for automatic/burst guns. 1.0 = as in 1.20.1.")
        .defineInRange("auto_recoil", 0.5, 0.0, 1.0);
    public static final ModConfigSpec CLIENT_SPEC = CLIENT_BUILDER.build();
    private static final BooleanValue NO_OIL = COMMON_BUILDER.comment("Whether to disable oil generation on world creation")
        .define("addNoOilDatapackAutomatically", false);
    private static final BooleanValue SIMPLE_BRASS = COMMON_BUILDER.comment("Automatically add simple brass datapack on world creation")
        .define("addSimpleBrassDatapackAutomatically", true);
    private static final BooleanValue VENDER_DATA = COMMON_BUILDER.comment("Automatically add Vender's game Data compat").define("vendersGameDataCompat", true);
    private static final BooleanValue VENDER_RESOURCE = COMMON_BUILDER.comment("Automatically add Vender's game Resource compat")
        .define("vendersGameArtCompat", true);
    public static final IntValue DRAWING_PROCESSING_DURATION = COMMON_BUILDER.comment("Ticks a drawing recipe takes to process")
        .defineInRange("drawing_processing_duration", 100, 0, Integer.MAX_VALUE);
    public static final IntValue STAMPING_PROCESSING_DURATION = COMMON_BUILDER.comment("Ticks a stamping recipe takes to process")
        .defineInRange("stamping_processing_duration", 100, 0, Integer.MAX_VALUE);
    public static final ModConfigSpec COMMON_SPEC = COMMON_BUILDER.build();
    public static final BooleanValue REALISTIC_DAMAGE = BUILDER.comment("Gun damage from real calibre and muzzle velocity. false = as in 1.20.1.")
        .define("realistic_damage", true);
    public static final BooleanValue CAMERA_RECOIL = BUILDER.comment("Kick the camera on each shot, as Flan's Mod does. false = no camera kick.")
        .define("camera_recoil", true);
    public static final BooleanValue REALISTIC_RECOIL = BUILDER.comment(
            "Camera kick from real bullet mass and muzzle velocity. false = the pack's recoil values."
        )
        .define("realistic_recoil", true);
    public static final BooleanValue DAMAGE_FALLOFF = BUILDER.comment(
            "Bullets lose damage with distance, by calibre. false = full damage at any range, as in 1.20.1."
        )
        .define("damage_falloff", true);
    public static final BooleanValue ARMOUR_PENETRATION = BUILDER.comment(
            "Powerful rounds ignore part of the target's armour. false = vanilla armour, as in 1.20.1."
        )
        .define("armour_penetration", true);
    public static final BooleanValue BALLISTIC_BULLETS = BUILDER.comment(
            "Bullets fly with real muzzle velocity, drag and gravity. false = instant hits, as in 1.20.1."
        )
        .define("ballistic_bullets", true);
    public static final BooleanValue SIGHT_ZEROING = BUILDER.comment(
            "Zero each gun's sights: the bullet drops back to the aim point at the gun's zero distance."
        )
        .define("sight_zeroing", true);
    public static final BooleanValue REALISTIC_ACCURACY = BUILDER.comment(
            "Scatter shots by each gun's realistic group size (minutes of angle) instead of the authored spread cone."
        )
        .define("realistic_accuracy", true);
    public static final BooleanValue REALISTIC_ARMOUR = BUILDER.comment(
            "Armour stops or slows bullets by energy instead of reducing a finished damage number. false = the older armour_penetration rule."
        )
        .define("realistic_armour", true);
    public static final DoubleValue ARMOUR_RATING_PER_POINT = BUILDER.comment(
            "Armour rating (joules per square mm a piece stops) per armour point. Iron chestplate, 6 points, is 12."
        )
        .defineInRange("armour_rating_per_point", 2.0, 0.0, 100.0);
    public static final DoubleValue ARMOUR_TOUGHNESS_FACTOR = BUILDER.comment(
            "Each point of armour toughness multiplies the rating by this much more (1 + factor x toughness)."
        )
        .defineInRange("armour_toughness_factor", 1.85, 0.0, 20.0);
    public static final BooleanValue ARMOUR_WEAR = BUILDER.comment(
            "Bullets wear the one armour piece they hit, by max(1, absorbed damage / 4) - vanilla's per-piece amount (LivingEntity#hurtArmor) spent on the piece covering the hit zone instead of spread over all four. A piece that stops a bullet absorbed all of it, so it wears the most. false = armour never wears from bullets."
        )
        .define("armour_wear", true);
    public static final BooleanValue BLUNT_TRAUMA = BUILDER.comment(
            "A bullet stopped by armour still hurts a little: part of its energy reaches the body behind the plate (bruises, cracked ribs). false = a stopped bullet does nothing."
        )
        .define("blunt_trauma", true);
    public static final DoubleValue BLUNT_MAX_FRACTION = BUILDER.comment(
            "Share of a stopped bullet's energy that reaches the body behind the thinnest armour (rating 0). Falls as the rating rises."
        )
        .defineInRange("blunt_trauma_max_fraction", 0.15, 0.0, 1.0);
    public static final DoubleValue BLUNT_SOFTNESS = BUILDER.comment(
            "Armour rating at which the blunt share has halved: share = max / (1 + rating / softness). Plates spread the blow; soft armour passes more of it."
        )
        .defineInRange("blunt_trauma_softness", 20.0, 0.1, 1000.0);
    public static final DoubleValue BODY_THRESHOLD = BUILDER.comment(
            "Momentum per square mm (g m/s per mm^2) a bullet needs to pass through a 20-health body. Scales with max health / 20."
        )
        .defineInRange("body_threshold", 40.0, 0.0, 10000.0);
    public static final BooleanValue AIM_RECOIL = BUILDER.comment(
            "Recoil turns the player's real aim (bullets follow). False = camera-only kick (camera_recoil)."
        )
        .define("aim_recoil", true);
    public static final DoubleValue RECOIL_STRENGTH = BUILDER.comment("Multiplier on the physically computed muzzle climb. 1.0 = full realistic climb.")
        .defineInRange("recoil_strength", 0.6, 0.0, 3.0);
    public static final DoubleValue RECOIL_RECOVERY = BUILDER.comment(
            "Fraction of each kick that returns by itself (the shooter's reflex). The rest is yours to pull down."
        )
        .defineInRange("recoil_recovery", 0.65, 0.0, 1.0);
    public static final DoubleValue RECOIL_RECOVERY_SECONDS = BUILDER.comment("Time constant, in seconds, of the automatic return after a kick.")
        .defineInRange("recoil_recovery_seconds", 0.4, 0.05, 3.0);
    public static final EnumValue<Config.CasingMode> EJECT_CASINGS = BUILDER.comment(
            "What a magazine's ejected casing spawns: ITEM (default, real pickable brass - needed for the casing->propellant->ammo recipes), PARTICLE (visual only, no collectable brass), NONE."
        )
        .defineEnum("eject_casings", Config.CasingMode.ITEM);
    public static final IntValue MAX_BULLETS_IN_FLIGHT = BUILDER.comment(
            "Ceiling on ballistic bullets in flight at once per level. The oldest is dropped to make room for a new shot past this. 0 = no cap."
        )
        .defineInRange("max_bullets_in_flight", 1500, 0, Integer.MAX_VALUE);
    public static final BooleanValue GUN_DIAGNOSTICS = BUILDER.comment("Log why a gun did not fire/reload at INFO level (default DEBUG, which is hidden).")
        .define("gun_diagnostics", false);
    public static final ModConfigSpec SPEC = BUILDER.build();
    public static int drawing_processing_time;
    public static boolean no_oil;
    public static boolean simple_brass;
    public static boolean vender_data;
    public static boolean vender_art;

    @SubscribeEvent
    static void onLoad(ModConfigEvent event) {
        if (event.getConfig().getType() == Type.COMMON) {
            drawing_processing_time = (Integer)DRAWING_PROCESSING_DURATION.get();
            no_oil = (Boolean)NO_OIL.get();
            simple_brass = (Boolean)SIMPLE_BRASS.get();
            vender_data = (Boolean)VENDER_DATA.get();
            vender_art = (Boolean)VENDER_RESOURCE.get();
        }
    }

    public static enum CasingMode {
        NONE,
        PARTICLE,
        ITEM;
    }

    public static enum CrosshairMode {
        VANILLA,
        HIDE_WITH_GUN,
        HIDE_ALWAYS;
    }
}
