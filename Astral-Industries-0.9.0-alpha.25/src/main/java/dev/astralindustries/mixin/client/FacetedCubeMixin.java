package dev.astralindustries.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.astralindustries.client.FacetedCubeMarker;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Render actual post-bake polygons for Astral's explicitly marked procedural meshes.
 * Sodium snapshots the original cuboid at construction and intercepts Cube.compile
 * before its normal polygon loop; that path cannot represent altered vertices.
 * This targeted HEAD hook retains the normal path for every ordinary cube, including
 * every other mod, and is independent of Sodium's implementation/API.
 */
@Mixin(value = ModelPart.Cube.class, priority = 2000)
public abstract class FacetedCubeMixin implements FacetedCubeMarker {
    @Shadow @Final public ModelPart.Polygon[] polygons;
    @Unique private boolean astral$faceted;

    @Override public void astral$markFaceted() {
        astral$faceted = true;
    }

    @Inject(method = "compile", at = @At("HEAD"), cancellable = true, order = 900)
    private void astral$compileFacets(PoseStack.Pose pose, VertexConsumer consumer,
                                     int light, int overlay, int color, CallbackInfo ci) {
        if (!astral$faceted) return;
        var matrix = pose.pose();
        var scratch = new Vector3f();
        for (ModelPart.Polygon face : polygons) {
            var normal = pose.transformNormal(face.normal(), scratch);
            float nx = normal.x(), ny = normal.y(), nz = normal.z();
            for (ModelPart.Vertex vertex : face.vertices()) {
                var position = matrix.transformPosition(vertex.worldX(), vertex.worldY(), vertex.worldZ(), scratch);
                consumer.addVertex(position.x(), position.y(), position.z(), color,
                        vertex.u(), vertex.v(), overlay, light, nx, ny, nz);
            }
        }
        ci.cancel();
    }
}
