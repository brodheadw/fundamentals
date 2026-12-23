package ai.gsmc.fundamentals.compat.jei;

import ai.gsmc.fundamentals.Fundamentals;
import ai.gsmc.fundamentals.kiln.Kiln;
import ai.gsmc.fundamentals.kiln.KilnRecipe;
import ai.gsmc.fundamentals.flotation.Flotation;
import ai.gsmc.fundamentals.flotation.FlotationRecipe;
import ai.gsmc.fundamentals.roast.Roast;
import ai.gsmc.fundamentals.roast.RoasterRecipe;
import ai.gsmc.fundamentals.ironworking.BloomeryBlockEntity;
import ai.gsmc.fundamentals.ironworking.BloomeryRecipe;
import ai.gsmc.fundamentals.ironworking.IronWorking;
import ai.gsmc.fundamentals.magnet.MagnetCharge;
import ai.gsmc.fundamentals.magnet.MagnetGrade;
import ai.gsmc.fundamentals.magnet.MagnetRebuildRecipe;
import ai.gsmc.fundamentals.magnet.Magnets;
import ai.gsmc.fundamentals.separation.MagneticRecipe;
import ai.gsmc.fundamentals.separation.MagnetomigrationCellBlockEntity;
import ai.gsmc.fundamentals.separation.MixerSettlerBlockEntity;
import ai.gsmc.fundamentals.separation.Separation;
import ai.gsmc.fundamentals.separation.SeparationRecipe;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.drawable.IDrawableStatic;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapelessRecipe;

import java.util.ArrayList;
import java.util.List;

/** Shows what the rotary kiln and the fluid-bed roaster roast, and how hot, what the flotation bank floats, what the bloomery smelts, what the mixer-settler and magnetomigration lines part, and the magnet rebuilds. Only JEI loads this class; EMI shows it through JEI's plugins. */
@JeiPlugin
public class FundamentalsJei implements IModPlugin {

    private static final RecipeType<KilnRecipe> KILN = RecipeType.create(Fundamentals.MOD_ID, "kiln", KilnRecipe.class);
    private static final RecipeType<RoasterRecipe> ROASTER = RecipeType.create(Fundamentals.MOD_ID, "roaster", RoasterRecipe.class);
    private static final RecipeType<FlotationRecipe> FLOTATION = RecipeType.create(Fundamentals.MOD_ID, "flotation", FlotationRecipe.class);
    private static final RecipeType<BloomeryRecipe> BLOOMERY = RecipeType.create(Fundamentals.MOD_ID, "bloomery", BloomeryRecipe.class);
    private static final RecipeType<SeparationRecipe> SEPARATION = RecipeType.create(Fundamentals.MOD_ID, "separation", SeparationRecipe.class);
    private static final RecipeType<MagneticRecipe> MAGNETIC = RecipeType.create(Fundamentals.MOD_ID, "magnetic", MagneticRecipe.class);
    // a lab stage, three across, three along, one tall; a two-tall plant stage doubles every amount
    private static final int STAGE_BATCH = MixerSettlerBlockEntity.BATCH_PER_CASING * 9;

    @Override
    public ResourceLocation getPluginUid() {
        return Fundamentals.id("jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        var gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(new KilnCategory(gui.createDrawableItemLike(Kiln.drum()), gui.getRecipeArrow()));
        registration.addRecipeCategories(new RoasterCategory(gui.createDrawableItemLike(Roast.roaster()), gui.getRecipeArrow()));
        registration.addRecipeCategories(new FlotationCategory(gui.createDrawableItemLike(Flotation.cell()), gui.getRecipeArrow()));
        registration.addRecipeCategories(new BloomeryCategory(gui.createDrawableItemLike(IronWorking.bloomery()), gui.getRecipeArrow()));
        registration.addRecipeCategories(new SeparationCategory(gui.createDrawableItemLike(Separation.mixerSettler()), gui.getRecipeArrow()));
        registration.addRecipeCategories(new MagneticCategory(gui.createDrawableItemLike(Separation.magnetomigrationCell()), gui.getRecipeArrow()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        registration.addRecipes(KILN, level.getRecipeManager().getAllRecipesFor(KilnRecipe.TYPE).stream().map(RecipeHolder::value).toList());
        registration.addRecipes(ROASTER, level.getRecipeManager().getAllRecipesFor(RoasterRecipe.TYPE).stream().map(RecipeHolder::value).toList());
        registration.addRecipes(FLOTATION, level.getRecipeManager().getAllRecipesFor(FlotationRecipe.TYPE).stream().map(RecipeHolder::value).toList());
        registration.addRecipes(BLOOMERY, level.getRecipeManager().getAllRecipesFor(BloomeryRecipe.TYPE).stream().map(RecipeHolder::value).toList());
        registration.addRecipes(SEPARATION, level.getRecipeManager().getAllRecipesFor(SeparationRecipe.TYPE).stream().map(RecipeHolder::value).toList());
        registration.addRecipes(MAGNETIC, level.getRecipeManager().getAllRecipesFor(MagneticRecipe.TYPE).stream().map(RecipeHolder::value).toList());
        registration.addRecipes(RecipeTypes.CRAFTING, magnetRebuilds());
    }

    /** The rebuild is a special recipe JEI hides, so it is spelt out as one shapeless recipe per machine and grade. */
    private static List<RecipeHolder<CraftingRecipe>> magnetRebuilds() {
        List<RecipeHolder<CraftingRecipe>> rebuilds = new ArrayList<>();
        for (var machine : BuiltInRegistries.ITEM.getTagOrEmpty(MagnetRebuildRecipe.MACHINES)) {
            for (MagnetGrade grade : MagnetGrade.values()) {
                ItemStack rebuilt = new ItemStack(machine);
                rebuilt.set(Magnets.CHARGE, new MagnetCharge(grade, 1));
                ResourceLocation key = BuiltInRegistries.ITEM.getKey(machine.value());
                rebuilds.add(new RecipeHolder<>(Fundamentals.id("jei/magnet_rebuild/" + key.getNamespace() + "/" + key.getPath() + "/" + grade.getSerializedName()),
                        new ShapelessRecipe("", CraftingBookCategory.MISC, rebuilt,
                                NonNullList.of(Ingredient.EMPTY, Ingredient.of(machine.value()), Ingredient.of(Magnets.magnet(grade))))));
            }
        }
        return rebuilds;
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(new ItemStack(Kiln.drum()), KILN);
        registration.addRecipeCatalyst(new ItemStack(Roast.roaster()), ROASTER);
        registration.addRecipeCatalyst(new ItemStack(Flotation.cell()), FLOTATION);
        registration.addRecipeCatalyst(new ItemStack(IronWorking.bloomery()), BLOOMERY);
        registration.addRecipeCatalyst(new ItemStack(Separation.mixerSettler()), SEPARATION);
        registration.addRecipeCatalyst(new ItemStack(Separation.magnetomigrationCell()), MAGNETIC);
    }

    private record KilnCategory(IDrawable icon, IDrawableStatic arrow) implements IRecipeCategory<KilnRecipe> {

        @Override public RecipeType<KilnRecipe> getRecipeType() { return KILN; }
        @Override public Component getTitle() { return Component.translatable("fundamentals.jei.kiln"); }
        @Override public IDrawable getIcon() { return icon; }
        @Override public int getWidth() { return 120; }
        @Override public int getHeight() { return 40; }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, KilnRecipe recipe, IFocusGroup focuses) {
            builder.addInputSlot(4, 4).setStandardSlotBackground().addIngredients(recipe.ingredient());
            for (int i = 0; i < recipe.results().size(); i++) {
                builder.addOutputSlot(62 + 20 * i, 4).setOutputSlotBackground().addItemStack(recipe.results().get(i));
            }
        }

        @Override
        public void draw(KilnRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
            arrow.draw(graphics, 28, 5);
            graphics.drawString(Minecraft.getInstance().font, Component.translatable("fundamentals.jei.kiln.needs",
                    recipe.celsius(), String.format("%.1f", recipe.ticks() / 20.0)), 4, 28, 0xFF808080, false);
        }
    }

    private record RoasterCategory(IDrawable icon, IDrawableStatic arrow) implements IRecipeCategory<RoasterRecipe> {

        @Override public RecipeType<RoasterRecipe> getRecipeType() { return ROASTER; }
        @Override public Component getTitle() { return Component.translatable("fundamentals.jei.roaster"); }
        @Override public IDrawable getIcon() { return icon; }
        @Override public int getWidth() { return 140; }
        @Override public int getHeight() { return 40; }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, RoasterRecipe recipe, IFocusGroup focuses) {
            builder.addInputSlot(4, 4).setStandardSlotBackground().addIngredients(recipe.ingredient());
            builder.addInputSlot(24, 4).setStandardSlotBackground().addFluidStack(Roast.air(), recipe.air());
            builder.addOutputSlot(76, 4).setOutputSlotBackground().addItemStack(recipe.result());
            builder.addOutputSlot(96, 4).setOutputSlotBackground().addFluidStack(Roast.sulfurDioxide(), recipe.sulfurDioxide());
            if (!recipe.byproduct().isEmpty()) {
                builder.addOutputSlot(116, 4).setOutputSlotBackground().addItemStack(recipe.byproduct())
                        .addRichTooltipCallback((view, tooltip) -> tooltip.add(Component.translatable("fundamentals.jei.roaster.chance", Math.round(100 * recipe.chance()))));
            }
        }

        @Override
        public void draw(RoasterRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
            arrow.draw(graphics, 46, 5);
            graphics.drawString(Minecraft.getInstance().font, Component.translatable("fundamentals.jei.roaster.needs", recipe.celsius()), 4, 28, 0xFF808080, false);
        }
    }

    private record FlotationCategory(IDrawable icon, IDrawableStatic arrow) implements IRecipeCategory<FlotationRecipe> {

        @Override public RecipeType<FlotationRecipe> getRecipeType() { return FLOTATION; }
        @Override public Component getTitle() { return Component.translatable("fundamentals.jei.flotation"); }
        @Override public IDrawable getIcon() { return icon; }
        @Override public int getWidth() { return 120; }
        @Override public int getHeight() { return 40; }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, FlotationRecipe recipe, IFocusGroup focuses) {
            builder.addInputSlot(4, 4).setStandardSlotBackground().addIngredients(recipe.ingredient());
            builder.addInputSlot(24, 4).setStandardSlotBackground().addFluidStack(net.minecraft.world.level.material.Fluids.WATER, recipe.water());
            builder.addInputSlot(44, 4).setStandardSlotBackground().addFluidStack(recipe.collector(), recipe.reagent());
            builder.addOutputSlot(96, 4).setOutputSlotBackground().addItemStack(recipe.result());
        }

        @Override
        public void draw(FlotationRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
            arrow.draw(graphics, 66, 5);
            graphics.drawString(Minecraft.getInstance().font, Component.translatable("fundamentals.jei.flotation.recovery", Math.round(100 * recipe.recovery())), 4, 28, 0xFF808080, false);
        }
    }

    private record BloomeryCategory(IDrawable icon, IDrawableStatic arrow) implements IRecipeCategory<BloomeryRecipe> {

        @Override public RecipeType<BloomeryRecipe> getRecipeType() { return BLOOMERY; }
        @Override public Component getTitle() { return Component.translatable("fundamentals.jei.bloomery"); }
        @Override public IDrawable getIcon() { return icon; }
        @Override public int getWidth() { return 140; }
        @Override public int getHeight() { return 50; }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, BloomeryRecipe recipe, IFocusGroup focuses) {
            builder.addInputSlot(4, 4).setStandardSlotBackground().addIngredients(recipe.ingredient());
            builder.addInputSlot(24, 4).setStandardSlotBackground().addItemStack(new ItemStack(Items.CHARCOAL));
            builder.addOutputSlot(76, 4).setOutputSlotBackground().addItemStack(recipe.result());
            if (!recipe.byproduct().isEmpty()) {
                builder.addOutputSlot(96, 4).setOutputSlotBackground().addItemStack(recipe.byproduct());
            }
        }

        @Override
        public void draw(BloomeryRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
            arrow.draw(graphics, 46, 5);
            var font = Minecraft.getInstance().font;
            graphics.drawString(font, Component.translatable("fundamentals.jei.bloomery.needs", BloomeryBlockEntity.BURN_TICKS / 20, BloomeryBlockEntity.CAPACITY), 4, 28, 0xFF808080, false);
            if (recipe.result().is(IronWorking.ironBloom())) {
                graphics.drawString(font, Component.translatable("fundamentals.jei.bloomery.hot", BloomeryBlockEntity.HOT), 4, 38, 0xFF808080, false);
            }
        }
    }

    private record SeparationCategory(IDrawable icon, IDrawableStatic arrow) implements IRecipeCategory<SeparationRecipe> {

        @Override public RecipeType<SeparationRecipe> getRecipeType() { return SEPARATION; }
        @Override public Component getTitle() { return Component.translatable("fundamentals.jei.separation"); }
        @Override public IDrawable getIcon() { return icon; }
        @Override public int getWidth() { return 160; }
        @Override public int getHeight() { return 50; }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, SeparationRecipe recipe, IFocusGroup focuses) {
            builder.addInputSlot(4, 4).setStandardSlotBackground().addFluidStack(recipe.liquor(), STAGE_BATCH);
            builder.addInputSlot(24, 4).setStandardSlotBackground().addFluidStack(recipe.organic(), (long) STAGE_BATCH * recipe.stages())
                    .addRichTooltipCallback((view, tooltip) -> tooltip.add(Component.translatable("fundamentals.jei.separation.organic", STAGE_BATCH, Math.max(1, STAGE_BATCH / 50))));
            builder.addInputSlot(44, 4).setStandardSlotBackground().addFluidStack(recipe.strip(), STAGE_BATCH);
            builder.addOutputSlot(96, 4).setOutputSlotBackground().addFluidStack(recipe.light(), recipe.lightOf(STAGE_BATCH))
                    .addRichTooltipCallback((view, tooltip) -> tooltip.add(Component.translatable("fundamentals.jei.separation.light")));
            builder.addOutputSlot(116, 4).setOutputSlotBackground().addFluidStack(recipe.heavy(), recipe.heavyOf(STAGE_BATCH))
                    .addRichTooltipCallback((view, tooltip) -> tooltip.add(Component.translatable("fundamentals.jei.separation.heavy")));
            builder.addOutputSlot(136, 4).setOutputSlotBackground().addFluidStack(Separation.fluid("spent_liquor"), Math.max(1, STAGE_BATCH / 5))
                    .addRichTooltipCallback((view, tooltip) -> tooltip.add(Component.translatable("fundamentals.jei.separation.waste")));
        }

        @Override
        public void draw(SeparationRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
            arrow.draw(graphics, 66, 5);
            var font = Minecraft.getInstance().font;
            graphics.drawString(font, Component.translatable("fundamentals.jei.separation.stages", recipe.stages(), recipe.stages() * 9), 4, 28, 0xFF808080, false);
            graphics.drawString(font, Component.translatable("fundamentals.jei.separation.batch"), 4, 38, 0xFF808080, false);
        }
    }

    private record MagneticCategory(IDrawable icon, IDrawableStatic arrow) implements IRecipeCategory<MagneticRecipe> {

        @Override public RecipeType<MagneticRecipe> getRecipeType() { return MAGNETIC; }
        @Override public Component getTitle() { return Component.translatable("fundamentals.jei.magnetic"); }
        @Override public IDrawable getIcon() { return icon; }
        @Override public int getWidth() { return 160; }
        @Override public int getHeight() { return 50; }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, MagneticRecipe recipe, IFocusGroup focuses) {
            int batch = MagnetomigrationCellBlockEntity.BATCH;
            builder.addInputSlot(4, 4).setStandardSlotBackground().addFluidStack(recipe.liquor(), batch);
            builder.addOutputSlot(56, 4).setOutputSlotBackground().addFluidStack(recipe.attracted(), recipe.of(recipe.attracted(), batch))
                    .addRichTooltipCallback((view, tooltip) -> tooltip.add(Component.translatable("fundamentals.jei.magnetic.attracted")));
            builder.addOutputSlot(76, 4).setOutputSlotBackground().addFluidStack(recipe.repelled(), recipe.of(recipe.repelled(), batch))
                    .addRichTooltipCallback((view, tooltip) -> tooltip.add(Component.translatable("fundamentals.jei.magnetic.repelled")));
        }

        @Override
        public void draw(MagneticRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
            arrow.draw(graphics, 26, 5);
            var font = Minecraft.getInstance().font;
            graphics.drawString(font, Component.translatable("fundamentals.jei.magnetic.passes", recipe.passes()), 4, 28, 0xFF808080, false);
            graphics.drawString(font, Component.translatable("fundamentals.jei.magnetic.heat", seconds(recipe, 20), seconds(recipe, 100)), 4, 38, 0xFF808080, false);
        }

        // MagnetomigrationLine.period: hotter liquor is less paramagnetic, so each batch takes longer
        private static String seconds(MagneticRecipe recipe, double celsius) {
            return String.format("%.1f", Math.round(MagnetomigrationCellBlockEntity.PERIOD / recipe.contrast(celsius)) / 20.0);
        }
    }
}
