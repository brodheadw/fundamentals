package ai.gsmc.fundamentals.client;

import ai.gsmc.fundamentals.Fundamentals;
import ai.gsmc.fundamentals.plastics.DyedPlasticPipeBlock;
import ai.gsmc.fundamentals.plastics.Pigment;
import ai.gsmc.fundamentals.power.LampBlock;
import ai.gsmc.fundamentals.plastics.Plastics;
import ai.gsmc.fundamentals.separation.PlasticTankBlock;
import ai.gsmc.fundamentals.separation.Separation;
import com.drmangotea.tfmg.content.decoration.pipes.rendering.TFMGPipeAttachmentModel;
import com.drmangotea.tfmg.content.decoration.pipes.TFMGPipes;
import com.simibubi.create.CreateClient;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;

import javax.annotation.Nullable;
import java.util.List;

public final class PlasticsClient {

    static final ChunkRenderTypeSet TRANSLUCENT = ChunkRenderTypeSet.of(RenderType.translucent());
    static final ChunkRenderTypeSet CUTOUT = ChunkRenderTypeSet.of(RenderType.cutout());

    private PlasticsClient() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(FMLClientSetupEvent.class, event -> CreateClient.MODEL_SWAPPER.getCustomBlockModels()
                .register(Fundamentals.id("dyed_plastic_pipe"), DyedPipeModel::new));
        modBus.addListener(RegisterColorHandlersEvent.Block.class, event -> {
            event.register((state, level, pos, tint) -> colour(state.getValue(PlasticTankBlock.COLOR).dye), Separation.plasticTank());
            event.register((state, level, pos, tint) -> colour(state.getValue(DyedPlasticPipeBlock.COLOR)), Plastics.dyedPipe());
            event.register((state, level, pos, tint) -> colour(state.getValue(LampBlock.COLOR).dye),
                    ai.gsmc.fundamentals.power.Electricity.fluorescentLight(), ai.gsmc.fundamentals.power.Electricity.fluorescentTroffer());
        });
        // a lamp item crafted with a coloured diffuser carries the colour as its block state
        modBus.addListener(RegisterColorHandlersEvent.Item.class, event -> event.register((stack, tint) -> {
            var props = stack.get(net.minecraft.core.component.DataComponents.BLOCK_STATE);
            Pigment pigment = props == null ? null : props.get(LampBlock.COLOR);
            return pigment == null || pigment.dye == null ? -1 : 0xFF000000 | pigment.dye.getTextureDiffuseColor();
        }, ai.gsmc.fundamentals.power.Electricity.fluorescentLight(), ai.gsmc.fundamentals.power.Electricity.fluorescentTroffer()));
    }

    private static int colour(@Nullable DyeColor dye) {
        return dye == null ? -1 : dye.getTextureDiffuseColor();
    }

    static List<BakedQuad> tinted(List<BakedQuad> quads) {
        return quads.stream().map(q -> new BakedQuad(q.getVertices(), 0, q.getDirection(), q.getSprite(), q.isShade(), q.hasAmbientOcclusion())).toList();
    }

    private static class DyedPipeModel extends BakedModelWrapper<BakedModel> {

        DyedPipeModel(BakedModel model) {
            super(new TFMGPipeAttachmentModel(model, true, TFMGPipes.PipeMaterial.PLASTIC));
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand, ModelData data, @Nullable RenderType renderType) {
            // A multipart drops every part whose render type isn't the one asked for, and natural plastic is translucent.
            return renderType == null || renderType == RenderType.cutout() ? tinted(super.getQuads(state, side, rand, data, null)) : List.of();
        }

        @Override
        public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource rand, ModelData data) {
            return CUTOUT;
        }
    }
}
