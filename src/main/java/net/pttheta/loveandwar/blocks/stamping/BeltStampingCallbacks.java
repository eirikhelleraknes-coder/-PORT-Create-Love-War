package net.pttheta.loveandwar.blocks.stamping;

import com.simibubi.create.Create;
import com.simibubi.create.content.kinetics.belt.BeltHelper;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import com.simibubi.create.content.kinetics.belt.behaviour.BeltProcessingBehaviour.ProcessingResult;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour.TransportedResult;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.world.item.ItemStack;

public class BeltStampingCallbacks {
    static ProcessingResult onItemReceived(TransportedItemStack transported, TransportedItemStackHandlerBehaviour handler, StampingBehaviour behaviour) {
        if (behaviour.specifics.getKineticSpeed() == 0.0F) {
            return ProcessingResult.PASS;
        } else if (behaviour.running) {
            return ProcessingResult.HOLD;
        } else if (!behaviour.specifics.tryProcessOnBelt(transported, (List<ItemStack>)null, true)) {
            return ProcessingResult.PASS;
        } else {
            behaviour.start(StampingBehaviour.Mode.BELT);
            return ProcessingResult.HOLD;
        }
    }

    static ProcessingResult whenItemHeld(TransportedItemStack transported, TransportedItemStackHandlerBehaviour handler, StampingBehaviour behaviour) {
        if (behaviour.specifics.getKineticSpeed() == 0.0F) {
            return ProcessingResult.PASS;
        } else if (!behaviour.running) {
            return ProcessingResult.PASS;
        } else if (behaviour.runningTicks != 120) {
            return ProcessingResult.HOLD;
        } else {
            behaviour.particleItems.clear();
            ArrayList<ItemStack> results = new ArrayList<>();
            if (!behaviour.specifics.tryProcessOnBelt(transported, results, false)) {
                return ProcessingResult.PASS;
            } else {
                boolean bulk = behaviour.specifics.canProcessInBulk() || transported.stack.getCount() == 1;
                transported.clearFanProcessingData();
                List<TransportedItemStack> collect = results.stream().map(stack -> {
                    TransportedItemStack copy = transported.copy();
                    boolean centered = BeltHelper.isItemUpright(stack);
                    copy.stack = stack;
                    copy.locked = true;
                    copy.angle = centered ? 180 : Create.RANDOM.nextInt(360);
                    return copy;
                }).collect(Collectors.toList());
                if (bulk) {
                    if (collect.isEmpty()) {
                        handler.handleProcessingOnItem(transported, TransportedResult.removeItem());
                    } else {
                        handler.handleProcessingOnItem(transported, TransportedResult.convertTo(collect));
                    }
                } else {
                    TransportedItemStack left = transported.copy();
                    left.stack.shrink(1);
                    if (collect.isEmpty()) {
                        handler.handleProcessingOnItem(transported, TransportedResult.convertTo(left));
                    } else {
                        handler.handleProcessingOnItem(transported, TransportedResult.convertToAndLeaveHeld(collect, left));
                    }
                }

                behaviour.blockEntity.sendData();
                return ProcessingResult.HOLD;
            }
        }
    }
}
