package net.pttheta.loveandwar.gun.runtime;

import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent.Post;
import net.pttheta.loveandwar.LoveAndWarMod;
import net.pttheta.loveandwar.gun.content.GunContent;
import net.pttheta.loveandwar.gun.content.stat.Accumulator;
import net.pttheta.loveandwar.gun.content.stat.AccumulatorOp;
import net.pttheta.loveandwar.gun.content.stat.Modifier;
import net.pttheta.loveandwar.gun.content.stat.ModifierSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@EventBusSubscriber(
    modid = "createloveandwar"
)
public final class BallisticsSelfTest {
    private static final Logger LOGGER = LoggerFactory.getLogger("createloveandwar/selftest");
    private static ServerPlayer shooter;
    private static ServerLevel level;
    private static int tick;
    private static final List<Villager> PIGS = new ArrayList<>();
    private static final List<BallisticsSelfTest.ArmourCase> CASES = new ArrayList<>();

    private BallisticsSelfTest() {
    }

    @SubscribeEvent
    static void onStarted(ServerStartedEvent event) {
        if (Boolean.getBoolean("lw.selftest")) {
            MinecraftServer server = event.getServer();
            level = server.getLevel(Level.OVERWORLD);

            for (int cx = -1; cx <= 45; cx++) {
                for (int cz = -1; cz <= 6; cz++) {
                    level.setChunkForced(cx, cz, true);
                    level.getChunk(cx, cz);
                }
            }

            shooter = FakePlayerFactory.get(level, new GameProfile(UUID.nameUUIDFromBytes("lw-selftest".getBytes()), "lw-selftest"));
            BulletFlight.trace = true;
            LOGGER.info("SELFTEST armed, ground y={}", level.getHeight(Types.WORLD_SURFACE, 0, 0));
        }
    }

    @SubscribeEvent
    static void onTick(Post event) {
        if (shooter != null) {
            if (Boolean.getBoolean("lw.selftest.visual")) {
                visual(event.getServer());
            } else {
                tick++;
                if (Boolean.getBoolean("lw.selftest.armour")) {
                    armourTest();
                } else if (Boolean.getBoolean("lw.selftest.bench")) {
                    bench();
                } else {
                    if (tick == 20) {
                        build();
                    }

                    if (tick == 30) {
                        shoot("wf54", "rifle_bullet", 0, 1, "rifle, level, target at 100 m, bullet should hit it");
                        shoot("wf54", "rifle_bullet", 2, 1, "rifle, level, wall at 50 m, should hit block");
                        shoot("mat49", "pistol_bullet", 4, 1, "pistol, target at 25 m");
                        shoot("wf54", "rifle_bullet", 60, 1, "rifle into a 40 m pool, should be spent in the water");
                        shoot("wf54", "rifle_bullet", 8, 1, "rifle, nothing in the way: range and drop");
                        shoot("mat49", "pistol_bullet", 10, 1, "pistol, nothing in the way");
                        shoot("caws", "buckshot_shell", 12, 8, "shotgun pellets, nothing in the way");
                    }

                    if (tick == 140 && Boolean.getBoolean("lw.selftest.allguns")) {
                        Set<String> pistols = Set.of("mars", "mat49", "mat4954", "navycarbine", "thompson", "walker");
                        Set<String> heavy = Set.of("tankgewehr", "gepard_m3", "wz35");
                        Set<String> shotguns = Set.of("caws", "greener", "alof");

                        for (String gun : new TreeSet<>(RealisticDamage.LOADS.keySet())) {
                            if (!BallisticsModel.flies(gun)) {
                                LOGGER.info("SELFTEST gun {} does not fly (projectile entity)", gun);
                            } else {
                                boolean shot = shotguns.contains(gun);
                                String bullet = shot
                                    ? "buckshot_shell"
                                    : (pistols.contains(gun) ? "pistol_bullet" : (heavy.contains(gun) ? "heavy_rifle_bullet" : "rifle_bullet"));
                                shoot(gun, bullet, 8, shot ? 8 : 1, "all guns: " + gun);
                            }
                        }
                    }

                    if (tick == (Boolean.getBoolean("lw.selftest.allguns") ? 300 : 130)) {
                        for (Villager pig : PIGS) {
                            LOGGER.info(
                                "SELFTEST target at x={} z={} health={}/{}",
                                new Object[]{String.format("%.0f", pig.getX()), String.format("%.0f", pig.getZ()), pig.getHealth(), pig.getMaxHealth()}
                            );
                        }

                        LOGGER.info("SELFTEST done");
                        shooter.getServer().halt(false);
                    }
                }
            }
        }
    }

    private static void visual(MinecraftServer server) {
        if (server.getPlayerList().getPlayerCount() != 0) {
            ServerPlayer viewer = (ServerPlayer)server.getPlayerList().getPlayers().get(0);
            tick++;
            int y = level.getHeight(Types.WORLD_SURFACE, 0, 0);
            if (tick == 1) {
                build();
                viewer.setGameMode(GameType.CREATIVE);
                level.setDayTime(1000L);
                ((BooleanValue)level.getGameRules().getRule(GameRules.RULE_DAYLIGHT)).set(false, level.getServer());
            }

            if (tick > 80 && tick % 60 == 40) {
                if ((tick + 20) / 60 % 6 >= 3) {
                    viewer.teleportTo(level, -3.0, (double)y + 0.0, 0.5, -90.0F, 0.0F);
                } else {
                    viewer.teleportTo(level, 12.0, (double)y + 0.0, -20.0, 0.0F, 0.0F);
                }
            }

            if (tick > 100 && tick % 60 == 0) {
                int round = tick / 60 % 6;
                if (round >= 3) {
                    ownShot(viewer, round - 3);
                } else if (round == 0) {
                    shoot("wf54", "rifle_bullet", 0, 1, "visual: rifle");
                } else if (round == 1) {
                    shoot("mat49", "pistol_bullet", 0, 1, "visual: pistol");
                } else {
                    shoot("caws", "buckshot_shell", 0, 8, "visual: shotgun");
                }
            }
        }
    }

    private static void ownShot(ServerPlayer viewer, int which) {
        String gun = which == 0 ? "wf54" : (which == 1 ? "mat49" : "caws");
        String bullet = which == 0 ? "rifle_bullet" : (which == 1 ? "pistol_bullet" : "buckshot_shell");
        viewer.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack((ItemLike)BuiltInRegistries.ITEM.get(LoveAndWarMod.asResource(gun))));
        Modifier damage = new Modifier("impact_damage", List.of(), List.of(new Accumulator(AccumulatorOp.BASE_ADD, 4.0F, List.of())), "");
        List<ModifierSource> sources = List.of(ModifierSource.of("selftest", List.of(damage)));
        LOGGER.info("SELFTEST fire: visual own: {}", gun);
        GunContent.bullet(bullet).ifPresent(def -> GunBallistics.fire(viewer, def, sources, gun));
    }

    private static void build() {
        int y = level.getHeight(Types.WORLD_SURFACE, 0, 0);
        spawnTarget(100.5, (double)y + 1.0, 0.5);

        for (int dy = 0; dy < 6; dy++) {
            for (int dz = 1; dz <= 3; dz++) {
                level.setBlock(new BlockPos(50, y + dy, dz), Blocks.STONE.defaultBlockState(), 3);
            }
        }

        spawnTarget(25.5, (double)y + 1.0, 4.5);

        for (int x = 20; x < 60; x++) {
            for (int dz = 59; dz <= 61; dz++) {
                for (int dy = -1; dy < 5; dy++) {
                    level.setBlock(new BlockPos(x, y + dy, dz), Blocks.WATER.defaultBlockState(), 3);
                }
            }
        }
    }

    private static void spawnTarget(double x, double y, double z) {
        Villager pig = (Villager)EntityType.VILLAGER.create(level);
        pig.setPos(x, y, z);
        pig.setNoAi(true);
        pig.setPersistenceRequired();
        level.addFreshEntity(pig);
        PIGS.add(pig);
    }

    private static void shoot(String gun, String bullet, int lane, int pellets, String what) {
        int y = level.getHeight(Types.WORLD_SURFACE, 0, 0);
        shooter.setPos(0.5, (double)y, (double)lane + 0.5);
        shooter.setYRot(-90.0F);
        shooter.setYHeadRot(-90.0F);
        shooter.setXRot(0.0F);
        Modifier damage = new Modifier("impact_damage", List.of(), List.of(new Accumulator(AccumulatorOp.BASE_ADD, 4.0F, List.of())), "");
        List<ModifierSource> sources = List.of(ModifierSource.of("selftest", List.of(damage)));
        LOGGER.info("SELFTEST fire: {}", what);
        GunContent.bullet(bullet).ifPresentOrElse(def -> GunBallistics.fire(shooter, def, sources, gun), () -> LOGGER.error("SELFTEST no bullet {}", bullet));
    }

    private static void armourTest() {
        int y = level.getHeight(Types.WORLD_SURFACE, 0, 0);
        String[] gears = new String[]{"none", "leather", "iron", "diamond", "netherite", "iron-no-chest", "iron@0.9", "iron@0.25", "iron@0.05"};
        String[][] guns = new String[][]{
            {"mat49", "pistol_bullet", "1"},
            {"wf54", "rifle_bullet", "1"},
            {"wz35", "heavy_rifle_bullet", "1"},
            {"caws", "buckshot_shell", "8"},
            {"thompson", "pistol_bullet", "1"},
            {"gyrojet", "gyrojet_basic", "1"}
        };
        if (tick == 20) {
            ((BooleanValue)level.getGameRules().getRule(GameRules.RULE_DAYLIGHT)).set(false, level.getServer());
            int lane = 0;

            for (String gear : gears) {
                for (String[] gun : guns) {
                    Villager v = (Villager)EntityType.VILLAGER.create(level);
                    String base = gear.contains("@") ? gear.substring(0, gear.indexOf(64)) : gear;
                    double h = gear.contains("@") ? Double.parseDouble(gear.substring(gear.indexOf(64) + 1)) : 0.55;
                    v.setPos(10.5, (double)y + 1.62 - h * 1.95, (double)(lane * 2) + 0.5);
                    v.setNoAi(true);
                    v.setNoGravity(true);
                    v.setPersistenceRequired();
                    ItemStack[] worn = wear(v, base);
                    level.addFreshEntity(v);
                    CASES.add(new BallisticsSelfTest.ArmourCase(v, gear, gun[0], v.getHealth(), worn, new int[4]));
                    lane++;
                }
            }
        }

        if (tick == 40) {
            int lane = 0;

            for (BallisticsSelfTest.ArmourCase c : CASES) {
                String[] gun = null;

                for (String[] g : guns) {
                    if (g[0].equals(c.gun())) {
                        gun = g;
                    }
                }

                shoot(c.gun(), gun[1], lane * 2, Integer.parseInt(gun[2]), "armour: " + c.gear() + " vs " + c.gun());
                lane++;
            }
        }

        if (tick == 100) {
            for (BallisticsSelfTest.ArmourCase c : CASES) {
                StringBuilder dur = new StringBuilder();

                for (int i = 0; i < c.worn().length; i++) {
                    if (c.worn()[i] != null && !c.worn()[i].isEmpty()) {
                        dur.append(c.worn()[i].getDamageValue()).append('/').append(c.worn()[i].getMaxDamage()).append(' ');
                    }
                }

                LOGGER.info(
                    "SELFTEST armour result gear={} gun={} health lost={} wear={}",
                    new Object[]{c.gear(), c.gun(), String.format("%.2f", c.health() - c.target().getHealth()), dur.toString().trim()}
                );
            }

            LOGGER.info("SELFTEST done");
            shooter.getServer().halt(false);
        }
    }

    private static ItemStack[] wear(Villager v, String gear) {
        Item[] set = switch (gear) {
            case "leather" -> new Item[]{Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS};
            case "iron", "iron-no-chest" -> new Item[]{Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS};
            case "diamond" -> new Item[]{Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS};
            case "netherite" -> new Item[]{Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS};
            default -> null;
        };
        ItemStack[] worn = new ItemStack[4];
        if (set == null) {
            return worn;
        } else {
            EquipmentSlot[] slots = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

            for (int i = 0; i < 4; i++) {
                if (!gear.equals("iron-no-chest") || i != 1) {
                    worn[i] = new ItemStack(set[i]);
                    v.setItemSlot(slots[i], worn[i]);
                }
            }

            return worn;
        }
    }

    private static void bench() {
        BulletFlight.trace = false;
        String gun = System.getProperty("lw.selftest.bench.gun", "wf54");
        int n = Integer.getInteger("lw.selftest.bench.n", 20);

        String[] spec = switch (gun) {
            case "caws" -> new String[]{"buckshot_shell"};
            case "mat49", "thompson" -> new String[]{"pistol_bullet"};
            default -> new String[]{"rifle_bullet"};
        };
        int duration = Integer.getInteger("lw.selftest.bench.ticks", 100);
        if (Boolean.getBoolean("lw.selftest.bench.wait") && shooter.getServer().getPlayerList().getPlayerCount() == 0) {
            tick = 0;
        } else {
            if (tick > 40 && tick <= 40 + duration) {
                int y = level.getHeight(Types.WORLD_SURFACE, 0, 0);
                shooter.setPos(0.5, (double)y, 0.5);
                shooter.setYRot(-90.0F);
                shooter.setYHeadRot(-90.0F);
                shooter.setXRot(0.0F);
                Modifier damage = new Modifier("impact_damage", List.of(), List.of(new Accumulator(AccumulatorOp.BASE_ADD, 4.0F, List.of())), "");
                List<ModifierSource> sources = List.of(ModifierSource.of("selftest", List.of(damage)));

                for (int i = 0; i < n; i++) {
                    GunContent.bullet(spec[0]).ifPresent(def -> GunBallistics.fire(shooter, def, sources, gun));
                }
            }

            if (tick == 40 + duration + 260) {
                LOGGER.info("SELFTEST bench done");
                shooter.getServer().halt(false);
            }
        }
    }

    private static record ArmourCase(Villager target, String gear, String gun, float health, ItemStack[] worn, int[] damage) {
    }
}
