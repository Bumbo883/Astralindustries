package dev.astralindustries.client;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.shaders.UniformType;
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
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.CustomSkyboxRenderer;
import net.neoforged.neoforge.client.event.RegisterCustomEnvironmentEffectRendererEvent;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;

/**
 * A04 inc. 2: stylized catalog sky for custom dimensions (AS-02/04/05 prototype).
 * Mirrors the vanilla SkyRenderer contract: POSITION-format triangle fans drawn with a
 * translucent sky pipeline, per-body color carried by the DynamicTransforms modulator. The dimension's
 * sky color (framebuffer clear) remains the background. Body discs are textured quads
 * (custom TEXTURED_SKY pipeline, POSITION_TEX_COLOR) with fan-drawn halos/terminators
 * overlaid. Returns false (vanilla sky) when no observer body resolves.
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

    public static final RenderPipeline TEXTURED_SKY = RenderPipeline.builder()
            .withLocation(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "sky_textured"))
            .withVertexShader("core/position_tex_color")
            .withFragmentShader("core/position_tex_color")
            .withSampler("Sampler0")
            .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
            .withUniform("Projection", UniformType.UNIFORM_BUFFER)
            .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.TRIANGLES)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
            .withCull(false)
            .build();

    private static final RenderPipeline TRANSLUCENT_SKY_FAN = RenderPipeline.builder()
            .withLocation(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "sky_translucent_fan"))
            .withVertexShader("core/sky")
            .withFragmentShader("core/sky")
            .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
            .withUniform("Projection", UniformType.UNIFORM_BUFFER)
            .withUniform("Fog", UniformType.UNIFORM_BUFFER)
            .withVertexFormat(DefaultVertexFormat.POSITION, VertexFormat.Mode.TRIANGLE_FAN)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
            .withCull(false)
            .build();

    private record TexturedQuad(String bodyId, Vector3f dir, float radius, float distOff, int tint) { TexturedQuad(String bodyId, Vector3f dir, float radius,float distOff){this(bodyId,dir,radius,distOff,0xFFFFFFFF);} }

    // Retained one frame: closing GPU buffers in the same frame a draw is recorded can drop the draw.
    private static final java.util.List<com.mojang.blaze3d.buffers.GpuBuffer> PENDING_CLOSE = new ArrayList<>();

    /** A04 inc. 3 per-observer atmosphere attenuation for the starfield (AS-02 profiles). */
    private record Profile(float starScale, float starFloor) {}

    private static final Map<String, Profile> PROFILES = Map.of(
            "earth", new Profile(1.0F, 0.15F),
            "moon", new Profile(2.0F, 0.92F),
            "mars", new Profile(0.45F, 0.0F),
            "europa", new Profile(1.8F, 1.0F),
            "titan", new Profile(0.25F, 0.0F),
            "triton", new Profile(1.45F, 1.0F),
            "proxima_b", new Profile(1.8F, 0.75F));

    private record Star(Vector3f dir, float size, float brightness, int tint) {}

    private static final List<Star> STARS = generateStars();

    private static List<Star> generateStars() {
        var random = RandomSource.create(1337L);
        var normal = new Vector3f(0.3F, 0.8F, 0.5F).normalize();
        var tangent = new Vector3f(normal).cross(new Vector3f(0, 0, 1)).normalize();
        var tangent2 = new Vector3f(normal).cross(tangent).normalize();
        var stars = new ArrayList<Star>();
        for (int i = 0; i < 520; i++) {
            Vector3f dir;
            if (random.nextFloat() < 0.35F) {
                double angle = random.nextDouble() * 2 * Math.PI;
                float off = (random.nextFloat() + random.nextFloat() + random.nextFloat() - 1.5F) * 0.07F;
                dir = new Vector3f(tangent).mul((float) Math.cos(angle))
                        .add(new Vector3f(tangent2).mul((float) Math.sin(angle)))
                        .add(new Vector3f(normal).mul(off)).normalize();
            } else {
                dir = new Vector3f(random.nextFloat() * 2 - 1, random.nextFloat() * 2 - 1, random.nextFloat() * 2 - 1);
                if (dir.lengthSquared() < 0.01F || dir.lengthSquared() > 1) dir = new Vector3f(0, 1, 0);
                dir.normalize();
            }
            float size = 0.22F + random.nextFloat() * random.nextFloat() * 0.75F;
            float tintRoll = random.nextFloat();
            int tint = tintRoll < 0.70F ? 0xFFFFFF : tintRoll < 0.85F ? 0xD2E4FF : tintRoll < 0.95F ? 0xFFEEC4 : 0xFFB27A;
            stars.add(new Star(dir, size, 0.35F + random.nextFloat() * 0.65F, tint));
        }
        return List.copyOf(stars);
    }

    @SubscribeEvent
    public static void register(RegisterCustomEnvironmentEffectRendererEvent event) {
        event.registerSkyboxRenderer(ID, new CelestialSkyRenderer());
    }

    @SubscribeEvent
    public static void registerPipelines(RegisterRenderPipelinesEvent event) {
        event.registerPipeline(TEXTURED_SKY);
        event.registerPipeline(TRANSLUCENT_SKY_FAN);
    }

    private static boolean texturesReady = false;

    private static void ensureTextures(Minecraft mc) {
        if (texturesReady) return;
        texturesReady = true;
        var manager = mc.getTextureManager();
        for (String bodyId : TEXTURED_BODIES) {
            var texId = Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "sky/" + bodyId);
            try (var in = CelestialSkyRenderer.class.getResourceAsStream("/assets/" + AstralIndustries.MOD_ID + "/textures/sky/" + bodyId + ".png")) {
                if (in == null) continue;
                var image = com.mojang.blaze3d.platform.NativeImage.read(in);
                var dyn = new net.minecraft.client.renderer.texture.DynamicTexture(() -> "astral sky " + bodyId, image);
                dyn.upload();
                manager.register(texId, dyn);
            } catch (Exception ignored) {
                // missing texture: quad is skipped by the null-view guard in drawTexturedQuads
            }
        }
    }

    private static final String[] TEXTURED_BODIES = {
            "sun", "proxima_centauri", "earth", "moon", "mars", "jupiter", "saturn", "europa", "titan", "neptune", "triton"
    };

    @Override
    public boolean renderSky(LevelRenderState state, SkyRenderState sky, Matrix4fc modelView, Runnable setupFog) {
        var mc = Minecraft.getInstance();
        if (mc.level == null) return false;
        if (!ClientSkyConfig.CELESTIAL_ENABLED.get()) return false;
        boolean overworldDimension = mc.level.dimension() == net.minecraft.world.level.Level.OVERWORLD;
        if (overworldDimension && !ClientSkyConfig.OVERWORLD_CELESTIAL.get()) return false;
        var site = FlightSite.at(mc.level);
        String observer = CelestialCatalog.observerBody(site);
        if (observer == null) return false;

        for (var old : PENDING_CLOSE) old.close();
        PENDING_CLOSE.clear();

        var catalog = CelestialCatalog.DEFAULT;
        long epoch = state.gameTime;
        long dayTime = mc.level.getOverworldClockTime();
        var byteBuilder = ByteBufferBuilder.exactlySized(1 << 20);
        var builder = new BufferBuilder(byteBuilder, VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION);
        var spans = new ArrayList<Span>();
        int[] cursor = {0};
        var overlayByteBuilder = ByteBufferBuilder.exactlySized(1 << 19);
        var overlayBuilder = new BufferBuilder(overlayByteBuilder, VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION);
        var overlaySpans = new ArrayList<Span>();
        int[] overlayCursor = {0};
        var quads = new ArrayList<TexturedQuad>();

        for (var body : catalog.bodies()) {
            if (body.id().equals(observer)) continue;
            if (overworldDimension && !CelestialCatalog.visibleInOverworldSky(body.id(), dayTime)) continue;
            Vec3 dirVec = catalog.skyDirection(observer, body.id(), epoch, dayTime);
            if (dirVec.lengthSqr() < 0.5 || dirVec.y < -0.08) continue;
            double angular = catalog.angularRadius(observer, body.id(), epoch);
            if (angular < 0.002 && body.type() != dev.astralindustries.orbit.CelestialBody.Type.STAR
                    && body.type() != dev.astralindustries.orbit.CelestialBody.Type.BLACK_HOLE) continue;
            float radius = catalog.skyDiscRadius(observer, body.id(),
                    (float) Math.max(0.9, Math.min(28.0, Math.tan(angular) * DISTANCE)));
            boolean titanHaze=observer.equals("titan"); if(titanHaze&&body.id().equals("saturn"))radius*=.72F;
            boolean tritonNeptune=observer.equals("triton")&&body.id().equals("neptune"); if(tritonNeptune)radius*=.64F;
            int color = COLORS.getOrDefault(body.id(), 0xFFFFFFFF);
            var dir = new Vector3f((float) dirVec.x, (float) dirVec.y, (float) dirVec.z).normalize();

            if (body.id().equals("black_hole")) {
                blackHoleGeometry(builder, spans, cursor, dir,
                        Math.min(2.55F, radius * blackHoleScale(observer)), sky.skyColor);
            } else if (body.id().equals("sun") || body.id().equals("proxima_centauri")) {
                for (float[] step : new float[][]{{1.45F, 20}, {1.25F, 32}, {1.10F, 50}}) {
                    fan(builder, spans, cursor, dir, radius * step[0], ((int) step[1] << 24) | (color & 0xFFFFFF), 1.5F);
                }
                quads.add(new TexturedQuad(body.id(), dir, radius, 0.0F));
            } else {
                if (body.ringed()) saturnRing(builder, spans, cursor, dir, radius, false, titanHaze?100:255);
                if (body.id().equals("earth")) {
                    fan(builder, spans, cursor, dir, radius * 1.05F, (110 << 24) | 0x78C3FF, 0.8F);
                }
                quads.add(new TexturedQuad(body.id(), dir, radius, 0.0F,titanHaze?0x65FFFFFF:tritonNeptune?0xC0D6E1FF:0xFFFFFFFF));
                if (body.type() == dev.astralindustries.orbit.CelestialBody.Type.MOON) {
                    phaseShadow(overlayBuilder, overlaySpans, overlayCursor, catalog, observer, body.id(),
                            dir, radius, epoch, 0xFF23232E, titanHaze?32:95);
                } else if (body.type() == dev.astralindustries.orbit.CelestialBody.Type.PLANET) {
                    phaseShadow(overlayBuilder, overlaySpans, overlayCursor, catalog, observer, body.id(),
                            dir, radius, epoch, mix(color, sky.skyColor, 0.78F), titanHaze?24:tritonNeptune?42:70);
                }
                if (body.ringed()) saturnRing(overlayBuilder, overlaySpans, overlayCursor, dir, radius, true, titanHaze?100:255);
            }
        }

        if (site == FlightSite.STATION) {
            var down = new Vector3f(0.0F, -0.29F, 0.96F).normalize();
            float limbR = 58.0F;
            fan(builder, spans, cursor, down, limbR * 1.04F, (110 << 24) | 0x78C3FF, 0.9F);
            quads.add(new TexturedQuad("earth", down, limbR, 0.8F));
        }

        var profile = PROFILES.getOrDefault(observer, PROFILES.get("earth"));
        float starFloor = mc.level.dimension() == net.minecraft.world.level.Level.OVERWORLD ? 0.0F : profile.starFloor();
        float starAlpha = Math.max(sky.starBrightness * profile.starScale(), starFloor);
        if (overworldDimension && !CelestialCatalog.isOverworldNight(dayTime)) starAlpha = 0.0F;
        if (starAlpha > 0.02F) {
            int alpha = (int) (255 * Math.min(1.0F, starAlpha));
            for (var star : STARS) {
                if (star.dir.y < -0.05F) continue;
                int perStarAlpha = (int) (alpha * (observer.equals("moon") ? Math.max(.60F, star.brightness()) : observer.equals("europa") ? Math.max(.88F, star.brightness()) : observer.equals("triton") ? Math.max(.72F,star.brightness()) : star.brightness()));
                fan(builder, spans, cursor, star.dir, star.size() * (observer.equals("moon") ? .72F : observer.equals("europa") ? .38F : observer.equals("triton") ? .42F : .9F),
                        perStarAlpha << 24 | (star.tint() & 0xFFFFFF), 0, 8, new Vector3f());
            }
        }

        setupFog.run();
        try {
            drawFanPass(mc, builder, spans);
            drawTexturedQuads(mc, quads);
            drawFanPass(mc, overlayBuilder, overlaySpans);
        } finally {
            overlayByteBuilder.close();
            byteBuilder.close();
        }
        return true;
    }

    private static void drawFanPass(Minecraft mc, BufferBuilder builder, List<Span> spans) {
        if (spans.isEmpty()) return;
        var mesh = builder.buildOrThrow();
        try {
            if (mesh.vertexBuffer() == null) return;
            var device = RenderSystem.getDevice();
            var vertexBuffer = device.createBuffer(() -> "astral_sky_vertices",
                    com.mojang.blaze3d.buffers.GpuBuffer.USAGE_VERTEX | com.mojang.blaze3d.buffers.GpuBuffer.USAGE_COPY_DST,
                    mesh.vertexBuffer());
            PENDING_CLOSE.add(vertexBuffer);
            var target = mc.getMainRenderTarget();
            var transforms = new ArrayList<com.mojang.blaze3d.buffers.GpuBufferSlice>();
            for (var span : spans) {
                transforms.add(RenderSystem.getDynamicUniforms().writeTransform(
                        RenderSystem.getModelViewMatrix(),
                        ARGB.vector4fFromARGB32(span.argb()), new Vector3f(), new Matrix4f()));
            }
            try (var pass = device.createCommandEncoder().createRenderPass(() -> "Astral Celestial Sky",
                    target.getColorTextureView(), OptionalInt.empty(), target.getDepthTextureView(), OptionalDouble.empty())) {
                pass.setPipeline(TRANSLUCENT_SKY_FAN);
                RenderSystem.bindDefaultUniforms(pass);
                pass.setVertexBuffer(0, vertexBuffer);
                for (int i = 0; i < spans.size(); i++) {
                    pass.setUniform("DynamicTransforms", transforms.get(i));
                    var span = spans.get(i);
                    pass.draw(span.firstVertex(), span.vertexCount());
                }
            }
        } finally {
            mesh.close();
        }
    }

    private static void drawTexturedQuads(Minecraft mc, List<TexturedQuad> quads) {
        if (quads.isEmpty()) return;
        ensureTextures(mc);
        var device = RenderSystem.getDevice();
        var target = mc.getMainRenderTarget();
        var transform = RenderSystem.getDynamicUniforms().writeTransform(
                RenderSystem.getModelViewMatrix(),
                ARGB.vector4fFromARGB32(0xFFFFFFFF), new Vector3f(), new Matrix4f());
        for (var quad : quads) {
            var texId = Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "sky/" + quad.bodyId());
            var texture = mc.getTextureManager().getTexture(texId);
            if (texture.getTextureView() == null) continue;
            var texByteBuilder = ByteBufferBuilder.exactlySized(1 << 12);
            var tb = new BufferBuilder(texByteBuilder, VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_TEX_COLOR);
            var basis = discBasis(quad.dir());
            var u = basis[0];
            var v = basis[1];
            float r = quad.radius();
            float dist = DISTANCE + quad.distOff();
            texVertex(tb, discPt(quad.dir(), u, v, dist, -r, r), 0.0F, 0.0F,quad.tint());
            texVertex(tb, discPt(quad.dir(), u, v, dist, r, r), 1.0F, 0.0F,quad.tint());
            texVertex(tb, discPt(quad.dir(), u, v, dist, r, -r), 1.0F, 1.0F,quad.tint());
            texVertex(tb, discPt(quad.dir(), u, v, dist, -r, r), 0.0F, 0.0F,quad.tint());
            texVertex(tb, discPt(quad.dir(), u, v, dist, r, -r), 1.0F, 1.0F,quad.tint());
            texVertex(tb, discPt(quad.dir(), u, v, dist, -r, -r), 0.0F, 1.0F,quad.tint());
            var mesh = tb.buildOrThrow();
            try {
                if (mesh.vertexBuffer() == null) continue;
                var vb = device.createBuffer(() -> "astral_sky_textured",
                        com.mojang.blaze3d.buffers.GpuBuffer.USAGE_VERTEX | com.mojang.blaze3d.buffers.GpuBuffer.USAGE_COPY_DST,
                        mesh.vertexBuffer());
                PENDING_CLOSE.add(vb);
                try (var pass = device.createCommandEncoder().createRenderPass(() -> "Astral Textured Sky",
                        target.getColorTextureView(), OptionalInt.empty(), target.getDepthTextureView(), OptionalDouble.empty())) {
                    pass.setPipeline(TEXTURED_SKY);
                    RenderSystem.bindDefaultUniforms(pass);
                    pass.bindTexture("Sampler0", texture.getTextureView(), texture.getSampler());
                    pass.setUniform("DynamicTransforms", transform);
                    pass.setVertexBuffer(0, vb);
                    pass.draw(0, 6);
                }
            } finally {
                mesh.close();
                texByteBuilder.close();
            }
        }
    }

    private static void texVertex(BufferBuilder builder, Vector3f p, float u, float v,int tint) {
        builder.addVertex(p.x, p.y, p.z).setColor(tint).setUv(u, v);
    }

    private static void fan(BufferBuilder builder, List<Span> spans, int[] cursor, Vector3f dir, float radius, int argb, float distanceOffset) {
        fan(builder, spans, cursor, dir, radius, argb, distanceOffset, SEGMENTS, new Vector3f());
    }

    private static void fan(BufferBuilder builder, List<Span> spans, int[] cursor, Vector3f dir, float radius, int argb, float distanceOffset, int segments, Vector3f centerOffset) {
        var center = new Vector3f(dir).mul(DISTANCE + distanceOffset).add(centerOffset);
        var helper = Math.abs(dir.y) > 0.9F ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
        var u = new Vector3f(helper).cross(dir).normalize();
        var v = new Vector3f(dir).cross(u).normalize();
        int first = cursor[0];
        vertex(builder, center);
        cursor[0]++;
        for (int i = 0; i <= segments; i++) {
            float angle = -(float) (2 * Math.PI * i / segments);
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

    private static Vector3f[] discBasis(Vector3f dir) {
        var helper = Math.abs(dir.y) > 0.9F ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
        var u = new Vector3f(helper).cross(dir).normalize();
        var v = new Vector3f(dir).cross(u).normalize();
        return new Vector3f[]{u, v};
    }

    private static Vector3f discPt(Vector3f dir, Vector3f u, Vector3f v, float dist, float x, float y) {
        return new Vector3f(dir).mul(dist).add(new Vector3f(u).mul(x)).add(new Vector3f(v).mul(y));
    }

    /** Triangle-fan span from an explicit convex polygon (same POSITION/SKY pipeline as fans). */
    private static void polyFan(BufferBuilder builder, List<Span> spans, int[] cursor, List<Vector3f> points, int argb) {
        var center = new Vector3f();
        for (var p : points) center.add(p);
        center.div(points.size());
        int first = cursor[0];
        vertex(builder, center);
        cursor[0]++;
        for (var point : points) {
            vertex(builder, point);
            cursor[0]++;
        }
        vertex(builder, points.get(0));
        cursor[0]++;
        spans.add(new Span(first, cursor[0] - first, argb));
    }

    private static void spot(BufferBuilder builder, List<Span> spans, int[] cursor, Vector3f dir, Vector3f u, Vector3f v,
                             float ox, float oy, float spotRadius, int argb, float distOff) {
        var offset = new Vector3f(u).mul(ox).add(new Vector3f(v).mul(oy));
        fan(builder, spans, cursor, dir, spotRadius, argb, distOff, 10, offset);
    }

    private static void discQuad(BufferBuilder builder, List<Span> spans, int[] cursor, Vector3f dir, Vector3f u, Vector3f v,
                                 float distOff, float x0, float y0, float x1, float y1, int argb) {
        float dist = DISTANCE + distOff;
        polyFan(builder, spans, cursor, List.of(
                discPt(dir, u, v, dist, x0, y0), discPt(dir, u, v, dist, x1, y0),
                discPt(dir, u, v, dist, x1, y1), discPt(dir, u, v, dist, x0, y1)), argb);
    }

    private static int lerpArgb(int a, int b, float t) {
        int aa = a >>> 24, ar = a >> 16 & 0xFF, ag = a >> 8 & 0xFF, ab = a & 0xFF;
        int ba = b >>> 24, br = b >> 16 & 0xFF, bg = b >> 8 & 0xFF, bb = b & 0xFF;
        int oa = Math.round(aa + (ba - aa) * t), or = Math.round(ar + (br - ar) * t);
        int og = Math.round(ag + (bg - ag) * t), ob = Math.round(ab + (bb - ab) * t);
        return oa << 24 | or << 16 | og << 8 | ob;
    }

    /** Procedural surface detail per body (lot C v4 target approximated inside the fan pipeline). */
    private static void surfaceDetail(BufferBuilder builder, List<Span> spans, int[] cursor, String bodyId,
                                      Vector3f dir, float radius, int color, int skyColor) {
        if (radius < 3.0F) return;
        var basis = discBasis(dir);
        var u = basis[0];
        var v = basis[1];
        var random = RandomSource.create(bodyId.hashCode());
        switch (bodyId) {
            case "earth" -> {
                int green = mix(color, 0xFF3F7D3A, 0.55F);
                int tan = mix(color, 0xFFB8A06A, 0.55F);
                float[][] landmarks = {{-0.30F, 0.28F, 0.30F, 0.24F}, {0.08F, -0.32F, 0.20F, 0.30F}, {-0.58F, -0.10F, 0.15F, 0.18F}, {0.48F, 0.20F, 0.17F, 0.15F}};
                for (int i = 0; i < 88; i++) {
                    float cx0, cy0, sx, sy;
                    if (i < 72) {
                        float[] lm = landmarks[i % landmarks.length];
                        cx0 = lm[0] * radius; cy0 = lm[1] * radius; sx = lm[2] * radius; sy = lm[3] * radius;
                    } else {
                        cx0 = (random.nextFloat() * 2 - 1) * radius * 0.62F;
                        cy0 = (random.nextFloat() * 2 - 1) * radius * 0.55F;
                        sx = radius * 0.22F; sy = radius * 0.16F;
                    }
                    float ox = cx0 + (random.nextFloat() * 2 - 1) * sx;
                    float oy = cy0 + (random.nextFloat() * 2 - 1) * sy;
                    if (ox * ox + oy * oy > radius * radius * 0.72F) continue;
                    int c = random.nextFloat() < 0.72F ? green : tan;
                    spot(builder, spans, cursor, dir, u, v, ox, oy, radius * (0.04F + random.nextFloat() * 0.09F), (195 << 24) | (c & 0xFFFFFF), -0.15F);
                }
                for (int i = -1; i <= 1; i++) {
                    spot(builder, spans, cursor, dir, u, v, i * radius * 0.34F, radius * 0.86F, radius * 0.24F, (235 << 24) | 0xF5FAFF, -0.2F);
                    spot(builder, spans, cursor, dir, u, v, i * radius * 0.28F, -radius * 0.88F, radius * 0.20F, (225 << 24) | 0xF0F8FF, -0.2F);
                }
                for (int i = 0; i < 24; i++) {
                    float ox = (random.nextFloat() * 2 - 1) * radius * 0.85F;
                    float oy = (random.nextFloat() * 2 - 1) * radius * 0.85F;
                    if (ox * ox + oy * oy > radius * radius * 0.8F) continue;
                    spot(builder, spans, cursor, dir, u, v, ox, oy, radius * (0.08F + random.nextFloat() * 0.12F), (80 << 24) | 0xFFFFFF, -0.3F);
                }
            }
            case "mars" -> {
                int dark = mix(color, 0xFF6E3B22, 0.5F);
                for (int i = 0; i < 18; i++) {
                    float ox = (random.nextFloat() * 2 - 1) * radius * 0.8F;
                    float oy = (random.nextFloat() * 2 - 1) * radius * 0.8F;
                    if (ox * ox + oy * oy > radius * radius * 0.7F) continue;
                    spot(builder, spans, cursor, dir, u, v, ox, oy, radius * (0.08F + random.nextFloat() * 0.16F), (170 << 24) | (dark & 0xFFFFFF), -0.15F);
                }
                spot(builder, spans, cursor, dir, u, v, 0, radius * 0.88F, radius * 0.20F, (235 << 24) | 0xFFF6EE, -0.2F);
            }
            case "jupiter", "saturn" -> {
                boolean jupiter = bodyId.equals("jupiter");
                int[] bandColors = jupiter
                        ? new int[]{0xFFD8C4A8, 0xFFE8DCc4, 0xFFC4A47C, 0xFFE2D0B6, 0xFFCEB08A, 0xFFF0E4CC, 0xFFC6A880, 0xFFDECAA6, 0xFFD0B68E, 0xFFDCC8AA}
                        : new int[]{0xFFEEDEB4, 0xFFE0C898, 0xFFD2B486, 0xFFE8D2A0, 0xFFD8BE8E, 0xFFCAA87E, 0xFFE4CCA4};
                float[] fracs = jupiter
                        ? new float[]{0.10F, 0.07F, 0.12F, 0.06F, 0.14F, 0.08F, 0.13F, 0.07F, 0.12F, 0.11F}
                        : new float[]{0.16F, 0.13F, 0.17F, 0.12F, 0.18F, 0.11F, 0.13F};
                float[] bounds = new float[bandColors.length + 1];
                bounds[0] = radius;
                for (int i = 0; i < bandColors.length; i++) bounds[i + 1] = bounds[i] - 2 * radius * fracs[i];
                int segs = 8;
                for (int i = 0; i < bandColors.length; i++) {
                    for (int s = 0; s < segs; s++) {
                        float fx0 = -radius + 2 * radius * s / segs;
                        float fx1 = -radius + 2 * radius * (s + 1) / segs;
                        float yT0 = bounds[i] + (float) Math.sin(fx0 / radius * 4 + i * 1.7) * radius * 0.012F;
                        float yT1 = bounds[i] + (float) Math.sin(fx1 / radius * 4 + i * 1.7) * radius * 0.012F;
                        float yB0 = bounds[i + 1] + (float) Math.sin(fx0 / radius * 4 + (i + 1) * 1.7) * radius * 0.012F;
                        float yB1 = bounds[i + 1] + (float) Math.sin(fx1 / radius * 4 + (i + 1) * 1.7) * radius * 0.012F;
                        var pts = new ArrayList<Vector3f>();
                        for (float[] corner : new float[][]{{fx0, yT0}, {fx1, yT1}, {fx1, yB1}, {fx0, yB0}}) {
                            float len2 = corner[0] * corner[0] + corner[1] * corner[1];
                            float sc = len2 > radius * radius * 0.99F ? radius * 0.995F / (float) Math.sqrt(len2) : 1.0F;
                            pts.add(discPt(dir, u, v, DISTANCE - 0.15F, corner[0] * sc, corner[1] * sc));
                        }
                        polyFan(builder, spans, cursor, pts, bandColors[i]);
                    }
                }
                for (int i = 0; i < 90; i++) {
                    float ox = (random.nextFloat() * 2 - 1) * radius * 0.88F;
                    float oy = (random.nextFloat() * 2 - 1) * radius * 0.88F;
                    if (ox * ox + oy * oy > radius * radius * 0.85F) continue;
                    int c = random.nextFloat() < 0.5F ? 0xFFCBB27F : 0xFFFAF4E0;
                    spot(builder, spans, cursor, dir, u, v, ox, oy, radius * (0.04F + random.nextFloat() * 0.08F), (70 << 24) | (c & 0xFFFFFF), -0.2F);
                }
                for (int i = 0; i < 36; i++) {
                    float side = (i % 2 == 0) ? 1.0F : -1.0F;
                    float ox = (random.nextFloat() * 2 - 1) * radius * 0.70F;
                    float oy = side * radius * (0.80F + random.nextFloat() * 0.16F);
                    spot(builder, spans, cursor, dir, u, v, ox, oy, radius * (0.05F + random.nextFloat() * 0.10F), (70 << 24) | 0x969E96, -0.2F);
                }
                if (jupiter) {
                    spot(builder, spans, cursor, dir, u, v, radius * 0.24F, -radius * 0.30F, radius * 0.17F, (235 << 24) | 0xC2543A, -0.25F);
                    spot(builder, spans, cursor, dir, u, v, radius * 0.21F, -radius * 0.28F, radius * 0.11F, (200 << 24) | 0xE07A4A, -0.3F);
                }
            }
            case "neptune" -> {
                for (float[] off : new float[][]{{0.02F, 0.02F}, {0.14F, 0.02F}, {0.26F, 0.0F}}) {
                    spot(builder, spans, cursor, dir, u, v, off[0] * radius, off[1] * radius, radius * 0.16F, (220 << 24) | 0x1D3A78, -0.2F);
                }
                spot(builder, spans, cursor, dir, u, v, radius * 0.14F, radius * 0.02F, radius * 0.11F, (210 << 24) | 0x162E68, -0.25F);
                spot(builder, spans, cursor, dir, u, v, radius * 0.36F, -radius * 0.30F, radius * 0.10F, (190 << 24) | 0x1D3A78, -0.2F);
                discQuad(builder, spans, cursor, dir, u, v, -0.25F, -radius * 0.52F, radius * 0.04F, radius * 0.35F, radius * 0.11F, (150 << 24) | 0xF0F8FF);
                discQuad(builder, spans, cursor, dir, u, v, -0.25F, radius * 0.05F, radius * 0.38F, radius * 0.55F, radius * 0.44F, (120 << 24) | 0xEBF4FF);
                discQuad(builder, spans, cursor, dir, u, v, -0.25F, -radius * 0.30F, -radius * 0.12F, radius * 0.40F, -radius * 0.06F, (120 << 24) | 0xF0F8FF);
            }
            case "sun", "proxima_centauri" -> {
                if (radius > 6.0F) {
                    for (int i = 0; i < 46; i++) {
                        float ox = (random.nextFloat() * 2 - 1) * radius * 0.92F;
                        float oy = (random.nextFloat() * 2 - 1) * radius * 0.92F;
                        if (ox * ox + oy * oy > radius * radius * 0.9F) continue;
                        int c = random.nextFloat() < 0.5F ? 0xFFFFFCE6 : 0xFFFFD68C;
                        spot(builder, spans, cursor, dir, u, v, ox, oy, radius * (0.04F + random.nextFloat() * 0.07F), (60 << 24) | (c & 0xFFFFFF), -0.15F);
                    }
                    if (bodyId.equals("proxima_centauri")) {
                        for (int i = 0; i < 8; i++) {
                            float ox = (random.nextFloat() * 1.2F - 0.25F) * radius * 0.8F;
                            float oy = (random.nextFloat() * 2 - 1) * radius * 0.8F;
                            spot(builder, spans, cursor, dir, u, v, ox, oy, radius * (0.10F + random.nextFloat() * 0.14F), (140 << 24) | 0x7A2408, -0.18F);
                        }
                        for (int i = 0; i < 4; i++) {
                            float ox = -radius * (0.55F + random.nextFloat() * 0.35F);
                            float oy = (random.nextFloat() * 2 - 1) * radius * 0.75F;
                            spot(builder, spans, cursor, dir, u, v, ox, oy, radius * (0.06F + random.nextFloat() * 0.08F), (130 << 24) | 0xFFF4D6, -0.18F);
                        }
                    }
                }
            }
            default -> {
            }
        }
    }

    /** Saturn-style wide multi-band ring (lot C, owner reference): back half behind the disc, front arc after it. */
    private static void saturnRing(BufferBuilder builder, List<Span> spans, int[] cursor, Vector3f dir, float radius, boolean front,int opacity) {
        var basis = discBasis(dir);
        var u = basis[0];
        var v = basis[1];
        float tilt = 0.28F;
        float cosT = (float) Math.cos(tilt);
        float sinT = (float) Math.sin(tilt);
        float[][] radii = {{1.15F, 1.32F}, {1.32F, 1.48F}, {1.48F, 1.62F}, {1.62F, 1.74F}, {1.74F, 1.98F}, {1.98F, 2.18F}, {2.18F, 2.34F}};
        int[] colors = {0xFFD9C8A4, 0xFFB99F74, 0xFFE2D2AE, 0xFF3A332A, 0xFFCBB27F, 0xFFE8DCC0, 0xFFA98F66};
        float dist = DISTANCE + (front ? -0.9F : 1.2F);
        int segments = 36;
        for (int b = 0; b < radii.length; b++) {
            for (int s = 0; s < segments; s++) {
                float a0 = (float) (s * Math.PI * 2 / segments);
                float a1 = (float) ((s + 1) * Math.PI * 2 / segments);
                float amid = (a0 + a1) / 2;
                boolean isFront = Math.sin(amid) < 0;
                if (isFront != front) continue;
                float rIn = radius * radii[b][0];
                float rOut = radius * radii[b][1];
                var pts = new ArrayList<Vector3f>();
                for (float[] pair : new float[][]{{rIn, a0}, {rOut, a0}, {rOut, a1}, {rIn, a1}}) {
                    float x = (float) Math.cos(pair[1]) * pair[0];
                    float y = (float) Math.sin(pair[1]) * pair[0] * 0.36F;
                    float xr = x * cosT - y * sinT;
                    float yr = x * sinT + y * cosT;
                    pts.add(discPt(dir, u, v, dist, xr, yr));
                }
                polyFan(builder, spans, cursor, pts, (opacity<<24)|(colors[b]&0xFFFFFF));
            }
        }
    }

    private static float blackHoleScale(String observer) {
        return switch (observer) {
            case "moon", "mars" -> 1.15F;
            case "europa" -> 1.7F;
            case "titan" -> 2.0F;
            case "triton" -> 2.2F;
            case "proxima_b" -> 3.0F;
            default -> 1.0F;
        };
    }

    private static int dopplerColor(float f) {
        float[] pos = {0F, 0.16F, 0.34F, 0.5F, 0.66F, 0.84F, 1F};
        int[] cols = {0x00FF9650, (125 << 24) | 0xFFAA5A, (238 << 24) | 0xFFF0D2, 0xFFFFFFFF,
                (238 << 24) | 0xFFE8DE, (135 << 24) | 0xFFBA8C, 0x00FF9650};
        for (int i = 1; i < pos.length; i++) {
            if (f <= pos[i]) {
                return lerpArgb(cols[i - 1], cols[i], (f - pos[i - 1]) / (pos[i] - pos[i - 1]));
            }
        }
        return cols[cols.length - 1];
    }

    /** Gargantua-style black hole: thin photon ring, doppler disc band, lensed top/bottom arcs, no diffuse halo. */
    private static void blackHoleGeometry(BufferBuilder builder, List<Span> spans, int[] cursor, Vector3f dir, float r, int skyColor) {
        var basis = discBasis(dir);
        var u = basis[0];
        var v = basis[1];
        float tilt = 0.14F;
        float cosT = (float) Math.cos(tilt);
        float sinT = (float) Math.sin(tilt);
        // A glow wider than the tiny distant silhouette reads as blur; reserve it for closer views.
        if (r > 1.2F) {
            fan(builder, spans, cursor, dir, r * 1.30F, (34 << 24) | 0xFFCD82, 0.9F, SEGMENTS, new Vector3f(u).mul(-r * 0.7F));
            fan(builder, spans, cursor, dir, r * 1.30F, (20 << 24) | 0xFF7A3C, 0.9F, SEGMENTS, new Vector3f(u).mul(r * 0.7F));
        }
        // lensed arcs (far side over the top, near-side image below)
        float[][] arcLayers = {{1.16F, 1.44F, 60}, {1.24F, 1.34F, 80}, {1.12F, 1.26F, 120}, {1.08F, 1.20F, 175}};
        for (float[] layer : arcLayers) {
            int argb = (int) layer[2] << 24 | 0xFFE2C4;
            for (int half = 0; half < 2; half++) {
                int segs = 20;
                for (int s = 0; s < segs; s++) {
                    float a0 = (float) (half * Math.PI + s * Math.PI / segs);
                    float a1 = (float) (half * Math.PI + (s + 1) * Math.PI / segs);
                    var pts = new ArrayList<Vector3f>();
                    for (float[] pair : new float[][]{{layer[0] * r, a0}, {layer[1] * r, a0}, {layer[1] * r, a1}, {layer[0] * r, a1}}) {
                        float x = (float) Math.cos(pair[1]) * pair[0];
                        float y = (float) Math.sin(pair[1]) * pair[0] * 0.92F;
                        pts.add(discPt(dir, u, v, DISTANCE + 0.7F, x, y));
                    }
                    polyFan(builder, spans, cursor, pts, argb);
                }
            }
        }
        // accretion disc band (segmented for the doppler gradient), drawn behind the shadow
        int bandSegs = 14;
        for (int s = 0; s < bandSegs; s++) {
            float f0 = (float) s / bandSegs;
            float f1 = (float) (s + 1) / bandSegs;
            float x0 = -3.1F * r + 6.2F * r * f0;
            float x1 = -3.1F * r + 6.2F * r * f1;
            float xm = (x0 + x1) / 2;
            float halfH = r * 0.16F * (1.0F - (xm * xm) / (3.1F * r * 3.1F * r) * 0.55F);
            var pts = new ArrayList<Vector3f>();
            for (float[] xy : new float[][]{{x0, -halfH}, {x1, -halfH}, {x1, halfH}, {x0, halfH}}) {
                float xr = xy[0] * cosT - xy[1] * sinT;
                float yr = xy[0] * sinT + xy[1] * cosT;
                pts.add(discPt(dir, u, v, DISTANCE + 0.4F, xr, yr));
            }
            polyFan(builder, spans, cursor, pts, dopplerColor((f0 + f1) / 2));
        }
        // photon ring disc (shadow covers the center, leaving the thin ring)
        fan(builder, spans, cursor, dir, r * 1.06F, 0xFFFFF6E8, 0.2F);
        fan(builder, spans, cursor, dir, r, 0xFF050505, 0.0F);
        // near-side strip crossing the shadow
        float fh = r * 0.05F;
        var strip = new ArrayList<Vector3f>();
        for (float[] xy : new float[][]{{-r * 1.3F, -fh}, {r * 1.3F, -fh}, {r * 1.3F, fh}, {-r * 1.3F, fh}}) {
            float xr = xy[0] * cosT - xy[1] * sinT;
            float yr = xy[0] * sinT + xy[1] * cosT;
            strip.add(discPt(dir, u, v, DISTANCE - 0.6F, xr, yr));
        }
        polyFan(builder, spans, cursor, strip, (205 << 24) | 0xFFFAEE);
    }

    /** Maria/highland detail on moon discs (lot C, owner Moon reference): clustered maria, bright ray craters. */
    private static void moonSpots(BufferBuilder builder, List<Span> spans, int[] cursor, String moonId, Vector3f dir, float radius, int color) {
        if (radius < 5.0F) return;
        var random = RandomSource.create(moonId.hashCode());
        var basis = discBasis(dir);
        var u = basis[0];
        var v = basis[1];
        int spotColor = mix(color, 0xFF60646C, 0.5F);
        if (moonId.equals("moon")) {
            float[][] maria = {{-0.32F, 0.30F, 0.34F, 0.30F}, {0.05F, 0.34F, 0.26F, 0.22F}, {0.38F, -0.02F, 0.24F, 0.28F},
                    {-0.48F, -0.18F, 0.20F, 0.24F}, {0.18F, -0.42F, 0.20F, 0.18F}, {-0.10F, -0.10F, 0.22F, 0.26F}};
            for (float[] m : maria) {
                for (int i = 0; i < 6; i++) {
                    float ox = (m[0] + (random.nextFloat() * 2 - 1) * m[2] * 0.55F) * radius;
                    float oy = (m[1] + (random.nextFloat() * 2 - 1) * m[3] * 0.55F) * radius;
                    spot(builder, spans, cursor, dir, u, v, ox, oy, radius * (0.10F + random.nextFloat() * 0.12F), (150 << 24) | (spotColor & 0xFFFFFF), -0.25F);
                }
            }
            // Tycho (lower center, bright with rays) and Copernicus (center, smaller)
            spot(builder, spans, cursor, dir, u, v, radius * 0.02F, -radius * 0.62F, radius * 0.055F, (230 << 24) | 0xFAFAFA, -0.3F);
            spot(builder, spans, cursor, dir, u, v, -radius * 0.08F, radius * 0.02F, radius * 0.045F, (220 << 24) | 0xFAFAFA, -0.3F);
            for (int k = 0; k < 14; k++) {
                float ang = random.nextFloat() * (float) Math.PI * 2;
                float len = radius * (0.30F + random.nextFloat() * 0.35F);
                for (int step = 1; step <= 4; step++) {
                    float ox = radius * 0.02F + (float) Math.cos(ang) * len * step / 4;
                    float oy = -radius * 0.62F + (float) Math.sin(ang) * len * step / 4;
                    spot(builder, spans, cursor, dir, u, v, ox, oy, radius * 0.02F, (70 << 24) | 0xFFFFFF, -0.3F);
                }
            }
        } else {
            for (int i = 0; i < 16; i++) {
                float ox = (random.nextFloat() * 2 - 1) * radius * 0.78F;
                float oy = (random.nextFloat() * 2 - 1) * radius * 0.78F;
                if (ox * ox + oy * oy > radius * radius * 0.64F) continue;
                float spotRadius = radius * (0.10F + random.nextFloat() * 0.16F);
                spot(builder, spans, cursor, dir, u, v, ox, oy, spotRadius, (166 << 24) | (spotColor & 0xFFFFFF), -0.25F);
            }
        }
        if (radius > 18.0F) {
            for (int i = 0; i < 60; i++) {
                float ox = (random.nextFloat() * 2 - 1) * radius * 0.9F;
                float oy = (random.nextFloat() * 2 - 1) * radius * 0.9F;
                if (ox * ox + oy * oy > radius * radius * 0.85F) continue;
                int c = mix(color, 0xFF8A8D94, 0.35F + random.nextFloat() * 0.3F);
                spot(builder, spans, cursor, dir, u, v, ox, oy, radius * (0.02F + random.nextFloat() * 0.03F), (50 << 24) | (c & 0xFFFFFF), -0.28F);
            }
        }
    }

    /** Stylized phase (AS-03), clipped to the disc with enough translucency to retain surface detail. */
    private static void phaseShadow(BufferBuilder builder, List<Span> spans, int[] cursor,
                                     CelestialCatalog catalog, String observer, String moonId,
                                     Vector3f dir, float radius, long epoch, int shadowRgb, int opacity) {
        String star = moonId;
        var body = catalog.body(moonId);
        while (body != null && body.type() != dev.astralindustries.orbit.CelestialBody.Type.STAR && body.parentId() != null) {
            star = body.parentId();
            body = catalog.body(star);
        }
        if (body == null || body.type() != dev.astralindustries.orbit.CelestialBody.Type.STAR) return;
        Vec3 toSunVec = catalog.apparentDirection(moonId, star, epoch);
        var toSun = new Vector3f((float) toSunVec.x, (float) toSunVec.y, (float) toSunVec.z).normalize();
        Vec3 observerVec = catalog.apparentDirection(moonId, observer, epoch);
        var toObserver = new Vector3f((float) observerVec.x, (float) observerVec.y, (float) observerVec.z).normalize();
        double lit = Math.clamp((1 + toSun.dot(toObserver)) / 2, 0, 1);
        if (lit > 0.98) return;
        float sunAlongView = toSun.dot(dir);
        var inPlane = new Vector3f(toSun.x - dir.x * sunAlongView, toSun.y - dir.y * sunAlongView, toSun.z - dir.z * sunAlongView);
        if (inPlane.lengthSquared() < 1.0E-6F) return;
        inPlane.normalize();
        var transverse = new Vector3f(dir).cross(inPlane).normalize();
        float terminator = (float) (1 - 2 * lit);
        for (int i = 0; i < SEGMENTS; i++) {
            float y0 = radius * (2.0F * i / SEGMENTS - 1);
            float y1 = radius * (2.0F * (i + 1) / SEGMENTS - 1);
            float edge0 = (float) Math.sqrt(Math.max(0, radius * radius - y0 * y0));
            float edge1 = (float) Math.sqrt(Math.max(0, radius * radius - y1 * y1));
            float left0 = -edge0;
            float left1 = -edge1;
            float right0 = terminator * edge0;
            float right1 = terminator * edge1;
            if (right0 <= left0 && right1 <= left1) continue;
            polyFan(builder, spans, cursor, List.of(
                    discPt(dir, inPlane, transverse, DISTANCE - 0.5F, left0, y0),
                    discPt(dir, inPlane, transverse, DISTANCE - 0.5F, right0, y0),
                    discPt(dir, inPlane, transverse, DISTANCE - 0.5F, right1, y1),
                    discPt(dir, inPlane, transverse, DISTANCE - 0.5F, left1, y1)),
                    (opacity << 24) | (shadowRgb & 0xFFFFFF));
        }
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


