package ai.gsmc.fundamentals.flotation;

import ai.gsmc.fundamentals.Fundamentals;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;

/**
 * One mineral floated in a bank of flotation cells, an item at a time: ground in {@code water} mB of water with {@code reagent}
 * mB of its collector oil, it rises with the froth as {@code result}. {@code recovery} is the share a long bank floats at best;
 * a short one floats less (see {@link FlotationCellBlockEntity#recovered}).
 */
public record FlotationRecipe(Ingredient ingredient, ItemStack result, Fluid collector, int reagent, int water, float recovery)
        implements Recipe<SingleRecipeInput> {

    public static final RecipeType<FlotationRecipe> TYPE = RecipeType.simple(Fundamentals.id("flotation"));
    public static final RecipeSerializer<FlotationRecipe> SERIALIZER = new Serializer();

    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return ingredient.test(input.item());
    }

    @Override
    public ItemStack assemble(SingleRecipeInput input, HolderLookup.Provider registries) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return result;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public RecipeType<?> getType() {
        return TYPE;
    }

    private static final class Serializer implements RecipeSerializer<FlotationRecipe> {
        private static final MapCodec<FlotationRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(FlotationRecipe::ingredient),
                ItemStack.STRICT_CODEC.fieldOf("result").forGetter(FlotationRecipe::result),
                BuiltInRegistries.FLUID.byNameCodec().fieldOf("collector").forGetter(FlotationRecipe::collector),
                Codec.intRange(1, 1000).fieldOf("reagent").forGetter(FlotationRecipe::reagent),
                Codec.intRange(1, 4000).fieldOf("water").forGetter(FlotationRecipe::water),
                Codec.floatRange(0, 1).fieldOf("recovery").forGetter(FlotationRecipe::recovery)
        ).apply(i, FlotationRecipe::new));
        private static final StreamCodec<RegistryFriendlyByteBuf, FlotationRecipe> STREAM_CODEC = StreamCodec.composite(
                Ingredient.CONTENTS_STREAM_CODEC, FlotationRecipe::ingredient,
                ItemStack.STREAM_CODEC, FlotationRecipe::result,
                ByteBufCodecs.registry(net.minecraft.core.registries.Registries.FLUID), FlotationRecipe::collector,
                ByteBufCodecs.VAR_INT, FlotationRecipe::reagent,
                ByteBufCodecs.VAR_INT, FlotationRecipe::water,
                ByteBufCodecs.FLOAT, FlotationRecipe::recovery,
                FlotationRecipe::new);

        @Override
        public MapCodec<FlotationRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, FlotationRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
