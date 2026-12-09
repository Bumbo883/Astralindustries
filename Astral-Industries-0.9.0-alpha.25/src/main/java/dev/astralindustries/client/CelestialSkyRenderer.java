package dev.astralindustries.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.orbit.CelestialCatalog;
import dev.astralindustries.rocket.FlightSite;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.CustomSkyboxRenderer;
import net.neoforged.neoforge.client.event.RegisterCustomEnvironmentEffectRendererEvent;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;

/**
 * A04 inc. 2: stylized catalog sky for custom dimensions (AS-02/04/05 prototype).
 * Mirrors the vanilla SkyRenderer contract: POSITION-format triangle fans drawn with the
 * SKY pipeline, per-body color carried by the DynamicTransforms modulator. The dimension's
 * sky color (framebuffer clear) remains the background. Flat placeholder discs — final
 * textures remain gated by VO. Returns false (vanilla sky) when no observer body resolves.
 */
@EventBusSubscriber(modid = AstralIndustries.MOD_ID, value = Dist.CLIENT)
public final class CelestialSkyRenderer implements CustomSkyboxRenderer {
    public static final Identifier ID = Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "celestial");
    private static final float DISTANCE = 98.0F;
    private static final int SEGMENTS = 24;
    private static final Map<String, Integer> COLORS = Map.ofEntries(
            Map.entry("sun", 0xFFFFDD88),
            Map.entry("earth", 0xFF4A90D9),
            Map.entry("moon", 0xFFC8C8C8),
            Map.entry("mars", 0xFFD2691E),
            Map.entry("jupiter", 0xFFC8A165),
            Map.entry("europa", 0xFFD8CFC0),
            Map.entry("saturn", 0xFFD8B878),
            Map.entry("titan", 0xFFE08A2E),
            Map.entry("neptune", 0xFF3060D0),
            Map.entry("triton", 0xFFA8D8E8),
            Map.entry("proxima_centauri", 0xFFFF8855),
            Map.entry("proxima_b", 0xFF5A8AC8),
            Map.entry("black_hole", 0xFF050505));

    private record Span(int firstVertex, int vertexCount, int argb) {}

    // Retained one frame: closing the GPU buffer in the same frame the draw is recorded can drop the draw.
    private static com.mojang.blaze3d.buffers.GpuBuffer previousBuffer;

    @SubscribeEvent
    public static void register(RegisterCustomEnvironmentEffectRendererEvent event) {
        event.registerSkyboxRenderer(ID, new CelestialSkyRenderer());
    }

    @Override
    public boolean renderSky(LevelRenderState state, SkyRenderState sky, Matrix4fc modelView, Runnable setupFog) {
        var mc = Minecraft.getInstance();
        if (mc.level == null) return false;
        String observer = CelestialCatalog.observerBody(FlightSite.at(mc.level));
        if (observer == null) return false;

        var catalog = CelestialCatalog.DEFAULT;
        long epoch = state.gameTime;
        var byteBuilder = ByteBufferBuilder.exactlySized(1 << 20);
        var builder = new BufferBuilder(byteBuilder, VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION);
        var spans = new ArrayList<Span>();
        int[] cursor = {0};

        for (var body : catalog.bodies()) {
            if (body.id().equals(observer)) continue;
            Vec3 dirVec = catalog.apparentDirection(observer, body.id(), epoch);
            if (dirVec.lengthSqr() < 0.5 || dirVec.y < -0.08) continue;
            double angular = catalog.angularRadius(observer, body.id(), epoch);
            float radius = (float) Math.max(0.9, Math.min(28.0, Math.tan(angular) * DISTANCE));
            int color = COLORS.getOrDefault(body.id(), 0xFFFFFFFF);
            var dir = new Vector3f((float) dirVec.x, (float) dirVec.y, (float) dirVec.z).normalize();

            if (body.id().equals("black_hole")) {
                fan(builder, spans, cursor, dir, radius * 1.55F, 0xFFFF7722, 1.5F);
                fan(builder, spans, cursor, dir, radius, color, 0);
            } else if (body.id().equals("sun") || body.id().equals("proxima_centauri")) {
                fan(builder, spans, cursor, dir, radius * 2.1F, mix(color, sky.skyColor, 0.55F), 1.5F);
                fan(builder, spans, cursor, dir, radius, color, 0);
            } else {
                if (body.ringed()) fan(builder, spans, cursor, dir, radius * 2.1F, 0xFFE8D8B0, 1.5F);
                fan(builder, spans, cursor, dir, radius, color, 0);
            }
        }

        setupFog.run();
        var mesh = builder.buildOrThrow();
        try {
            if (mesh.vertexBuffer() == null) return true;
            var device = RenderSystem.getDevice();
            var vertexBuffer = device.createBuffer(() -> "astral_sky_vertices",
                    com.mojang.blaze3d.buffers.GpuBuffer.USAGE_VERTEX | com.mojang.blaze3d.buffers.GpuBuffer.USAGE_COPY_DST,
                    mesh.vertexBuffer());
            var target = mc.getMainRenderTarget();
            var transforms = new ArrayList<com.mojang.blaze3d.buffers.GpuBufferSlice>();
            for (var span : spans) {
                transforms.add(RenderSystem.getDynamicUniforms().writeTransform(
                        RenderSystem.getModelViewMatrix(),
                        ARGB.vector4fFromARGB32(span.argb()), new Vector3f(), new Matrix4f()));
            }
            try (var pass = device.createCommandEncoder().createRenderPass(() -> "Astral Celestial Sky",
                    target.getColorTextureView(), OptionalInt.empty(), target.getDepthTextureView(), OptionalDouble.empty())) {
                pass.setPipeline(RenderPipelines.SKY);
                RenderSystem.bindDefaultUniforms(pass);
                pass.setVertexBuffer(0, vertexBuffer);
                for (int i = 0; i < spans.size(); i++) {
                    pass.setUniform("DynamicTransforms", transforms.get(i));
                    var span = spans.get(i);
                    pass.draw(span.firstVertex(), span.vertexCount());
                }
            }
            var old = previousBuffer;
            previousBuffer = vertexBuffer;
            if (old != null) old.close();
        } finally {
            mesh.close();
            byteBuilder.close();
        }
        return true;
    }

    private static void fan(BufferBuilder builder, List<Span> spans, int[] cursor, Vector3f dir, float radius, int argb, float distanceOffset) {
        var center = new Vector3f(dir).mul(DISTANCE + distanceOffset);
        var helper = Math.abs(dir.y) > 0.9F ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
        var u = new Vector3f(helper).cross(dir).normalize();
        var v = new Vector3f(dir).cross(u).normalize();
        int first = cursor[0];
        vertex(builder, center);
        cursor[0]++;
        for (int i = 0; i <= SEGMENTS; i++) {
            float angle = -(float) (2 * Math.PI * i / SEGMENTS);
            float cos = (float) Math.cos(angle) * radius;
            float sin = (float) Math.sin(angle) * radius;
            vertex(builder, new Vector3f(
                    center.x + u.x * cos + v.x * sin,
                    center.y + u.y * cos + v.y * sin,
                    center.z + u.z * cos + v.z * sin));
            cursor[0]++;
        }
        spans.add(new Span(first, cursor[0] - first, argb));
    }

    private static void vertex(BufferBuilder builder, Vector3f pos) {
        builder.addVertex(pos.x(), pos.y(), pos.z());
    }

    private static int mix(int a, int b, float t) {
        int red = Math.round((a >> 16 & 0xFF) + ((b >> 16 & 0xFF) - (a >> 16 & 0xFF)) * t);
        int green = Math.round((a >> 8 & 0xFF) + ((b >> 8 & 0xFF) - (a >> 8 & 0xFF)) * t);
        int blue = Math.round((a & 0xFF) + ((b & 0xFF) - (a & 0xFF)) * t);
        return 0xFF000000 | red << 16 | green << 8 | blue;
    }
}
