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
            "proxima_b", new Profile(1.8F, 0.75F), "eventide", new Profile(.75F,.35F));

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
            "sun", "proxima_centauri", "earth", "moon", "mars", "jupiter", "saturn", "europa", "titan", "neptune", "triton", "overworld_stars", "moon_stars", "mars_atmosphere", "mars_sun", "moonview_earth", "europaview_jupiter", "europaview_jupiter_map", "titanview_saturn", "tritonview_neptune", "proximaview_dwarf", "proximaview_black_hole", "eventide_black_hole", "earthview_mars", "earthview_jupiter", "earthview_saturn", "earthview_black_hole", "eclipse_solar", "eclipse_shadow", "meteor_streak"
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
        boolean lunarSurface = site == FlightSite.MOON;
        boolean martianSurface = site == FlightSite.MARS;
        boolean europanSurface = site == FlightSite.EUROPA;
        boolean titanianSurface = site == FlightSite.TITAN;
        boolean tritonSurface = site == FlightSite.TRITON;
        boolean proximaSurface = site == FlightSite.PROXIMA_B;
        boolean eventideSurface = site == FlightSite.EVENTIDE;
        // The approved sky is unmodified outside an exposed water surge; submerged view absorbs starlight.
        float waveTransmission = eventideSurface ? (float)(1.0 - .97 * EventideWaveRenderer.liveImmersion()) : 1.0F;
        if (observer == null && !eventideSurface) return false;
        if (eventideSurface) observer = "eventide";

        for (var old : PENDING_CLOSE) old.close();
        PENDING_CLOSE.clear();

        var catalog = CelestialCatalog.DEFAULT;
        long epoch = state.gameTime;
        long dayTime = mc.level.getOverworldClockTime();
        float titanSunY=(float)Math.sin(2*Math.PI*Math.floorMod(dayTime,24000L)/24000.0);
        float titanDay=smooth(-.22F,.45F,titanSunY);
        float marsSunY=(float)Math.sin(2*Math.PI*Math.floorMod(dayTime,24000L)/24000.0);
        float marsStorm=martianSurface?MarsDustStorm.skyIntensity(mc):0F;
        float marsPlanetAlpha=(1F-smooth(-.22F,.02F,marsSunY))*(1F-.94F*marsStorm);
        float earthNight = Math.min(1F, Math.max(0F, sky.starBrightness * 2.2F)) * sky.rainBrightness;
        if (overworldDimension && (!CelestialCatalog.isOverworldNight(dayTime) || earthNight < .08F)) return false;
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
            if (eventideSurface) {
                if (body.id().equals("black_hole")) quads.add(new TexturedQuad("eventide_black_hole",new Vector3f(0F,.52F,-1F).normalize(),110F,0F,((int)(255*waveTransmission)<<24)|0xFFFFFF));
                continue;
            }
            if (body.id().equals(observer)) continue;
            if (overworldDimension && !CelestialCatalog.visibleInOverworldSky(body.id(), dayTime)) continue;
            Vec3 dirVec = lunarSurface ? lunarSkyDirection(catalog, body.id(), epoch, dayTime) : martianSurface ? marsSkyDirection(catalog,body.id(),epoch,dayTime) : europanSurface ? europaSkyDirection(catalog,body.id(),epoch,dayTime) : titanianSurface ? titanSkyDirection(catalog,body.id(),epoch,dayTime) : tritonSurface ? tritonSkyDirection(catalog,body.id(),epoch,dayTime) : proximaSurface ? proximaSkyDirection(catalog,body.id(),epoch,dayTime) : catalog.skyDirection(observer, body.id(), epoch, dayTime);
            if(overworldDimension&&!body.id().equals("sun")&&!body.id().equals("moon"))dirVec=CelestialCatalog.rotateOverworldStarfield(dirVec,dayTime);
            if (dirVec.lengthSqr() < 0.5 || dirVec.y < -0.08) continue;
            double angular = catalog.angularRadius(observer, body.id(), epoch);
            if (!overworldDimension && !lunarSurface && !martianSurface && !europanSurface && !titanianSurface && !tritonSurface && !proximaSurface && angular < 0.002 && body.type() != dev.astralindustries.orbit.CelestialBody.Type.STAR
                    && body.type() != dev.astralindustries.orbit.CelestialBody.Type.BLACK_HOLE) continue;
            float radius = catalog.skyDiscRadius(observer, body.id(),
                    (float) Math.max(0.9, Math.min(28.0, Math.tan(angular) * DISTANCE)));
            boolean titanHaze=observer.equals("titan"); if(titanHaze&&body.id().equals("saturn"))radius*=.72F;
            boolean tritonNeptune=observer.equals("triton")&&body.id().equals("neptune"); if(tritonNeptune)radius*=.64F;
            int color = COLORS.getOrDefault(body.id(), 0xFFFFFFFF);
            var dir = new Vector3f((float) dirVec.x, (float) dirVec.y, (float) dirVec.z).normalize();

            if(proximaSurface) {
                float proximaRadius=switch(body.id()) {
                    case "proxima_centauri" -> 5.5F; // core occupies only central .18 of halo sprite
                    case "black_hole" -> 4.7F;     // lensed but distant, Eventide remains distinct
                    case "sun" -> .12F;
                    case "earth" -> .065F;
                    case "mars" -> .048F;
                    case "moon" -> .028F;
                    case "jupiter" -> .18F;
                    case "saturn" -> .19F;
                    case "neptune" -> .10F;
                    default -> 0F;
                };
                if(proximaRadius<=0F)continue;
                String tex=switch(body.id()) {
                    case "proxima_centauri" -> "proximaview_dwarf";
                    case "black_hole" -> "proximaview_black_hole";
                    case "earth" -> "moonview_earth";
                    case "mars","jupiter","saturn" -> "earthview_"+body.id();
                    case "sun" -> "mars_sun";
                    default -> body.id();
                };
                quads.add(new TexturedQuad(tex,dir,proximaRadius,0F,0xFFFFFFFF));
                continue;
            }
            if(tritonSurface) {
                // Airless near-side horizon: the local parent dominates, while the inner
                // system recedes and the distant black hole grows modestly.
                float tritonRadius=switch(body.id()) {
                    case "neptune" -> 11.8F;
                    case "earth" -> .16F;
                    case "mars" -> .13F;
                    case "moon" -> .08F;
                    case "jupiter" -> .65F;
                    case "saturn" -> 1.00F;
                    case "proxima_b" -> .27F;
                    case "black_hole" -> 1.65F;
                    case "sun" -> .45F;
                    case "proxima_centauri" -> .23F;
                    default -> 0F;
                };
                if(tritonRadius<=0F) continue;
                if(!body.id().equals("neptune") && dirVec.dot(tritonSkyDirection(catalog,"neptune",epoch,dayTime)) > Math.cos(Math.atan(11.8/DISTANCE))) continue;
                String tex=switch(body.id()) {
                    case "neptune" -> "tritonview_neptune";
                    case "earth" -> "moonview_earth";
                    case "mars","jupiter","saturn","black_hole" -> "earthview_"+body.id();
                    case "sun" -> "mars_sun";
                    case "proxima_b" -> "neptune";
                    default -> body.id();
                };
                quads.add(new TexturedQuad(tex,dir,tritonRadius,0F,body.id().equals("proxima_b")?0xC0BFD8FF:0xFFFFFFFF));
                continue;
            }
            if(titanianSurface) {
                // Thick aerosol haze, art-directed visibility of Saturn from the near side.
                float titanRadius=switch(body.id()) {
                    case "saturn" -> 22.8F;
                    case "earth" -> .25F;
                    case "mars" -> .20F;
                    case "moon" -> .11F;
                    case "jupiter" -> .90F;
                    case "neptune" -> .66F;
                    case "proxima_b" -> .23F;
                    case "black_hole" -> 1.22F;
                    case "sun" -> .65F;
                    case "proxima_centauri" -> .20F;
                    default -> 0F;
                };
                if(titanRadius<=0F) continue;
                // A nearer ringed giant occludes more distant sky objects behind its solid disc.
                if(!body.id().equals("saturn") && dirVec.dot(titanSkyDirection(catalog,"saturn",epoch,dayTime)) > Math.cos(Math.atan(10.5/DISTANCE))) continue;
                float opacity=body.id().equals("sun")?.76F:body.id().equals("saturn")?1F-.77F*titanDay:.64F*(1F-titanDay);
                if(opacity<.04F) continue;
                String tex=switch(body.id()) {
                    case "saturn" -> "titanview_saturn";
                    case "earth" -> "moonview_earth";
                    case "mars","jupiter","black_hole" -> "earthview_"+body.id();
                    case "sun" -> "mars_sun";
                    case "proxima_b" -> "neptune";
                    default -> body.id();
                };
                int rgb=body.id().equals("saturn")?(mix(0xCFA578,0xF5C988,titanDay)&0xFFFFFF):body.id().equals("sun")?0xFFE3A0:0xFFFFFF;
                quads.add(new TexturedQuad(tex,dir,titanRadius,0F,((int)(255*opacity)<<24)|rgb));
                continue;
            }
            if(europanSurface) {
                // Europa's near-side gaze: Jupiter is nearby; each distant object's disc
                // follows the distance hierarchy of our approved Earth, Moon and Mars views.
                float europaRadius=switch(body.id()) {
                    case "jupiter" -> 16.5F;
                    case "earth" -> .40F;
                    case "mars" -> .28F;
                    case "moon" -> .16F;
                    case "saturn" -> 1.48F;
                    case "neptune" -> .51F;
                    case "proxima_b" -> .24F;
                    case "black_hole" -> 1.04F;
                    case "sun" -> .68F;
                    case "proxima_centauri" -> .22F;
                    default -> 0F;
                };
                if(europaRadius<=0F) continue;
                String tex=switch(body.id()) {
                    case "jupiter" -> "europaview_jupiter";
                    case "earth" -> "moonview_earth";
                    case "mars","saturn","black_hole" -> "earthview_"+body.id();
                    case "sun" -> "mars_sun";
                    case "proxima_b" -> "neptune";
                    default -> body.id();
                };
                quads.add(new TexturedQuad(tex,dir,europaRadius,0F,body.id().equals("proxima_b")?0xC0BFD8FF:0xFFFFFFFF));
                continue;
            }
            if(martianSurface) {
                if(body.id().equals("sun")) {
                    quads.add(new TexturedQuad("mars_sun",dir,1.28F,0F,((int)(255*(1F-.89F*marsStorm))<<24)|0xFFFFFF));
                    continue;
                }
                if(marsPlanetAlpha<.08F) continue;
                float marsRadius=switch(body.id()) {
                    case "earth" -> .67F;
                    case "moon" -> .22F;
                    case "jupiter" -> .95F;
                    case "saturn" -> 1.20F;
                    case "neptune" -> .42F;
                    case "proxima_b" -> .24F;
                    case "black_hole" -> .82F;
                    case "proxima_centauri" -> .22F;
                    default -> 0F;
                };
                if(marsRadius<=0F) continue;
                String tex=switch(body.id()) {
                    case "earth" -> "moonview_earth";
                    case "jupiter","saturn","black_hole" -> "earthview_"+body.id();
                    case "proxima_b" -> "neptune";
                    default -> body.id();
                };
                int rgb=body.id().equals("proxima_b")?0xBFD8FF:0xFFFFFF;
                quads.add(new TexturedQuad(tex,dir,marsRadius,0F,((int)(255*marsPlanetAlpha)<<24)|rgb));
                continue;
            }
            if (lunarSurface) {
                // Surface-only visual scaling; catalog positions and horizon remain unchanged.
                float lunarRadius = switch(body.id()) {
                    case "earth" -> 4.15F;
                    case "mars" -> .48F;
                    case "jupiter" -> .76F;
                    case "saturn" -> 1.08F;
                    case "neptune" -> .40F;
                    case "proxima_b" -> .27F;
                    case "black_hole" -> .70F;
                    default -> 0F;
                };
                if(lunarRadius > 0F) {
                    String tex = switch(body.id()) {
                        case "mars", "jupiter", "saturn", "black_hole" -> "earthview_"+body.id();
                        case "earth" -> "moonview_earth";
                        case "proxima_b" -> "neptune";
                        default -> body.id();
                    };
                    quads.add(new TexturedQuad(tex,dir,lunarRadius,0F,body.id().equals("proxima_b") ? 0xC0BFD8FF : 0xFFFFFFFF));
                    continue;
                }
                if(body.type()==dev.astralindustries.orbit.CelestialBody.Type.MOON && angular < .002) continue;
            }
            if (overworldDimension) {
                radius = switch(body.id()) { case "moon" -> 3.375F; case "mars" -> .43F; case "jupiter" -> .70F; case "saturn" -> 1.0F; case "black_hole" -> .65F; default -> 0F; };
                if(radius<=0)continue;
            }
            if(overworldDimension&&body.id().equals("moon")){
                float lunar=AstronomicalEventVisual.progress(dev.astralindustries.orbit.AstronomicalEvents.Kind.LUNAR);
                if(lunar>=0){float blood=dev.astralindustries.orbit.AstronomicalEvents.envelope(lunar);quads.add(new TexturedQuad("moon",dir,radius,0F,AstronomicalEventVisual.blend(0xFFFFFFFF,0xFFD8784F,blood)));continue;}
            }
            if (overworldDimension && (body.id().equals("mars") || body.id().equals("jupiter") || body.id().equals("saturn") || body.id().equals("black_hole"))) {
                quads.add(new TexturedQuad("earthview_"+body.id(),dir,radius,0F));
                continue;
            }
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
        if (!overworldDimension && !lunarSurface && !martianSurface && !europanSurface && !titanianSurface && !tritonSurface && !proximaSurface && !eventideSurface && starAlpha > 0.02F) {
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
            if(overworldDimension) drawOverworldStars(mc, earthNight, dayTime, "overworld_stars");
            if(lunarSurface) drawOverworldStars(mc, 1F, Math.floorMod(epoch,655200L)*24000L/655200L, "moon_stars");
            if(eventideSurface) {drawOverworldStars(mc,.70F*waveTransmission,7000L,"moon_stars");drawEventideAtmosphere(mc);}
            if(proximaSurface) { drawOverworldStars(mc,1F,9800L,"overworld_stars"); drawProximaAtmosphere(mc,epoch,dayTime); }
            if(tritonSurface) drawOverworldStars(mc,.82F,Math.floorMod(32000L-epoch,141120L)*24000L/141120L,"moon_stars");
            if(europanSurface) drawOverworldStars(mc,1F,Math.floorMod(epoch+19000L,85200L)*24000L/85200L,"moon_stars");
            if(titanianSurface){if(titanDay<.95F)drawOverworldStars(mc,1F,dayTime,"moon_stars");drawTitanAtmosphere(mc,dayTime,titanSunY);}
            if(martianSurface) {
                if(marsSunY<.35F) drawOverworldStars(mc,1F,dayTime,"moon_stars");
                drawMartianAtmosphere(mc,dayTime,marsSunY,marsStorm);
            }
            drawFanPass(mc, builder, spans);
            if(titanianSurface) quads.sort(java.util.Comparator.comparingInt(q -> q.bodyId().equals("titanview_saturn")?1:0));
            if(tritonSurface) quads.sort(java.util.Comparator.comparingInt(q -> q.bodyId().equals("tritonview_neptune")?1:0));
            drawTexturedQuads(mc, quads);
            drawFanPass(mc, overlayBuilder, overlaySpans);
            if(overworldDimension)drawMeteorShower(mc,epoch,earthNight);
        } finally {
            overlayByteBuilder.close();
            byteBuilder.close();
        }
        return true;
    }

    private static float smooth(float lo,float hi,float x) {
        float t=Math.max(0F,Math.min(1F,(x-lo)/(hi-lo)));
        return t*t*(3F-2F*t);
    }
    /** Local day frame: the sun rises and sets with the existing clock; other
     * bodies share the rotation, with their catalog separations preserved. */
    public static Vec3 marsSkyDirection(CelestialCatalog catalog,String target,long epoch,long dayTime) {
        double angle=2*Math.PI*Math.floorMod(dayTime,24000L)/24000.0;
        if(target.equals("sun"))return new Vec3(Math.cos(angle),Math.sin(angle),0);
        Vec3 solar=catalog.apparentDirection("mars","sun",epoch);
        Vec3 east=new Vec3(solar.x,0,solar.z).normalize();
        Vec3 north=new Vec3(-east.z,0,east.x);
        Vec3 dir=catalog.skyDirection("mars",target,epoch,dayTime);
        double along=dir.dot(east),c=Math.cos(angle),s=Math.sin(angle);
        return new Vec3(along*c-dir.y*s,along*s+dir.y*c,dir.dot(north)).normalize();
    }
    /** Consistent Earth sun in normal daylight and throughout the solar eclipse.
     * The Moon alone covers the same texture; its halo becomes the visible corona. */
    public static void renderOverworldSun(com.mojang.blaze3d.vertex.PoseStack pose,float p,float rain){
        var mc=Minecraft.getInstance();
        for(var old:PENDING_CLOSE)old.close();PENDING_CLOSE.clear();
        var dir=pose.last().pose().transformDirection(new Vector3f(0,1,0)).normalize();
        int opacity=(int)(rain*255);
        var sun=new TexturedQuad("eclipse_solar",dir,12F,0F,(opacity<<24)|0xFFFFFF);
        if(p<0){drawTexturedQuads(mc,List.of(sun));return;}
        var axis=pose.last().pose().transformDirection(new Vector3f(1,0,0)).normalize();
        var moonDir=new Vector3f(dir).mul(DISTANCE).add(new Vector3f(axis).mul((p-.5F)*30F)).normalize();
        float silhouette=Math.clamp(Math.min(p,1-p)*12F,0F,1F);
        drawTexturedQuads(mc,List.of(sun,
            new TexturedQuad("eclipse_shadow",moonDir,6.4F,1F,((int)(opacity*silhouette)<<24)|0xFFFFFF)));
    }
    /** All visible meteors share one bounded textured mesh and one render pass. */
    private static void drawMeteorShower(Minecraft mc,long epoch,float night){
        float p=AstronomicalEventVisual.progress(dev.astralindustries.orbit.AstronomicalEvents.Kind.METEORS);
        if(p<0||night<.08F)return;
        ensureTextures(mc);
        var texture=mc.getTextureManager().getTexture(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"sky/meteor_streak"));
        if(texture.getTextureView()==null)return;
        var bytes=ByteBufferBuilder.exactlySized(32768);
        var tb=new BufferBuilder(bytes,VertexFormat.Mode.TRIANGLES,DefaultVertexFormat.POSITION_TEX_COLOR);
        int count=0;
        try{
            for(int i=0;i<24;i++){
                long age=Math.floorMod(epoch+i*13L,100L);
                if(age>30)continue;
                long cycle=Math.floorDiv(epoch+i*13L,100L);
                var rng=RandomSource.create(98231L+cycle*127L+i*37L);
                float angle=rng.nextFloat()*(float)Math.PI*2,elevation=.32F+rng.nextFloat()*.95F;
                var dir=new Vector3f((float)(Math.cos(angle)*Math.cos(elevation)),(float)Math.sin(elevation),(float)(Math.sin(angle)*Math.cos(elevation))).normalize();
                var side=new Vector3f(0,1,0).cross(dir).normalize();
                var down=new Vector3f(dir).cross(side).normalize().negate();
                var motion=new Vector3f(down).mul(.85F).add(new Vector3f(side).mul(.5F)).normalize();
                var center=new Vector3f(dir).mul(DISTANCE).add(new Vector3f(motion).mul(age*.42F));
                var tail=new Vector3f(center).sub(new Vector3f(motion).mul(6.5F+rng.nextFloat()*3F));
                var width=new Vector3f(dir).cross(motion).normalize().mul(.32F);
                float alpha=night*Math.min(1F,Math.min(age,30-age)/5F)*Math.min(1F,dev.astralindustries.orbit.AstronomicalEvents.envelope(p)*3F);
                if(alpha<=0)continue;
                int tint=((int)(alpha*255)<<24)|0xFFFFFF;
                var a=new Vector3f(tail).add(width);var b=new Vector3f(center).add(width);var c=new Vector3f(center).sub(width);var d=new Vector3f(tail).sub(width);
                texVertex(tb,a,0,0,tint);texVertex(tb,b,1,0,tint);texVertex(tb,c,1,1,tint);
                texVertex(tb,a,0,0,tint);texVertex(tb,c,1,1,tint);texVertex(tb,d,0,1,tint);
                count+=6;
            }
            if(count==0)return;
            var mesh=tb.buildOrThrow();
            try{
                var device=RenderSystem.getDevice();var vb=device.createBuffer(()->"astral_meteor_streaks",com.mojang.blaze3d.buffers.GpuBuffer.USAGE_VERTEX|com.mojang.blaze3d.buffers.GpuBuffer.USAGE_COPY_DST,mesh.vertexBuffer());
                PENDING_CLOSE.add(vb);var target=mc.getMainRenderTarget();var transform=RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrix(),ARGB.vector4fFromARGB32(0xFFFFFFFF),new Vector3f(),new Matrix4f());
                try(var pass=device.createCommandEncoder().createRenderPass(()->"Astral meteor shower",target.getColorTextureView(),OptionalInt.empty(),target.getDepthTextureView(),OptionalDouble.empty())){
                    pass.setPipeline(TEXTURED_SKY);RenderSystem.bindDefaultUniforms(pass);pass.bindTexture("Sampler0",texture.getTextureView(),RenderSystem.getSamplerCache().getClampToEdge(com.mojang.blaze3d.textures.FilterMode.LINEAR));pass.setUniform("DynamicTransforms",transform);pass.setVertexBuffer(0,vb);pass.draw(0,count);
                }
            }finally{mesh.close();}
        }finally{bytes.close();}
    }
    private static int martianSkyColor(Vector3f p,float sunY,Vec3 sun,float storm) {
        float y=Math.max(0,p.y/95F);
        float horizon=(float)Math.exp(-y/.22F);
        float day=smooth(.02F,.52F,sunY);
        float twilight=(float)Math.exp(-Math.pow(sunY/.135F,2));
        int night=mix(0x030711,0x754F43,horizon);
        int dusk=mix(0x563F44,0xCC8054,horizon);
        int bright=mix(0xB67C70,0xE0A17C,horizon);
        int color=mix(mix(night,dusk,twilight),bright,day);
        double alignment=(p.x*sun.x+p.y*sun.y+p.z*sun.z)/95.0;
        float halo=(float)Math.exp(-Math.max(0,1-alignment)/.020F);
        color=mix(color,0x9FC5D3,Math.min(.91F,twilight*halo*.92F));
        color=mix(color,0xF7D4A8,day*halo*.38F);
        float opacity=Math.max(smooth(-.24F,.20F,sunY),twilight*.96F);
        opacity=Math.max(opacity,(float)Math.exp(-y/.095F)*.46F);
        color=mix(color,mix(0x2E1D24,0xAD6748,day),storm*.75F);
        opacity=Math.min(1F,Math.max(opacity,storm*.94F));
        return ((int)(opacity*255F)<<24)|(color&0xFFFFFF);
    }
    /** One colored sky dome; no world, fog, time or gameplay rules are modified. */
    private static void drawMartianAtmosphere(Minecraft mc,long dayTime,float sunY,float storm) {
        ensureTextures(mc);
        var texture=mc.getTextureManager().getTexture(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"sky/mars_atmosphere"));
        if(texture.getTextureView()==null)return;
        Vec3 sun=marsSkyDirection(CelestialCatalog.DEFAULT,"sun",0,dayTime);
        final int rings=40,slices=96;
        var bytes=ByteBufferBuilder.exactlySized(1<<20);
        var tb=new BufferBuilder(bytes,VertexFormat.Mode.TRIANGLES,DefaultVertexFormat.POSITION_TEX_COLOR);
        for(int y=0;y<rings;y++)for(int x=0;x<slices;x++){
            float u0=x/(float)slices,u1=(x+1)/(float)slices,v0=y/(float)rings,v1=(y+1)/(float)rings;
            Vector3f a=starSphere(u0,v0,0),b=starSphere(u1,v0,0),c=starSphere(u1,v1,0),d=starSphere(u0,v1,0);
            int ca=martianSkyColor(a,sunY,sun,storm),cb=martianSkyColor(b,sunY,sun,storm),cc=martianSkyColor(c,sunY,sun,storm),cd=martianSkyColor(d,sunY,sun,storm);
            texVertex(tb,a,.5F,.5F,ca);texVertex(tb,b,.5F,.5F,cb);texVertex(tb,c,.5F,.5F,cc);
            texVertex(tb,a,.5F,.5F,ca);texVertex(tb,c,.5F,.5F,cc);texVertex(tb,d,.5F,.5F,cd);
        }
        var mesh=tb.buildOrThrow();
        try {
            var device=RenderSystem.getDevice();
            var vb=device.createBuffer(()->"astral_mars_atmosphere",com.mojang.blaze3d.buffers.GpuBuffer.USAGE_VERTEX|com.mojang.blaze3d.buffers.GpuBuffer.USAGE_COPY_DST,mesh.vertexBuffer());
            PENDING_CLOSE.add(vb);
            var target=mc.getMainRenderTarget();
            var transform=RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrix(),ARGB.vector4fFromARGB32(0xFFFFFFFF),new Vector3f(),new Matrix4f());
            try(var pass=device.createCommandEncoder().createRenderPass(()->"Astral Martian Atmosphere",target.getColorTextureView(),OptionalInt.empty(),target.getDepthTextureView(),OptionalDouble.empty())){
                pass.setPipeline(TEXTURED_SKY);RenderSystem.bindDefaultUniforms(pass);
                pass.bindTexture("Sampler0",texture.getTextureView(),texture.getSampler());
                pass.setUniform("DynamicTransforms",transform);pass.setVertexBuffer(0,vb);pass.draw(0,rings*slices*6);
            }
        } finally {mesh.close();bytes.close();}
    }
    private static void drawTitanAtmosphere(Minecraft mc,long dayTime,float sunY) {
        ensureTextures(mc);
        var texture=mc.getTextureManager().getTexture(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"sky/mars_atmosphere"));
        if(texture.getTextureView()==null)return;
        Vec3 sun=titanSkyDirection(CelestialCatalog.DEFAULT,"sun",0,dayTime);
        final int rings=40,slices=96;
        var bytes=ByteBufferBuilder.exactlySized(1<<20);
        var tb=new BufferBuilder(bytes,VertexFormat.Mode.TRIANGLES,DefaultVertexFormat.POSITION_TEX_COLOR);
        for(int y=0;y<rings;y++)for(int x=0;x<slices;x++){
            float u0=x/(float)slices,u1=(x+1)/(float)slices,v0=y/(float)rings,v1=(y+1)/(float)rings;
            Vector3f a=starSphere(u0,v0,0),b=starSphere(u1,v0,0),c=starSphere(u1,v1,0),d=starSphere(u0,v1,0);
            int ca=titanSkyColor(a,sunY,sun),cb=titanSkyColor(b,sunY,sun),cc=titanSkyColor(c,sunY,sun),cd=titanSkyColor(d,sunY,sun);
            texVertex(tb,a,.5F,.5F,ca);texVertex(tb,b,.5F,.5F,cb);texVertex(tb,c,.5F,.5F,cc);
            texVertex(tb,a,.5F,.5F,ca);texVertex(tb,c,.5F,.5F,cc);texVertex(tb,d,.5F,.5F,cd);
        }
        var mesh=tb.buildOrThrow();
        try {
            var device=RenderSystem.getDevice();
            var vb=device.createBuffer(()->"astral_titan_atmosphere",com.mojang.blaze3d.buffers.GpuBuffer.USAGE_VERTEX|com.mojang.blaze3d.buffers.GpuBuffer.USAGE_COPY_DST,mesh.vertexBuffer());
            PENDING_CLOSE.add(vb);
            var target=mc.getMainRenderTarget();
            var transform=RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrix(),ARGB.vector4fFromARGB32(0xFFFFFFFF),new Vector3f(),new Matrix4f());
            try(var pass=device.createCommandEncoder().createRenderPass(()->"Astral Titan Atmosphere",target.getColorTextureView(),OptionalInt.empty(),target.getDepthTextureView(),OptionalDouble.empty())){
                pass.setPipeline(TEXTURED_SKY);RenderSystem.bindDefaultUniforms(pass);
                pass.bindTexture("Sampler0",texture.getTextureView(),texture.getSampler());
                pass.setUniform("DynamicTransforms",transform);pass.setVertexBuffer(0,vb);pass.draw(0,rings*slices*6);
            }
        } finally {mesh.close();bytes.close();}
    }
    /** Fixed twilight-side frame: preserve the local star/black-hole separation, while
     * tilting the observational sky so the warm red dwarf sits low and the distant
     * black hole appears above it. No orbital catalog or clock data is changed. */
    public static Vec3 proximaSkyDirection(CelestialCatalog catalog,String target,long epoch,long dayTime) {
        Vec3 sun=catalog.apparentDirection("proxima_b","proxima_centauri",epoch);
        Vec3 hole=catalog.apparentDirection("proxima_b","black_hole",epoch);
        Vec3 side=hole.subtract(sun.scale(hole.dot(sun))).normalize();
        Vec3 cross=sun.cross(side).normalize();
        Vec3 fixedSun=new Vec3(0,.145,.98943).normalize();
        Vec3 up=new Vec3(0,.98943,-.145).normalize(),right=new Vec3(1,0,0);
        Vec3 fixedSide=right.scale(.48).add(up.scale(.877)).normalize();
        Vec3 fixedCross=fixedSun.cross(fixedSide).normalize();
        Vec3 v=catalog.skyDirection("proxima_b",target,epoch,dayTime);
        return fixedSun.scale(v.dot(sun)).add(fixedSide.scale(v.dot(side))).add(fixedCross.scale(v.dot(cross))).normalize();
    }
    private static int proximaSkyColor(Vector3f p,Vec3 sun) {
        float y=Math.max(0,p.y/95F),horizon=(float)Math.exp(-y/.19F);
        double align=(p.x*sun.x+p.y*sun.y+p.z*sun.z)/95.0;
        float warm=(float)Math.exp(-Math.max(0,1-align)/.06);
        int rgb=mix(0x210F29,0x4A1834,horizon);
        rgb=mix(rgb,0xB84C32,warm*.90F);
        float alpha=Math.min(.79F,.11F+.26F*horizon+.51F*warm);
        return (int)(alpha*255)<<24 | rgb&0xFFFFFF;
    }
    private static int eventideSkyColor(Vector3f p,Vec3 sun) {
        float y=Math.max(0,p.y/95F),horizon=(float)Math.exp(-y/.15F);
        double align=(p.x*sun.x+p.y*sun.y+p.z*sun.z)/95.0;
        float warm=(float)Math.exp(-Math.max(0,1-align)/.06);
        int rgb=mix(0x060A15,0x426070,horizon);
        rgb=mix(rgb,0x92775E,warm*.26F);
        float alpha=Math.min(.83F,.12F+.68F*horizon+.12F*warm);
        return (int)(alpha*255)<<24 | rgb&0xFFFFFF;
    }
    private static void drawEventideAtmosphere(Minecraft mc) {
        ensureTextures(mc);
        var texture=mc.getTextureManager().getTexture(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"sky/mars_atmosphere"));
        if(texture.getTextureView()==null)return;
        Vec3 sun=new Vec3(0,.41,-1).normalize();
        final int rings=40,slices=96;
        var bytes=ByteBufferBuilder.exactlySized(1<<20);
        var tb=new BufferBuilder(bytes,VertexFormat.Mode.TRIANGLES,DefaultVertexFormat.POSITION_TEX_COLOR);
        for(int y=0;y<rings;y++)for(int x=0;x<slices;x++){
            float u0=x/(float)slices,u1=(x+1)/(float)slices,v0=y/(float)rings,v1=(y+1)/(float)rings;
            Vector3f a=starSphere(u0,v0,0),b=starSphere(u1,v0,0),c=starSphere(u1,v1,0),d=starSphere(u0,v1,0);
            int ca=eventideSkyColor(a,sun),cb=eventideSkyColor(b,sun),cc=eventideSkyColor(c,sun),cd=eventideSkyColor(d,sun);
            texVertex(tb,a,.5F,.5F,ca);texVertex(tb,b,.5F,.5F,cb);texVertex(tb,c,.5F,.5F,cc);
            texVertex(tb,a,.5F,.5F,ca);texVertex(tb,c,.5F,.5F,cc);texVertex(tb,d,.5F,.5F,cd);
        }
        var mesh=tb.buildOrThrow();
        try {
            var device=RenderSystem.getDevice();
            var vb=device.createBuffer(()->"astral_eventide_atmosphere",com.mojang.blaze3d.buffers.GpuBuffer.USAGE_VERTEX|com.mojang.blaze3d.buffers.GpuBuffer.USAGE_COPY_DST,mesh.vertexBuffer());
            PENDING_CLOSE.add(vb);
            var target=mc.getMainRenderTarget();
            var transform=RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrix(),ARGB.vector4fFromARGB32(0xFFFFFFFF),new Vector3f(),new Matrix4f());
            try(var pass=device.createCommandEncoder().createRenderPass(()->"Astral Eventide Atmosphere",target.getColorTextureView(),OptionalInt.empty(),target.getDepthTextureView(),OptionalDouble.empty())){
                pass.setPipeline(TEXTURED_SKY);RenderSystem.bindDefaultUniforms(pass);
                pass.bindTexture("Sampler0",texture.getTextureView(),texture.getSampler());
                pass.setUniform("DynamicTransforms",transform);pass.setVertexBuffer(0,vb);pass.draw(0,rings*slices*6);
            }
        } finally {mesh.close();bytes.close();}
    }
    private static void drawProximaAtmosphere(Minecraft mc,long epoch,long dayTime) {
        ensureTextures(mc);
        var texture=mc.getTextureManager().getTexture(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"sky/mars_atmosphere"));
        if(texture.getTextureView()==null)return;
        Vec3 sun=proximaSkyDirection(CelestialCatalog.DEFAULT,"proxima_centauri",epoch,dayTime);
        final int rings=40,slices=96;
        var bytes=ByteBufferBuilder.exactlySized(1<<20);
        var tb=new BufferBuilder(bytes,VertexFormat.Mode.TRIANGLES,DefaultVertexFormat.POSITION_TEX_COLOR);
        for(int y=0;y<rings;y++)for(int x=0;x<slices;x++){
            float u0=x/(float)slices,u1=(x+1)/(float)slices,v0=y/(float)rings,v1=(y+1)/(float)rings;
            Vector3f a=starSphere(u0,v0,0),b=starSphere(u1,v0,0),c=starSphere(u1,v1,0),d=starSphere(u0,v1,0);
            int ca=proximaSkyColor(a,sun),cb=proximaSkyColor(b,sun),cc=proximaSkyColor(c,sun),cd=proximaSkyColor(d,sun);
            texVertex(tb,a,.5F,.5F,ca);texVertex(tb,b,.5F,.5F,cb);texVertex(tb,c,.5F,.5F,cc);
            texVertex(tb,a,.5F,.5F,ca);texVertex(tb,c,.5F,.5F,cc);texVertex(tb,d,.5F,.5F,cd);
        }
        var mesh=tb.buildOrThrow();
        try {
            var device=RenderSystem.getDevice();
            var vb=device.createBuffer(()->"astral_proxima_atmosphere",com.mojang.blaze3d.buffers.GpuBuffer.USAGE_VERTEX|com.mojang.blaze3d.buffers.GpuBuffer.USAGE_COPY_DST,mesh.vertexBuffer());
            PENDING_CLOSE.add(vb);
            var target=mc.getMainRenderTarget();
            var transform=RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrix(),ARGB.vector4fFromARGB32(0xFFFFFFFF),new Vector3f(),new Matrix4f());
            try(var pass=device.createCommandEncoder().createRenderPass(()->"Astral Proxima Atmosphere",target.getColorTextureView(),OptionalInt.empty(),target.getDepthTextureView(),OptionalDouble.empty())){
                pass.setPipeline(TEXTURED_SKY);RenderSystem.bindDefaultUniforms(pass);
                pass.bindTexture("Sampler0",texture.getTextureView(),texture.getSampler());
                pass.setUniform("DynamicTransforms",transform);pass.setVertexBuffer(0,vb);pass.draw(0,rings*slices*6);
            }
        } finally {mesh.close();bytes.close();}
    }
    /** Representative fixed near-side frame for retrograde, tidally locked Triton. */
    public static Vec3 tritonSkyDirection(CelestialCatalog catalog,String target,long epoch,long dayTime) {
        Vec3 v=catalog.skyDirection("triton",target,epoch,dayTime);
        Vec3 parent=catalog.apparentDirection("triton","neptune",epoch);
        Vec3 north=new Vec3(parent.x,0,parent.z).normalize(),east=new Vec3(-north.z,0,north.x);
        Vec3 fixedNorth=new Vec3(-.73,0,.68).normalize(),fixedEast=new Vec3(-fixedNorth.z,0,fixedNorth.x);
        double shift=.30-Math.asin(parent.y),c=Math.cos(shift),s=Math.sin(shift),r=v.dot(north);
        return fixedNorth.scale(r*c-v.y*s).add(0,r*s+v.y*c,0).add(fixedEast.scale(v.dot(east)));
    }
    /** Representative near-side frame for the tidally locked moon Titan. */
    public static Vec3 titanSkyDirection(CelestialCatalog catalog,String target,long epoch,long dayTime) {
        double a=2*Math.PI*Math.floorMod(dayTime,24000L)/24000.0;
        if(target.equals("sun"))return new Vec3(Math.cos(a)*.35,Math.sin(a),Math.cos(a)*.93675).normalize();
        Vec3 v=catalog.skyDirection("titan",target,epoch,dayTime);
        Vec3 parent=catalog.apparentDirection("titan","saturn",epoch);
        Vec3 north=new Vec3(parent.x,0,parent.z).normalize(),east=new Vec3(-north.z,0,north.x);
        Vec3 fixedNorth=new Vec3(.654,0,.757).normalize(),fixedEast=new Vec3(-fixedNorth.z,0,fixedNorth.x);
        double shift=.30-Math.asin(parent.y),c=Math.cos(shift),s=Math.sin(shift),r=v.dot(north);
        return fixedNorth.scale(r*c-v.y*s).add(0,r*s+v.y*c,0).add(fixedEast.scale(v.dot(east)));
    }
    private static int titanSkyColor(Vector3f p,float sunY,Vec3 sun) {
        float y=Math.max(0,p.y/95F),day=smooth(-.22F,.45F,sunY),horizon=(float)Math.exp(-y/.20F);
        int dark=mix(0x1C1513,0x985426,horizon),bright=mix(0xC58938,0xE1A452,horizon);
        int color=mix(dark,bright,day);
        double alignment=(p.x*sun.x+p.y*sun.y+p.z*sun.z)/95.0;
        float halo=(float)Math.exp(-Math.max(0,1-alignment)/.033F);
        color=mix(color,0xFFE2A3,halo*.48F*day);
        float opacity=Math.max(.76F+.24F*day,(float)Math.exp(-y/.11F)*.96F);
        return ((int)(opacity*255F)<<24)|(color&0xFFFFFF);
    }
    /** Same near-side rule as lunar sky, now using the Jupiter parent and Europa orbit. */
    public static Vec3 europaSkyDirection(CelestialCatalog catalog,String target,long epoch,long dayTime) {
        Vec3 v=catalog.skyDirection("europa",target,epoch,dayTime);
        Vec3 jupiter=catalog.apparentDirection("europa","jupiter",epoch);
        Vec3 north=new Vec3(jupiter.x,0,jupiter.z).normalize();
        Vec3 east=new Vec3(-north.z,0,north.x);
        double shift=.36-Math.asin(jupiter.y),c=Math.cos(shift),s=Math.sin(shift),r=v.dot(north);
        // Body-fixed near-side frame: Jupiter stays at nearly the same azimuth and elevation.
        Vec3 fixedNorth=new Vec3(-.362,0,-.932).normalize();
        Vec3 fixedEast=new Vec3(-fixedNorth.z,0,fixedNorth.x);
        return fixedNorth.scale(r*c-v.y*s).add(0,r*s+v.y*c,0).add(fixedEast.scale(v.dot(east)));
    }
    /** Local near-side lunar sky frame. One common tilt preserves angular separations
     * and keeps the tidally locked Earth above the representative landing horizon. */
    public static Vec3 lunarSkyDirection(CelestialCatalog catalog, String target, long epoch, long dayTime) {
        Vec3 v=catalog.skyDirection("moon",target,epoch,dayTime);
        Vec3 earth=catalog.apparentDirection("moon","earth",epoch);
        Vec3 north=new Vec3(earth.x,0,earth.z).normalize();
        Vec3 east=new Vec3(-north.z,0,north.x);
        double shift=.38-Math.asin(earth.y);
        double c=Math.cos(shift),s=Math.sin(shift),r=v.dot(north);
        return north.scale(r*c-v.y*s).add(0,r*s+v.y*c,0).add(east.scale(v.dot(east)));
    }
    /** Dense, deterministic star atlas. One batched draw rather than thousands of fans. */
    private static void drawOverworldStars(Minecraft mc, float opacity, long dayTime, String atlas) {
        ensureTextures(mc);
        var texture=mc.getTextureManager().getTexture(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"sky/"+atlas));
        if(texture.getTextureView()==null)return;
        int tint=((int)(255*Math.min(1,opacity))<<24)|0xFFFFFF;
        var bytes=ByteBufferBuilder.exactlySized(1<<20);
        var tb=new BufferBuilder(bytes,VertexFormat.Mode.TRIANGLES,DefaultVertexFormat.POSITION_TEX_COLOR);
        final int rings=24, slices=64;
        // The field rotates with the clock; the texture itself has no painted celestial bodies.
        float turn=(float)CelestialCatalog.overworldStarfieldTurn(dayTime);
        for(int y=0;y<rings;y++)for(int x=0;x<slices;x++){
            float u0=x/(float)slices,u1=(x+1)/(float)slices,v0=y/(float)rings,v1=(y+1)/(float)rings;
            Vector3f a=starSphere(u0,v0,turn),b=starSphere(u1,v0,turn),c=starSphere(u1,v1,turn),d=starSphere(u0,v1,turn);
            texVertex(tb,a,u0,v0,tint);texVertex(tb,b,u1,v0,tint);texVertex(tb,c,u1,v1,tint);
            texVertex(tb,a,u0,v0,tint);texVertex(tb,c,u1,v1,tint);texVertex(tb,d,u0,v1,tint);
        }
        var mesh=tb.buildOrThrow();
        try {
            var device=RenderSystem.getDevice();
            var vb=device.createBuffer(()->"astral_overworld_star_atlas",com.mojang.blaze3d.buffers.GpuBuffer.USAGE_VERTEX|com.mojang.blaze3d.buffers.GpuBuffer.USAGE_COPY_DST,mesh.vertexBuffer());
            PENDING_CLOSE.add(vb);
            var target=mc.getMainRenderTarget();
            var transform=RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrix(),ARGB.vector4fFromARGB32(0xFFFFFFFF),new Vector3f(),new Matrix4f());
            try(var pass=device.createCommandEncoder().createRenderPass(()->"Astral Overworld Night",target.getColorTextureView(),OptionalInt.empty(),target.getDepthTextureView(),OptionalDouble.empty())){
                pass.setPipeline(TEXTURED_SKY);RenderSystem.bindDefaultUniforms(pass);
                pass.bindTexture("Sampler0",texture.getTextureView(),texture.getSampler());
                pass.setUniform("DynamicTransforms",transform);pass.setVertexBuffer(0,vb);pass.draw(0,rings*slices*6);
            }
        } finally {mesh.close();bytes.close();}
    }

    private static Vector3f starSphere(float u,float v,float turn){
        double lat=Math.PI*(.5-v),lon=2*Math.PI*u+turn;
        float r=95F;
        return new Vector3f((float)(Math.cos(lat)*Math.cos(lon)*r),(float)(Math.sin(lat)*r),(float)(Math.cos(lat)*Math.sin(lon)*r));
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

    /** Orthographic gas-giant surface mesh with a repeating cylindrical cloud atlas.
     * A 9.9-hour period on our 24,000-tick day clock. Cloud longitudes move;
     * the disc normal, apparent size and fixed solar shading do not spin. */
    private static boolean drawRotatingJupiter(Minecraft mc,TexturedQuad quad,long clock) {
        var texture=mc.getTextureManager().getTexture(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"sky/europaview_jupiter_map"));
        if(texture.getTextureView()==null)return false;
        float phase=Math.floorMod(clock-18000L,9900L)/9900F;
        var basis=discBasis(quad.dir());var u=basis[0];var v=basis[1];
        final int latN=48,lonN=64;
        var bytes=ByteBufferBuilder.exactlySized(1<<20);
        var tb=new BufferBuilder(bytes,VertexFormat.Mode.TRIANGLES,DefaultVertexFormat.POSITION_TEX_COLOR);
        for(int j=0;j<latN;j++)for(int i=0;i<lonN;i++){
            double lat0=Math.PI*(j/(double)latN-.5),lat1=Math.PI*((j+1)/(double)latN-.5);
            double lon0=Math.PI*(i/(double)lonN-.5),lon1=Math.PI*((i+1)/(double)lonN-.5);
            jovianVertex(tb,quad,u,v,lon0,lat0,phase);jovianVertex(tb,quad,u,v,lon1,lat0,phase);jovianVertex(tb,quad,u,v,lon1,lat1,phase);
            jovianVertex(tb,quad,u,v,lon0,lat0,phase);jovianVertex(tb,quad,u,v,lon1,lat1,phase);jovianVertex(tb,quad,u,v,lon0,lat1,phase);
        }
        var mesh=tb.buildOrThrow();
        try {
            var device=RenderSystem.getDevice();
            var vb=device.createBuffer(()->"astral_jupiter_rotation",com.mojang.blaze3d.buffers.GpuBuffer.USAGE_VERTEX|com.mojang.blaze3d.buffers.GpuBuffer.USAGE_COPY_DST,mesh.vertexBuffer());
            PENDING_CLOSE.add(vb);
            var target=mc.getMainRenderTarget();
            var transform=RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrix(),ARGB.vector4fFromARGB32(0xFFFFFFFF),new Vector3f(),new Matrix4f());
            try(var pass=device.createCommandEncoder().createRenderPass(()->"Astral Rotating Jupiter",target.getColorTextureView(),OptionalInt.empty(),target.getDepthTextureView(),OptionalDouble.empty())){
                pass.setPipeline(TEXTURED_SKY);RenderSystem.bindDefaultUniforms(pass);
                pass.bindTexture("Sampler0",texture.getTextureView(),RenderSystem.getSamplerCache().getClampToEdge(com.mojang.blaze3d.textures.FilterMode.LINEAR));
                pass.setUniform("DynamicTransforms",transform);pass.setVertexBuffer(0,vb);pass.draw(0,latN*lonN*6);
            }
        } finally {mesh.close();bytes.close();}
        return true;
    }
    private static void jovianVertex(BufferBuilder b,TexturedQuad q,Vector3f u,Vector3f v,double lon,double lat,float phase) {
        double nx=Math.cos(lat)*Math.sin(lon),ny=Math.sin(lat),nz=Math.cos(lat)*Math.cos(lon);
        float r=q.radius()*.97F;
        Vector3f pos=discPt(q.dir(),u,v,DISTANCE+q.distOff(),(float)(-nx*r),(float)(ny*r));
        // Duplicate atlas width permits continuous scrolling across the longitude seam.
        float texU=(float)((.5+lon/(2*Math.PI)+phase)/2.0),texV=(float)(.5-lat/Math.PI);
        double light=Math.max(0,-nx*.47+ny*.20+nz*.86);
        int shade=(int)(255*(.36+.64*Math.sqrt(light)));
        texVertex(b,pos,texU,texV,0xFF000000|shade<<16|shade<<8|shade);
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
            if(quad.bodyId().equals("europaview_jupiter") && FlightSite.at(mc.level)==FlightSite.EUROPA && drawRotatingJupiter(mc,quad,mc.level.getOverworldClockTime())) continue;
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
            // The lunar Earth bitmap uses conventional geographic orientation.
            float left = (quad.bodyId().equals("moonview_earth") || quad.bodyId().equals("europaview_jupiter") || quad.bodyId().equals("titanview_saturn") || quad.bodyId().equals("tritonview_neptune")) ? 1F : 0F, right = 1F-left;
            texVertex(tb, discPt(quad.dir(), u, v, dist, -r, r), left, 0.0F,quad.tint());
            texVertex(tb, discPt(quad.dir(), u, v, dist, r, r), right, 0.0F,quad.tint());
            texVertex(tb, discPt(quad.dir(), u, v, dist, r, -r), right, 1.0F,quad.tint());
            texVertex(tb, discPt(quad.dir(), u, v, dist, -r, r), left, 0.0F,quad.tint());
            texVertex(tb, discPt(quad.dir(), u, v, dist, r, -r), right, 1.0F,quad.tint());
            texVertex(tb, discPt(quad.dir(), u, v, dist, -r, -r), left, 1.0F,quad.tint());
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
                    pass.bindTexture("Sampler0", texture.getTextureView(), (quad.bodyId().startsWith("earthview_") || FlightSite.at(mc.level)==FlightSite.MOON || FlightSite.at(mc.level)==FlightSite.MARS || FlightSite.at(mc.level)==FlightSite.EUROPA || FlightSite.at(mc.level)==FlightSite.TITAN) ? RenderSystem.getSamplerCache().getClampToEdge(com.mojang.blaze3d.textures.FilterMode.LINEAR) : texture.getSampler());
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









