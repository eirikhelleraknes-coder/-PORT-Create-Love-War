package net.pttheta.loveandwar.gun.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.sounds.SoundSource;
import net.pttheta.loveandwar.gun.network.SGunSound;

public final class GunSoundPlayback {
    private static final int MAX_LAYERS = 2;

    private GunSoundPlayback() {
    }

    public static void play(SGunSound payload) {
        LocalPlayer me = Minecraft.getInstance().player;
        if (me != null) {
            double distance = me.position().distanceTo(payload.pos());
            float maxRange = Math.max(1.0F, payload.maxRange());
            if (!(distance >= (double)maxRange)) {
                float fraction = (float)Math.max(0.0, 1.0 - distance / (double)maxRange);
                float volume = payload.minVolume() + (payload.maxVolume() - payload.minVolume()) * fraction;
                if (!(volume <= 0.0F)) {
                    float remaining = volume;

                    for (int layer = 0; layer < 2 && remaining > 0.0F; layer++) {
                        float gain = Math.min(1.0F, remaining);
                        remaining--;
                        Minecraft.getInstance()
                            .getSoundManager()
                            .play(
                                new SimpleSoundInstance(
                                    payload.soundId(),
                                    SoundSource.PLAYERS,
                                    gain,
                                    payload.pitch(),
                                    me.getRandom(),
                                    false,
                                    0,
                                    Attenuation.NONE,
                                    payload.pos().x,
                                    payload.pos().y,
                                    payload.pos().z,
                                    false
                                )
                            );
                    }
                }
            }
        }
    }
}
