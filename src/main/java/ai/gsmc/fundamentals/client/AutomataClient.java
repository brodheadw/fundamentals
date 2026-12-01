package ai.gsmc.fundamentals.client;

import ai.gsmc.fundamentals.Fundamentals;
import ai.gsmc.fundamentals.automaton.Automata;
import ai.gsmc.fundamentals.automaton.Automaton;
import ai.gsmc.fundamentals.automaton.BatteryPackItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public final class AutomataClient {
    private static final ResourceLocation TEXTURE = Fundamentals.id("textures/entity/automaton.png");
    private static final RenderType GLOW = RenderType.eyes(Fundamentals.id("textures/entity/automaton_glow.png"));
    private static final ResourceLocation BRONZE = Fundamentals.id("textures/entity/bronze_golem.png");
    private static final RenderType BRONZE_GLOW = RenderType.eyes(Fundamentals.id("textures/entity/bronze_golem_glow.png"));

    private AutomataClient() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(EntityRenderersEvent.RegisterLayerDefinitions.class, event -> {
            event.registerLayerDefinition(AutomatonModel.LAYER, AutomatonModel::create);
            event.registerLayerDefinition(BronzeGolemModel.LAYER, BronzeGolemModel::create);
        });
        modBus.addListener(EntityRenderersEvent.RegisterRenderers.class, event -> {
            event.registerEntityRenderer(Automata.entity(), Renderer::new);
            event.registerEntityRenderer(Automata.bronze(), BronzeRenderer::new);
        });
        modBus.addListener(EntityRenderersEvent.AddLayers.class, event -> {
            for (PlayerSkin.Model skin : event.getSkins()) {
                if (event.getSkin(skin) instanceof PlayerRenderer renderer) renderer.addLayer(new WornPack(renderer));
            }
        });
    }

    static final class Renderer extends MobRenderer<Automaton, AutomatonModel> {
        Renderer(EntityRendererProvider.Context context) {
            super(context, new AutomatonModel(context.bakeLayer(AutomatonModel.LAYER)), 0.5F);
            addLayer(new Lenses(this));
        }

        @Override
        public ResourceLocation getTextureLocation(Automaton automaton) {
            return TEXTURE;
        }
    }

    /** The lenses and the gauge glow in the dark. */
    static final class Lenses extends EyesLayer<Automaton, AutomatonModel> {
        Lenses(RenderLayerParent<Automaton, AutomatonModel> parent) {
            super(parent);
        }

        @Override
        public RenderType renderType() {
            return GLOW;
        }
    }

    static final class BronzeRenderer extends MobRenderer<Automaton, BronzeGolemModel> {
        BronzeRenderer(EntityRendererProvider.Context context) {
            super(context, new BronzeGolemModel(context.bakeLayer(BronzeGolemModel.LAYER)), 0.9F);
            addLayer(new EyesLayer<>(this) {
                @Override
                public RenderType renderType() {
                    return BRONZE_GLOW;
                }
            });
        }

        @Override
        public ResourceLocation getTextureLocation(Automaton golem) {
            return BRONZE;
        }
    }

    /** A battery pack worn in the chest slot, drawn on the wearer's back. */
    static final class WornPack extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
        WornPack(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float swing, float amount,
                           float partial, float age, float headYaw, float headPitch) {
            if (!(player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof BatteryPackItem pack)) return;
            boolean large = pack.capacity() > 4;
            float scale = 0.75F, middle = large ? 7.5F / 16 : 5.5F / 16, front = large ? 4F / 16 : 5F / 16;
            pose.pushPose();
            getParentModel().body.translateAndRotate(pose);
            // the body's frame has y pointing down and the back at z = +2px; turn the block upright and set its case against the back
            pose.translate(0, 0, 2F / 16);
            pose.mulPose(Axis.ZP.rotationDegrees(180));
            pose.scale(scale, scale, scale);
            pose.translate(-0.5, -0.4 / scale - middle, -front);
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(pack.getBlock().defaultBlockState(), pose, buffers, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
    }
}
