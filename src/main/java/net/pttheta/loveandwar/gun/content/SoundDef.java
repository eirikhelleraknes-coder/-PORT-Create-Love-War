package net.pttheta.loveandwar.gun.content;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;

public record SoundDef(
    String sound,
    float length,
    float minPitchMultiplier,
    float maxPitchMultiplier,
    float minVolume,
    float maxVolume,
    float maxRange,
    List<SoundDef.LodEntry> lods
) {
    public static final Codec<SoundDef> CODEC = RecordCodecBuilder.create(
        instance -> instance.group(
                    Codec.STRING.optionalFieldOf("sound", "").forGetter(SoundDef::sound),
                    Codec.FLOAT.optionalFieldOf("length", 0.0F).forGetter(SoundDef::length),
                    Codec.FLOAT.optionalFieldOf("minPitchMultiplier", 1.0F).forGetter(SoundDef::minPitchMultiplier),
                    Codec.FLOAT.optionalFieldOf("maxPitchMultiplier", 1.0F).forGetter(SoundDef::maxPitchMultiplier),
                    Codec.FLOAT.optionalFieldOf("minVolume", 1.0F).forGetter(SoundDef::minVolume),
                    Codec.FLOAT.optionalFieldOf("maxVolume", 1.0F).forGetter(SoundDef::maxVolume),
                    Codec.FLOAT.optionalFieldOf("maxRange", 16.0F).forGetter(SoundDef::maxRange),
                    SoundDef.LodEntry.CODEC.listOf().optionalFieldOf("LODs", List.of()).forGetter(SoundDef::lods)
                )
                .apply(instance, SoundDef::new)
    );

    public static record LodEntry(String sound, float minDistance) {
        public static final Codec<SoundDef.LodEntry> CODEC = RecordCodecBuilder.create(
            instance -> instance.group(
                        Codec.STRING.optionalFieldOf("sound", "").forGetter(SoundDef.LodEntry::sound),
                        Codec.FLOAT.optionalFieldOf("minDistance", 0.0F).forGetter(SoundDef.LodEntry::minDistance)
                    )
                    .apply(instance, SoundDef.LodEntry::new)
        );
    }
}
