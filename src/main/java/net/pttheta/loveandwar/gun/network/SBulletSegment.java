package net.pttheta.loveandwar.gun.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.world.phys.Vec3;
import net.pttheta.loveandwar.LoveAndWarMod;

public record SBulletSegment(int bulletId, int shooterId, Vec3 from, Vec3 to, boolean first, boolean last) implements CustomPacketPayload {
    public static final Type<SBulletSegment> TYPE = new Type(LoveAndWarMod.asResource("bullet_segment"));
    private static final StreamCodec<RegistryFriendlyByteBuf, Vec3> VEC3 = StreamCodec.composite(
        ByteBufCodecs.FLOAT, v -> (float)v.x(), ByteBufCodecs.FLOAT, v -> (float)v.y(), ByteBufCodecs.FLOAT, v -> (float)v.z(), Vec3::new
    );
    public static final StreamCodec<RegistryFriendlyByteBuf, SBulletSegment> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT,
        SBulletSegment::bulletId,
        ByteBufCodecs.VAR_INT,
        SBulletSegment::shooterId,
        VEC3,
        SBulletSegment::from,
        VEC3,
        SBulletSegment::to,
        ByteBufCodecs.BOOL,
        SBulletSegment::first,
        ByteBufCodecs.BOOL,
        SBulletSegment::last,
        SBulletSegment::new
    );

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
