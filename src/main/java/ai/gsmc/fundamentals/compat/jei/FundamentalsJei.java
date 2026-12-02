package ai.gsmc.fundamentals.compat.jei;

import ai.gsmc.fundamentals.Fundamentals;
import ai.gsmc.fundamentals.kiln.Kiln;
import ai.gsmc.fundamentals.kiln.KilnRecipe;
import ai.gsmc.fundamentals.flotation.Flotation;
import ai.gsmc.fundamentals.flotation.FlotationRecipe;
import ai.gsmc.fundamentals.roast.Roast;
import ai.gsmc.fundamentals.roast.RoasterRecipe;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.drawable.IDrawableStatic;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

/** Shows what the rotary kiln and the fluid-bed roaster roast, and how hot, and what the flotation bank floats. Only JEI loads this class; EMI shows it through JEI's plugins. */
@JeiPlugin
public class FundamentalsJei implements IModPlugin {

    private static final RecipeType<KilnRecipe> KILN = RecipeType.create(Fundamentals.MOD_ID, "kiln", KilnRecipe.class);
    private static final RecipeType<RoasterRecipe> ROASTER = RecipeType.create(Fundamentals.MOD_ID, "roaster", RoasterRecipe.class);
    private static final RecipeType<FlotationRecipe> FLOTATION = RecipeType.create(Fundamentals.MOD_ID, "flotation", FlotationRecipe.class);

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
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        registration.addRecipes(KILN, level.getRecipeManager().getAllRecipesFor(KilnRecipe.TYPE).stream().map(RecipeHolder::value).toList());
        registration.addRecipes(ROASTER, level.getRecipeManager().getAllRecipesFor(RoasterRecipe.TYPE).stream().map(RecipeHolder::value).toList());
        registration.addRecipes(FLOTATION, level.getRecipeManager().getAllRecipesFor(FlotationRecipe.TYPE).stream().map(RecipeHolder::value).toList());
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(new ItemStack(Kiln.drum()), KILN);
        registration.addRecipeCatalyst(new ItemStack(Roast.roaster()), ROASTER);
        registration.addRecipeCatalyst(new ItemStack(Flotation.cell()), FLOTATION);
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
}
