package net.pttheta.loveandwar.gun.runtime;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent.Post;

@EventBusSubscriber(
    modid = "createloveandwar"
)
public final class GunDebugCommands {
    private static final Map<UUID, Integer> AUTOFIRE = new HashMap<>();
    private static int tick;

    private GunDebugCommands() {
    }

    @SubscribeEvent
    static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher()
            .register(
                (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("lwdebug").requires(source -> source.hasPermission(2)))
                    .then(
                        ((LiteralArgumentBuilder)Commands.literal("autofire")
                                .executes(ctx -> toggle(((CommandSourceStack)ctx.getSource()).getPlayerOrException(), 20)))
                            .then(
                                Commands.argument("interval", IntegerArgumentType.integer(1, 200))
                                    .executes(
                                        ctx -> toggle(
                                                ((CommandSourceStack)ctx.getSource()).getPlayerOrException(), IntegerArgumentType.getInteger(ctx, "interval")
                                            )
                                    )
                            )
                    )
            );
    }

    private static int toggle(ServerPlayer player, int intervalTicks) {
        if (AUTOFIRE.remove(player.getUUID()) != null) {
            player.sendSystemMessage(Component.literal("[lwdebug] autofire off"));
            return 0;
        } else {
            AUTOFIRE.put(player.getUUID(), intervalTicks);
            player.sendSystemMessage(Component.literal("[lwdebug] autofire on, every " + intervalTicks + " ticks - run again to stop"));
            return 1;
        }
    }

    @SubscribeEvent
    static void onServerTick(Post event) {
        if (!AUTOFIRE.isEmpty()) {
            tick++;

            for (UUID id : AUTOFIRE.keySet().toArray(new UUID[0])) {
                Integer interval = AUTOFIRE.get(id);
                if (interval != null && tick % interval == 0) {
                    ServerPlayer player = event.getServer().getPlayerList().getPlayer(id);
                    if (player == null) {
                        AUTOFIRE.remove(id);
                    } else {
                        GunEngine.debugFireOnce(player);
                    }
                }
            }
        }
    }

    @SubscribeEvent
    static void onServerStopped(ServerStoppedEvent event) {
        AUTOFIRE.clear();
    }
}
