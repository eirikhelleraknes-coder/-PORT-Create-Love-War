package net.pttheta.loveandwar.item.custom;

import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities.FluidHandler;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.pttheta.loveandwar.blocks.LAWBlocks;
import net.pttheta.loveandwar.blocks.petrochem.DistillationColumnBlockEntity;

public class ThermostatItem extends Item {
    public ThermostatItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (!(level.getBlockEntity(context.getClickedPos()) instanceof FluidTankBlockEntity ftbe)) {
            return super.useOn(context);
        }
        FluidTankBlockEntity controller = ftbe.getControllerBE();
        if (controller == null) {
            return super.useOn(context);
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        ItemStack held = context.getItemInHand();
        Player player = context.getPlayer();
        boolean creative = player != null && player.isCreative();
        if (held.isEmpty() && !creative) {
            return InteractionResult.PASS;
        }

        BlockPos cPos = ftbe.getController();
        int width = controller.getWidth();
        int height = controller.getHeight();
        IFluidHandler existingTank = level.getCapability(FluidHandler.BLOCK, cPos, null);
        FluidStack preservedFluid = existingTank != null ? existingTank.getFluidInTank(0).copy() : FluidStack.EMPTY;

        for (int x = 0; x < width; x++) {
            for (int z = 0; z < width; z++) {
                for (int y = 0; y < height; y++) {
                    BlockPos p = cPos.offset(x, y, z);
                    level.setBlock(p, LAWBlocks.DISTILLATION_COLUMN.getDefaultState(), 3);
                    level.updateNeighborsAt(p, LAWBlocks.DISTILLATION_COLUMN.get());
                }
            }
        }

        for (int x = 0; x < width; x++) {
            for (int z = 0; z < width; z++) {
                for (int y = 0; y < height; y++) {
                    if (level.getBlockEntity(cPos.offset(x, y, z)) instanceof DistillationColumnBlockEntity dtbe) {
                        dtbe.updateVerticalMulti();
                        dtbe.updateConnectivity();
                    }
                }
            }
        }

        if (!preservedFluid.isEmpty() && level.getBlockEntity(cPos) instanceof DistillationColumnBlockEntity bottomBe) {
            IFluidHandler newTank = bottomBe.getFluidHandlerCapability();
            if (newTank != null) {
                newTank.fill(preservedFluid, FluidAction.EXECUTE);
            }
        }

        if (!creative) {
            held.shrink(1);
        }

        return InteractionResult.SUCCESS;
    }
}
