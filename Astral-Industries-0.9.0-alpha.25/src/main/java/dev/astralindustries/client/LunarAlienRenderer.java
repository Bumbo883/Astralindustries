package dev.astralindustries.client;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.moon.LunarAlienEntity;
import dev.astralindustries.registry.Machines;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID, value = Dist.CLIENT)
public final class LunarAlienRenderer extends MobRenderer<LunarAlienEntity, LivingEntityRenderState, LunarAlienRenderer.AlienModel> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,
            "textures/entity/lunar_alien.png");
    private static final Identifier EYES = Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,
            "textures/entity/lunar_alien_eyes.png");

    public LunarAlienRenderer(EntityRendererProvider.Context context) {
        super(context, new AlienModel(), 0.5F);
        addLayer(new EyesLayer<>(this) {
            @Override public RenderType renderType() {
                return RenderTypes.eyes(EYES);
            }
        });
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    @Override
    public Identifier getTextureLocation(LivingEntityRenderState state) {
        return TEXTURE;
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(Machines.LUNAR_ALIEN.get(), LunarAlienRenderer::new);
    }

    static final class AlienModel extends EntityModel<LivingEntityRenderState> {
        private final ModelPart head;
        private final ModelPart crest;
        private final ModelPart[] legs = new ModelPart[6];
        private final ModelPart[] feet = new ModelPart[6];

        AlienModel() {
            super(createLayer().bakeRoot());
            head = root().getChild("head");
            crest = root().getChild("crest");
            for (int i = 0; i < legs.length; i++) {
                legs[i] = root().getChild("leg" + i);
                feet[i] = legs[i].getChild("foot");
            }
        }

        private static LayerDefinition createLayer() {
            var mesh = new MeshDefinition();
            var root = mesh.getRoot();
            root.addOrReplaceChild("body", CubeListBuilder.create()
                    .texOffs(0, 0).addBox(-5, -4, -5, 10, 7, 14)
                    .texOffs(0, 25).addBox(-5.6F, -6, -2, 11, 3, 8)
                    .texOffs(51, 24).addBox(-3.4F, -4, 8, 7, 5, 5)
                    .texOffs(51, 37).addBox(-2, -4, 12, 4, 4, 5),
                    PartPose.offset(0, 12, 0));
            var crest = root.addOrReplaceChild("crest", CubeListBuilder.create()
                    .texOffs(0, 42).addBox(-1.5F, -5, -4, 3, 5, 8)
                    .texOffs(24, 42).addBox(-1, -3, 4, 2, 4, 6),
                    PartPose.offsetAndRotation(0, 7, 2, -0.22F, 0, 0));
            crest.addOrReplaceChild("spines", CubeListBuilder.create()
                    .texOffs(48, 49).addBox(-5, -3, -1.5F, 2, 4, 3)
                    .texOffs(48, 49).addBox(3, -3, -1.5F, 2, 4, 3),
                    PartPose.offset(0, 0, 3));
            var head = root.addOrReplaceChild("head", CubeListBuilder.create()
                    .texOffs(51, 0).addBox(-4, -4, -7, 8, 7, 7)
                    .texOffs(82, 0).addBox(-3, -3, -9, 6, 5, 3)
                    .texOffs(106, 0).addBox(-3.1F, -2, -9.1F, 6, 2, 1)
                    .texOffs(82, 12).addBox(-3, 1, -9.3F, 6, 2, 4),
                    PartPose.offset(0, 10, -4));
            for (int side : new int[]{-1, 1}) {
                head.addOrReplaceChild("horn" + side, CubeListBuilder.create()
                        .texOffs(102, 14).addBox(-1, -6, -1, 2, 7, 2)
                        .texOffs(115, 14).addBox(-0.5F, -8, -0.5F, 1, 2, 1),
                        PartPose.offsetAndRotation(side * 3.4F, -2, -2.3F, -0.38F, 0, side * 0.48F));
            }
            for (int i = 0; i < 6; i++) {
                int side = i % 2 == 0 ? -1 : 1;
                boolean front = i < 2;
                var leg = root.addOrReplaceChild("leg" + i, CubeListBuilder.create()
                        .texOffs(0, 64).addBox(-1.5F, -1, -1.5F, 3, 7, 3),
                        PartPose.offsetAndRotation(side * 4.35F, 13.4F, -4 + 5 * (i / 2),
                                front ? -0.44F : 0.2F, 0, -side * 0.68F));
                leg.addOrReplaceChild("foot", CubeListBuilder.create()
                        .texOffs(16, 64).addBox(-1.05F, 0, -1.1F, 2, 5, 2)
                        .texOffs(30, 64).addBox(-1, 4, front ? -4 : -2.6F, 2, 2, front ? 4 : 3),
                        PartPose.offsetAndRotation(0, 5.5F, 0, front ? 0.67F : -0.31F, 0, side * 0.9F));
            }
            return LayerDefinition.create(mesh, 128, 128);
        }

        @Override
        public void setupAnim(LivingEntityRenderState state) {
            super.setupAnim(state);
            head.yRot = state.yRot * Mth.DEG_TO_RAD;
            head.xRot = state.xRot * Mth.DEG_TO_RAD * 0.5F;
            crest.xRot += Mth.sin(state.ageInTicks * 0.11F) * 0.10F;
            for (int i = 0; i < legs.length; i++) {
                float phase = state.walkAnimationPos * 0.91F + ((i + i / 2) % 2) * Mth.PI;
                legs[i].xRot += Mth.cos(phase) * state.walkAnimationSpeed * 0.52F;
                feet[i].xRot += Math.max(0, Mth.sin(phase)) * state.walkAnimationSpeed * 0.6F;
            }
        }
    }
}
