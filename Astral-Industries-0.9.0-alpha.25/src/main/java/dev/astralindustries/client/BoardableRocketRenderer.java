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
            case TIER_6 -> 17.5F;
            case CARGO -> 3.9F;
            case INTERSTELLAR_CARGO -> 19.0F;
            case DEEP_SPACE_CARGO -> 17.0F;
        };
        rocket.yaw = entity.getYRot();
        if (!(entity instanceof BoardableRocketEntity vehicle)) return;
        if(vehicle.flightStage()!=0 || vehicle.descentPercent()>0){state.lightCoords=net.minecraft.util.LightCoordsUtil.withBlock(state.lightCoords,Math.max(9,net.minecraft.util.LightCoordsUtil.block(state.lightCoords)));}
        Identifier visualModel = null;
        if (vehicle.isLandingModule() && vehicle.transitSeconds() == 0) {
            visualModel = LANDER_MODEL;
            rocket.scale = 6.2F;
        } else if (profile == RocketProfile.INTERSTELLAR_CARGO) {
            visualModel = BLACK_HOLE_CARGO_MODEL;
            rocket.scale = 19.0F;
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
        if (entity instanceof BoardableRocketEntity rocket && !rocket.isLandingModule() && (profile == RocketProfile.TIER_6 || profile == RocketProfile.INTERSTELLAR_CARGO || profile == RocketProfile.DEEP_SPACE_CARGO)) {
            return entity.getBoundingBox().inflate(7.0, 1.5, 7.0).expandTowards(0, 23.0, 0);
        }
        return entity.getBoundingBox().inflate(2.7, 1.5, 2.7).expandTowards(0, 7, 0);
    }

    /** Snapshot of the approved entity model for the high-resolution flight view. */
    static ItemEntityRenderState cinematicState(BoardableRocketEntity vehicle,boolean module){
        var renderer=(BoardableRocketRenderer)net.minecraft.client.Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(vehicle);
        var state=(RocketRenderState)renderer.createRenderState();
        renderer.extractRenderState(vehicle,state,0F);
        if(module){
            var visual=vehicle.getItem().copy();
            visual.set(DataComponents.ITEM_MODEL,LANDER_MODEL);
            renderer.models.updateForNonLiving(state.item,visual,ItemDisplayContext.GROUND,vehicle);
            state.scale=6.2F;
        }
        state.yaw=0;
        state.boundingBoxHeight=(float)(state.item.getModelBoundingBox().getYsize()*state.scale);
        state.boundingBoxWidth=(float)(Math.max(state.item.getModelBoundingBox().getXsize(),state.item.getModelBoundingBox().getZsize())*state.scale);
        return state;
    }

    private static final class RocketRenderState extends ItemEntityRenderState {
        float scale;
        float yaw;
    }
}






