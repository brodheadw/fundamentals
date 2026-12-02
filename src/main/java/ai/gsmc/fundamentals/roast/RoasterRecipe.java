package ai.gsmc.fundamentals.roast;

import ai.gsmc.fundamentals.Fundamentals;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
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

/**
 * One sulfide roasted in a fluid-bed roaster's bed, an item at a time: it needs the bed at {@code celsius} and {@code air} mB of
 * the fluidising air, and gives its calcine, sometimes a byproduct, and {@code sulfur_dioxide} mB of roaster gas.
 */
public record RoasterRecipe(Ingredient ingredient, ItemStack result, ItemStack byproduct, float chance, int celsius, int air, int sulfurDioxide)
        implements Recipe<SingleRecipeInput> {

    public static final RecipeType<RoasterRecipe> TYPE = RecipeType.simple(Fundamentals.id("roaster"));
    public static final RecipeSerializer<RoasterRecipe> SERIALIZER = new Serializer();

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

    private static final class Serializer implements RecipeSerializer<RoasterRecipe> {
        private static final MapCodec<RoasterRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(RoasterRecipe::ingredient),
                ItemStack.STRICT_CODEC.fieldOf("result").forGetter(RoasterRecipe::result),
                ItemStack.OPTIONAL_CODEC.optionalFieldOf("byproduct", ItemStack.EMPTY).forGetter(RoasterRecipe::byproduct),
                Codec.floatRange(0, 1).optionalFieldOf("chance", 1F).forGetter(RoasterRecipe::chance),
                Codec.intRange(0, 2000).fieldOf("celsius").forGetter(RoasterRecipe::celsius),
                Codec.intRange(0, 4000).fieldOf("air").forGetter(RoasterRecipe::air),
                Codec.intRange(0, 4000).fieldOf("sulfur_dioxide").forGetter(RoasterRecipe::sulfurDioxide)
        ).apply(i, RoasterRecipe::new));
        private static final StreamCodec<RegistryFriendlyByteBuf, RoasterRecipe> STREAM_CODEC = StreamCodec.of((buf, r) -> {
            Ingredient.CONTENTS_STREAM_CODEC.encode(buf, r.ingredient());
            ItemStack.STREAM_CODEC.encode(buf, r.result());
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, r.byproduct());
            buf.writeFloat(r.chance());
            ByteBufCodecs.VAR_INT.encode(buf, r.celsius());
            ByteBufCodecs.VAR_INT.encode(buf, r.air());
            ByteBufCodecs.VAR_INT.encode(buf, r.sulfurDioxide());
        }, buf -> new RoasterRecipe(Ingredient.CONTENTS_STREAM_CODEC.decode(buf), ItemStack.STREAM_CODEC.decode(buf),
                ItemStack.OPTIONAL_STREAM_CODEC.decode(buf), buf.readFloat(), ByteBufCodecs.VAR_INT.decode(buf),
                ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf)));

        @Override
        public MapCodec<RoasterRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, RoasterRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
