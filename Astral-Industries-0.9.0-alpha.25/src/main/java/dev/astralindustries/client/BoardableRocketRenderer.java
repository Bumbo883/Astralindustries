package dev.astralindustries.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.Machines;
import dev.astralindustries.rocket.BoardableRocketEntity;
import dev.astralindustries.rocket.RocketItem;
import dev.astralindustries.rocket.RocketProfile;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID, value = Dist.CLIENT)
public final class BoardableRocketRenderer extends ItemEntityRenderer {
    private static final Identifier LANDER_MODEL = Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "landing_module");
    private static final Identifier BLACK_HOLE_CARGO_MODEL =
            Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "black_hole_cargo_rocket");
    private final ItemModelResolver models;

    public BoardableRocketRenderer(EntityRendererProvider.Context context) {
        super(context);
        models = context.getItemModelResolver();
        shadowRadius = 0.45F;
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(Machines.BOARDABLE_ROCKET.get(), BoardableRocketRenderer::new);
    }

    @Override
    public ItemEntityRenderState createRenderState() {
        return new RocketRenderState();
    }

    @Override
    public void extractRenderState(ItemEntity entity, ItemEntityRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        RocketProfile profile = RocketItem.profile(entity.getItem());
        RocketRenderState rocket = (RocketRenderState) state;
        rocket.scale = profile == null ? 1.0F : switch (profile) {
            case TIER_1 -> 4.8F;
            case TIER_2 -> 7.4F;
            case TIER_3 -> 8.9F;
            case TIER_4 -> 11.7F;
            case TIER_5 -> 14.1F;
            case TIER_6 -> 5.6F;
            case CARGO -> 3.9F;
            case INTERSTELLAR_CARGO -> 4.7F;
        };
        rocket.yaw = entity.getYRot();
        if (!(entity instanceof BoardableRocketEntity vehicle)) return;
        Identifier visualModel = null;
        if (vehicle.isLandingModule() && vehicle.transitSeconds() == 0) {
            visualModel = LANDER_MODEL;
            rocket.scale = 2.5F;
        } else if (profile == RocketProfile.INTERSTELLAR_CARGO && vehicle.isBlackHoleCargo()) {
            visualModel = BLACK_HOLE_CARGO_MODEL;
        }
        if (visualModel != null) {
            var visual = entity.getItem().copy();
            visual.set(DataComponents.ITEM_MODEL, visualModel);
            models.updateForNonLiving(state.item, visual, ItemDisplayContext.GROUND, entity);
        }
    }

    @Override
    public void submit(ItemEntityRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.item.isEmpty()) return;
        float scale = ((RocketRenderState) state).scale;
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-((RocketRenderState) state).yaw));
        pose.scale(scale, scale, scale);
        pose.translate(0, -state.item.getModelBoundingBox().minY, 0);
        state.item.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
        pose.popPose();
    }

    @Override
    protected AABB getBoundingBoxForCulling(ItemEntity entity) {
        RocketProfile profile = RocketItem.profile(entity.getItem());
        if (entity instanceof BoardableRocketEntity rocket && !rocket.isLandingModule()
                && profile != null && profile.tier() >= 1 && profile.tier() <= 5) {
            return entity.getBoundingBox().inflate(2.85, 1.5, 2.85).expandTowards(0, 14.1, 0);
        }
        return entity.getBoundingBox().inflate(1.75, 1.5, 1.75).expandTowards(0, 5, 0);
    }

    private static final class RocketRenderState extends ItemEntityRenderState {
        float scale;
        float yaw;
    }
}
