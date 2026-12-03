package dev.astralindustries.client;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.fauna.PlanetFauna;
import dev.astralindustries.fauna.PlanetFaunaEntity;
import dev.astralindustries.fauna.PlanetSpecies;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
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
public final class PlanetFaunaRenderer
        extends MobRenderer<PlanetFaunaEntity, PlanetFaunaRenderer.State, PlanetFaunaRenderer.FaunaModel> {
    private final Identifier texture;

    private PlanetFaunaRenderer(EntityRendererProvider.Context context, PlanetSpecies species) {
        super(context, new FaunaModel(species), species.width() * 0.35F);
        texture = texture(species, "");
        Identifier lights = texture(species, "_lights");
        addLayer(new EyesLayer<>(this) {
            @Override public RenderType renderType() { return RenderTypes.eyes(lights); }
        });
    }

    private static Identifier texture(PlanetSpecies species, String suffix) {
        return Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "textures/entity/" + species.id() + suffix + ".png");
    }

    @Override public State createRenderState() { return new State(); }
    @Override public Identifier getTextureLocation(State state) { return texture; }

    @Override
    public void extractRenderState(PlanetFaunaEntity entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.alert = entity.isAggressive();
    }

    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        for (var species : PlanetSpecies.values()) {
            event.registerEntityRenderer(PlanetFauna.type(species), context -> new PlanetFaunaRenderer(context, species));
        }
    }

    static final class State extends LivingEntityRenderState {
        boolean alert;
    }

    static final class FaunaModel extends EntityModel<State> {
        private static final int SHELL = 0, SKIN = 80, DETAIL = 160, LIGHT = 224;
        private final PlanetSpecies species;
        private final ModelPart body;
        private final ModelPart head;
        private final ModelPart[] motion;

        FaunaModel(PlanetSpecies species) {
            super(layer(species).bakeRoot(), species == PlanetSpecies.AMBER_FLOATER
                    ? RenderTypes::entityTranslucent : RenderTypes::entityCutout);
            this.species = species;
            body = root().getChild("body");
            head = body.hasChild("head") ? body.getChild("head") : null;
            int moving = switch (species) {
                case BASALT_GRAZER, AMBER_FLOATER -> 4;
                case ICEBREAKER -> 6;
                case ICE_WARDEN -> 3;
            };
            motion = new ModelPart[moving];
            for (int i = 0; i < motion.length; i++) motion[i] = body.getChild("move" + i);
        }

        private static LayerDefinition layer(PlanetSpecies species) {
            var mesh = new MeshDefinition();
            switch (species) {
                case BASALT_GRAZER -> grazer(mesh.getRoot());
                case ICEBREAKER -> crawler(mesh.getRoot());
                case AMBER_FLOATER -> floater(mesh.getRoot());
                case ICE_WARDEN -> warden(mesh.getRoot());
            }
            return LayerDefinition.create(mesh, 256, 96);
        }

        private static CubeListBuilder box(int palette, float x, float y, float z, float w, float h, float d) {
            return CubeListBuilder.create().texOffs(palette, 0).addBox(x, y, z, w, h, d);
        }

        private static void grazer(PartDefinition root) {
            var body = root.addOrReplaceChild("body", box(SKIN, -7.5F, -4, -8, 15, 9, 17), PartPose.offset(0, 12, 2));
            body.addOrReplaceChild("carapace", box(SHELL, -7, -4, -6, 14, 4, 15)
                    .texOffs(SHELL, 45).addBox(-5, -7, -1, 10, 3, 10), PartPose.offset(0, -2, -2));
            for (int side : new int[]{-1, 1}) {
                for (int row = 0; row < 3; row++) {
                    body.addOrReplaceChild("plate" + side + "_" + row, box(SHELL, -3, -2, -3, 6, 3, 6),
                            PartPose.offsetAndRotation(side * 6, -3, -6 + row * 6, (row - 1) * 0.24F, 0, side * 0.43F));
                }
            }
            body.addOrReplaceChild("tail", box(SKIN, -2.5F, -1, 0, 5, 4, 6), PartPose.offsetAndRotation(0, 0, 7, -0.35F, 0, 0));
            var head = body.addOrReplaceChild("head", box(SKIN, -4, -4, -6, 8, 7, 7)
                    .texOffs(DETAIL, 0).addBox(-3.5F, -1, -10, 7, 5, 5),
                    PartPose.offsetAndRotation(0, 1, -7, 0.24F, 0, 0));
            addSideEyes(head, 4.05F, -1.7F, -4.2F);
            for (int i = 0; i < 4; i++) {
                int side = i % 2 == 0 ? -1 : 1;
                body.addOrReplaceChild("move" + i, box(SKIN, -2.1F, 0, -2.4F, 4, 7, 5)
                        .texOffs(DETAIL, 32).addBox(-2.1F, 5, -2.8F, 4, 4, 5),
                        PartPose.offset(side * 5.1F, 3, i < 2 ? -5 : 5));
            }
        }

        private static void crawler(PartDefinition root) {
            var body = root.addOrReplaceChild("body", box(SKIN, -7.5F, -3, -6, 15, 6, 13),
                    PartPose.offset(0, 13.4F, 1.5F));
            body.addOrReplaceChild("shell", box(SHELL, -9, -3, -7, 18, 3, 14)
                    .texOffs(SHELL, 44).addBox(-6, -5, -5, 12, 3, 10),
                    PartPose.offset(0, -1, 1));
            body.addOrReplaceChild("crack", box(LIGHT, -0.6F, -0.25F, -4, 1, 0.3F, 8),
                    PartPose.offsetAndRotation(-3, -6.05F, 1, 0, -0.35F, 0));
            var head = body.addOrReplaceChild("head", box(SHELL, -4.5F, -3, -5, 9, 5, 6)
                    .texOffs(LIGHT, 0).addBox(-3.3F, -0.5F, -5.22F, 2, 2, 0.4F)
                    .texOffs(LIGHT, 0).addBox(1.3F, -0.5F, -5.22F, 2, 2, 0.4F),
                    PartPose.offset(0, 1, -5));
            for (int side : new int[]{-1, 1}) {
                head.addOrReplaceChild("jaw" + side, box(DETAIL, -0.8F, 0, -3, 2, 2, 3),
                        PartPose.offset(side * 3.5F, 1.7F, -3.8F));
            }
            for (int i = 0; i < 6; i++) {
                int side = i % 2 == 0 ? -1 : 1;
                int row = i / 2;
                var joint = body.addOrReplaceChild("move" + i, box(SHELL, -1.35F, -1, -1.4F, 3, 6, 3),
                        PartPose.offsetAndRotation(side * 6.4F, 2, -5 + row * 5, -0.34F + row * 0.32F, 0, -side * 0.91F));
                joint.addOrReplaceChild("foot", box(DETAIL, -1.1F, 0, -1.2F, 2, 7, 2),
                        PartPose.offsetAndRotation(0, 4.9F, 0, 0.05F, 0, side * 0.64F));
            }
        }

        private static void floater(PartDefinition root) {
            var body = root.addOrReplaceChild("body", box(LIGHT, -2, -5, -2, 4, 11, 4), PartPose.offset(0, 10, 0));
            for (int i = 0; i < 3; i++) {
                float half = 6.8F + i * 0.52F;
                var veil = box(SHELL, -half, -3, -half, half * 2, 3, half * 2)
                        .texOffs(DETAIL, 0).addBox(-half - 0.45F, 0, -half - 0.45F, half * 2 + 0.9F, 1.4F, half * 2 + 0.9F);
                if (i == 0) veil.texOffs(SKIN, 32).addBox(-4.9F, -5.5F, -4.9F, 9.8F, 3, 9.8F);
                body.addOrReplaceChild("veil" + i, veil, PartPose.offset(0, -3.5F + i * 5, 0));
            }
            for (int i = 0; i < 4; i++) {
                body.addOrReplaceChild("move" + i, box(SKIN, -0.7F, 0, -0.7F, 1.4F, 6 + i % 2, 1.4F)
                        .texOffs(LIGHT, 20).addBox(-0.45F, 5 + i % 2, -0.45F, 0.9F, 2, 0.9F),
                        PartPose.offset((i % 2 == 0 ? -1 : 1) * 2.7F, 7.5F, (i < 2 ? -1 : 1) * 2.2F));
            }
        }

        private static void warden(PartDefinition root) {
            var body = root.addOrReplaceChild("body", box(SKIN, -7, -8, -6, 14, 12, 14), PartPose.offset(0, 18, 2));
            body.addOrReplaceChild("move0", box(SKIN, -5.5F, -6, -3, 11, 8, 10),
                    PartPose.offsetAndRotation(0, -1, 7, -0.44F, 0, 0));
            var back = body.addOrReplaceChild("move1", box(SKIN, -4, -4, -2, 8, 5, 7),
                    PartPose.offsetAndRotation(0, 0, 12, -0.37F, 0, 0));
            back.addOrReplaceChild("tail", box(DETAIL, -2.5F, -2, -1, 5, 4, 5), PartPose.offset(0, 1, 5));
            var neck = body.addOrReplaceChild("move2", box(SKIN, -5.8F, -11, -5.4F, 12, 12, 10),
                    PartPose.offsetAndRotation(0, -2, -4, 0.34F, 0, 0));
            var head = body.addOrReplaceChild("head", box(SKIN, -5.5F, -4, -7, 11, 7, 9)
                    .texOffs(DETAIL, 45).addBox(-4, -1.8F, -10, 8, 3.5F, 6), PartPose.offset(0, -12, -5));
            for (int side : new int[]{-1, 1}) {
                head.addOrReplaceChild("horn" + side, box(DETAIL, -1.7F, -6, -0.8F, 3, 7, 3),
                        PartPose.offsetAndRotation(side * 4.5F, -2, -3, -0.6F, 0, side * 0.68F));
            }
            addSideEyes(head, 5.55F, -1.6F, -5.5F);
            for (int i = 0; i < 5; i++) {
                float side = (i % 2 == 0 ? -1 : 1) * 3.5F;
                var parent = i < 2 ? neck : body;
                parent.addOrReplaceChild("crystal" + i, box(SHELL, -1.9F, -7, -2, 4, 8, 4)
                        .texOffs(SHELL, 38).addBox(-1, -9, -1, 2, 3, 2),
                        PartPose.offsetAndRotation(side, i < 2 ? -8.6F : -7F, i < 2 ? 2 + i : i * 2 - 5,
                                -0.48F, 0, side * 0.13F));
            }
        }

        private static void addSideEyes(PartDefinition head, float x, float y, float z) {
            for (int side : new int[]{-1, 1}) {
                head.addOrReplaceChild("eye" + side, box(LIGHT, -0.25F, 0, 0, 0.5F, 2, 2),
                        PartPose.offset(side * x, y, z));
            }
        }

        @Override public void setupAnim(State state) {
            super.setupAnim(state);
            float age = state.ageInTicks;
            float stride = state.walkAnimationSpeed;
            if (head != null) {
                head.yRot += state.yRot * Mth.DEG_TO_RAD * 0.65F;
                head.xRot += state.xRot * Mth.DEG_TO_RAD * 0.35F;
            }
            switch (species) {
                case BASALT_GRAZER, ICEBREAKER -> {
                    float tempo = species == PlanetSpecies.ICEBREAKER ? 1.28F : 0.92F;
                    for (int i = 0; i < motion.length; i++) {
                        float phase = state.walkAnimationPos * tempo + ((i + i / 2) % 2) * Mth.PI;
                        motion[i].xRot += Mth.cos(phase) * stride * 0.55F;
                        if (motion[i].hasChild("foot")) {
                            motion[i].getChild("foot").xRot += Math.max(0, Mth.sin(phase)) * stride * 0.48F;
                        }
                    }
                    head.xRot += species == PlanetSpecies.BASALT_GRAZER
                            ? Math.max(0, Mth.sin(age * 0.07F)) * (1 - Math.min(1, stride)) * 0.28F
                            : state.alert ? -0.25F : 0;
                }
                case AMBER_FLOATER -> {
                    body.y += Mth.sin(age * 0.13F) * 1.7F;
                    for (int i = 0; i < 3; i++) {
                        float pulse = 1.0F + 0.1F * Mth.sin(age * 0.18F - i * 0.72F);
                        ModelPart veil = body.getChild("veil" + i);
                        veil.xScale *= pulse;
                        veil.zScale *= pulse;
                    }
                    for (int i = 0; i < motion.length; i++) {
                        motion[i].xRot += Mth.sin(age * 0.18F + i) * 0.27F;
                        motion[i].zRot += Mth.cos(age * 0.14F + i) * 0.30F;
                    }
                }
                case ICE_WARDEN -> {
                    float wave = age * 0.18F + state.walkAnimationPos * 0.55F;
                    for (int i = 0; i < motion.length; i++) motion[i].yRot += Mth.sin(wave - i) * (0.07F + stride * 0.36F);
                    head.y += state.alert ? -1.2F : Mth.sin(age * 0.08F) * 0.4F;
                    head.xRot += state.alert ? -0.18F : 0.05F;
                }
            }
        }
    }
}
