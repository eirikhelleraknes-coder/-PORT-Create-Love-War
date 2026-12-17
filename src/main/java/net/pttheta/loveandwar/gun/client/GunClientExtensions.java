package net.pttheta.loveandwar.gun.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.pttheta.loveandwar.gun.runtime.GunItem;
import net.pttheta.loveandwar.item.ModItems;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@EventBusSubscriber(
    modid = "createloveandwar",
    value = {Dist.CLIENT}
)
public final class GunClientExtensions {
    private static final IClientItemExtensions GUN = new IClientItemExtensions() {
        @Override
        public ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
            return stack.getItem() instanceof GunItem ? ArmPose.BOW_AND_ARROW : ArmPose.ITEM;
        }

        @Override
        public boolean applyForgeHandTransform(
            PoseStack poseStack,
            LocalPlayer player,
            HumanoidArm arm,
            ItemStack itemInHand,
            float partialTick,
            float equipProcess,
            float swingProcess
        ) {
            if (!(itemInHand.getItem() instanceof GunItem)) {
                return false;
            }
            float blend = AdsBlendState.blend();
            if (blend <= 0.001F) {
                return false;
            }

            // Stabilize walk bobbing and camera turn lag sway toward pure inverse camera rotation when aiming down sights
            float stabilize = blend * 0.94F;
            Matrix4f current = poseStack.last().pose();
            Matrix4f target = new Matrix4f(RenderSystem.getModelViewMatrix()).invert();
            if (target.isFinite()) {
                Vector3f pos = current.getTranslation(new Vector3f()).lerp(target.getTranslation(new Vector3f()), stabilize);
                Quaternionf rot = current.getNormalizedRotation(new Quaternionf()).slerp(target.getNormalizedRotation(new Quaternionf()), stabilize);
                current.identity().translate(pos).rotate(rot);
                poseStack.last().normal().identity().rotate(rot);
            }

            int sign = arm == HumanoidArm.RIGHT ? 1 : -1;
            float dampedEquip = (1.0F - blend) * equipProcess;
            poseStack.translate((float) sign * 0.56F, -0.52F + dampedEquip * -0.6F, -0.72F);
            return true;
        }
    };

    private GunClientExtensions() {
    }

    @SubscribeEvent
    static void register(RegisterClientExtensionsEvent event) {
        for (DeferredHolder<Item, ? extends Item> holder : ModItems.ITEMS.getEntries()) {
            Item item = holder.get();
            if (item instanceof GunItem) {
                event.registerItem(GUN, item);
            }
        }
    }
}
