package net.pttheta.loveandwar.gun.client;

import java.util.List;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent.Post;
import net.neoforged.neoforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.pttheta.loveandwar.Config;
import net.pttheta.loveandwar.gun.content.ActionDef;
import net.pttheta.loveandwar.gun.content.ActionGroup;
import net.pttheta.loveandwar.gun.content.GunDef;
import net.pttheta.loveandwar.gun.content.stat.ModifierContext;
import net.pttheta.loveandwar.gun.content.stat.ModifierSource;
import net.pttheta.loveandwar.gun.content.stat.StatResolver;
import net.pttheta.loveandwar.gun.runtime.GunActionState;
import net.pttheta.loveandwar.gun.runtime.GunAttachments;
import net.pttheta.loveandwar.gun.runtime.GunItem;
import net.pttheta.loveandwar.gun.runtime.GunLookup;
import net.pttheta.loveandwar.gun.runtime.RealisticDamage;
import net.pttheta.loveandwar.gun.runtime.RecoilModel;
import net.pttheta.loveandwar.gun.runtime.StatSources;
import net.pttheta.loveandwar.item.ModDataComponents;

@EventBusSubscriber(
    modid = "createloveandwar",
    value = {Dist.CLIENT}
)
public final class CameraRecoil {
    private static final long PREDICTION_CONFIRM_NANOS = 400000000L;
    private static float pendingYaw;
    private static float pendingPitch;
    private static float stacksYaw;
    private static float stacksPitch;
    private static float stacksYawLast;
    private static float stacksPitchLast;
    private static double pendingUp;
    private static double pendingYaw2;
    private static double recoverUp;
    private static double recoverYaw;
    private static float lastPitch;
    private static float lastYaw;
    private static boolean tracking;
    private static int triggerIndex;
    private static String lastGroup = "";
    private static int lastGroupTotal;
    private static String predictedGroup = "";
    private static long predictedUntilNanos;

    private CameraRecoil() {
    }

    static void onPredicted(ItemStack stack, String groupKey) {
        if (kick(stack, groupKey)) {
            predictedGroup = groupKey;
            predictedUntilNanos = System.nanoTime() + 400000000L;
        }
    }

    @SubscribeEvent
    static void onClientTick(Post event) {
        aimStep();
        stacksYawLast = stacksYaw;
        stacksPitchLast = stacksPitch;
        float dYaw = pendingYaw * 0.5F;
        float dPitch = pendingPitch * 0.5F;
        stacksYaw = (stacksYaw + dYaw) * 0.75F;
        stacksPitch = (stacksPitch + dPitch) * 0.75F;
        pendingYaw -= dYaw;
        pendingPitch -= dPitch;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            if (!mc.options.keyAttack.isDown()) {
                triggerIndex = 0;
            }

            ItemStack stack = mc.player.getMainHandItem();
            if (!(stack.getItem() instanceof GunItem)) {
                lastGroup = "";
            } else {
                GunActionState state = (GunActionState)stack.getOrDefault(ModDataComponents.GUN_ACTION_STATE, GunActionState.IDLE);
                String group = state.activeGroup();
                boolean started = !group.isEmpty() && (!group.equals(lastGroup) || state.groupTotalTicks() != lastGroupTotal);
                lastGroup = group;
                lastGroupTotal = state.groupTotalTicks();
                if (started) {
                    if (group.equals(predictedGroup) && System.nanoTime() < predictedUntilNanos) {
                        predictedGroup = "";
                    } else {
                        kick(stack, group);
                    }
                }
            }
        }
    }

    @SubscribeEvent
    static void onCameraAngles(ComputeCameraAngles event) {
        float dt = (float)event.getPartialTick();
        float yaw = stacksYawLast + (stacksYaw - stacksYawLast) * dt;
        float pitch = stacksPitchLast + (stacksPitch - stacksPitchLast) * dt;
        if (yaw != 0.0F || pitch != 0.0F) {
            event.setYaw(event.getYaw() + yaw);
            event.setPitch(event.getPitch() - pitch);
        }
    }

    private static boolean kick(ItemStack stack, String groupKey) {
        boolean aim = Config.AIM_RECOIL != null && (Boolean)Config.AIM_RECOIL.get();
        if (aim || Config.CAMERA_RECOIL != null && (Boolean)Config.CAMERA_RECOIL.get()) {
            Optional<GunDef> def = GunLookup.gunDef(stack);
            if (def.isEmpty()) {
                return false;
            } else {
                ActionGroup group = def.get().actionGroups().stream().filter(g -> g.key().equals(groupKey)).findFirst().orElse(null);
                if (group != null && !group.actions().stream().map(ActionDef::actionType).noneMatch("Shoot"::equals)) {
                    GunAttachments attachments = (GunAttachments)stack.getOrDefault(ModDataComponents.GUN_ATTACHMENTS, GunAttachments.EMPTY);
                    List<ModifierSource> sources = StatSources.forFiring(def.get(), group, attachments);
                    float vertical = StatResolver.resolve("vertical_recoil", 0.0F, sources, ModifierContext.EMPTY);
                    float horizontal = StatResolver.resolve("horizontal_recoil", 0.0F, sources, ModifierContext.EMPTY);
                    if (aim && RecoilModel.has(GunLookup.contentKey(stack))) {
                        List<ModifierSource> bare = StatSources.forFiring(def.get(), group, GunAttachments.EMPTY);
                        float bareVertical = StatResolver.resolve("vertical_recoil", 0.0F, bare, ModifierContext.EMPTY);
                        double ratio = bareVertical > 0.0F ? (double)(vertical / bareVertical) : 1.0;
                        aimKick(GunLookup.contentKey(stack), ratio);
                        return true;
                    } else if (Config.CAMERA_RECOIL != null && (Boolean)Config.CAMERA_RECOIL.get()) {
                        if (vertical > 0.0F) {
                            float scale = RealisticDamage.recoil(GunLookup.contentKey(stack), vertical) / vertical;
                            vertical *= scale;
                            horizontal *= scale;
                        }

                        Minecraft mc = Minecraft.getInstance();
                        float gaussian = mc.player == null ? 0.0F : (float)mc.player.getRandom().nextGaussian();
                        pendingYaw += horizontal * gaussian;
                        pendingPitch = pendingPitch + vertical * (0.125F + 0.375F * (float)Math.exp((double)((float)(-triggerIndex) * 0.125F)));
                        triggerIndex++;
                        return true;
                    } else {
                        return false;
                    }
                } else {
                    return false;
                }
            }
        } else {
            return false;
        }
    }

    static void aimKick(String gunKey, double ratio) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            double strength = Config.RECOIL_STRENGTH == null ? 1.0 : (Double)Config.RECOIL_STRENGTH.get();
            double stance = 1.0 - 0.2 * (double)AdsBlendState.blend();
            if (mc.player.isCrouching()) {
                stance *= 0.85;
            }

            double peak = RecoilModel.peakDegrees(gunKey) * strength * stance * ratio;
            double up = peak * Math.max(0.3, 1.0 + 0.15 * mc.player.getRandom().nextGaussian());
            double yaw = peak * 0.3 * mc.player.getRandom().nextGaussian();
            double recovery = Config.RECOIL_RECOVERY == null ? 0.65 : (Double)Config.RECOIL_RECOVERY.get();
            pendingUp += up;
            pendingYaw2 += yaw;
            recoverUp += up * recovery;
            recoverYaw += yaw * recovery;
            triggerIndex++;
        }
    }

    private static void aimStep() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            recoverYaw = 0.0;
            recoverUp = 0.0;
            pendingYaw2 = 0.0;
            pendingUp = 0.0;
            tracking = false;
        } else {
            float pitch = mc.player.getXRot();
            float yaw = mc.player.getYRot();
            if (tracking) {
                recoverUp = counter(recoverUp, (double)(-(pitch - lastPitch)));
                recoverYaw = counter(recoverYaw, (double)(yaw - lastYaw));
            }

            double dUp = pendingUp * 0.7;
            double dYaw = pendingYaw2 * 0.7;
            pendingUp -= dUp;
            pendingYaw2 -= dYaw;
            double seconds = Config.RECOIL_RECOVERY_SECONDS == null ? 0.4 : (Double)Config.RECOIL_RECOVERY_SECONDS.get();
            double k = 1.0 - Math.exp(-0.05 / seconds);
            double rUp = recoverUp * k;
            double rYaw = recoverYaw * k;
            recoverUp -= rUp;
            recoverYaw -= rYaw;
            double netUp = dUp - rUp;
            double netYaw = dYaw - rYaw;
            if (netUp != 0.0 || netYaw != 0.0) {
                mc.player.setXRot((float)Math.max(-90.0, Math.min(90.0, (double)pitch - netUp)));
                mc.player.setYRot((float)((double)yaw + netYaw));
            }

            lastPitch = mc.player.getXRot();
            lastYaw = mc.player.getYRot();
            tracking = true;
        }
    }

    private static double counter(double recover, double moved) {
        if (recover > 0.0 && moved < 0.0) {
            return Math.max(0.0, recover + moved);
        } else {
            return recover < 0.0 && moved > 0.0 ? Math.min(0.0, recover + moved) : recover;
        }
    }

    public static void testKick(String gunKey) {
        aimKick(gunKey, 1.0);
    }
}
