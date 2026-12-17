package net.pttheta.loveandwar.compat.jei;

import com.simibubi.create.compat.jei.category.CreateRecipeCategory;
import com.simibubi.create.foundation.gui.AllGuiTextures;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.pttheta.loveandwar.gun.workbench.GunFabricationRecipe;
import net.pttheta.loveandwar.gun.workbench.WorkbenchDefs;
import net.pttheta.loveandwar.item.ModItems;

public class GunFabricationCategory extends LAWRecipeCategory<GunFabricationRecipe> {
    private static final List<Map.Entry<String, java.util.function.Supplier<Item>>> WORKBENCHES = List.of(
        Map.entry("law_workbench", ModItems.WORKBENCH_ITEM_LAW::get),
        Map.entry("advanced_workbench", ModItems.WORKBENCH_ITEM_ADV::get),
        Map.entry("expert_workbench", ModItems.WORKBENCH_ITEM_EXP::get),
        Map.entry("em2_workbench", ModItems.WORKBENCH_ITEM_EM2::get),
        Map.entry("mas62_workbench", ModItems.WORKBENCH_ITEM_MAS62::get),
        Map.entry("stg57_workbench", ModItems.WORKBENCH_ITEM_STG57::get)
    );

    public GunFabricationCategory(CreateRecipeCategory.Info<GunFabricationRecipe> info) {
        super(info);
    }

    @Override
    protected void setRecipe(IRecipeLayoutBuilder builder, GunFabricationRecipe recipe, IFocusGroup focuses) {
        List<SizedIngredient> ingredients = recipe.ingredients();
        for (int i = 0; i < ingredients.size(); i++) {
            SizedIngredient sized = ingredients.get(i);
            int col = i % 5;
            int row = i / 5;
            List<ItemStack> stacks = Arrays.stream(sized.getItems())
                .map(s -> s.copyWithCount(Math.max(1, sized.count())))
                .toList();
            builder.addSlot(RecipeIngredientRole.INPUT, 8 + col * 19, 12 + row * 19)
                .setBackground(getRenderedSlot(), -1, -1)
                .addItemStacks(stacks);
        }

        ItemStack output = new ItemStack(recipe.result());
        List<ItemStack> matchingBenches = resolveMatchingWorkbenches(output);
        if (!matchingBenches.isEmpty()) {
            builder.addSlot(RecipeIngredientRole.CATALYST, 114, 12)
                .setBackground(getRenderedSlot(), -1, -1)
                .addItemStacks(matchingBenches);
        }

        builder.addSlot(RecipeIngredientRole.OUTPUT, 148, 31)
            .setBackground(getRenderedSlot(), -1, -1)
            .addItemStack(output);
    }

    private static List<ItemStack> resolveMatchingWorkbenches(ItemStack output) {
        List<ItemStack> valid = new ArrayList<>();
        for (Map.Entry<String, java.util.function.Supplier<Item>> entry : WORKBENCHES) {
            WorkbenchDefs.get(entry.getKey()).ifPresent(def -> {
                if (def.canCraft(output)) {
                    valid.add(new ItemStack(entry.getValue().get()));
                }
            });
        }
        if (valid.isEmpty()) {
            for (Map.Entry<String, java.util.function.Supplier<Item>> entry : WORKBENCHES) {
                valid.add(new ItemStack(entry.getValue().get()));
            }
        }
        return valid;
    }

    @Override
    protected void draw(GunFabricationRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics graphics, double mouseX, double mouseY) {
        AllGuiTextures.JEI_ARROW.render(graphics, 104, 35);
        float seconds = recipe.craftTimeTicks() / 20.0F;
        String timeStr = seconds == (int) seconds
            ? ((int) seconds) + "s"
            : String.format("%.1fs", seconds);
        Component label = Component.translatable("createloveandwar.recipe.gun_fabrication.time", timeStr)
            .withStyle(ChatFormatting.GRAY);
        graphics.drawString(Minecraft.getInstance().font, label, 8, 56, 0x888888, false);
    }
}
