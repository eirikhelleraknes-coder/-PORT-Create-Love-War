package net.pttheta.loveandwar.gun.client;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent.Pre;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.pttheta.loveandwar.gun.content.ActionDef;
import net.pttheta.loveandwar.gun.content.ActionGroup;
import net.pttheta.loveandwar.gun.content.GunDef;
import net.pttheta.loveandwar.gun.runtime.GunActionState;
import net.pttheta.loveandwar.gun.runtime.GunAttachments;
import net.pttheta.loveandwar.gun.runtime.GunItem;
import net.pttheta.loveandwar.gun.runtime.GunLookup;
import net.pttheta.loveandwar.item.ModDataComponents;

@EventBusSubscriber(
    modid = "createloveandwar",
    value = {Dist.CLIENT}
)
public final class GunScopeOverlay {
    private static final int WIDTH_PER_HEIGHT = 4;

    private GunScopeOverlay() {
    }

    @SubscribeEvent
    static void onRenderHand(RenderHandEvent event) {
        if (activeScopeOverlay() != null && AdsBlendState.blend() > 0.8F) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(
        receiveCanceled = true
    )
    static void onRenderCrosshair(Pre event) {
        if (event.getName().equals(VanillaGuiLayers.CROSSHAIR)) {
            ResourceLocation overlay = activeScopeOverlay();
            if (overlay != null) {
                float blend = AdsBlendState.blend();
                if (blend > 0.01F) {
                    GuiGraphics graphics = event.getGuiGraphics();
                    int screenWidth = graphics.guiWidth();
                    int screenHeight = graphics.guiHeight();
                    int overlayWidth = WIDTH_PER_HEIGHT * screenHeight;
                    int x = screenWidth / 2 - overlayWidth / 2;
                    RenderSystem.enableBlend();
                    RenderSystem.defaultBlendFunc();
                    if (x > 0) {
                        int alpha = Math.min(255, Math.max(0, Math.round(blend * 255.0F))) << 24;
                        graphics.fill(0, 0, x, screenHeight, alpha);
                        graphics.fill(x + overlayWidth, 0, screenWidth, screenHeight, alpha);
                    }
                    graphics.setColor(1.0F, 1.0F, 1.0F, blend);
                    graphics.blit(overlay, x, 0, overlayWidth, screenHeight, 0.0F, 0.0F, 1, 1, 1, 1);
                    graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
                    RenderSystem.disableBlend();
                    event.setCanceled(true);
                }
            }
        }
    }

    public static ResourceLocation activeScopeOverlay() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.options.getCameraType() == CameraType.FIRST_PERSON) {
            ItemStack stack = mc.player.getMainHandItem();
            if (!(stack.getItem() instanceof GunItem)) {
                return null;
            }
            Optional<GunDef> defOpt = GunLookup.gunDef(stack);
            if (defOpt.isEmpty()) {
                return null;
            }
            GunDef def = defOpt.get();
            GunActionState state = stack.getOrDefault(ModDataComponents.GUN_ACTION_STATE, GunActionState.IDLE);
            GunAttachments attachments = stack.getOrDefault(ModDataComponents.GUN_ATTACHMENTS, GunAttachments.EMPTY);

            Set<String> toggles = new LinkedHashSet<>(state.activeToggles());
            String predicted = AdsBlendState.predictedAimKey();
            if (predicted != null) {
                toggles.add(predicted);
            }

            for (String toggle : toggles) {
                Optional<ActionGroup> groupOpt = GunAimZoom.findActionGroup(def, attachments, toggle);
                if (groupOpt.isPresent()) {
                    for (ActionDef action : groupOpt.get().actions()) {
                        if ("Scope".equals(action.actionType()) && !action.scopeOverlay().isEmpty()) {
                            ResourceLocation texture = resolveOverlay(action.scopeOverlay());
                            if (texture != null && mc.getResourceManager().getResource(texture).isPresent()) {
                                return texture;
                            }
                        }
                    }
                }
            }
        }
        return null;
    }

    static ResourceLocation resolveOverlay(String declared) {
        if (!declared.contains(":")) {
            return ResourceLocation.fromNamespaceAndPath("flansmod", "textures/gui/" + declared + ".png");
        } else {
            String namespace = declared.substring(0, declared.indexOf(':'));
            String path = declared.substring(declared.indexOf(':') + 1);
            String full = path.contains("textures/gui/") ? path : (path.contains("gui/") ? "textures/" + path : "textures/gui/" + path);
            return ResourceLocation.tryBuild(namespace, full + ".png");
        }
    }
}
