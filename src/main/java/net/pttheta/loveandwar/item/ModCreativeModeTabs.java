package net.pttheta.loveandwar.item;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.CreativeModeTab.Row;
import net.minecraft.world.item.CreativeModeTab.TabVisibility;
import net.minecraft.world.level.ItemLike;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.pttheta.loveandwar.blocks.LAWBlocks;
import net.pttheta.loveandwar.blocks.ModBlocks;

public class ModCreativeModeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, "createloveandwar");
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> LOVE_AND_WAR_TAB = CREATIVE_MODE_TABS.register(
        "love_and_war_tab",
        () -> CreativeModeTab.builder(Row.TOP, 0)
                .icon(() -> new ItemStack((ItemLike)ModItems.RIFLE_BULLET.get()))
                .title(Component.translatable("creativetab.loveandwartab"))
                .displayItems((parameters, output) -> {
                    output.accept((ItemLike)ModItems.SULPHUR.get());
                    output.accept((ItemLike)ModItems.RAW_SULPHUR.get());
                    output.accept((ItemLike)ModBlocks.SULPHUR_BLOCK.get());
                    output.accept((ItemLike)ModBlocks.RAW_SULPHUR_BLOCK.get());
                    output.accept((ItemLike)ModBlocks.SULPHUR_ORE.get());
                    output.accept((ItemLike)ModBlocks.DEEPSLATE_SULPHUR_ORE.get());
                    output.accept((ItemLike)ModBlocks.NETHER_SULPHUR_ORE.get());
                    output.accept((ItemLike)ModItems.CIGARETTE.get());
                    output.accept((ItemLike)ModItems.NETHERITE_SHEET.get());
                    output.accept((ItemLike)ModItems.CUT_NETHERITE_SHEET.get());
                    output.accept((ItemLike)ModItems.STEEL_INGOT.get());
                    output.accept((ItemLike)ModItems.STEEL_NUGGET.get());
                    output.accept((ItemLike)ModItems.STEEL_SHEET.get());
                    output.accept((ItemLike)ModItems.BRASS_MIX.get());
                    output.accept((ItemLike)ModItems.TUNGSTEN.get());
                    output.accept((ItemLike)ModItems.TUNGSTEN_NUGGET.get());
                    output.accept((ItemLike)ModItems.TUNGSTEN_SHEET.get());
                    output.accept((ItemLike)ModItems.RAW_TUNGSTEN.get());
                    output.accept((ItemLike)ModItems.CRUSHED_TUNGSTEN.get());
                    output.accept((ItemLike)ModItems.TUNGSTEN_SWORD.get());
                    output.accept((ItemLike)ModItems.TUNGSTEN_PICKAXE.get());
                    output.accept((ItemLike)ModItems.TUNGSTEN_AXE.get());
                    output.accept((ItemLike)ModItems.TUNGSTEN_SHOVEL.get());
                    output.accept((ItemLike)ModItems.TUNGSTEN_HOE.get());
                    output.accept((ItemLike)ModItems.TUNGSTEN_HELMET.get());
                    output.accept((ItemLike)ModItems.TUNGSTEN_CHESTPLATE.get());
                    output.accept((ItemLike)ModItems.TUNGSTEN_LEGGINGS.get());
                    output.accept((ItemLike)ModItems.TUNGSTEN_BOOTS.get());
                    output.accept((ItemLike)ModBlocks.TUNGSTEN_BLOCK.get());
                    output.accept((ItemLike)ModBlocks.RAW_TUNGSTEN_BLOCK.get());
                    output.accept((ItemLike)ModBlocks.DEEPSLATE_TUNGSTEN_ORE.get());
                    output.accept((ItemLike)ModBlocks.TUNGSTEN_STAIRS.get());
                    output.accept((ItemLike)ModBlocks.TUNGSTEN_SLAB.get());
                    output.accept((ItemLike)ModBlocks.TUNGSTEN_BUTTON.get());
                    output.accept((ItemLike)ModBlocks.TUNGSTEN_PRESSURE_PLATE.get());
                    output.accept((ItemLike)ModBlocks.TUNGSTEN_FENCE.get());
                    output.accept((ItemLike)ModBlocks.TUNGSTEN_GATE.get());
                    output.accept((ItemLike)ModBlocks.TUNGSTEN_WALL.get());
                    output.accept((ItemLike)ModBlocks.TUNGSTEN_DOOR.get());
                    output.accept((ItemLike)ModBlocks.TUNGSTEN_TRAPDOOR.get());
                    output.accept((ItemLike)ModItems.ROBOT_DOG_SPAWN_EGG.get());
                    output.accept((ItemLike)ModItems.TURRET_UPGRADE.get());
                    output.accept((ItemLike)ModItems.ARMOR_UPGRADE.get());
                    output.accept((ItemLike)ModItems.SCANNER_UPGRADE.get());
                    output.accept((ItemLike)ModItems.ROBOT_DOG_VALKYRIE_SKIN.get());
                    output.accept((ItemLike)ModItems.ROBOT_DOG_BUBBLEGUM_SKIN.get());
                    output.accept((ItemLike)ModItems.ROBOT_DOG_RACING_SKIN.get());
                    output.accept((ItemLike)ModItems.BITUMEN_BUCKET.get());
                    output.accept((ItemLike)ModBlocks.BITUMEN_BLOCK.get());
                    output.accept((ItemLike)ModBlocks.SMOOTH_ASPHALT.get());
                    output.accept((ItemLike)ModBlocks.SMOOTH_ASPHALT_SLAB.get());
                    output.accept((ItemLike)ModBlocks.BLACK_PLASTIC.get());
                    output.accept((ItemLike)ModBlocks.BLUE_PLASTIC.get());
                    output.accept((ItemLike)ModBlocks.BROWN_PLASTIC.get());
                    output.accept((ItemLike)ModBlocks.CYAN_PLASTIC.get());
                    output.accept((ItemLike)ModBlocks.GRAY_PLASTIC.get());
                    output.accept((ItemLike)ModBlocks.GREEN_PLASTIC.get());
                    output.accept((ItemLike)ModBlocks.LIGHT_BLUE_PLASTIC.get());
                    output.accept((ItemLike)ModBlocks.LIGHT_GRAY_PLASTIC.get());
                    output.accept((ItemLike)ModBlocks.LIME_PLASTIC.get());
                    output.accept((ItemLike)ModBlocks.MAGENTA_PLASTIC.get());
                    output.accept((ItemLike)ModBlocks.ORANGE_PLASTIC.get());
                    output.accept((ItemLike)ModBlocks.PINK_PLASTIC.get());
                    output.accept((ItemLike)ModBlocks.PURPLE_PLASTIC.get());
                    output.accept((ItemLike)ModBlocks.RED_PLASTIC.get());
                    output.accept((ItemLike)ModBlocks.WHITE_PLASTIC.get());
                    output.accept((ItemLike)ModBlocks.YELLOW_PLASTIC.get());
                    output.accept((ItemLike)ModBlocks.OIL_SAND.get());
                    output.accept((ItemLike)ModItems.TAR_CLUMP.get());
                    output.accept((ItemLike)ModItems.CRUDE_OIL_BUCKET.get());
                    output.accept((ItemLike)ModItems.DIESEL_BUCKET.get());
                    output.accept((ItemLike)ModItems.KEROSENE_BUCKET.get());
                    output.accept((ItemLike)ModItems.ETHYLENE_BUCKET.get());
                    output.accept((ItemLike)ModItems.POLYMER_BUCKET.get());
                    output.accept((ItemLike)ModItems.DURAPLAS_BUCKET.get());
                    output.accept((ItemLike)ModItems.SLIME_RESIN.get());
                    output.accept((ItemLike)ModItems.SLIME_RESIN_SHEET.get());
                    output.accept((ItemLike)ModItems.CATALYST.get());
                    output.accept((ItemLike)ModItems.GLASS_LENS.get());
                    output.accept((ItemLike)ModItems.OPTICAL_SCOPE.get());
                    output.accept((ItemLike)ModItems.LAUNCHER_BARREL.get());
                    output.accept((ItemLike)ModItems.POLYMER_INGOT.get());
                    output.accept((ItemLike)ModItems.POLYMER_SHEET.get());
                    output.accept((ItemLike)ModItems.DURAPLAS_INGOT.get());
                    output.accept((ItemLike)ModItems.DURAPLAS_SHEET.get());
                    output.accept((ItemLike)ModBlocks.SLIME_RESIN_BLOCK.get());
                    output.accept((ItemLike)ModBlocks.POLYMER_BLOCK_SOLID.get());
                    output.accept((ItemLike)ModBlocks.DURAPLAS_BLOCK_SOLID.get());
                    output.accept((ItemLike)ModItems.FUEL_PELLET.get());
                    output.accept((ItemLike)ModItems.PROPELLANT.get());
                    output.accept((ItemLike)ModItems.PROPELLANT_SHEET.get());
                    output.accept((ItemLike)ModItems.SEEKER_UNIT.get());
                    output.accept((ItemLike)ModItems.THERMOSTAT.get());
                    output.accept((ItemLike)ModItems.COPPER_CUP.get());
                    output.accept((ItemLike)ModItems.GYROJET_CASE.get());
                    output.accept((ItemLike)ModItems.BRASS_CUP.get());
                    output.accept((ItemLike)ModItems.WIDE_BRASS_CUP.get());
                    output.accept((ItemLike)ModItems.PISTOL_CASING.get());
                    output.accept((ItemLike)ModItems.RIFLE_CASING.get());
                    output.accept((ItemLike)ModItems.GRENADE_CASING.get());
                    output.accept((ItemLike)ModItems.ARTILLERY_CASING.get());
                    output.accept((ItemLike)ModItems.SHOTGUN_CASING.get());
                    output.accept((ItemLike)ModItems.FILLED_PISTOL_CASING.get());
                    output.accept((ItemLike)ModItems.FILLED_RIFLE_CASING.get());
                    output.accept((ItemLike)ModItems.FILLED_GRENADE_CASING.get());
                    output.accept((ItemLike)ModItems.FILLED_ARTILLERY_CASING.get());
                    output.accept((ItemLike)ModItems.FILLED_SHOTGUN_CASING.get());
                    output.accept((ItemLike)ModItems.PROPELLANT_MOULDED.get());
                    output.accept((ItemLike)ModItems.STEEL_CUP.get());
                    output.accept((ItemLike)ModItems.HEAVY_RIFLE_CASING.get());
                    output.accept((ItemLike)ModItems.FILLED_HEAVY_RIFLE_CASING.get());
                    output.accept((ItemLike)ModItems.BALL_BEARINGS.get());
                    output.accept((ItemLike)ModItems.FLECHETTES.get());
                    output.accept((ItemLike)ModItems.BUCKSHOT_SHELL.get());
                    output.accept((ItemLike)ModItems.SLUG_SHELL.get());
                    output.accept((ItemLike)ModItems.EXPLOSIVE_SHELL.get());
                    output.accept((ItemLike)ModItems.FLECHETTE_SHELL.get());
                    output.accept((ItemLike)ModItems.ARTILLERY_SHELL.get());
                    output.accept((ItemLike)ModItems.ARTILLERY_SHELL_AP.get());
                    output.accept((ItemLike)ModItems.ARTILLERY_SHELL_HE.get());
                    output.accept((ItemLike)ModItems.PISTOL_BULLET.get());
                    output.accept((ItemLike)ModItems.PISTOL_BULLET_SOFT.get());
                    output.accept((ItemLike)ModItems.PISTOL_BULLET_AP.get());
                    output.accept((ItemLike)ModItems.RIFLE_BULLET.get());
                    output.accept((ItemLike)ModItems.RIFLE_BULLET_SOFT.get());
                    output.accept((ItemLike)ModItems.RIFLE_BULLET_AP.get());
                    output.accept((ItemLike)ModItems.CASELESS_BULLET.get());
                    output.accept((ItemLike)ModItems.CASELESS_BULLET_SOFT.get());
                    output.accept((ItemLike)ModItems.CASELESS_BULLET_AP.get());
                    output.accept((ItemLike)ModItems.HEAVY_RIFLE_BULLET.get());
                    output.accept((ItemLike)ModItems.GYROJET_BASIC.get());
                    output.accept((ItemLike)ModItems.GYROJET_SEEKER.get());
                    output.accept((ItemLike)ModItems.GYROJET_SEEKER_TOP.get());
                    output.accept((ItemLike)ModItems.GYROJET_PEN.get());
                    output.accept((ItemLike)ModItems.GYROJET_HE.get());
                    output.accept((ItemLike)ModItems.GRENADE.get());
                    output.accept((ItemLike)ModItems.GRENADE_ROUND.get());
                    output.accept((ItemLike)ModItems.GRENADE_ROUND_BUCKSHOT.get());
                    output.accept((ItemLike)ModItems.BLACK_POWDER_CARTRIDGE.get());
                    output.accept((ItemLike)ModItems.TEMPLATE_UPPER_RECEIVER.get());
                    output.accept((ItemLike)ModItems.TEMPLATE_LOWER_RECEIVER.get());
                    output.accept((ItemLike)ModItems.TEMPLATE_STOCK.get());
                    output.accept((ItemLike)ModItems.TEMPLATE_BARREL.get());
                    output.accept((ItemLike)ModItems.TEMPLATE_GRIP.get());
                    output.accept((ItemLike)ModItems.TEMPLATE_HANDGUARD.get());
                    output.accept((ItemLike)ModItems.TEMPLATE_REVOLVER_ACTION.get());
                    output.accept((ItemLike)ModItems.TEMPLATE_BOLT_ACTION.get());
                    output.accept((ItemLike)ModItems.TEMPLATE_PROPELLANT_BLOCK.get());
                    output.accept((ItemLike)ModItems.UPPER_RECEIVER_IRON.get());
                    output.accept((ItemLike)ModItems.LOWER_RECEIVER_IRON.get());
                    output.accept((ItemLike)ModItems.STOCK_IRON.get());
                    output.accept((ItemLike)ModItems.BARREL_IRON.get());
                    output.accept((ItemLike)ModItems.GRIP_IRON.get());
                    output.accept((ItemLike)ModItems.HANDGUARD_IRON.get());
                    output.accept((ItemLike)ModItems.BOLT_ACTION_IRON.get());
                    output.accept((ItemLike)ModItems.REVOLVER_ACTION_IRON.get());
                    output.accept((ItemLike)ModItems.INCOMPLETE_IRON_RECEIVER.get());
                    output.accept((ItemLike)ModItems.UPPER_RECEIVER_BRASS.get());
                    output.accept((ItemLike)ModItems.LOWER_RECEIVER_BRASS.get());
                    output.accept((ItemLike)ModItems.STOCK_BRASS.get());
                    output.accept((ItemLike)ModItems.BARREL_BRASS.get());
                    output.accept((ItemLike)ModItems.GRIP_BRASS.get());
                    output.accept((ItemLike)ModItems.HANDGUARD_BRASS.get());
                    output.accept((ItemLike)ModItems.BOLT_ACTION_BRASS.get());
                    output.accept((ItemLike)ModItems.REVOLVER_ACTION_BRASS.get());
                    output.accept((ItemLike)ModItems.INCOMPLETE_BRASS_RECEIVER.get());
                    output.accept((ItemLike)ModItems.UPPER_RECEIVER_TUNGSTEN.get());
                    output.accept((ItemLike)ModItems.LOWER_RECEIVER_TUNGSTEN.get());
                    output.accept((ItemLike)ModItems.STOCK_TUNGSTEN.get());
                    output.accept((ItemLike)ModItems.BARREL_TUNGSTEN.get());
                    output.accept((ItemLike)ModItems.GRIP_TUNGSTEN.get());
                    output.accept((ItemLike)ModItems.HANDGUARD_TUNGSTEN.get());
                    output.accept((ItemLike)ModItems.BOLT_ACTION_TUNGSTEN.get());
                    output.accept((ItemLike)ModItems.REVOLVER_ACTION_TUNGSTEN.get());
                    output.accept((ItemLike)ModItems.INCOMPLETE_TUNGSTEN_RECEIVER.get());
                    output.accept((ItemLike)ModItems.UPPER_RECEIVER_STEEL.get());
                    output.accept((ItemLike)ModItems.LOWER_RECEIVER_STEEL.get());
                    output.accept((ItemLike)ModItems.STOCK_STEEL.get());
                    output.accept((ItemLike)ModItems.BARREL_STEEL.get());
                    output.accept((ItemLike)ModItems.GRIP_STEEL.get());
                    output.accept((ItemLike)ModItems.HANDGUARD_STEEL.get());
                    output.accept((ItemLike)ModItems.BOLT_ACTION_STEEL.get());
                    output.accept((ItemLike)ModItems.REVOLVER_ACTION_STEEL.get());
                    output.accept((ItemLike)ModItems.INCOMPLETE_STEEL_RECEIVER.get());
                    output.accept((ItemLike)ModItems.UPPER_RECEIVER_STURDY.get());
                    output.accept((ItemLike)ModItems.LOWER_RECEIVER_STURDY.get());
                    output.accept((ItemLike)ModItems.STOCK_STURDY.get());
                    output.accept((ItemLike)ModItems.BARREL_STURDY.get());
                    output.accept((ItemLike)ModItems.GRIP_STURDY.get());
                    output.accept((ItemLike)ModItems.HANDGUARD_STURDY.get());
                    output.accept((ItemLike)ModItems.BOLT_ACTION_STURDY.get());
                    output.accept((ItemLike)ModItems.REVOLVER_ACTION_STURDY.get());
                    output.accept((ItemLike)ModItems.INCOMPLETE_STURDY_RECEIVER.get());
                    output.accept((ItemLike)ModItems.UPPER_RECEIVER_NETHERITE.get());
                    output.accept((ItemLike)ModItems.LOWER_RECEIVER_NETHERITE.get());
                    output.accept((ItemLike)ModItems.STOCK_NETHERITE.get());
                    output.accept((ItemLike)ModItems.BARREL_NETHERITE.get());
                    output.accept((ItemLike)ModItems.GRIP_NETHERITE.get());
                    output.accept((ItemLike)ModItems.HANDGUARD_NETHERITE.get());
                    output.accept((ItemLike)ModItems.BOLT_ACTION_NETHERITE.get());
                    output.accept((ItemLike)ModItems.REVOLVER_ACTION_NETHERITE.get());
                    output.accept((ItemLike)ModItems.INCOMPLETE_NETHERITE_RECEIVER.get());
                    output.accept((ItemLike)ModItems.UPPER_RECEIVER_RESIN.get());
                    output.accept((ItemLike)ModItems.LOWER_RECEIVER_RESIN.get());
                    output.accept((ItemLike)ModItems.STOCK_RESIN.get());
                    output.accept((ItemLike)ModItems.BARREL_RESIN.get());
                    output.accept((ItemLike)ModItems.GRIP_RESIN.get());
                    output.accept((ItemLike)ModItems.HANDGUARD_RESIN.get());
                    output.accept((ItemLike)ModItems.BOLT_ACTION_RESIN.get());
                    output.accept((ItemLike)ModItems.REVOLVER_ACTION_RESIN.get());
                    output.accept((ItemLike)ModItems.INCOMPLETE_RESIN_RECEIVER.get());
                    output.accept((ItemLike)ModItems.UPPER_RECEIVER_POLYMER.get());
                    output.accept((ItemLike)ModItems.LOWER_RECEIVER_POLYMER.get());
                    output.accept((ItemLike)ModItems.STOCK_POLYMER.get());
                    output.accept((ItemLike)ModItems.BARREL_POLYMER.get());
                    output.accept((ItemLike)ModItems.GRIP_POLYMER.get());
                    output.accept((ItemLike)ModItems.HANDGUARD_POLYMER.get());
                    output.accept((ItemLike)ModItems.BOLT_ACTION_POLYMER.get());
                    output.accept((ItemLike)ModItems.REVOLVER_ACTION_POLYMER.get());
                    output.accept((ItemLike)ModItems.INCOMPLETE_POLYMER_RECEIVER.get());
                    output.accept((ItemLike)ModItems.UPPER_RECEIVER_DURAPLAS.get());
                    output.accept((ItemLike)ModItems.LOWER_RECEIVER_DURAPLAS.get());
                    output.accept((ItemLike)ModItems.STOCK_DURAPLAS.get());
                    output.accept((ItemLike)ModItems.BARREL_DURAPLAS.get());
                    output.accept((ItemLike)ModItems.GRIP_DURAPLAS.get());
                    output.accept((ItemLike)ModItems.HANDGUARD_DURAPLAS.get());
                    output.accept((ItemLike)ModItems.BOLT_ACTION_DURAPLAS.get());
                    output.accept((ItemLike)ModItems.REVOLVER_ACTION_DURAPLAS.get());
                    output.accept((ItemLike)ModItems.INCOMPLETE_DURAPLAS_RECEIVER.get());
                    output.accept((ItemLike)ModItems.STOCK_WOOD.get());
                    output.accept((ItemLike)ModItems.GRIP_WOOD.get());
                    output.accept((ItemLike)ModItems.HANDGUARD_WOOD.get());
                    output.accept((ItemLike)ModItems.REDSTONE_CIRCUIT.get());
                    output.accept((ItemLike)ModItems.PRECISION_CIRCUIT.get());
                    output.accept((ItemLike)ModItems.QUANTUM_CIRCUIT.get());
                    output.accept((ItemLike)ModItems.LEBEL.get());
                    output.accept((ItemLike)ModItems.LEBEL_SCOPE.get());
                    output.accept((ItemLike)ModItems.BERTHIER.get());
                    output.accept((ItemLike)ModItems.MODEL1887.get());
                    output.accept((ItemLike)ModItems.ALOF.get());
                    output.accept((ItemLike)ModItems.WALKER.get());
                    output.accept((ItemLike)ModItems.NAVY_CARBINE.get());
                    output.accept((ItemLike)ModItems.PERRIN.get());
                    output.accept((ItemLike)ModItems.KRAG.get());
                    output.accept((ItemLike)ModItems.KRAG_CLEAN.get());
                    output.accept((ItemLike)ModItems.RSC17.get());
                    output.accept((ItemLike)ModItems.WZ38.get());
                    output.accept((ItemLike)ModItems.MARS.get());
                    output.accept((ItemLike)ModItems.GYROJET.get());
                    output.accept((ItemLike)ModItems.GYROJET_CARBINE.get());
                    output.accept((ItemLike)ModItems.CHAUCHAT.get());
                    output.accept((ItemLike)ModItems.MONITOR.get());
                    output.accept((ItemLike)ModItems.THOMPSON.get());
                    output.accept((ItemLike)ModItems.MAT49.get());
                    output.accept((ItemLike)ModItems.MAT4954.get());
                    output.accept((ItemLike)ModItems.SJOGREN.get());
                    output.accept((ItemLike)ModItems.WF54.get());
                    output.accept((ItemLike)ModItems.EM2.get());
                    output.accept((ItemLike)ModItems.MAS62.get());
                    output.accept((ItemLike)ModItems.STG57.get());
                    output.accept((ItemLike)ModItems.G11K2.get());
                    output.accept((ItemLike)ModItems.AAI_ACR.get());
                    output.accept((ItemLike)ModItems.SA81.get());
                    output.accept((ItemLike)ModItems.CAWS.get());
                    output.accept((ItemLike)ModItems.ARM_PISTOL.get());
                    output.accept((ItemLike)ModItems.VETTERLI.get());
                    output.accept((ItemLike)ModItems.VETTERLIVITALI.get());
                    output.accept((ItemLike)ModItems.P53_ENFIELD.get());
                    output.accept((ItemLike)ModItems.P61_ENFIELD.get());
                    output.accept((ItemLike)ModItems.SNIDER_ENFIELD.get());
                    output.accept((ItemLike)ModItems.SNIDER_ENFIELD_CARBINE.get());
                    output.accept((ItemLike)ModItems.CHASSEPOT.get());
                    output.accept((ItemLike)ModItems.DREYSE.get());
                    output.accept((ItemLike)ModItems.DREYSEPISTOL.get());
                    output.accept((ItemLike)ModItems.MARTINI.get());
                    output.accept((ItemLike)ModItems.MARTINI_CARBINE.get());
                    output.accept((ItemLike)ModItems.GREENER.get());
                    output.accept((ItemLike)ModItems.MARTINI_REPEATER.get());
                    output.accept((ItemLike)ModItems.MARTINILAUNCHER.get());
                    output.accept((ItemLike)ModItems.LEE_METFORD.get());
                    output.accept((ItemLike)ModItems.PVG43.get());
                    output.accept((ItemLike)ModItems.TANKGEWEHR.get());
                    output.accept((ItemLike)ModItems.WZ35.get());
                    output.accept((ItemLike)ModItems.GEPARD_M3.get());
                    output.accept((ItemLike)ModItems.ATTACHMENT_WOOD_STOCK.get());
                    output.accept((ItemLike)ModItems.ATTACHMENT_IMPACT_STOCK.get());
                    output.accept((ItemLike)ModItems.ATTACHMENT_RED_DOT.get());
                    output.accept((ItemLike)ModItems.ATTACHMENT_TELESCOPIC_SIGHT.get());
                    output.accept((ItemLike)ModItems.ATTACHMENT_SUIT_SIGHT.get());
                    output.accept((ItemLike)ModItems.ATTACHMENT_LASER_SCOPE.get());
                    output.accept((ItemLike)ModItems.ATTACHMENT_EXTENDED_BARREL.get());
                    output.accept((ItemLike)ModItems.ATTACHMENT_SILENCER.get());
                    output.accept((ItemLike)ModItems.ATTACHMENT_TANK_BRAKE.get());
                    output.accept((ItemLike)ModItems.ATTACHMENT_WOOD_GRIP.get());
                    output.accept((ItemLike)ModItems.ATTACHMENT_POLYMER_GRIP.get());
                    output.accept((ItemLike)ModItems.AMMO_POUCH.get());
                    output.accept((ItemLike)ModItems.AMMO_POUCH_PISTOL.get());
                    output.accept((ItemLike)ModItems.AMMO_POUCH_RIFLE.get());
                    output.accept((ItemLike)ModItems.AMMO_POUCH_SHOTGUN.get());
                    output.accept((ItemLike)ModItems.WORKBENCH_ITEM_LAW.get());
                    output.accept((ItemLike)ModItems.WORKBENCH_ITEM_ADV.get());
                    output.accept((ItemLike)ModItems.WORKBENCH_ITEM_EXP.get());
                    output.accept((ItemLike)ModItems.WORKBENCH_ITEM_EM2.get());
                    output.accept((ItemLike)ModItems.WORKBENCH_ITEM_MAS62.get());
                    output.accept((ItemLike)ModItems.WORKBENCH_ITEM_STG57.get());
                    output.accept((ItemLike)ModItems.EM2_BLUEPRINT.get());
                    output.accept((ItemLike)ModItems.MAS62_BLUEPRINT.get());
                    output.accept((ItemLike)ModItems.STG57_BLUEPRINT.get());
                    output.accept((ItemLike)ModItems.MAGAZINE_UPGRADE.get());
                    output.accept((ItemLike)ModItems.FORGOTTEN_GUNSMITH_PARTS.get());
                })
                .build()
    );

    public static void register(IEventBus eventBus) {
        CREATIVE_MODE_TABS.register(eventBus);
    }

    @EventBusSubscriber(
        modid = "createloveandwar"
    )
    public static final class PressTabFix {
        private PressTabFix() {
        }

        @SubscribeEvent
        public static void onBuildContents(BuildCreativeModeTabContentsEvent event) {
            if (ModCreativeModeTabs.LOVE_AND_WAR_TAB.getKey().equals(event.getTabKey())) {
                acceptIfMissing(event, LAWBlocks.DRAWING_PRESS.asItem());
                acceptIfMissing(event, LAWBlocks.STAMPING_PRESS.asItem());
            } else if (CreativeModeTabs.INGREDIENTS.equals(event.getTabKey())) {
                acceptIfMissing(event, ModItems.SULPHUR.get());
                acceptIfMissing(event, ModItems.RAW_SULPHUR.get());
            }
        }

        private static void acceptIfMissing(BuildCreativeModeTabContentsEvent event, Item item) {
            if (item != Items.AIR) {
                boolean inParent = holds(event.getParentEntries(), item);
                boolean inSearch = holds(event.getSearchEntries(), item);
                if (!inParent || !inSearch) {
                    TabVisibility visibility = inParent
                        ? TabVisibility.SEARCH_TAB_ONLY
                        : (inSearch ? TabVisibility.PARENT_TAB_ONLY : TabVisibility.PARENT_AND_SEARCH_TABS);
                    event.accept(new ItemStack(item), visibility);
                }
            }
        }

        private static boolean holds(Iterable<ItemStack> entries, Item item) {
            for (ItemStack stack : entries) {
                if (stack.getItem() == item) {
                    return true;
                }
            }

            return false;
        }
    }
}
