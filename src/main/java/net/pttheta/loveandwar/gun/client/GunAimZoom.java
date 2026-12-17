package net.pttheta.loveandwar.gun.client;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent.ComputeFov;
import net.pttheta.loveandwar.Config;
import net.pttheta.loveandwar.gun.content.ActionGroup;
import net.pttheta.loveandwar.gun.content.AttachmentDef;
import net.pttheta.loveandwar.gun.content.GunDef;
import net.pttheta.loveandwar.gun.content.stat.ModifierSource;
import net.pttheta.loveandwar.gun.content.stat.StatResolver;
import net.pttheta.loveandwar.gun.runtime.GunActionState;
import net.pttheta.loveandwar.gun.runtime.GunAttachments;
import net.pttheta.loveandwar.gun.runtime.GunItem;
import net.pttheta.loveandwar.gun.runtime.GunLookup;
import net.pttheta.loveandwar.gun.runtime.StatSources;
import net.pttheta.loveandwar.item.ModDataComponents;
import org.slf4j.LoggerFactory;

@EventBusSubscriber(
    modid = "createloveandwar",
    value = {Dist.CLIENT}
)
public final class GunAimZoom {
    private static float lastFactor = 1.0F;
    private static Item lastGunItem = null;

    private GunAimZoom() {
    }

    @SubscribeEvent
    public static void onComputeFov(ComputeFov event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            ItemStack stack = mc.player.getMainHandItem();
            if (stack.getItem() instanceof GunItem) {
                if (stack.getItem() != lastGunItem) {
                    lastGunItem = stack.getItem();
                    lastFactor = 1.0F;
                }
                Optional<GunDef> defOpt = GunLookup.gunDef(stack);
                if (defOpt.isPresent()) {
                    GunActionState state = stack.getOrDefault(ModDataComponents.GUN_ACTION_STATE, GunActionState.IDLE);
                    if (!state.activeToggles().isEmpty() || AdsBlendState.predictedAimKey() != null || AdsBlendState.blend() > 0.0F) {
                        GunDef def = defOpt.get();
                        GunAttachments attachments = stack.getOrDefault(ModDataComponents.GUN_ATTACHMENTS, GunAttachments.EMPTY);
                        float factor = resolveZoomFactor(def, attachments, state);
                        if (factor > 1.0F) {
                            lastFactor = factor;
                        } else {
                            factor = lastFactor;
                        }

                        float blend = AdsBlendState.blend();
                        float strength = Config.ADS_ZOOM == null ? 1.0F : Config.ADS_ZOOM.get().floatValue();
                        float eased = 1.0F + (factor - 1.0F) * blend * strength;
                        if (eased > 1.0F) {
                            double before = event.getFOV();
                            event.setFOV(before / (double) eased);
                            if (Config.GUN_DIAGNOSTICS != null
                                && Config.GUN_DIAGNOSTICS.get()
                                && blend > 0.99F
                                && mc.player.tickCount % 20 == 0) {
                                LoggerFactory.getLogger("createloveandwar/zoom")
                                    .info(
                                        "ZOOM factor={} strength={} eased={} fov {} -> {}",
                                        factor,
                                        strength,
                                        String.format("%.3f", eased),
                                        String.format("%.1f", before),
                                        String.format("%.1f", before / (double) eased)
                                    );
                            }
                        }
                    }
                }
            } else {
                lastGunItem = null;
                lastFactor = 1.0F;
            }
        }
    }

    private static float resolveZoomFactor(GunDef def, GunAttachments attachments, GunActionState state) {
        float best = 1.0F;
        Set<String> toggles = new LinkedHashSet<>(state.activeToggles());
        String predicted = AdsBlendState.predictedAimKey();
        if (predicted != null) {
            toggles.add(predicted);
        }

        for (String toggleKey : toggles) {
            Optional<ActionGroup> groupOpt = findActionGroup(def, attachments, toggleKey);
            if (groupOpt.isPresent()) {
                ActionGroup group = groupOpt.get();
                boolean isAimGroup = group.actions().stream().anyMatch(a -> "AimDownSights".equals(a.actionType()) || "Scope".equals(a.actionType()));
                if (isAimGroup) {
                    List<ModifierSource> sources = List.of(ModifierSource.of("aim_group", group.modifiers()));
                    float factor = StatResolver.resolve("fov_factor", 0.0F, sources);
                    if (factor <= 0.0F) {
                        List<ModifierSource> fullSources = StatSources.forFiring(def, group, attachments);
                        factor = StatResolver.resolve("fov_factor", 0.0F, fullSources);
                    }
                    if (factor > 1.0F) {
                        best = Math.max(best, factor);
                    }
                }
            }
        }

        return best;
    }

    public static Optional<ActionGroup> findActionGroup(GunDef def, GunAttachments attachments, String key) {
        for (ItemStack sightStack : attachments.scope()) {
            Optional<AttachmentDef> attDef = GunLookup.attachmentDef(sightStack);
            if (attDef.isPresent()) {
                Optional<ActionGroup> override = attDef.get().actionOverrides().stream().filter(g -> g.key().equals(key)).findFirst();
                if (override.isPresent()) {
                    return override;
                }
            }
        }
        for (ItemStack attachmentStack : attachments.all()) {
            Optional<AttachmentDef> attDef = GunLookup.attachmentDef(attachmentStack);
            if (attDef.isPresent()) {
                Optional<ActionGroup> override = attDef.get().actionOverrides().stream().filter(g -> g.key().equals(key)).findFirst();
                if (override.isPresent()) {
                    return override;
                }
            }
        }
        return def.actionGroups().stream().filter(g -> g.key().equals(key)).findFirst();
    }
}
