package dev.astralindustries.client;

import net.minecraft.client.model.geom.ModelPart;

/** Marks only cubes whose original baked polygons Astral subsequently replaced. */
public interface FacetedCubeMarker {
    void astral$markFaceted();

    static void mark(ModelPart.Cube cube) {
        ((FacetedCubeMarker)(Object)cube).astral$markFaceted();
    }
}
