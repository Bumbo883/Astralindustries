package dev.astralindustries.mixin.client;

import dev.astralindustries.client.FacetedCubeMarker;
import dev.astralindustries.client.FacetedModelPart;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.Direction;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/**
 * Some model deduplicators intern identical baked cubes. Astral uses identical placeholder
 * quads that are reshaped after bake; sharing would overwrite unrelated faces and models.
 * Detach only the parts that Astral is about to reshape, leaving all other models cached.
 */
@Mixin(ModelPart.class)
public abstract class FacetedModelPartMixin implements FacetedModelPart {
    @Shadow @Final @Mutable private List<ModelPart.Cube> cubes;
    @Unique private boolean astral$privateFacets;

    @Override
    public void astral$detachFacetedCubes() {
        if (astral$privateFacets) return;
        var owned = new ArrayList<ModelPart.Cube>(cubes.size());
        for (var source : cubes) {
            var visible = EnumSet.noneOf(Direction.class);
            for (int i=0;i<source.polygons.length;i++) visible.add(Direction.values()[i]);
            // The normal Cube constructor gives this slot its own polygon array and any
            // ordinary renderer caches. Immediately replace the placeholder polygons with
            // private copies and mark the clone for our precise polygon render path.
            var copy = new ModelPart.Cube(0,0,source.minX,source.minY,source.minZ,
                    source.maxX-source.minX,source.maxY-source.minY,source.maxZ-source.minZ,
                    0,0,0,false,16,16,visible);
            for(int i=0;i<source.polygons.length;i++) {
                var polygon = source.polygons[i];
                copy.polygons[i] = new ModelPart.Polygon(polygon.vertices().clone(),new Vector3f(polygon.normal()));
            }
            FacetedCubeMarker.mark(copy);
            owned.add(copy);
        }
        cubes = owned;
        astral$privateFacets = true;
    }
}