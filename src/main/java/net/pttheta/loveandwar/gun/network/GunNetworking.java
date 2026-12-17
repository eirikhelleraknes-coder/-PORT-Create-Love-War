package net.pttheta.loveandwar.gun.network;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.pttheta.loveandwar.gun.client.ClientSelfTest;
import net.pttheta.loveandwar.gun.client.GunSoundPlayback;
import net.pttheta.loveandwar.gun.client.ShotTrailRenderer;
import net.pttheta.loveandwar.gun.runtime.GunEngine;
import net.pttheta.loveandwar.gun.runtime.GunLookup;

@EventBusSubscriber(
    modid = "createloveandwar"
)
public final class GunNetworking {
    private GunNetworking() {
    }

    @SubscribeEvent
    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1.0");
        registrar.playToServer(CGunInput.TYPE, CGunInput.STREAM_CODEC, GunNetworking::handle);
        registrar.playToClient(SShotTrail.TYPE, SShotTrail.STREAM_CODEC, GunNetworking::handleShotTrail);
        registrar.playToClient(SBulletSegment.TYPE, SBulletSegment.STREAM_CODEC, GunNetworking::handleBulletSegment);
        registrar.playToClient(SGunSound.TYPE, SGunSound.STREAM_CODEC, GunNetworking::handleGunSound);
    }

    private static void handleGunSound(SGunSound payload, IPayloadContext context) {
        context.enqueueWork(() -> GunSoundPlayback.play(payload));
    }

    private static void handleShotTrail(SShotTrail payload, IPayloadContext context) {
        context.enqueueWork(
            () -> {
                Vec3 origin = payload.origin();
                if (context.player() != null && context.player().getId() == payload.shooterId()) {
                    origin = ShotTrailRenderer.localMuzzle(origin);
                }

                Vec3 muzzle = origin;
                Vec3 shotLine = payload.end().subtract(payload.origin());
                Vec3 trailEnd = shotLine.lengthSqr() < 1.0E-8 ? payload.end() : muzzle.add(shotLine);
                ShotTrailRenderer.add(muzzle, trailEnd);
                if ((context.player() == null ? null : context.player().level().getEntity(payload.shooterId())) instanceof LivingEntity living) {
                    Vec3 fxOrigin = ShotTrailRenderer.muzzleFor(living, muzzle);
                    GunLookup.gunDef(living.getMainHandItem())
                        .ifPresent(def -> ShotTrailRenderer.muzzleParticles(fxOrigin, trailEnd.subtract(muzzle), def.particleCount(), def));
                }
            }
        );
    }

    private static void handleBulletSegment(SBulletSegment payload, IPayloadContext context) {
        context.enqueueWork(
            () -> {
                Vec3 muzzle = payload.from();
                if (payload.first() && context.player() != null && context.player().getId() == payload.shooterId()) {
                    muzzle = ShotTrailRenderer.localMuzzle(muzzle);
                }

                ShotTrailRenderer.segment(payload, muzzle.subtract(payload.from()));
                if (payload.first()) {
                    ClientSelfTest.onFirstSegment();
                    if ((context.player() == null ? null : context.player().level().getEntity(payload.shooterId())) instanceof LivingEntity living) {
                        Vec3 origin = ShotTrailRenderer.muzzleFor(living, muzzle);
                        GunLookup.gunDef(living.getMainHandItem())
                            .ifPresent(def -> ShotTrailRenderer.muzzleParticles(origin, payload.to().subtract(payload.from()), def.particleCount(), def));
                    }
                }
            }
        );
    }

    private static void handle(CGunInput payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                GunEngine.handleInput(player, player.getMainHandItem(), InteractionHand.MAIN_HAND, payload.inputType(), payload.pressed());
            }
        });
    }
}
