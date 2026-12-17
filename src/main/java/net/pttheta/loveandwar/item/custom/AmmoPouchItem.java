package net.pttheta.loveandwar.item.custom;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.tooltip.BundleTooltip;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.level.Level;
import net.pttheta.loveandwar.item.ModDataComponents;

public class AmmoPouchItem extends Item {
    private static final int BAR_COLOR = Mth.color(0.4F, 0.4F, 1.0F);
    private final int capacity;
    private final TagKey<Item> accepts;

    public AmmoPouchItem(Properties properties, int capacity, TagKey<Item> accepts) {
        super(properties);
        this.capacity = capacity;
        this.accepts = accepts;
    }

    public int capacity() {
        return this.capacity;
    }

    public TagKey<Item> accepts() {
        return this.accepts;
    }

    public boolean canFitItem(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem().canFitInsideContainerItems() && stack.is(this.accepts);
    }

    public static List<ItemStack> getStoredStacks(ItemStack pouch) {
        AmmoPouchContents contents = pouch.getOrDefault(ModDataComponents.AMMO_POUCH_CONTENTS, AmmoPouchContents.EMPTY);
        return contents.items();
    }

    public static void setStoredStacks(ItemStack pouch, List<ItemStack> stacks) {
        List<ItemStack> cleaned = new ArrayList<>();
        for (ItemStack s : stacks) {
            if (s != null && !s.isEmpty()) {
                cleaned.add(s.copy());
            }
        }
        if (cleaned.isEmpty()) {
            pouch.remove(ModDataComponents.AMMO_POUCH_CONTENTS);
        } else {
            pouch.set(ModDataComponents.AMMO_POUCH_CONTENTS, new AmmoPouchContents(cleaned));
        }
    }

    public static int getTotalCount(ItemStack pouch) {
        int sum = 0;
        for (ItemStack s : getStoredStacks(pouch)) {
            sum += s.getCount();
        }
        return sum;
    }

    public int addAmmo(ItemStack pouch, ItemStack toInsert) {
        if (!this.canFitItem(toInsert)) {
            return 0;
        }
        int current = getTotalCount(pouch);
        int canAdd = Math.min(toInsert.getCount(), Math.max(0, this.capacity - current));
        if (canAdd <= 0) {
            return 0;
        }

        List<ItemStack> list = new ArrayList<>();
        for (ItemStack s : getStoredStacks(pouch)) {
            list.add(s.copy());
        }

        int remainingToAdd = canAdd;
        for (ItemStack existing : list) {
            if (remainingToAdd <= 0) {
                break;
            }
            if (ItemStack.isSameItemSameComponents(existing, toInsert) && existing.getCount() < existing.getMaxStackSize()) {
                int space = existing.getMaxStackSize() - existing.getCount();
                int transfer = Math.min(space, remainingToAdd);
                existing.grow(transfer);
                remainingToAdd -= transfer;
            }
        }

        while (remainingToAdd > 0) {
            int chunk = Math.min(remainingToAdd, toInsert.getMaxStackSize());
            list.add(0, toInsert.copyWithCount(chunk));
            remainingToAdd -= chunk;
        }

        setStoredStacks(pouch, list);
        return canAdd;
    }

    private static Optional<ItemStack> removeOneStack(ItemStack pouch) {
        List<ItemStack> stored = getStoredStacks(pouch);
        if (stored.isEmpty()) {
            return Optional.empty();
        }
        List<ItemStack> list = new ArrayList<>(stored.size());
        for (ItemStack s : stored) {
            list.add(s.copy());
        }
        ItemStack first = list.remove(0);
        int take = Math.min(first.getCount(), first.getMaxStackSize());
        ItemStack extracted = first.copyWithCount(take);
        if (first.getCount() > take) {
            first.shrink(take);
            list.add(0, first);
        }
        setStoredStacks(pouch, list);
        return Optional.of(extracted);
    }

    @Override
    public boolean overrideStackedOnOther(ItemStack pouch, Slot slot, ClickAction action, Player player) {
        if (pouch.getCount() != 1 || action != ClickAction.SECONDARY) {
            return false;
        }
        ItemStack slotStack = slot.getItem();
        if (slotStack.isEmpty()) {
            removeOneStack(pouch).ifPresent(removed -> {
                this.playRemoveOneSound(player);
                ItemStack leftover = slot.safeInsert(removed);
                if (!leftover.isEmpty()) {
                    this.addAmmo(pouch, leftover);
                }
            });
        } else if (this.canFitItem(slotStack)) {
            int room = this.capacity - getTotalCount(pouch);
            if (room > 0) {
                ItemStack taken = slot.safeTake(slotStack.getCount(), room, player);
                int added = this.addAmmo(pouch, taken);
                if (added < taken.getCount()) {
                    taken.shrink(added);
                    slot.safeInsert(taken);
                }
                if (added > 0) {
                    this.playInsertSound(player);
                }
            }
        }
        return true;
    }

    @Override
    public boolean overrideOtherStackedOnMe(ItemStack pouch, ItemStack other, Slot slot, ClickAction action, Player player, SlotAccess access) {
        if (pouch.getCount() != 1 || action != ClickAction.SECONDARY || !slot.allowModification(player)) {
            return false;
        }
        if (other.isEmpty()) {
            removeOneStack(pouch).ifPresent(removed -> {
                this.playRemoveOneSound(player);
                access.set(removed);
            });
        } else if (this.canFitItem(other)) {
            int added = this.addAmmo(pouch, other);
            if (added > 0) {
                this.playInsertSound(player);
                other.shrink(added);
            }
        }
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack pouch = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            List<ItemStack> stored = getStoredStacks(pouch);
            if (!stored.isEmpty()) {
                if (!level.isClientSide) {
                    for (ItemStack s : stored) {
                        player.getInventory().placeItemBackInInventory(s.copy());
                    }
                    setStoredStacks(pouch, List.of());
                }
                this.playDropContentsSound(player);
                player.awardStat(Stats.ITEM_USED.get(this));
                return InteractionResultHolder.sidedSuccess(pouch, level.isClientSide());
            }
            return InteractionResultHolder.fail(pouch);
        } else {
            int totalAdded = 0;
            for (int i = 0; i < player.getInventory().items.size(); i++) {
                if (getTotalCount(pouch) >= this.capacity) {
                    break;
                }
                ItemStack invStack = player.getInventory().items.get(i);
                if (invStack != pouch && this.canFitItem(invStack)) {
                    int added = this.addAmmo(pouch, invStack);
                    if (added > 0) {
                        invStack.shrink(added);
                        totalAdded += added;
                    }
                }
            }
            if (totalAdded > 0) {
                this.playInsertSound(player);
                player.awardStat(Stats.ITEM_USED.get(this));
                return InteractionResultHolder.sidedSuccess(pouch, level.isClientSide());
            }
            return InteractionResultHolder.pass(pouch);
        }
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return getTotalCount(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.min(1 + 12 * getTotalCount(stack) / Math.max(1, this.capacity), 13);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return BAR_COLOR;
    }

    @Override
    public Optional<TooltipComponent> getTooltipImage(ItemStack stack) {
        List<ItemStack> stored = getStoredStacks(stack);
        if (stored.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new BundleTooltip(new BundleContents(stored)));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(
            Component.translatable("item.minecraft.bundle.fullness", getTotalCount(stack), this.capacity)
                .withStyle(ChatFormatting.GRAY)
        );
        tooltip.add(
            Component.translatable("tooltip.createloveandwar.ammo_pouch.usage")
                .withStyle(ChatFormatting.DARK_GRAY)
        );
    }

    @Override
    public void onDestroyed(ItemEntity itemEntity) {
        ItemUtils.onContainerDestroyed(itemEntity, getStoredStacks(itemEntity.getItem()));
    }

    private void playRemoveOneSound(Entity entity) {
        entity.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 0.8F, 0.8F + entity.level().getRandom().nextFloat() * 0.4F);
    }

    private void playInsertSound(Entity entity) {
        entity.playSound(SoundEvents.BUNDLE_INSERT, 0.8F, 0.8F + entity.level().getRandom().nextFloat() * 0.4F);
    }

    private void playDropContentsSound(Entity entity) {
        entity.playSound(SoundEvents.BUNDLE_DROP_CONTENTS, 0.8F, 0.8F + entity.level().getRandom().nextFloat() * 0.4F);
    }
}
