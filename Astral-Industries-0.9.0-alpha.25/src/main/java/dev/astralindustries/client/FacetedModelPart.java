package dev.astralindustries.client;

import net.minecraft.client.model.geom.ModelPart;

/** Parts whose baked polygons will be modified must never retain a deduplicated cube. */
public interface FacetedModelPart {
    void astral$detachFacetedCubes();

    static void detach(ModelPart part) {
        ((FacetedModelPart)(Object)part).astral$detachFacetedCubes();
    }
}