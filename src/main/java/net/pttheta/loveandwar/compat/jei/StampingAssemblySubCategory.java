package net.pttheta.loveandwar.compat.jei;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.compat.jei.category.sequencedAssembly.SequencedAssemblySubCategory;
import com.simibubi.create.content.processing.sequenced.SequencedRecipe;
import net.minecraft.client.gui.GuiGraphics;
import net.pttheta.loveandwar.compat.jei.animations.AnimatedStampingPress;

public class StampingAssemblySubCategory extends SequencedAssemblySubCategory {
    private final AnimatedStampingPress press = new AnimatedStampingPress(false);

    public StampingAssemblySubCategory() {
        super(25);
    }

    @Override
    public void draw(SequencedRecipe<?> sequencedRecipe, GuiGraphics gg, double mouseX, double mouseY, int index) {
        PoseStack ms = gg.pose();
        this.press.offset = index;
        ms.pushPose();
        ms.translate(-5.0F, 50.0F, 0.0F);
        ms.scale(0.6F, 0.6F, 0.6F);
        this.press.draw(gg, this.getWidth() / 2, 0);
        ms.popPose();
    }
}
