package net.pttheta.loveandwar.blocks;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.pttheta.loveandwar.LoveAndWarMod;
import net.pttheta.loveandwar.blocks.petrochem.DistillationColumnCTBehavior;

@EventBusSubscriber(modid = LoveAndWarMod.MOD_ID, value = Dist.CLIENT)
public final class LAWClientInit {
    static {
        LAWPartialModels.init();
        DistillationColumnCTBehavior.init();
    }

    private LAWClientInit() {
    }

    @SubscribeEvent
    public static void onRegisterAdditionalModels(ModelEvent.RegisterAdditional event) {
        LAWPartialModels.init();
        DistillationColumnCTBehavior.init();
    }
}
