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
        // Sentinel visor lives in the body texture (cyan rest / amber alert variants) — no eyes layer.
        if (species != PlanetSpecies.LUNAR_SENTINEL) {
            Identifier lights = texture(species, "_lights");
            addLayer(new EyesLayer<>(this) {
                @Override public RenderType renderType() { return RenderTypes.eyes(lights); }
            });
        }
    }

    private static Identifier texture(PlanetSpecies species, String suffix) {
        return Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "textures/entity/" + species.id() + suffix + ".png");
    }

    @Override public State createRenderState() { return new State(); }
    @Override public Identifier getTextureLocation(State state) {
        // Sentinel visor: cyan at rest, amber on alert (separate baked texture, same geometry).
        return state.alert && state.species == PlanetSpecies.LUNAR_SENTINEL
                ? Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,
                        "textures/entity/lunar_sentinel_alert.png")
                : texture;
    }

    @Override
    public void extractRenderState(PlanetFaunaEntity entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.species = entity.species();
        state.dim = entity.isDim();
        state.alert = entity.isAlert() || (state.species != PlanetSpecies.DUNE_BURROWER
                && state.species != PlanetSpecies.CRIMSON_STALKER && state.species != PlanetSpecies.VAULT_CUSTODIAN
                && (entity.isAggressive() || entity.getTarget() != null));
    }

    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        for (var species : PlanetSpecies.values()) {
            event.registerEntityRenderer(PlanetFauna.type(species), context -> new PlanetFaunaRenderer(context, species));
        }
    }

    static final class State extends LivingEntityRenderState {
        boolean alert;
        boolean dim;
        PlanetSpecies species;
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
                case BASALT_GRAZER, AMBER_FLOATER, REGOLITH_CRAWLER, LUNAR_SENTINEL, CRIMSON_STALKER -> 4;
                case CRYOLUME, ABYSSAL_HUNTER, VAULT_CUSTODIAN -> 4;
                case ICEBREAKER, DUNE_BURROWER -> 6;
                case ICE_WARDEN -> 3;
            };
            motion = new ModelPart[moving];
            for (int i = 0; i < motion.length; i++) motion[i] = body.getChild("move" + i);
        }

        private static LayerDefinition layer(PlanetSpecies species) {
            var mesh = new MeshDefinition();
            switch (species) {
                case BASALT_GRAZER -> grazer(mesh.getRoot());
                case DUNE_BURROWER -> burrower(mesh.getRoot());
                case CRIMSON_STALKER -> stalker(mesh.getRoot());
                case ICEBREAKER -> crawler(mesh.getRoot());
                case AMBER_FLOATER -> floater(mesh.getRoot());
                case ICE_WARDEN -> warden(mesh.getRoot());
                case REGOLITH_CRAWLER -> regolith(mesh.getRoot());
                case LUNAR_SENTINEL -> sentinel(mesh.getRoot());
                case CRYOLUME -> cryolume(mesh.getRoot());
                case ABYSSAL_HUNTER -> hunter(mesh.getRoot()); case VAULT_CUSTODIAN -> custodian(mesh.getRoot());
            }
            return LayerDefinition.create(mesh, 256, 96);
        }

        private static CubeListBuilder box(int palette, float x, float y, float z, float w, float h, float d) {
            return CubeListBuilder.create().texOffs(palette, 0).addBox(x, y, z, w, h, d);
        }

        private static void burrower(PartDefinition root) {
            // Rust body under sand-ochre segmented plates (board 05).
            // Plates start 0.2 ahead of the body front face: shared z=-8 plane would z-fight.
            var body = root.addOrReplaceChild("body", box(DETAIL, -6, -5, -8, 12, 7, 17), PartPose.offset(0, 19, 1));
            for (int i = 0; i < 4; i++) {
                int w = 18 - i;
                float z = -8.2F + i * 4.4F;
                body.addOrReplaceChild("plate" + i, box(SHELL, -w / 2f, -7 + i * 0.6F, z, w, 4, 3.6F), PartPose.ZERO);
                for (int side : new int[]{-1, 1}) {
                    body.addOrReplaceChild("skirt" + i + "_" + side,
                            box(SHELL, -2, -2, 0, 4, 5, 3.6F),
                            PartPose.offsetAndRotation(side * (w / 2f - 1), -3 + i * 0.6F, z + 0.2F, 0, 0, side * 0.42F));
                }
            }
            // Head sits 0.2 up so its bottom face is not flush with the body bottom (y=2).
            var head = body.addOrReplaceChild("head", box(DETAIL, -5, -3, -7, 10, 5, 8),
                    PartPose.offset(0, -0.2F, -7));
            // Wide flat dark shovel, dipped toward the sand.
            head.addOrReplaceChild("shovel", box(SKIN, -8, 0, -11, 16, 2, 6),
                    PartPose.offsetAndRotation(0, 0, -1, 0.22F, 0, 0));
            // Brow front 0.2 proud of the head front face (shared z=-7 plane would z-fight).
            head.addOrReplaceChild("brow", box(DETAIL, -6, -4, -7.2F, 12, 2, 4.2F), PartPose.ZERO);
            for (int side : new int[]{-1, 1}) {
                // Outer eye faces inset 0.2 from the head sides (flush x=+-5 would z-fight).
                head.addOrReplaceChild("eye" + side, box(LIGHT, side * 4.1F - 0.7F, -2, -7.2F, 1.4F, 1, 1), PartPose.ZERO);
            }
            marsLegs(body, 3, 4, 3, 4.5F, DETAIL, SKIN);
        }

        private static void stalker(PartDefinition root) {
            var body = root.addOrReplaceChild("body", box(SKIN, -6, -6, -9, 12, 10, 18), PartPose.offset(0, 15, 2));
            // Faceted overlapping crimson plates: angled shoulder guards and stepped back plates (board 06).
            for (int side : new int[]{-1, 1}) {
                body.addOrReplaceChild("shoulder" + side, box(SHELL, -3.5F, -3, -4, 7, 7, 9),
                        PartPose.offsetAndRotation(side * 7, -7, -5, 0, 0, side * 0.38F));
            }
            body.addOrReplaceChild("back1", box(SHELL, -7, -12, -9, 14, 4, 6), PartPose.ZERO);
            body.addOrReplaceChild("back2", box(SHELL, -6, -13, -3, 12, 4, 6),
                    PartPose.offsetAndRotation(0, 0, 0, 0.12F, 0, 0));
            body.addOrReplaceChild("back3", box(SHELL, -5, -12, 3, 10, 4, 6),
                    PartPose.offsetAndRotation(0, 0, 0, 0.2F, 0, 0));
            var tail = body.addOrReplaceChild("tail", box(DETAIL, -2, -2, 0, 4, 4, 6),
                    PartPose.offsetAndRotation(0, -2, 8, 0.36F, 0, 0));
            tail.addOrReplaceChild("tip", box(SHELL, -2.5F, -1, 5, 5, 3, 3), PartPose.ZERO);
            var head = body.addOrReplaceChild("head", box(SKIN, -5, -5, -8, 10, 8, 9), PartPose.offset(0, -1, -9));
            // Broad tapered muzzle low under the crimson brow plate; indigo eyes recessed beneath it.
            head.addOrReplaceChild("muzzle", box(DETAIL, -3.5F, -2, -6, 7, 4, 5), PartPose.offset(0, 2, -8));
            head.addOrReplaceChild("jaw", box(DETAIL, -3.5F, 3, -5, 7, 2, 4), PartPose.offset(0, 1, -8));
            // Visor plate 0.2 proud of the head on top/front faces: sharing y=-5 / z=-8
            // with the head caused red/black z-fighting on the brow (screenshot 10).
            head.addOrReplaceChild("visor", box(SHELL, -6, -5.2F, -8.2F, 12, 2.2F, 5.2F), PartPose.ZERO);
            for (int side : new int[]{-1, 1}) {
                head.addOrReplaceChild("eye" + side, box(LIGHT, side * 3 - 1.5F, -2, -8.2F, 3, 1, 1), PartPose.ZERO);
            }
            marsLegs(body, 2, 6, 4, 5, SKIN, DETAIL);
        }

        private static void marsLegs(PartDefinition body, int pairs, int upperLength, int lowerLength,
                                     float width, int legPalette, int footPalette) {
            for (int row = 0; row < pairs; row++) for (int side = 0; side < 2; side++) {
                int direction = side * 2 - 1;
                var leg = body.addOrReplaceChild("move" + (row * 2 + side),
                        box(legPalette, -width / 2, 0, -2, width, upperLength, 4),
                        PartPose.offsetAndRotation(direction * (width / 2 + 4), 0, -6 + row * (12f / (pairs - 1)), 0, 0, -direction * 0.28F));
                leg.addOrReplaceChild("foot", box(footPalette, -width / 2, 0, -3, width, lowerLength, 5),
                        PartPose.offsetAndRotation(0, upperLength - 1, 0, 0.13F, 0, direction * 0.24F));
            }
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

        /**
         * Regolith Crawler (R1 board): wide low rock — irregular inclined base, faceted shoulder
         * band, contiguous offset steps, an inclined frontal plate covering the recessed head,
         * and exactly four stout graphite feet that fold away under the skirt at rest.
         */
        private static void regolith(PartDefinition root) {
            var body = root.addOrReplaceChild("body", box(SHELL, -9, -1, -10, 18, 4, 19), PartPose.offset(0, 14, 0));
            // Irregular inclined base skirt (front-left slab kicked outward/down).
            body.addOrReplaceChild("skirtL", box(SHELL, -4, -2, -6, 8, 3, 12),
                    PartPose.offsetAndRotation(-7, 1, -1, 0.18F, 0.12F, 0.30F));
            body.addOrReplaceChild("skirtR", box(SHELL, -4, -2, -6, 8, 3, 12),
                    PartPose.offsetAndRotation(7, 1.5F, 0, -0.10F, -0.20F, -0.22F));
            // Contiguous offset steps (alternating sizes/positions — rock, not a pyramid).
            body.addOrReplaceChild("stepMid", box(SHELL, -7, -4, -7, 14, 3, 15)
                    .texOffs(SHELL, 44).addBox(-4.5F, -3, -2, 9, 3, 7), PartPose.offset(1, 0, 1));
            body.addOrReplaceChild("stepTop", box(SHELL, -3, -6.5F, -2.5F, 6.5F, 2.5F, 5.5F),
                    PartPose.offsetAndRotation(-2, -1, 2.5F, 0, 0.22F, 0.07F));
            // Faceted shoulder band across the front.
            body.addOrReplaceChild("shoulderL", box(SHELL, -3.5F, -2, -1, 7, 4, 2.5F),
                    PartPose.offsetAndRotation(-4.5F, -2, -9, -0.5F, 0.35F, 0.18F));
            body.addOrReplaceChild("shoulderR", box(SHELL, -3, -2, -1, 6, 4, 2.5F),
                    PartPose.offsetAndRotation(4.5F, -2.5F, -9, -0.38F, -0.3F, -0.14F));
            // Inclined frontal plate covering the head like a brow slab.
            body.addOrReplaceChild("browPlate", box(SHELL, -5, -2.5F, -1, 10, 5, 2),
                    PartPose.offsetAndRotation(0, -1, -10, -0.52F, 0, 0.04F));
            // Recessed head under the plate, with small soft amber eyes (~1/10 head width each).
            body.addOrReplaceChild("head", box(DETAIL, -3.5F, -1.5F, -2, 7, 3, 3.5F)
                    .texOffs(LIGHT, 0).addBox(-2.4F, -0.6F, -2.2F, 0.9F, 0.9F, 0.4F)
                    .texOffs(LIGHT, 0).addBox(1.5F, -0.6F, -2.2F, 0.9F, 0.9F, 0.4F),
                    PartPose.offset(0, 2.5F, -9));
            for (int i = 0; i < 4; i++) {
                int side = i % 2 == 0 ? -1 : 1;
                var leg = body.addOrReplaceChild("move" + i, box(DETAIL, -1.8F, 0, -2, 3.6F, 5, 4),
                        PartPose.offset(side * 6.5F, 3, i < 2 ? -5.5F : 5.5F));
                leg.addOrReplaceChild("foot", box(DETAIL, -2, 4.5F, -2.4F, 4, 2, 4.8F),
                        PartPose.offset(0, 0, -0.4F));
            }
        }

        /**
         * Lunar Sentinel (R1 board): dark faceted armor tapering to the waist around a rounded
         * voxel core; inclined dome helmet with distinct chin, narrow black shoulder-wide band,
         * small inset square visor, always-amber reactor bars, graphite arms (copper only at
         * cuffs), green oxidized-copper knee plates and visible graphite boots.
         */
        private static void custodian(PartDefinition root) {
            // Tapered armour, faceted shoulders and exposed mechanical joints.
            var body = root.addOrReplaceChild("body", box(DETAIL,-4.7F,-40,-4.6F,9.4F,22,9.2F),PartPose.offset(0,24,0));
            body.addOrReplaceChild("collar",box(SHELL,-7.5F,-43,-5.1F,15,4,10.2F),PartPose.ZERO);
            body.addOrReplaceChild("waist",box(DETAIL,-3.6F,-25,-3.7F,7.2F,7,7.4F),PartPose.ZERO);
            body.addOrReplaceChild("pelvis",box(SHELL,-5.8F,-20,-4.8F,11.6F,3.5F,9.6F),PartPose.ZERO);
            body.addOrReplaceChild("reactor",box(DETAIL,-2.6F,-36,-6.5F,5.2F,8,2.4F),PartPose.ZERO);
            body.addOrReplaceChild("chest_light",box(LIGHT,-1.05F,-34.5F,-6.85F,2.1F,5,0.45F),PartPose.ZERO);
            body.addOrReplaceChild("spine",box(DETAIL,-2.8F,-40,4.2F,5.6F,18,2.5F),PartPose.ZERO);
            var head=body.addOrReplaceChild("head",box(DETAIL,-4.9F,-7,-5.1F,9.8F,10,9),PartPose.offset(0,-40,-1));
            head.addOrReplaceChild("helmet_crown",box(SHELL,-4.7F,-8,-4.8F,9.4F,2.5F,9.4F),PartPose.ZERO);
            head.addOrReplaceChild("brow",box(SHELL,-4.9F,-5.5F,-5.8F,9.8F,2,3),PartPose.offsetAndRotation(0,0,0,-0.1F,0,0));
            head.addOrReplaceChild("visor_recess",box(DETAIL,-3.9F,-3.5F,-5.45F,7.8F,5.4F,0.85F),PartPose.ZERO);
            head.addOrReplaceChild("optic",box(LIGHT,-2.5F,-2.5F,-5.8F,5,2.8F,0.5F),PartPose.ZERO);
            head.addOrReplaceChild("chin",box(SHELL,-3.7F,1.8F,-5.35F,7.4F,1.8F,7.5F),PartPose.ZERO);
            for(int i=0;i<2;i++){
                int side=i==0?-1:1;
                body.addOrReplaceChild("chest"+i,box(SHELL,-3,-5,-1.6F,6,11,3.2F),
                        PartPose.offsetAndRotation(side*5.4F,-36,-5.2F,0.07F,side*0.18F,side*0.31F));
                body.addOrReplaceChild("rib"+i,box(SHELL,-2,-3,-1.6F,4,6.5F,3.2F),
                        PartPose.offsetAndRotation(side*4.1F,-27,-4.2F,0,side*0.18F,side*0.23F));
                body.addOrReplaceChild("back_vent"+i,box(SHELL,-2.8F,-4,-1.4F,5.6F,9,3.4F),
                        PartPose.offsetAndRotation(side*4.7F,-35,5,0.09F,0,side*0.21F));
                head.addOrReplaceChild("helmet_cheek"+i,box(SHELL,-1.6F,-3.6F,-4.6F,3.2F,7.2F,8.7F),
                        PartPose.offsetAndRotation(side*4.5F,-1,0,0,side*0.11F,-side*0.23F));
                var leg=body.addOrReplaceChild("move"+i,box(DETAIL,-2.6F,0,-2.7F,5.2F,15,5.4F),PartPose.offset(side*4.1F,-18,0));
                leg.addOrReplaceChild("thigh",box(SHELL,-3.2F,-0.5F,-3.25F,6.4F,6.2F,6.5F),PartPose.offsetAndRotation(0,0,0,0,0,side*0.12F));
                leg.addOrReplaceChild("knee",box(DETAIL,-3,6,-4.1F,6,3.6F,2.3F),PartPose.ZERO);
                leg.addOrReplaceChild("knee_guard",box(SHELL,-2.3F,7,-4.65F,4.6F,3.4F,1.25F),PartPose.offsetAndRotation(0,0,0,0.16F,0,0));
                leg.addOrReplaceChild("shin",box(SHELL,-3.3F,-2,-3.6F,6.6F,6.2F,6.8F),PartPose.offsetAndRotation(0,11,0,-0.12F,0,-side*0.11F));
                leg.addOrReplaceChild("foot",box(DETAIL,-3.7F,14.7F,-5.1F,7.4F,3.3F,9.3F),PartPose.ZERO);
                leg.addOrReplaceChild("toe",box(SKIN,-3.3F,15.4F,-6,6.6F,2.4F,3.1F),PartPose.ZERO);
                leg.addOrReplaceChild("frost",box(SKIN,-1.2F,12,-4.0F,2.4F,3.4F,1.1F),PartPose.offset(side*1.5F,0,0));
                var arm=body.addOrReplaceChild("move"+(i+2),box(DETAIL,-2.2F,0,-2.55F,4.4F,19,5.1F),
                        PartPose.offsetAndRotation(side*11.1F,-39,0,0,0,-side*0.075F));
                var shoulder=arm.addOrReplaceChild("shoulder",box(SHELL,-3.8F,-5,-4.4F,7.6F,8.5F,8.8F),
                        PartPose.offsetAndRotation(side*0.35F,0,0,0,0,-side*0.29F));
                shoulder.addOrReplaceChild("warning_stripe",CubeListBuilder.create().texOffs(0,64).addBox(-3.15F,-0.5F,-4.75F,6.3F,3.1F,0.45F),PartPose.ZERO);
                shoulder.addOrReplaceChild("outer_edge",box(SHELL,-1.5F,-4,-3.7F,3,7.3F,7.2F),PartPose.offset(side*3.4F,-0.8F,0));
                arm.addOrReplaceChild("elbow",box(DETAIL,-2.75F,7,-3.05F,5.5F,4.2F,6.1F),PartPose.ZERO);
                arm.addOrReplaceChild("hydraulic",box(DETAIL,-1.15F,8,-3.35F,2.3F,6,1.1F),PartPose.offset(side*2.35F,0,0));
                arm.addOrReplaceChild("hydraulic_light",box(LIGHT,-0.7F,9,-3.5F,1.4F,3.6F,0.4F),PartPose.ZERO);
                var forearm=arm.addOrReplaceChild("forearm",box(SHELL,-3.2F,-1,-3.65F,6.4F,7.8F,7.3F),
                        PartPose.offsetAndRotation(side*0.35F,13,0,-0.12F,0,side*0.10F));
                forearm.addOrReplaceChild("bracer",box(DETAIL,-2.15F,0,-4.15F,4.3F,5.8F,1.1F),PartPose.ZERO);
                forearm.addOrReplaceChild("status_light",box(LIGHT,-0.7F,0.8F,-4.45F,1.4F,3.2F,0.5F),PartPose.ZERO);
                arm.addOrReplaceChild("gauntlet",box(DETAIL,-2.6F,20,-3.3F,5.2F,4,6.6F),PartPose.ZERO);
                arm.addOrReplaceChild("frost_plate",box(SKIN,-3.1F,17,-4F,2.1F,3.4F,0.9F),PartPose.offset(side*0.35F,0,0));
            }
        }
        private static void sentinel(PartDefinition root) {
            var body = root.addOrReplaceChild("body", box(SKIN, -6, -6, -4.5F, 12, 7, 9), PartPose.offset(0, 14, 0));
            // Tapered torso stack (wide chest -> narrow waist) + back plate.
            body.addOrReplaceChild("chest", box(SKIN, -7, -9, -5, 14, 4, 10), PartPose.offset(0, -1, 0));
            body.addOrReplaceChild("waist", box(SKIN, -4, -2, -3.4F, 8, 3.8F, 6.8F), PartPose.offset(0, 2, 0));
            body.addOrReplaceChild("backPlate", box(SHELL, -6, -8, 4.2F, 12, 9, 1.8F),
                    PartPose.offsetAndRotation(0, -1, 0.5F, 0.10F, 0, 0));
            // Reactor plate: two ALWAYS-amber bars (LIGHT rows >=16 are amber in both textures).
            body.addOrReplaceChild("reactor", box(DETAIL, -2.5F, -4, -5.4F, 5, 5, 0.8F)
                    .texOffs(LIGHT, 32).addBox(-1.5F, -3.2F, -5.9F, 3, 1, 0.4F)
                    .texOffs(LIGHT, 32).addBox(-1.5F, -1.2F, -5.9F, 3, 1, 0.4F),
                    PartPose.offset(0, -3, 0));
            // Inclined dome helmet with distinct chin; small inset square visor on the black band.
            var head = body.addOrReplaceChild("head", box(SKIN, -6.5F, -4, -4.1F, 13, 6, 8.6F)
                    .texOffs(SKIN, 45).addBox(-4.5F, -5.8F, -3.6F, 9, 2.2F, 7.2F),
                    PartPose.offset(0, -10, 0));
            head.addOrReplaceChild("visorBand", box(SHELL, -6.1F, -2.5F, -4.33F, 12.2F, 2.5F, 0.5F),
                    PartPose.ZERO);
            head.addOrReplaceChild("visor", box(LIGHT, -1.12F, -2.38F, -4.48F, 2.24F, 2.24F, 0.2F),
                    PartPose.offset(0, 0, 0));
            head.addOrReplaceChild("helmetBrow", box(SKIN, -6.45F, -4, -5.2F, 12.9F, 1.6F, 2), PartPose.ZERO);
            head.addOrReplaceChild("chin", box(SKIN, -5.8F, 0, -5.05F, 11.6F, 1.9F, 2), PartPose.ZERO);
            // Oxidized-copper shoulder pauldrons; right carries a small riveted repair patch.
            for (int side : new int[]{-1, 1}) {
                var shoulder = body.addOrReplaceChild("shoulder" + side, box(DETAIL, -2.8F, -2.8F, -3.2F, 5.6F, 5.6F, 6.4F),
                        PartPose.offset(side * 9, -8, 0));
                if (side > 0) {
                    var patch = shoulder.addOrReplaceChild("patch", box(SKIN, -1.4F, -1.4F, -3.5F, 2.8F, 2.8F, 0.6F),
                            PartPose.offset(0, 0, 0));
                    for (int r = 0; r < 3; r++) {
                        patch.addOrReplaceChild("rivet" + r, box(DETAIL, -0.3F, -0.3F, -0.4F, 0.6F, 0.6F, 0.4F),
                                PartPose.offset(-1 + r, -1 + (r % 2) * 2, 0));
                    }
                }
            }
            // Two short graphite arms (move2/move3) with copper cuffs; crossed forward at rest (anim).
            for (int i = 0; i < 2; i++) {
                int side = i == 0 ? -1 : 1;
                var arm = body.addOrReplaceChild("move" + (i + 2), box(SHELL, -1.4F, 0, -1.4F, 2.8F, 6, 2.8F),
                        PartPose.offset(side * 9.5F, -5, 0));
                arm.addOrReplaceChild("forearm", box(SKIN, -1.3F, 0, -1.3F, 2.6F, 5, 2.6F)
                        .texOffs(DETAIL, 32).addBox(-1.4F, 3.5F, -1.4F, 2.8F, 1.6F, 2.8F),
                        PartPose.offsetAndRotation(0, 6, 0, 0.35F, 0, 0));
            }
            // Two squat legs (move0/move1): graphite thighs, oxidized-copper knees, long graphite boots.
            for (int i = 0; i < 2; i++) {
                int side = i == 0 ? -1 : 1;
                var leg = body.addOrReplaceChild("move" + i, box(SHELL, -1.8F, 0, -1.8F, 3.6F, 4, 3.6F),
                        PartPose.offset(side * 3.5F, 4, 0));
                leg.addOrReplaceChild("knee", box(DETAIL, -2, 2.4F, -3.0F, 4, 2.4F, 4.2F),
                        PartPose.offset(0, 0, 0));
                leg.addOrReplaceChild("foot", box(SHELL, -2.3F, 4.8F, -4.1F, 4.6F, 1.5F, 6.9F),
                        PartPose.offset(0, 0, 0));
            }
        }

        private static void addSideEyes(PartDefinition head, float x, float y, float z) {
            for (int side : new int[]{-1, 1}) {
                head.addOrReplaceChild("eye" + side, box(LIGHT, -0.25F, 0, 0, 0.5F, 2, 2),
                        PartPose.offset(side * x, y, z));
            }
        }

        private static void cryolume(PartDefinition root) {
            // Translucent bell (side / three-quarter boards) with four thin tentacles and glowing eyes.
            var body = root.addOrReplaceChild("body", box(SKIN, -11, -13, -11, 22, 11, 22)
                    .texOffs(SKIN, 32).addBox(-9, -10, -9, 18, 8, 18), PartPose.offset(0, 21, 0));
            body.addOrReplaceChild("eyeL", box(LIGHT, -6, -9, -11.4F, 3, 3, 1), PartPose.ZERO);
            body.addOrReplaceChild("eyeR", box(LIGHT, 3, -9, -11.4F, 3, 3, 1), PartPose.ZERO);
            body.addOrReplaceChild("core", box(LIGHT, -3, -5, -3, 6, 5, 6), PartPose.ZERO);
            int[][] tent = {{-7, -7}, {7, -7}, {-7, 7}, {7, 7}};
            for (int i = 0; i < 4; i++) {
                body.addOrReplaceChild("move" + i, box(SKIN, -1, 0, -1, 2, 13, 2),
                        PartPose.offset(tent[i][0], -1, tent[i][1]));
            }
        }

        private static void hunter(PartDefinition root) {
            // Streamlined deep predator: elongated body, toothed jaw head, dorsal membrane crest,
            // tail fin and four side flippers (move0..3).
            var body = root.addOrReplaceChild("body", box(DETAIL, -7, -5, -18, 14, 10, 36), PartPose.offset(0, 14, 0));
            body.addOrReplaceChild("crest", box(SHELL, -1, -11, -14, 2, 7, 16), PartPose.ZERO);
            var head = body.addOrReplaceChild("head", box(SKIN, -6, -4, -8, 12, 8, 9), PartPose.offset(0, -1, -18));
            head.addOrReplaceChild("jaw", box(SKIN, -5, 4, -9, 10, 3, 9), PartPose.ZERO);
            head.addOrReplaceChild("eyeL", box(LIGHT, -6.4F, -2, -6, 1, 3, 4), PartPose.ZERO);
            head.addOrReplaceChild("eyeR", box(LIGHT, 5.4F, -2, -6, 1, 3, 4), PartPose.ZERO);
            body.addOrReplaceChild("tail", box(DETAIL, -3, -3, 0, 6, 6, 9), PartPose.offset(0, 0, 18));
            body.addOrReplaceChild("tailfin", box(SHELL, -1, -7, 7, 2, 12, 5), PartPose.offset(0, 0, 24));
            int[][] flips = {{-8, -10}, {8, -10}, {-8, 10}, {8, 10}};
            for (int i = 0; i < 4; i++) {
                float sx = flips[i][0] < 0 ? -6 : 0;
                body.addOrReplaceChild("move" + i, box(SHELL, sx, -1, -3, 6, 2, 6),
                        PartPose.offset(flips[i][0], 2, flips[i][1]));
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
                case DUNE_BURROWER, CRIMSON_STALKER -> {
                    for (int i = 0; i < motion.length; i++) {
                        motion[i].xRot += Mth.cos(state.walkAnimationPos * 0.7F + ((i + i / 2) % 2) * Mth.PI) * stride * 0.54F;
                    }
                    if (state.alert && species == PlanetSpecies.DUNE_BURROWER) {
                        // Emerging (board 05): front digging legs reach forward, shovel head dipped.
                        body.y += 2;
                        body.xRot += 0.16F;
                        motion[0].xRot -= 0.5F;
                        motion[1].xRot -= 0.5F;
                        if (head != null) head.xRot += 0.25F;
                    } else if (state.alert) {
                        // Stalker warning crouch (board 06): body stays low, head drops before the charge.
                        body.y += 1;
                        body.xRot += 0.10F;
                        if (head != null) head.xRot += 0.32F;
                    }
                }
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
                case REGOLITH_CRAWLER -> {
                    // Retracted rock mimic at rest: body sunk onto the skirt, feet folded away
                    // under it and head ducked under the frontal plate. Defensive: body up,
                    // four feet spread and planted, head raised.
                    body.y += state.alert ? -0.5F : 5.0F;
                    for (int i = 0; i < motion.length; i++) {
                        int side = i % 2 == 0 ? -1 : 1;
                        float phase = state.walkAnimationPos * 0.9F + ((i + i / 2) % 2) * Mth.PI;
                        motion[i].xRot += Mth.cos(phase) * stride * 0.45F + (state.alert ? 0 : (i < 2 ? 0.55F : -0.55F));
                        motion[i].zRot += side * (state.alert ? -0.20F : 0.95F);
                        if (!state.alert) {
                            motion[i].x -= side * 1.3F;
                            motion[i].y -= 2.6F;
                        }
                    }
                    if (head != null) {
                        head.xRot += state.alert ? -0.20F : 0.55F;
                        head.y += state.alert ? 0 : 0.35F;
                        head.z += state.alert ? 0 : 0.8F;
                    }
                }
                case CRYOLUME -> {
                    // Slow bell pulse and tentacle sway; dimmed pose while the sample recovers.
                    body.y += Mth.sin(age * 0.09F) * 1.2F + (state.dim ? 2.0F : 0);
                    float pulse = 1.0F + 0.05F * Mth.sin(age * 0.12F);
                    body.xScale *= pulse;
                    body.zScale *= pulse;
                    for (int i = 0; i < motion.length; i++) {
                        motion[i].xRot += Mth.sin(age * 0.11F + i * 1.7F) * 0.22F + (state.dim ? 0.65F : 0);
                        motion[i].zRot += Mth.cos(age * 0.09F + i * 1.3F) * 0.18F;
                    }
                }
                case ABYSSAL_HUNTER -> {
                    // Swimming wave: flippers beat, body rolls slightly, jaw opens on alert.
                    float wave = age * 0.16F + state.walkAnimationPos * 0.4F;
                    body.yRot += Mth.sin(wave) * 0.06F;
                    body.y += Mth.sin(age * 0.07F) * 0.8F;
                    for (int i = 0; i < motion.length; i++) {
                        int side = i % 2 == 0 ? -1 : 1;
                        motion[i].zRot += side * Mth.sin(wave + (i < 2 ? 0 : 0.9F)) * 0.45F;
                    }
                    if (head != null) head.xRot += state.alert ? 0.30F : Mth.sin(age * 0.05F) * 0.05F;
                }
                case VAULT_CUSTODIAN -> {
                    for(int i=0;i<2;i++)motion[i].xRot += Mth.cos(state.walkAnimationPos*0.55F+i*Mth.PI)*stride*0.42F;
                    for(int i=2;i<4;i++){
                        motion[i].xRot+=Mth.cos(state.walkAnimationPos*0.55F+(i-2)*Mth.PI)*stride*0.22F;
                        if(state.alert)motion[i].xRot-=0.95F;
                    }
                    head.xRot+=state.alert?-0.12F:0;
                }
                case LUNAR_SENTINEL -> {
                    // Folded dormant stance (arms crossed in front, head bowed) vs erect alert.
                    body.y += state.alert ? 0 : 2.4F;
                    for (int i = 0; i < 2; i++) {
                        float phase = state.walkAnimationPos * 0.8F + i * Mth.PI;
                        motion[i].xRot += Mth.cos(phase) * stride * 0.5F + (state.alert ? 0 : (i == 0 ? 0.30F : -0.30F));
                    }
                    for (int i = 2; i < motion.length; i++) {
                        int side = i == 2 ? -1 : 1;
                        float phase = state.walkAnimationPos * 0.8F + (i - 2) * Mth.PI;
                        motion[i].xRot += Mth.cos(phase) * stride * 0.4F + (state.alert ? -0.10F : -0.68F);
                        motion[i].yRot += side * (state.alert ? 0.05F : 0.32F);
                        motion[i].zRot += side * (state.alert ? -0.10F : 0.78F);
                        if (motion[i].hasChild("forearm")) {
                            motion[i].getChild("forearm").xRot += state.alert ? 0.15F : -0.95F;
                            motion[i].getChild("forearm").zRot += state.alert ? 0 : side * 0.32F;
                        }
                    }
                    if (head != null) head.xRot += state.alert ? -0.06F : 0.08F;
                }
            }
        }
    }
}

