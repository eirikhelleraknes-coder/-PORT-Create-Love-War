package net.pttheta.loveandwar.gun.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.pttheta.loveandwar.LoveAndWarMod;

public record SGunSound(Vec3 pos, ResourceLocation soundId, float minVolume, float maxVolume, float pitch, float maxRange) implements CustomPacketPayload {
    public static final Type<SGunSound> TYPE = new Type(LoveAndWarMod.asResource("gun_sound"));
    private static final StreamCodec<RegistryFriendlyByteBuf, Vec3> VEC3 = StreamCodec.composite(
        ByteBufCodecs.FLOAT, v -> (float)v.x(), ByteBufCodecs.FLOAT, v -> (float)v.y(), ByteBufCodecs.FLOAT, v -> (float)v.z(), Vec3::new
    );
    public static final StreamCodec<RegistryFriendlyByteBuf, SGunSound> STREAM_CODEC = StreamCodec.composite(
        VEC3,
        SGunSound::pos,
        ResourceLocation.STREAM_CODEC,
        SGunSound::soundId,
        ByteBufCodecs.FLOAT,
        SGunSound::minVolume,
        ByteBufCodecs.FLOAT,
        SGunSound::maxVolume,
        ByteBufCodecs.FLOAT,
        SGunSound::pitch,
        ByteBufCodecs.FLOAT,
        SGunSound::maxRange,
        SGunSound::new
    );

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
