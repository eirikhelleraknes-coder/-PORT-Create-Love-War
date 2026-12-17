package net.pttheta.loveandwar;

import java.util.function.UnaryOperator;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack.Position;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddPackFindersEvent;

@EventBusSubscriber(modid = LoveAndWarMod.MOD_ID)
public final class LoveAndWarPacks {
    private LoveAndWarPacks() {
    }

    @SubscribeEvent
    public static void onAddPackFinders(AddPackFindersEvent event) {
        if (event.getPackType() == PackType.SERVER_DATA) {
            boolean noOil = Config.COMMON_SPEC.isLoaded() ? Config.no_oil : false;
            boolean simpleBrass = Config.COMMON_SPEC.isLoaded() ? Config.simple_brass : true;
            boolean venderData = Config.COMMON_SPEC.isLoaded() ? Config.vender_data : true;

            event.addPackFinders(
                LoveAndWarMod.asResource("packs/no_oil"),
                PackType.SERVER_DATA,
                Component.translatable("pack.createloveandwar.no_oil.title"),
                createSource(noOil),
                false,
                Position.TOP
            );
            event.addPackFinders(
                LoveAndWarMod.asResource("packs/simple_brass"),
                PackType.SERVER_DATA,
                Component.translatable("pack.createloveandwar.simple_brass.title"),
                createSource(simpleBrass),
                false,
                Position.TOP
            );
            event.addPackFinders(
                LoveAndWarMod.asResource("packs/vender_compat_data"),
                PackType.SERVER_DATA,
                Component.translatable("pack.createloveandwar.vender_data.title"),
                createSource(venderData),
                false,
                Position.TOP
            );
        } else if (event.getPackType() == PackType.CLIENT_RESOURCES) {
            boolean venderArt = Config.COMMON_SPEC.isLoaded() ? Config.vender_art : true;
            event.addPackFinders(
                LoveAndWarMod.asResource("packs/vender_compat_art"),
                PackType.CLIENT_RESOURCES,
                Component.translatable("pack.createloveandwar.vender_art.title"),
                createSource(venderArt),
                false,
                Position.TOP
            );
        }
    }

    private static PackSource createSource(boolean autoAdd) {
        UnaryOperator<Component> decorator = decorateWithSource("pack.source.builtin");
        return new PackSource() {
            @Override
            public Component decorate(Component component) {
                return decorator.apply(component);
            }

            @Override
            public boolean shouldAddAutomatically() {
                return autoAdd;
            }
        };
    }

    private static UnaryOperator<Component> decorateWithSource(String translationKey) {
        Component source = Component.translatable(translationKey);
        return name -> Component.translatable("pack.nameAndSource", name, source).withStyle(ChatFormatting.GRAY);
    }
}
