package net.pttheta.loveandwar.gun.client;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.pttheta.loveandwar.gun.runtime.GunItem;

@EventBusSubscriber(
    modid = "createloveandwar",
    value = {Dist.CLIENT}
)
public final class GunControlsTooltip {
    private GunControlsTooltip() {
    }

    @SubscribeEvent
    static void onTooltip(ItemTooltipEvent event) {
        if (event.getItemStack().getItem() instanceof GunItem) {
            List<Component> lines = event.getToolTip();
            if (!Screen.hasShiftDown()) {
                lines.add(Component.translatable("tooltip.createloveandwar.gun.hold_shift").withStyle(ChatFormatting.DARK_GRAY));
            } else {
                Minecraft mc = Minecraft.getInstance();
                lines.add(Component.translatable("tooltip.createloveandwar.gun.controls").withStyle(ChatFormatting.GRAY));
                lines.add(line(mc.options.keyAttack, "tooltip.createloveandwar.gun.fire"));
                lines.add(line(mc.options.keyUse, "tooltip.createloveandwar.gun.aim"));
                lines.add(line(GunKeyMappings.RELOAD1, "tooltip.createloveandwar.gun.reload"));
                lines.add(line(GunKeyMappings.SPECIAL_KEY_2, "tooltip.createloveandwar.gun.special2"));
                lines.add(line(GunKeyMappings.SPECIAL_KEY_1, "tooltip.createloveandwar.gun.special1"));
            }
        }
    }

    private static Component line(KeyMapping key, String action) {
        return Component.literal(" ")
            .append(key.getTranslatedKeyMessage().copy().withStyle(ChatFormatting.YELLOW))
            .append(Component.literal(": ").withStyle(ChatFormatting.DARK_GRAY))
            .append(Component.translatable(action).withStyle(ChatFormatting.GRAY));
    }
}
