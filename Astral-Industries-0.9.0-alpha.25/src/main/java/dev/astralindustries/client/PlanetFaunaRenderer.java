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
                && state.species != PlanetSpecies.CRIMSON_STALKER && state.species != PlanetSpecies.VAULT_CUSTODIAN && state.species!=PlanetSpecies.VOID_GUARDIAN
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
            super(layer(species).bakeRoot(), (species == PlanetSpecies.AMBER_FLOATER || species == PlanetSpecies.CRYOLUME)
                    ? RenderTypes::entityTranslucent : RenderTypes::entityCutout);
            this.species = species;
            body = root().getChild("body"); if(species==PlanetSpecies.PRISMATIC_GRAZER){taperPrismaticCrowns();shapePrismaticBody();} if(species==PlanetSpecies.VOID_GUARDIAN)shapeVoidGuardian();
            if(species==PlanetSpecies.REGOLITH_CRAWLER)shapeMoonRegolith();
            if(species==PlanetSpecies.LUNAR_SENTINEL)shapeMoonSentinel();
            if(species==PlanetSpecies.BASALT_GRAZER)shapeMarsGrazer();
            if(species==PlanetSpecies.DUNE_BURROWER)shapeMarsBurrower();
            if(species==PlanetSpecies.CRIMSON_STALKER)shapeMarsStalker();
            if(species==PlanetSpecies.ICEBREAKER)shapeEuropaCrawler();
            if(species==PlanetSpecies.CRYOLUME)shapeEuropaCryolume();
            if(species==PlanetSpecies.ABYSSAL_HUNTER)shapeEuropaHunter();
            if(species==PlanetSpecies.AMBER_FLOATER)shapeOuterFloater();
            if(species==PlanetSpecies.ICE_WARDEN)shapeOuterWarden();
            head = body.hasChild("head") ? body.getChild("head") : null;
            int moving = switch (species) {
                case PRISMATIC_GRAZER, BASALT_GRAZER, AMBER_FLOATER, REGOLITH_CRAWLER, LUNAR_SENTINEL, CRIMSON_STALKER -> 4;
                case CRYOLUME, ABYSSAL_HUNTER, VAULT_CUSTODIAN, VOID_GUARDIAN -> 4;
                case ICEBREAKER, DUNE_BURROWER -> 6;
                case ICE_WARDEN -> 3;
            };
            motion = new ModelPart[moving];
            for (int i = 0; i < motion.length; i++) motion[i] = body.getChild("move" + i);
        }

        // Low-poly organic mesh: octagonal rings with independently shaped cross-sections.
        private static CubeListBuilder organicPlaceholder(int palette,int rings) {
            var b=CubeListBuilder.create();
            for(int i=0;i<8*(rings+1);i++)b.texOffs(palette+(i%4)*8,(i%3)*12).addBox(0,0,0,4,4,4,java.util.Set.of(net.minecraft.core.Direction.NORTH));
            return b;
        }
        private static org.joml.Vector3f organicVertex(float[] ring,int i,boolean alongY) {
            float a=(float)(Math.PI*(i+.5)/4);float x=(float)Math.cos(a)*ring[1],v=(float)Math.sin(a)*ring[2]+ring[3];
            return alongY?new org.joml.Vector3f(x,ring[0],v):new org.joml.Vector3f(x,v,ring[0]);
        }
        private static ModelPart.Polygon organicFace(org.joml.Vector3f[] v,org.joml.Vector3f out,ModelPart.Polygon original){
            var n=new org.joml.Vector3f(v[1]).sub(v[0]).cross(new org.joml.Vector3f(v[2]).sub(v[0])).normalize();
            if(n.dot(out)<0){var tmp=v[1];v[1]=v[3];v[3]=tmp;n.negate();}
            var old=original.vertices();var nv=new ModelPart.Vertex[4];
            for(int i=0;i<4;i++)nv[i]=new ModelPart.Vertex(v[i].x,v[i].y,v[i].z,old[i].u(),old[i].v());
            return new ModelPart.Polygon(nv,n);
        }
        private static void organic(ModelPart part,boolean alongY,float[][] rings) {
            var faces=new java.util.ArrayList<org.joml.Vector3f[]>();
            var normals=new java.util.ArrayList<org.joml.Vector3f>();
            for(int r=0;r<rings.length-1;r++)for(int k=0;k<8;k++){
                var a=organicVertex(rings[r],k,alongY);var b=organicVertex(rings[r],k+1,alongY);
                var c=organicVertex(rings[r+1],k+1,alongY);var d=organicVertex(rings[r+1],k,alongY);
                faces.add(new org.joml.Vector3f[]{a,b,c,d});
                float angle=(float)(Math.PI*(k+1)/4);normals.add(alongY?new org.joml.Vector3f((float)Math.cos(angle),0,(float)Math.sin(angle)):new org.joml.Vector3f((float)Math.cos(angle),(float)Math.sin(angle),0));
            }
            for(int end=0;end<2;end++)for(int k=0;k<8;k++){
                var r=rings[end==0?0:rings.length-1];var a=organicVertex(r,k,alongY);var b=organicVertex(r,k+1,alongY);
                var center=alongY?new org.joml.Vector3f(0,r[0],r[3]):new org.joml.Vector3f(0,r[3],r[0]);
                faces.add(new org.joml.Vector3f[]{a,b,center,center});normals.add(alongY?new org.joml.Vector3f(0,end==0?-1:1,0):new org.joml.Vector3f(0,0,end==0?-1:1));
            }
            FacetedModelPart.detach(part);part.visit(new com.mojang.blaze3d.vertex.PoseStack(),(pose,path,index,cube)->{
                if(!path.isEmpty())return;
                FacetedCubeMarker.mark(cube);
                cube.polygons[0]=organicFace(faces.get(index),normals.get(index),cube.polygons[0]);
            });
        }
        private void shapePrismaticBody(){
            organic(body,false,new float[][]{{-9.6F,3.1F,2.9F,-.5F},{-5.6F,6.0F,4.6F,-.35F},{1.5F,5.5F,4.0F,.10F},{7.8F,4.6F,3.9F,.25F},{9.3F,2.5F,2.1F,.35F}});
            organic(body.getChild("head"),false,new float[][]{{-6.5F,2.35F,2.0F,.2F},{-3.6F,3.5F,3.05F,-.2F},{.2F,3.7F,3.3F,-.3F}});
            organic(body.getChild("neck"),false,new float[][]{{-4.9F,2.8F,2.55F,.35F},{-1.0F,3.9F,3.7F,.15F},{3F,4.6F,3.9F,0}});
            organic(body.getChild("head").getChild("muzzle"),false,new float[][]{{-2.7F,1.8F,1.3F,0},{-.1F,2.6F,1.8F,-.1F},{2.1F,2.8F,1.9F,-.15F}});
            organic(body.getChild("tail"),false,new float[][]{{0,1.6F,1.6F,0},{3.1F,1.25F,1F,0},{6F,.4F,.45F,-.5F}});
            for(int i=0;i<4;i++){
                var leg=body.getChild("move"+i);organic(leg,true,new float[][]{{-1.4F,2.75F,2.7F,-.2F},{2.8F,2.55F,2.3F,0},{6.3F,1.55F,1.7F,.12F}});
                var shin=leg.getChild("shin");organic(shin,true,new float[][]{{-.5F,1.65F,1.75F,0},{2.8F,1.4F,1.6F,.1F},{5.9F,1.15F,1.4F,-.2F}});
                organic(shin.getChild("foot"),true,new float[][]{{4.5F,1.45F,1.65F,-.3F},{5.8F,2.05F,2.75F,-.65F},{7.3F,1.85F,2.65F,-.75F}});
            }
        }

        private void taperPrismaticCrowns() {
            for(int i=0;i<9;i++){
                var crown=body.getChild("prism"+i).getChild("crown");
                FacetedModelPart.detach(crown);var cube=crown.getRandomCube(net.minecraft.util.RandomSource.create(0));
                for(int n=0;n<cube.polygons.length;n++){
                    var polygon=cube.polygons[n];var vs=polygon.vertices().clone();
                    for(int j=0;j<vs.length;j++){
                        var a=vs[j];float scale=Math.abs(a.y()-cube.minY)<0.001F?.045F:1F;
                        vs[j]=new ModelPart.Vertex(a.x()*scale,a.y(),a.z()*scale,a.u(),a.v());
                    }
                    var a=vs[0];var b=vs[1];var c=vs[2];
                    var normal=new org.joml.Vector3f(b.x()-a.x(),b.y()-a.y(),b.z()-a.z()).cross(c.x()-a.x(),c.y()-a.y(),c.z()-a.z());
                    if(normal.lengthSquared()<.000001F)normal.set(polygon.normal());else {normal.normalize();if(normal.dot(polygon.normal())<0)normal.negate();}
                    FacetedCubeMarker.mark(cube);
                    cube.polygons[n]=new ModelPart.Polygon(vs,normal);
                }
            }
        }

        private void shapeMoonRegolith() {
            organic(body,true,new float[][]{{-6.0F,3.4F,4.4F,.8F},{-4.5F,6.6F,7.5F,.35F},{-2.1F,9.0F,9.6F,0},{1.7F,9.25F,9.25F,-.3F},{3.55F,7.5F,7.4F,.1F}});
            organic(body.getChild("slab_front"),true,new float[][]{{-2.6F,3.2F,2.3F,.1F},{-1.1F,6.7F,3.8F,0},{1.5F,7.5F,4.2F,-.4F},{3.0F,5.4F,3.5F,-.15F}});
            organic(body.getChild("slab_back"),true,new float[][]{{-3.5F,3.1F,2.4F,-.45F},{-1.8F,6.1F,4.8F,0},{1.25F,6.2F,5.1F,.2F},{2.8F,4.6F,3.1F,.1F}});
            organic(body.getChild("slab_upper"),true,new float[][]{{-3.6F,2.8F,1.9F,.35F},{-2.0F,4.5F,3.8F,-.3F},{.1F,5.3F,4.1F,0},{2.15F,3.6F,3.0F,.2F}});
            for(String name:new String[]{"skirtL","skirtR"})organic(body.getChild(name),false,
                    new float[][]{{-6.8F,1.7F,1.5F,0},{-1.2F,3.0F,2.1F,.25F},{6.9F,1.5F,1.45F,0}});
            organic(body.getChild("head"),false,new float[][]{{-2.8F,2.7F,1.4F,.1F},{-.65F,3.2F,1.65F,.05F},{2.0F,2.65F,1.15F,.4F}});
            for(int i=0;i<4;i++){
                var leg=body.getChild("move"+i);
                organic(leg,true,new float[][]{{0,1.65F,1.5F,.2F},{2.65F,1.9F,1.75F,.1F},{5.0F,1.45F,1.5F,0}});
                organic(leg.getChild("foot"),true,new float[][]{{4.2F,1.45F,1.55F,.2F},{5.15F,1.92F,2.5F,-.6F},{6.4F,1.8F,2.45F,-.7F}});
            }
        }

        private void shapeMoonSentinel() {
            organic(body,true,new float[][]{{-9.5F,3.7F,3.55F,0},{-7.45F,6.85F,4.65F,0},{-5.1F,6.3F,4.35F,.05F},{-1.75F,4.25F,3.65F,-.05F},{.45F,3.25F,3.1F,.05F}});
            organic(body.getChild("waist"),true,new float[][]{{-1.85F,3.6F,3.0F,0},{.30F,2.95F,2.8F,0},{2.0F,3.7F,3.1F,0}});
            organic(body.getChild("pelvis"),true,new float[][]{{-1.0F,4.2F,3.0F,0},{.85F,5.35F,3.2F,.05F},{1.55F,4.4F,2.75F,0}});
            organic(body.getChild("rearPlate"),true,new float[][]{{-2.8F,4.05F,1.22F,0},{.2F,5.15F,1.45F,.4F},{3.05F,3.55F,1.15F,0}});
            var h=body.getChild("head");
            organic(h,true,new float[][]{{-6.05F,3.6F,2.95F,.35F},{-4.7F,5.65F,4.42F,0},{-2.3F,6.1F,4.52F,0},{.1F,5.6F,4.05F,.15F},{2.1F,4.45F,3.25F,.15F}});
            organic(h.getChild("chin"),true,new float[][]{{-1.45F,4.7F,2.32F,-.1F},{.05F,4.42F,2.21F,-.05F},{.72F,3.4F,1.55F,.35F}});
            for(int side:new int[]{-1,1})organic(h.getChild("helmetCheek"+side),true,
                    new float[][]{{-2.6F,1.4F,3.3F,.1F},{0,1.5F,3.75F,0},{2.1F,.86F,2.7F,.2F}});
            for(int i=0;i<2;i++){
                var arm=body.getChild("move"+(i+2));
                organic(arm,true,new float[][]{{-.3F,1.32F,1.42F,0},{2.2F,1.45F,1.58F,0},{4.2F,1.3F,1.35F,.1F}});
                organic(arm.getChild("shoulder"),true,new float[][]{{-1.7F,1.55F,1.9F,.2F},{-.48F,2.35F,2.45F,0},{1.6F,2.2F,2.26F,.1F},{3.45F,1.65F,1.68F,.05F}});
                organic(arm.getChild("elbow"),true,new float[][]{{-1.35F,1.42F,1.40F,.05F},{0,1.8F,1.8F,.1F},{1.1F,1.3F,1.35F,0}});
                var fore=arm.getChild("forearm");
                organic(fore,true,new float[][]{{-.8F,1.5F,1.6F,0},{.8F,2.05F,2.25F,.1F},{2.8F,1.9F,2.1F,0},{3.8F,1.45F,1.5F,.05F}});
                organic(fore.getChild("cuff"),true,new float[][]{{-.3F,1.42F,1.48F,0},{.8F,1.65F,1.65F,0},{1.4F,1.35F,1.4F,0}});
                var leg=body.getChild("move"+i);
                organic(leg,true,new float[][]{{-.3F,1.8F,1.9F,.15F},{2.35F,1.7F,1.8F,0},{4.3F,1.4F,1.45F,0}});
                organic(leg.getChild("thigh"),true,new float[][]{{-1.15F,1.95F,1.9F,-.05F},{.45F,2.1F,2.05F,.05F},{1.9F,1.55F,1.65F,.1F}});
                organic(leg.getChild("knee"),true,new float[][]{{-.8F,1.55F,1.65F,0},{.15F,1.9F,1.93F,-.1F},{1.0F,1.5F,1.4F,0}});
                organic(leg.getChild("shin"),true,new float[][]{{-.7F,1.45F,1.55F,0},{.35F,1.82F,1.85F,-.05F},{1.4F,1.65F,1.62F,0}});
                organic(leg.getChild("foot"),true,new float[][]{{4.9F,1.55F,2.05F,-.15F},{5.5F,2.18F,3.1F,-.7F},{6.1F,2.1F,3.04F,-.7F}});
            }
        }

        private void shapeMarsGrazer(){
            organic(body,false,new float[][]{{-8.4F,4.4F,3.8F,.25F},{-5.5F,6.8F,4.9F,.40F},{0,7.6F,5.0F,.5F},{5.9F,6.8F,4.4F,.3F},{9,3.9F,3.3F,.4F}});
            organic(body.getChild("carapace"),false,new float[][]{{-8.6F,3.9F,2.45F,-2.7F},{-5.2F,6.65F,3.65F,-4.0F},{.5F,7.1F,3.9F,-4.1F},{5.7F,6.55F,3.45F,-3.6F},{9.3F,3.7F,2.5F,-2.5F}});
            for(int side:new int[]{-1,1})for(int i=0;i<3;i++){
                float w=i==2?2.7F:3.1F;
                organic(body.getChild("plate"+side+"_"+i),false,new float[][]{{-2.75F,w*.68F,1.30F,-.2F},{-.7F,w,2.0F,-.3F},{2.85F,w*.83F,1.45F,-.1F}});
            }
            organic(body.getChild("tail"),false,new float[][]{{0,2.2F,1.6F,0},{3.05F,1.25F,1.05F,.1F},{5.7F,.4F,.45F,.7F}});
            var h=body.getChild("head");
            organic(h,false,new float[][]{{-6.0F,3.2F,2.65F,.3F},{-3.7F,4.05F,3.3F,-.15F},{-1.3F,4.35F,3.8F,-.3F},{2F,3.05F,2.5F,0}});
            organic(h.getChild("muzzle"),false,new float[][]{{-3.5F,2.95F,1.95F,0},{-1.6F,3.55F,2.1F,-.05F},{2F,3.85F,2.3F,-.20F}});
            for(int side:new int[]{-1,1})organic(h.getChild("brow"+side),false,new float[][]{{-1.3F,.9F,.65F,0},{-.1F,1.3F,1.05F,-.1F},{1.75F,1.15F,.8F,.1F}});
            for(int i=0;i<4;i++){
                var l=body.getChild("move"+i);
                organic(l,true,new float[][]{{-1.7F,2.35F,2.4F,0},{.6F,2.30F,2.25F,0},{3.4F,1.75F,1.9F,-.1F},{5.4F,1.65F,1.8F,-.15F}});
                organic(l.getChild("foot"),true,new float[][]{{0,1.72F,1.85F,0},{1.1F,2.18F,2.35F,-.45F},{3.35F,2.15F,2.5F,-.5F}});
            }
        }

        private void shapeMarsBurrower(){
            organic(body,false,new float[][]{{-8.6F,3.5F,2.3F,-.9F},{-6.1F,6.3F,3.35F,-.9F},{-.8F,6.65F,3.65F,-.9F},{5.5F,5.8F,3.1F,-.85F},{8.5F,3.2F,2.1F,-.55F}});
            float[] widths={6.5F,8.3F,8.5F,7.7F,5.55F};
            float[] heights={3.15F,4.05F,4.65F,4.15F,2.85F};
            for(int i=0;i<5;i++){
                float w=widths[i],v=heights[i];
                organic(body.getChild("plate"+i),false,new float[][]{{-2.0F,w*.82F,v*.83F,-2.15F},{-.6F,w,v,-2.15F},{2.05F,w*.88F,v*.84F,-1.95F}});
            }
            var h=body.getChild("head");
            organic(h,false,new float[][]{{-4.3F,2.85F,1.45F,.35F},{-2.5F,4.25F,2.2F,-.25F},{-.4F,4.65F,2.8F,-.5F},{1.5F,4F,2.7F,-.4F}});
            organic(h.getChild("shovel"),false,new float[][]{{-6.8F,3.10F,.6F,.65F},{-5.0F,5.65F,1.15F,.1F},{-2.15F,5.85F,1.7F,-.35F},{1F,3.45F,1.9F,-.45F}});
            organic(h.getChild("brow"),false,new float[][]{{-2.1F,3.5F,.65F,.15F},{-.4F,4.75F,1.3F,-.3F},{2.1F,4.45F,1.5F,-.45F}});
            for(int i=0;i<6;i++){
                var l=body.getChild("move"+i);
                organic(l,true,new float[][]{{-.65F,1.45F,1.6F,0},{.9F,1.95F,2.1F,0},{2.55F,1.7F,1.75F,.1F},{3.85F,1.2F,1.2F,.1F}});
                organic(l.getChild("foot"),true,new float[][]{{-.45F,1.35F,1.30F,0},{.8F,1.55F,1.55F,-.15F},{2.5F,1.25F,1.5F,-.25F},{3.2F,1.5F,2.05F,-.7F}});
            }
        }

        private void shapeMarsStalker(){
            organic(body,false,new float[][]{{-8.5F,4.6F,3.8F,-.1F},{-5.5F,5.7F,4.8F,-.5F},{-.3F,4.3F,3.8F,-.2F},{5F,4.7F,3.65F,.2F},{8.6F,2.75F,2.5F,.4F}});
            for(int side:new int[]{-1,1})
                organic(body.getChild("shoulder"+side),false,new float[][]{{-4.1F,1.75F,1.6F,0},{-1.1F,2.65F,2.2F,-.20F},{1.5F,2.7F,2F,0},{4.1F,1.55F,1.15F,.45F}});
            for(int i=0;i<3;i++){
                float w=5.7F-i*.65F;
                organic(body.getChild("back"+i),false,new float[][]{{-3.1F,w*.64F,1.3F,0},{-1.2F,w,1.85F,-.5F},{1.4F,w*.90F,1.8F,-.2F},{3.0F,w*.64F,.95F,.15F}});
                organic(body.getChild("ridge"+i),false,new float[][]{{-1.9F,.85F,.55F,.35F},{.2F,.78F,1.7F,-.75F},{2.1F,.55F,1.45F,-.65F}});
            }
            organic(body.getChild("neck"),false,new float[][]{{-3.3F,2.65F,2.75F,0},{-1.5F,3.5F,3.4F,0},{.6F,3.95F,3.85F,0},{2.5F,4.35F,3.85F,0}});
            var h=body.getChild("head");
            organic(h,false,new float[][]{{-4.0F,2.45F,2.25F,.2F},{-2.15F,3.65F,3.0F,-.35F},{-.1F,3.95F,3.55F,-.65F},{2.2F,3.15F,2.75F,-.35F}});
            organic(h.getChild("muzzle"),false,new float[][]{{-3.65F,1.72F,1.18F,.3F},{-2.05F,2.25F,1.55F,.15F},{-.25F,2.85F,1.85F,-.1F},{1.4F,3.15F,2.05F,0}});
            organic(h.getChild("jaw"),false,new float[][]{{-3.45F,1.68F,.63F,.15F},{-.9F,2.35F,.78F,.15F},{1.35F,2.7F,1F,.15F}});
            organic(h.getChild("visor"),false,new float[][]{{-3.1F,2.2F,.85F,.05F},{-1.4F,3.65F,1.42F,-.3F},{1.1F,4.20F,1.3F,-.45F},{3.0F,3.25F,1.1F,-.35F}});
            for(int side:new int[]{-1,1})
                organic(h.getChild("crest"+side),false,new float[][]{{-2.05F,.8F,.5F,.2F},{.35F,1.05F,1.35F,-.7F},{2.3F,.65F,.78F,-.95F}});
            var tail=body.getChild("tail");
            organic(tail,false,new float[][]{{-1.0F,2.15F,1.85F,0},{2.7F,1.6F,1.4F,.15F},{6.3F,.95F,.8F,.65F},{10.5F,.32F,.3F,1.2F}});
            for(int i=0;i<3;i++){
                float w=1.95F-i*.5F,v=.82F-i*.14F;
                organic(tail.getChild("scute"+i),false,new float[][]{{-1.7F,w*.83F,v*.60F,0},{-.25F,w,v,-.1F},{1.8F,w*.55F,v*.55F,.1F}});
            }
            for(int i=0;i<4;i++){
                var l=body.getChild("move"+i);
                organic(l,true,new float[][]{{-1.0F,1.8F,1.8F,.1F},{.85F,2.0F,2.1F,.25F},{3F,1.45F,1.5F,.1F},{5.1F,1.05F,1.1F,0}});
                organic(l.getChild("plate"),true,new float[][]{{-.8F,1.6F,1.7F,.05F},{.55F,1.90F,1.9F,.05F},{2.55F,1.08F,1.2F,.1F}});
                var shin=l.getChild("shin");
                organic(shin,true,new float[][]{{-.45F,1.15F,1.23F,0},{.8F,1.3F,1.35F,0},{2.65F,.90F,1.05F,-.12F},{3.9F,.86F,.92F,-.20F}});
                var f=shin.getChild("foot");
                organic(f,true,new float[][]{{-.2F,1.0F,1.05F,0},{.9F,1.6F,1.6F,-.45F},{2.35F,1.62F,1.88F,-.5F}});
                for(int toe=0;toe<3;toe++)organic(f.getChild("claw"+toe),false,new float[][]{{-1.35F,.37F,.38F,.25F},{-.25F,.45F,.50F,0},{.8F,.35F,.45F,0}});
            }
        }

        private static org.joml.Vector3f europaShellPoint(float[][] rings,int ring,int face,float u,float v){
            var a=organicVertex(rings[ring],face,true).lerp(organicVertex(rings[ring],face+1,true),u);
            var b=organicVertex(rings[ring+1],face,true).lerp(organicVertex(rings[ring+1],face+1,true),u);
            float angle=(float)(Math.PI*(face+1)/4);
            return a.lerp(b,v).add(.045F*(float)Math.cos(angle),0,.045F*(float)Math.sin(angle));
        }

        private void shapeEuropaCrawler(){
            organic(body,false,new float[][]{{-6.5F,4.85F,2.8F,.30F},{-3.5F,7.6F,3.4F,.20F},{3.9F,7.4F,3.1F,.30F},{7.0F,5.1F,2.5F,.15F}});
            var shellRings=new float[][]{{-7.0F,4.0F,4.4F,0},{-5.8F,7.2F,6.6F,0},{-3.0F,9.7F,8.4F,0},{.15F,10.05F,8.35F,.2F},{2.1F,7.65F,6.85F,.2F}};
            var shell=body.getChild("shell");
            organic(shell,true,shellRings);
            // face, ring, start U, end U, start V, end V, half-width.
            // Three jagged seams cross the front and lateral facets; shorter branches taper out.
            var lines=new float[][]{
                {3,0,.75F,.49F,0,1,.045F},{3,1,.49F,.66F,0,1,.052F},{3,2,.66F,.40F,0,.82F,.041F},{3,1,.49F,.23F,.35F,.74F,.032F},
                {5,0,.30F,.46F,0,1,.052F},{5,1,.46F,.25F,0,1,.061F},{5,2,.25F,.51F,0,.9F,.048F},{5,1,.42F,.71F,.20F,.75F,.035F},
                {7,0,.60F,.38F,0,1,.045F},{7,1,.38F,.56F,0,1,.052F},{7,2,.56F,.30F,0,.86F,.045F},{7,1,.45F,.72F,.40F,.85F,.035F}};
            FacetedModelPart.detach(shell.getChild("fractures"));shell.getChild("fractures").visit(new com.mojang.blaze3d.vertex.PoseStack(),(pose,path,index,cube)->{
                if(!path.isEmpty())return;
                var l=lines[index];int face=(int)l[0],r=(int)l[1];float a=l[2],b=l[3],u=l[4],v=l[5],w=l[6];
                var va=europaShellPoint(shellRings,r,face,a-w,u);
                var vb=europaShellPoint(shellRings,r,face,a+w,u);
                var vc=europaShellPoint(shellRings,r,face,b+w,v);
                var vd=europaShellPoint(shellRings,r,face,b-w,v);
                float angle=(float)(Math.PI*(face+1)/4);
                FacetedCubeMarker.mark(cube);
                cube.polygons[0]=organicFace(new org.joml.Vector3f[]{va,vb,vc,vd},
                        new org.joml.Vector3f((float)Math.cos(angle),0,(float)Math.sin(angle)),cube.polygons[0]);
            });
            var h=body.getChild("head");
            organic(h,false,new float[][]{{-5.4F,3.85F,2.1F,.1F},{-3.55F,4.8F,2.65F,0},{.15F,4.6F,2.95F,-.05F},{2.2F,3.9F,2.15F,.1F}});
            organic(h.getChild("facePlate"),false,new float[][]{{-2.9F,3.9F,.8F,-.1F},{-.8F,5.1F,1.5F,-.15F},{1.4F,4.4F,1.4F,0}});
            for(int side:new int[]{-1,1}) organic(h.getChild("jaw"+side),false,
                    new float[][]{{-2.7F,.45F,.46F,0},{-1.1F,1.18F,.95F,0},{1.2F,.82F,.70F,-.05F}});
            for(int i=0;i<6;i++){
                var leg=body.getChild("move"+i);
                organic(leg,true,new float[][]{{-1.1F,1.45F,1.55F,0},{.75F,1.98F,2.3F,.12F},{3.15F,1.80F,1.9F,.20F},{5.30F,1.06F,1.25F,.1F}});
                organic(leg.getChild("foot"),true,new float[][]{{-.65F,1.55F,1.62F,0},{1.5F,1.5F,1.40F,0},{4.1F,1.02F,1.12F,-.1F},{6.9F,.45F,.75F,-.32F}});
            }
        }

        private void shapeEuropaCryolume(){
            organic(body,true,new float[][]{{-13.85F,3.0F,3.0F,0},{-12.3F,7.2F,7.2F,0},{-9.2F,10.55F,10.55F,0},{-5.4F,11.65F,11.65F,0},{-2.1F,11.50F,11.50F,0}});
            organic(body.getChild("rim"),true,new float[][]{{-3.2F,11.42F,11.42F,0},{-2.0F,11.68F,11.68F,0},{-.94F,10.25F,10.25F,0}});
            organic(body.getChild("core"),true,new float[][]{{-4.6F,1.4F,1.4F,0},{-2.75F,3.60F,3.60F,0},{.80F,3.48F,3.48F,0},{2.65F,1.05F,1.05F,0}});
            for(int i=0;i<4;i++){
                var t=body.getChild("move"+i);
                organic(t,true,new float[][]{{-.65F,1.30F,1.26F,0},{1.85F,1.07F,1.1F,-.45F},{4.2F,.88F,.85F,-.3F},{6.7F,.65F,.72F,.4F}});
                organic(t.getChild("tip"),true,new float[][]{{-.35F,.7F,.75F,0},{3.9F,.56F,.61F,.9F},{6.2F,.16F,.20F,1.5F}});
            }
        }

        private void shapeEuropaHunter(){
            organic(body,false,new float[][]{{-17.1F,5.0F,4.1F,-.2F},{-12.6F,7.0F,5.6F,-.35F},{-4.3F,7.55F,5.7F,-.15F},{5.8F,6.5F,4.9F,.10F},{12.7F,4.5F,3.5F,.15F},{18.2F,2.35F,2.1F,0}});
            organic(body.getChild("crest"),true,new float[][]{{-11.6F,.22F,1.05F,-5.45F},{-10.15F,.45F,3.50F,-3.5F},{-6.4F,.72F,6.40F,-.45F},{-4.6F,.80F,8.3F,.75F}});
            var h=body.getChild("head");
            organic(h,false,new float[][]{{-8.9F,3.95F,2.15F,-1.1F},{-6.6F,5.30F,3.15F,-1.5F},{-2.2F,6.65F,4.35F,-.85F},{2.3F,6.4F,4.55F,-.45F}});
            var jaw=h.getChild("jaw");
            organic(jaw,false,new float[][]{{-8.5F,3.55F,1.05F,5.2F},{-6.55F,4.64F,1.36F,5.22F},{-2.2F,5.58F,1.64F,4.95F},{.25F,4.8F,1.4F,4.6F}});
            for(int side:new int[]{-1,1}){
                organic(h.getChild("cheek"+side),false,new float[][]{{-4.2F,.62F,.74F,0},{-.5F,.86F,2.4F,.25F},{2.8F,.55F,1.65F,0}});
                for(int i=0;i<4;i++){
                    organic(h.getChild("fangU"+side+"_"+i),true,new float[][]{{-.20F,.42F,.45F,0},{1.8F,.10F,.13F,.09F}});
                    organic(jaw.getChild("fangL"+side+"_"+i),true,new float[][]{{-1.05F,.09F,.12F,-.08F},{.18F,.40F,.41F,0}});
                }
            }
            var t=body.getChild("tail");
            organic(t,false,new float[][]{{-.7F,2.7F,2.4F,0},{3.1F,2.10F,1.83F,0},{7.0F,1.38F,1.5F,-.12F},{10.1F,.9F,1.04F,-.28F}});
            organic(t.getChild("tailfinUpper"),true,new float[][]{{-7.05F,.16F,.9F,3.95F},{-4.45F,.45F,2.03F,2.4F},{.65F,.76F,1.35F,.45F}});
            organic(t.getChild("tailfinLower"),true,new float[][]{{-.6F,.76F,1.35F,.45F},{4.05F,.46F,2.0F,2.25F},{6.85F,.16F,.85F,3.65F}});
            for(int i=0;i<4;i++){
                var f=body.getChild("move"+i); boolean front=i<2;
                organic(f,true,new float[][]{{-.55F,.74F,2.85F,0},{2.55F,.85F,3.35F,.35F},{front?6.55F:4.65F,.58F,2.25F,1.75F},{front?8.4F:6.25F,.18F,.6F,3.1F}});
            }
        }

        private static void shapeOuterOpenRings(ModelPart part, float[][] rings) {
            var faces = new java.util.ArrayList<org.joml.Vector3f[]>();
            var normals = new java.util.ArrayList<org.joml.Vector3f>();
            for (int r=0; r<rings.length-1; r++) for (int k=0; k<8; k++) {
                var a=organicVertex(rings[r],k,true);
                var b=organicVertex(rings[r],k+1,true);
                var c=organicVertex(rings[r+1],k+1,true);
                var d=organicVertex(rings[r+1],k,true);
                faces.add(new org.joml.Vector3f[]{a,b,c,d});
                float angle=(float)(Math.PI*(k+1)/4);
                normals.add(new org.joml.Vector3f((float)Math.cos(angle),0,(float)Math.sin(angle)));
            }
            FacetedModelPart.detach(part);part.visit(new com.mojang.blaze3d.vertex.PoseStack(),(pose,path,index,cube)->{
                if (!path.isEmpty()) return;
                FacetedCubeMarker.mark(cube);
                cube.polygons[0]=organicFace(faces.get(index),normals.get(index),cube.polygons[0]);
            });
        }

        private void shapeOuterFloater() {
            organic(body,true,new float[][]{
                    {-7.8F,.55F,.55F,0},{-6.1F,2.1F,2.1F,0},{-3.3F,2.9F,2.9F,0},
                    {1.8F,1.85F,1.85F,0},{3.8F,.45F,.45F,0}});
            // Top dome, middle and lower skirt: stepped octagonal profiles, thin and open.
            shapeOuterOpenRings(body.getChild("veil0"),new float[][]{
                    {-6.0F,.35F,.35F,0},{-5.3F,3.25F,3.25F,0},
                    {-3.9F,5.9F,5.9F,0},{-1.3F,7.2F,7.2F,0},
                    {.9F,7.95F,7.95F,0},{2.0F,8.35F,8.35F,0}});
            shapeOuterOpenRings(body.getChild("veil1"),new float[][]{
                    {-3.2F,5.8F,5.8F,0},{-2.0F,6.25F,6.25F,0},
                    {-.5F,6.85F,6.85F,0},{.9F,7.6F,7.6F,0},{1.8F,7.85F,7.85F,0}});
            shapeOuterOpenRings(body.getChild("veil2"),new float[][]{
                    {-2.8F,4.9F,4.9F,0},{-1.8F,5.35F,5.35F,0},
                    {-.6F,5.85F,5.85F,0},{.6F,6.70F,6.70F,0},{1.4F,7.1F,7.1F,0}});
            for (int i=0;i<4;i++) {
                var tendril=body.getChild("move"+i);
                organic(tendril,true,new float[][]{
                        {-.15F,.99F,.95F,0},{2.8F,.78F,.78F,.08F},{5.85F,.59F,.58F,.22F}});
                organic(tendril.getChild("tip"),true,new float[][]{
                        {-.28F,.59F,.58F,0},{2.8F,.41F,.39F,.18F},{5.35F,.14F,.14F,.72F}});
            }
        }

        private void shapeOuterWarden() {
            // Body underside remains near the ground; the raised neck, not the tail, sets height.
            organic(body,false,new float[][]{
                    {-6.7F,3.8F,4.0F,.8F},{-4F,5.8F,5.0F,.7F},
                    {0,6.0F,5.2F,.65F},{4.6F,5.1F,4.4F,1.1F},{7.9F,4.25F,3.75F,1.6F}});
            var middle=body.getChild("move0");
            organic(middle,false,new float[][]{
                    {-2.3F,4.9F,4.1F,.9F},{.6F,4.7F,3.85F,1.05F},
                    {3.7F,4.0F,3.2F,1.65F},{6.6F,3.4F,2.9F,2.0F}});
            var back=body.getChild("move1");
            organic(back,false,new float[][]{
                    {-2.3F,3.8F,3.2F,1.1F},{.3F,3.4F,2.8F,1.3F},
                    {2.8F,2.7F,2.1F,1.9F},{5.7F,1.9F,1.5F,2.5F}});
            organic(back.getChild("tail"),false,new float[][]{
                    {-1.1F,2.15F,1.55F,.9F},{1.7F,1.6F,1.15F,1.15F},
                    {4.0F,.8F,.65F,1.75F},{6.1F,.18F,.22F,1.95F}});
            var neck=body.getChild("move2");
            organic(neck,true,new float[][]{
                    {-11.6F,3.45F,3.0F,1.65F},{-9.3F,3.75F,3.25F,2.1F},
                    {-6.8F,4.15F,3.65F,1.7F},{-3.4F,4.55F,4.1F,.1F},
                    {.8F,5.1F,4.75F,-1.15F},{4.1F,5.2F,4.75F,.2F}});
            var head=body.getChild("head");
            organic(head,false,new float[][]{
                    {-6.3F,2.8F,1.8F,.3F},{-4.4F,3.9F,2.5F,.05F},{-1.8F,4.7F,3.4F,-.2F},
                    {1.0F,4.2F,3.15F,-.1F},{3.0F,3.5F,2.6F,.25F}});
            organic(head.getChild("muzzle"),false,new float[][]{
                    {-8.6F,1.5F,.9F,1.45F},{-7.0F,2.7F,1.4F,.75F},
                    {-5.1F,3.6F,1.75F,.7F},{-3.1F,3.75F,1.75F,1.1F}});
            organic(head.getChild("brow"),false,new float[][]{
                    {-5.7F,3.0F,1.10F,-1.15F},{-2.8F,4.65F,1.85F,-1.55F},
                    {.6F,4.40F,2.20F,-1.2F},{2.5F,3.4F,1.55F,-.65F}});
            for (int side:new int[]{-1,1}) {
                organic(head.getChild("horn"+side),true,new float[][]{
                        {-3.7F,.16F,.23F,1.0F},{-1.9F,1.25F,.95F,.45F},{.55F,1.6F,1.35F,0}});
            }
            organic(body.getChild("armor"),false,new float[][]{
                    {-4.9F,3.45F,1.7F,0},{-3F,5.3F,2.7F,-.85F},
                    {1.3F,5.0F,2.5F,-.55F},{4.7F,3.4F,1.5F,.2F}});
            organic(middle.getChild("armor"),false,new float[][]{
                    {-2.7F,2.8F,1.2F,0},{-.9F,4.5F,2.0F,-.55F},
                    {2.2F,4.0F,1.85F,-.2F},{4.5F,2.4F,1.0F,.3F}});
            organic(back.getChild("armor"),false,new float[][]{
                    {-2.4F,1.95F,.95F,0},{-.7F,3.15F,1.55F,-.3F},
                    {1.9F,2.7F,1.4F,0},{3.2F,1.55F,.8F,.25F}});
            organic(back.getChild("tail").getChild("armor"),false,new float[][]{
                    {-1.2F,1.20F,.6F,0},{.15F,1.7F,.9F,-.25F},{2.3F,.65F,.5F,.05F}});
            for(int i=0;i<3;i++) {
                float s=1+i*.08F;
                organic(neck.getChild("armor"+i),true,new float[][]{
                        {-1.65F,2.65F*s,1.15F,0},{-1.05F,3.65F*s,1.65F,.45F},
                        {.6F,3.45F*s,1.6F,.25F},{1.65F,2.7F*s,1.05F,.05F}});
            }
        }

        private static LayerDefinition layer(PlanetSpecies species) {
            var mesh = new MeshDefinition();
            switch (species) {
                case BASALT_GRAZER -> grazer(mesh.getRoot());
                case PRISMATIC_GRAZER -> prismaticGrazer(mesh.getRoot()); case VOID_GUARDIAN -> voidGuardian(mesh.getRoot());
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
            // Soil-cutting arthropod: contiguous ochre ring plates, rust belly, shovel and six folded legs.
            var body=root.addOrReplaceChild("body",organicPlaceholder(DETAIL,5),PartPose.offset(0,18.8F,1));
            for(int i=0;i<5;i++){
                body.addOrReplaceChild("plate"+i,organicPlaceholder(SHELL,3),
                        PartPose.offsetAndRotation(0,-.85F,-7.5F+i*3.65F,(i-2)*.045F,0,0));
            }
            var h=body.addOrReplaceChild("head",organicPlaceholder(DETAIL,4),PartPose.offsetAndRotation(0,-.15F,-7.6F,.10F,0,0));
            h.addOrReplaceChild("shovel",organicPlaceholder(SHELL,4),PartPose.offsetAndRotation(0,.85F,-3.1F,.17F,0,0));
            h.addOrReplaceChild("brow",organicPlaceholder(SHELL,3),PartPose.offset(0,-1.55F,-1.9F));
            for(int side:new int[]{-1,1}){
                h.addOrReplaceChild("eye"+side,box(LIGHT,-.2F,-.43F,-.55F,.40F,.86F,1.1F),
                        PartPose.offset(side*4.15F,-.45F,-2.15F));
            }
            for(int i=0;i<6;i++){
                int side=i%2==0?-1:1;int row=i/2;
                var l=body.addOrReplaceChild("move"+i,organicPlaceholder(DETAIL,4),PartPose.offsetAndRotation(side*5.45F,.4F,-5.6F+row*5.5F,.10F-row*.12F,0,-side*.62F));
                l.addOrReplaceChild("foot",organicPlaceholder(DETAIL,4),PartPose.offsetAndRotation(0,3.4F,0,-.05F,0,side*.68F));
            }
        }

        private static void stalker(PartDefinition root) {
            // Muscular graphite hunter with tapered waist, articulated limbs and carmine overlapping armor.
            var body=root.addOrReplaceChild("body",organicPlaceholder(SKIN,5),PartPose.offset(0,13.9F,1));
            for(int side:new int[]{-1,1}){
                body.addOrReplaceChild("shoulder"+side,organicPlaceholder(SHELL,4),
                        PartPose.offsetAndRotation(side*5.05F,-3.6F,-5.55F,-.15F,side*.15F,side*.48F));
            }
            for(int i=0;i<3;i++){
                body.addOrReplaceChild("back"+i,organicPlaceholder(SHELL,4),
                        PartPose.offsetAndRotation(0,-4.0F+i*.42F,-5.35F+i*5.35F,.10F+i*.04F,0,0));
                body.addOrReplaceChild("ridge"+i,organicPlaceholder(SHELL,3),
                        PartPose.offsetAndRotation(0,-5.9F+i*.55F,-5.35F+i*5.35F,-.40F,0,0));
            }
            body.addOrReplaceChild("neck",organicPlaceholder(SKIN,4),PartPose.offsetAndRotation(0,-.25F,-6.7F,.20F,0,0));
            var h=body.addOrReplaceChild("head",organicPlaceholder(SKIN,4),PartPose.offsetAndRotation(0,-1.0F,-8.4F,.20F,0,0));
            h.addOrReplaceChild("muzzle",organicPlaceholder(SKIN,4),PartPose.offset(0,1.2F,-3.6F));
            h.addOrReplaceChild("jaw",organicPlaceholder(SKIN,3),PartPose.offset(0,2.55F,-3.7F));
            h.addOrReplaceChild("visor",organicPlaceholder(SHELL,4),PartPose.offsetAndRotation(0,-1.85F,-1.5F,-.06F,0,0));
            for(int side:new int[]{-1,1}){
                h.addOrReplaceChild("eye"+side,box(LIGHT,-.2F,-.58F,-.88F,.4F,1.16F,1.76F),
                        PartPose.offsetAndRotation(side*3.5F,-.55F,-1.7F,0,-side*.25F,side*.10F));
                h.addOrReplaceChild("crest"+side,organicPlaceholder(SHELL,3),PartPose.offsetAndRotation(side*2.25F,-2.7F,-.5F,-.24F,side*.04F,side*.15F));
            }
            var tail=body.addOrReplaceChild("tail",organicPlaceholder(SKIN,4),PartPose.offsetAndRotation(0,.05F,7.1F,.04F,0,0));
            for(int i=0;i<3;i++)tail.addOrReplaceChild("scute"+i,organicPlaceholder(SHELL,3),PartPose.offsetAndRotation(0,-1.35F+i*.25F,1.7F+i*3.45F,.13F,0,0));
            for(int i=0;i<4;i++){
                int side=i%2==0?-1:1;boolean front=i<2;
                var l=body.addOrReplaceChild("move"+i,organicPlaceholder(SKIN,4),PartPose.offsetAndRotation(side*(front?4.55F:3.65F),1.1F,front?-5.65F:5.95F,front?.30F:-.50F,0,-side*.10F));
                l.addOrReplaceChild("plate",organicPlaceholder(SHELL,3),PartPose.offsetAndRotation(side*.40F,1.15F,-.1F,0,0,side*.17F));
                var shin=l.addOrReplaceChild("shin",organicPlaceholder(SKIN,4),PartPose.offsetAndRotation(0,4.1F,.15F,front?-.47F:.72F,0,side*.10F));
                var foot=shin.addOrReplaceChild("foot",organicPlaceholder(SKIN,3),PartPose.offsetAndRotation(0,2.9F,0,front?.17F:-.22F,0,0));
                for(int toe=0;toe<3;toe++)
                    foot.addOrReplaceChild("claw"+toe,organicPlaceholder(DETAIL,3),PartPose.offset((toe-1)*.8F,1.35F,-1.48F));
            }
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

        /** Low, mineral-armored quadruped: staggered plates, jointed legs and a layered crystal ridge. */
        private static void voidGuardian(PartDefinition root){
            var body=root.addOrReplaceChild("body",organicPlaceholder(SHELL,5),PartPose.offset(0,1,0));
            body.addOrReplaceChild("waist",organicPlaceholder(SKIN,3),PartPose.offset(0,5,0));
            body.addOrReplaceChild("pelvis",organicPlaceholder(SHELL,3),PartPose.offset(0,8,0));
            body.addOrReplaceChild("neck",organicPlaceholder(SKIN,3),PartPose.offset(0,-9.5F,0));
            var head=body.addOrReplaceChild("head",organicPlaceholder(SHELL,4),PartPose.offset(0,-13.7F,0));
            for(int side:new int[]{-1,1}){
                head.addOrReplaceChild("visor"+side,CubeListBuilder.create().texOffs(LIGHT,0).addBox(0,0,0,2,2,2,java.util.Set.of(net.minecraft.core.Direction.NORTH)).addBox(0,0,0,2,2,2,java.util.Set.of(net.minecraft.core.Direction.NORTH)),PartPose.ZERO);
                head.addOrReplaceChild("crest"+side,organicPlaceholder(SHELL,3),PartPose.offsetAndRotation(side*2.7F,-2.7F,.8F,-.50F,0,side*.18F));
                body.addOrReplaceChild("collar"+side,organicPlaceholder(SHELL,3),PartPose.offsetAndRotation(side*4.3F,-7.8F,-1.9F,0,side*.19F,-side*.68F));
                body.addOrReplaceChild("rib"+side,organicPlaceholder(SHELL,3),PartPose.offsetAndRotation(side*3.1F,-1.1F,-2.8F,0,side*.10F,-side*.53F));
                var shoulder=body.addOrReplaceChild("shoulder"+side,organicPlaceholder(SHELL,4),PartPose.offsetAndRotation(side*7.2F,-7.2F,0,0,0,side*.28F));
                shoulder.addOrReplaceChild("edge",box(LIGHT,-.45F,-2.1F,-.13F,.9F,2.6F,.26F),PartPose.offset(side*.9F,.6F,-2.6F));
                var thigh=body.addOrReplaceChild("move"+(side==-1?0:1),organicPlaceholder(SHELL,4),PartPose.offsetAndRotation(side*2.75F,5.5F,0,-.05F,0,side*-.11F));
                var shin=thigh.addOrReplaceChild("shin",organicPlaceholder(SHELL,4),PartPose.offsetAndRotation(0,7.9F,.4F,.12F,0,side*.08F));
                shin.addOrReplaceChild("circuit",box(LIGHT,-.27F,0,-.16F,.54F,5.8F,.32F),PartPose.offset(0,1.2F,-1.8F));
                shin.addOrReplaceChild("ankle",organicPlaceholder(SHELL,3),PartPose.offset(0,7.5F,-.3F));
                var arm=body.addOrReplaceChild("move"+(side==-1?2:3),organicPlaceholder(SKIN,3),PartPose.offsetAndRotation(side*6.6F,-5.6F,0,.0F,0,-side*.13F));
                arm.addOrReplaceChild("light",box(LIGHT,-.32F,0,-.1F,.64F,3.5F,.20F),PartPose.offset(0,2,-1.55F));
                var fore=arm.addOrReplaceChild("forearm",organicPlaceholder(SHELL,4),PartPose.offsetAndRotation(0,8,-.35F,-.12F,0,side*.06F));
                fore.addOrReplaceChild("vein",box(LIGHT,-.26F,0,-.1F,.52F,5.2F,.20F),PartPose.offset(0,1.3F,-2.15F));
                fore.addOrReplaceChild("claw",organicPlaceholder(SHELL,3),PartPose.offset(0,7.5F,0));
            }
            body.addOrReplaceChild("core",organicPlaceholder(DETAIL,5),PartPose.offset(0,-3.4F,-3.65F));
            body.addOrReplaceChild("coreGlow",organicPlaceholder(LIGHT,3),PartPose.offset(0,-3.3F,-5.2F));
        }
        private static void guardianEye(ModelPart eye,int side){
            FacetedModelPart.detach(eye);eye.visit(new com.mojang.blaze3d.vertex.PoseStack(),(pose,path,index,cube)->{
                if(!path.isEmpty())return;
                float x0=index==0?.34F:1.14F,x1=index==0?1.14F:2.34F;
                float z0=index==0?-2.92F:-2.91F,z1=index==0?-2.91F:-1.82F;
                float y0=index==0?-.43F:-.59F,y1=index==0?-.59F:-1.04F;
                var v=new org.joml.Vector3f[]{new org.joml.Vector3f(side*x0,y0-.32F,z0),new org.joml.Vector3f(side*x1,y1-.32F,z1),new org.joml.Vector3f(side*x1,y1+.32F,z1),new org.joml.Vector3f(side*x0,y0+.32F,z0)};
                FacetedCubeMarker.mark(cube);
                cube.polygons[0]=organicFace(v,new org.joml.Vector3f(side*.3F,0,-1),cube.polygons[0]);
            });
        }
        private void shapeVoidGuardian(){
            organic(body,true,new float[][]{{-9.6F,2,2.15F,0},{-7.3F,7.1F,3.15F,0},{-3.6F,6.15F,3.6F,0},{1.9F,3.7F,2.2F,.2F},{4.5F,2.35F,1.6F,.25F}});
            organic(body.getChild("waist"),true,new float[][]{{-1.4F,2.1F,1.7F,0},{.1F,1.55F,1.2F,0},{3.2F,2.2F,1.7F,0}});
            organic(body.getChild("pelvis"),true,new float[][]{{-1.7F,2.1F,1.65F,0},{-.2F,4.0F,2.12F,0},{2.6F,2.55F,1.8F,.2F}});
            organic(body.getChild("neck"),true,new float[][]{{-2.4F,1.15F,1.15F,0},{-.5F,1.3F,1.35F,0},{2.5F,1.7F,1.7F,0}});
            var head=body.getChild("head");
            organic(head,true,new float[][]{{-5.5F,1.85F,1.7F,.42F},{-3.6F,3.5F,2.7F,.08F},{.0F,3.0F,3.05F,-.05F},{3.8F,1.35F,1.65F,-.35F}}); guardianEye(head.getChild("visor-1"),-1); guardianEye(head.getChild("visor1"),1);
            organic(body.getChild("core"),true,new float[][]{{-4F,.45F,.5F,0},{-2.9F,2.7F,1.4F,0},{-.8F,3.35F,2.1F,-.1F},{1.6F,2.05F,1.35F,0},{4.8F,.18F,.25F,.3F}});
            organic(body.getChild("coreGlow"),true,new float[][]{{-1.8F,.25F,.35F,0},{-.1F,.8F,.65F,-.2F},{1.7F,.10F,.16F,.13F}});
            for(int side:new int[]{-1,1}){
                organic(head.getChild("crest"+side),true,new float[][]{{-4.8F,.12F,.2F,.7F},{-1.1F,1.35F,1.5F,0},{2.6F,1.15F,1.5F,-.1F}});
                organic(body.getChild("collar"+side),true,new float[][]{{-2.8F,.4F,.28F,0},{-1F,1.7F,1.4F,0},{3.6F,1.1F,1.0F,0}});
                organic(body.getChild("rib"+side),true,new float[][]{{-2.5F,1.45F,1.15F,0},{.1F,1.55F,1.25F,0},{4.3F,.08F,.15F,0}});
                organic(body.getChild("shoulder"+side),true,new float[][]{{-7.0F,.08F,.2F,.4F},{-3.2F,2.8F,2.6F,0},{.5F,3.0F,2.6F,0},{4.1F,1.55F,1.6F,.1F}});
                var thigh=body.getChild("move"+(side==-1?0:1));
                organic(thigh,true,new float[][]{{-1.5F,1.8F,1.75F,0},{1.05F,2.6F,2.25F,0},{6.4F,1.65F,1.5F,.15F},{8.15F,.95F,1.1F,.25F}});
                var shin=thigh.getChild("shin");
                organic(shin,true,new float[][]{{-.3F,1.0F,1.15F,.15F},{1.9F,1.95F,2.05F,.14F},{7.1F,1.15F,1.35F,.1F},{8.8F,.85F,1.0F,0}});
                organic(shin.getChild("ankle"),true,new float[][]{{-.5F,.9F,1.2F,0},{1.0F,1.55F,2.4F,-1.0F},{2.4F,1.45F,2.5F,-1.3F}});
                var arm=body.getChild("move"+(side==-1?2:3));
                organic(arm,true,new float[][]{{-.7F,1.65F,1.5F,0},{2.3F,1.8F,1.65F,0},{7.8F,.9F,1.05F,0}});
                var fore=arm.getChild("forearm");
                organic(fore,true,new float[][]{{-.4F,1.05F,1.1F,0},{1.7F,2.3F,2.4F,0},{4.8F,1.6F,1.8F,.25F},{7.6F,.75F,.95F,.5F}});
                organic(fore.getChild("claw"),true,new float[][]{{-.15F,1.2F,1.2F,0},{2.8F,.92F,1.2F,.2F},{6.0F,.08F,.12F,.65F}});
            }
        }

        private static void prismaticGrazer(PartDefinition root) {
            var body=root.addOrReplaceChild("body",organicPlaceholder(SKIN,5),PartPose.offset(0,10.2F,0));
            body.addOrReplaceChild("chest",box(SHELL,-4.8F,-3.8F,-3.2F,9.6F,5.4F,5.0F),PartPose.offsetAndRotation(0,-1.4F,-5,.19F,0,0));
            body.addOrReplaceChild("haunch",box(SHELL,-3.9F,-3.3F,-3,7.8F,5.1F,5),PartPose.offsetAndRotation(0,-.7F,6.9F,-.29F,0,0));
            for(int side:new int[]{-1,1}) {
                for(int i=0;i<3;i++){
                    body.addOrReplaceChild("flank"+side+"_"+i,box(SHELL,-2.2F,-2.6F,-3,4.4F,4.2F,5.7F),
                        PartPose.offsetAndRotation(side*5.5F,-1.2F,-5.2F+i*5.1F,.12F*(i-1),side*.13F,side*.52F));
                }
            }
            var neck=body.addOrReplaceChild("neck",organicPlaceholder(SHELL,3),PartPose.offsetAndRotation(0,.7F,-7.8F,.40F,0,0));
            var head=body.addOrReplaceChild("head",organicPlaceholder(SKIN,3),PartPose.offsetAndRotation(0,2.5F,-11.7F,.16F,0,0));
            head.addOrReplaceChild("muzzle",organicPlaceholder(SHELL,3),PartPose.offsetAndRotation(0,.85F,-4.1F,.29F,0,0));
            head.addOrReplaceChild("brow",box(SHELL,-2.6F,-.7F,-1.8F,5.2F,1.2F,3.5F),PartPose.offsetAndRotation(0,-2.6F,-2.8F,-.24F,0,0));
            for(int side:new int[]{-1,1}){
                head.addOrReplaceChild("eye"+side,box(LIGHT,-.12F,-.55F,-.8F,.24F,1.1F,1.6F),PartPose.offsetAndRotation(side*3.05F,-.68F,-4.25F,0,side*.58F,side*.12F));
                head.addOrReplaceChild("cheek"+side,box(SHELL,-.85F,-1.35F,-1.5F,1.7F,2.7F,3.2F),PartPose.offsetAndRotation(side*2.6F,.8F,-.5F,0,side*.35F,side*.38F));
            }
            body.addOrReplaceChild("tail",organicPlaceholder(SKIN,3),PartPose.offsetAndRotation(0,.6F,8.7F,-.50F,0,0));
            // Diametric, tilted crystal masses, stepped taper hidden by an angled terminal crystal.
            float[][] shards={{0,-4,-4,4.8F,7.1F,-.35F,.10F},{-3.8F,-3.9F,-5,3.7F,5.4F,-.32F,-.40F},{3.7F,-4,-4.3F,3.6F,6.1F,-.45F,.43F},{-.7F,-4,2,4.4F,6.8F,-.56F,-.07F},{-4.2F,-3.1F,1.8F,3.1F,5.1F,-.52F,-.69F},{4.1F,-3,1.6F,3.4F,5.5F,-.58F,.64F},{.4F,-3.7F,7,3.5F,5.0F,-.70F,.17F},{-3.2F,-2.9F,6.7F,2.7F,3.6F,-.65F,-.62F},{3.3F,-2.9F,6.7F,2.7F,3.8F,-.65F,.63F}};
            for(int i=0;i<shards.length;i++){
                var a=shards[i];float w=a[3],h=a[4];
                var shard=body.addOrReplaceChild("prism"+i,box(DETAIL,-w/2,-h,-w/2,w,h+.8F,w),
                         PartPose.offsetAndRotation(a[0],a[1],a[2],a[5],.31F+(i%3)*.24F,a[6]));
                float v=w;
                shard.addOrReplaceChild("crown",box(DETAIL,-v/2,-v*.83F,-v/2,v,v*.83F,v),
                        PartPose.offset(0,-h+.12F,0));
                shard.addOrReplaceChild("vein",box(LIGHT,-.24F,-h+.65F,-w/2-.025F,.48F,h*.73F,.07F),PartPose.ZERO);
            }
            // Four bent and tapered haunches; animator uses diagonal gait.
            for(int i=0;i<4;i++){
                int side=(i%2==0?-1:1);boolean front=i<2;
                var leg=body.addOrReplaceChild("move"+i,organicPlaceholder(SHELL,3),
                    PartPose.offsetAndRotation(side*4.4F,1.9F,front?-6.0F:5.7F,front?.40F:-.42F,0,side*.31F));
                var shin=leg.addOrReplaceChild("shin",organicPlaceholder(SKIN,3),
                    PartPose.offsetAndRotation(0,5.8F,.1F,front?-.61F:.64F,0,-side*.28F));
                shin.addOrReplaceChild("foot",organicPlaceholder(SHELL,3),PartPose.ZERO);
                shin.addOrReplaceChild("toe",box(LIGHT,-.45F,6F,-3.25F,.9F,.62F,.08F),PartPose.ZERO);
            }
        }

        private static void grazer(PartDefinition root) {
            // Compact terracotta quadruped beneath a rounded basalt armature.
            var body = root.addOrReplaceChild("body", organicPlaceholder(SKIN,5), PartPose.offset(0,12,1));
            body.addOrReplaceChild("carapace",organicPlaceholder(SHELL,5),PartPose.offset(0,0,0));
            for(int side:new int[]{-1,1}) for(int i=0;i<3;i++) {
                body.addOrReplaceChild("plate"+side+"_"+i,organicPlaceholder(SHELL,3),
                        PartPose.offsetAndRotation(side*(i==2?5.4F:6.1F),-2.1F,-5.6F+i*5.5F,
                                (i-1)*.08F,side*.06F,side*.45F));
            }
            body.addOrReplaceChild("tail",organicPlaceholder(SKIN,3),PartPose.offsetAndRotation(0,.8F,7.6F,.30F,0,0));
            var head=body.addOrReplaceChild("head",organicPlaceholder(SKIN,4),PartPose.offsetAndRotation(0,1.8F,-7F,.13F,0,0));
            head.addOrReplaceChild("muzzle",organicPlaceholder(DETAIL,3),PartPose.offset(0,1.5F,-3.9F));
            for(int side:new int[]{-1,1}){
                head.addOrReplaceChild("brow"+side,organicPlaceholder(SKIN,3),PartPose.offsetAndRotation(side*2.9F,-1.7F,-2.55F,0,side*.12F,side*.13F));
                head.addOrReplaceChild("eye"+side,box(LIGHT,-.23F,-.6F,-.85F,.46F,1.2F,1.7F),PartPose.offset(side*3.67F,-.65F,-2.7F));
            }
            for(int i=0;i<4;i++){
                int side=i%2==0?-1:1;
                var leg=body.addOrReplaceChild("move"+i,organicPlaceholder(SKIN,4),
                        PartPose.offsetAndRotation(side*4.9F,4.0F,i<2?-5.1F:5.6F,i<2?.10F:-.10F,0,side*.07F));
                leg.addOrReplaceChild("foot",organicPlaceholder(SHELL,3),PartPose.offsetAndRotation(0,4.6F,0,i<2?-.10F:.10F,0,-side*.07F));
            }
        }

        private static void crawler(PartDefinition root) {
            // A squat six-legged snow crab with a broad, naturally faceted glacial shield.
            var body = root.addOrReplaceChild("body", organicPlaceholder(SKIN,4), PartPose.offset(0,13.4F,1.5F));
            var shell=body.addOrReplaceChild("shell",organicPlaceholder(SHELL,5),PartPose.offset(0,-1,1));
            // Seam quads are reshaped onto exact octagonal shell facets after the bake.
            var seams=CubeListBuilder.create();
            for(int i=0;i<12;i++) seams.texOffs(LIGHT,0).addBox(0,0,0,4,4,4,java.util.Set.of(net.minecraft.core.Direction.NORTH));
            shell.addOrReplaceChild("fractures",seams,PartPose.ZERO);
            var head = body.addOrReplaceChild("head",organicPlaceholder(SKIN,4),PartPose.offset(0,1,-5.8F));
            head.addOrReplaceChild("facePlate",organicPlaceholder(SHELL,3),PartPose.offset(0,-1.35F,-2.4F));
            for(int side:new int[]{-1,1}){
                head.addOrReplaceChild("eye"+side,box(LIGHT,-.65F,-.60F,-.22F,1.3F,1.4F,.44F),
                        PartPose.offset(side*2.35F,-.2F,-5.45F));
                head.addOrReplaceChild("jaw"+side,organicPlaceholder(DETAIL,3),
                        PartPose.offsetAndRotation(side*2.6F,1.25F,-3.7F,.1F,side*.15F,0));
            }
            for(int i=0;i<6;i++){
                int side=i%2==0?-1:1,row=i/2;
                var joint=body.addOrReplaceChild("move"+i,organicPlaceholder(SHELL,4),
                        PartPose.offsetAndRotation(side*6.4F,1.7F,-5+row*5,-.34F+row*.32F,0,-side*.91F));
                joint.addOrReplaceChild("foot",organicPlaceholder(DETAIL,4),
                        PartPose.offsetAndRotation(0,4.9F,0,.05F,0,side*.64F));
            }
        }

        private static void floater(PartDefinition root) {
            // Three independently pulsing translucent octagonal veils around a warm gas sac.
            var body = root.addOrReplaceChild("body", organicPlaceholder(LIGHT, 5), PartPose.offset(0, 10, 0));
            body.addOrReplaceChild("veil0", organicPlaceholder(SHELL, 4), PartPose.offset(0, -3.5F, 0));
            body.addOrReplaceChild("veil1", organicPlaceholder(SHELL, 3), PartPose.offset(0, 1.0F, 0));
            body.addOrReplaceChild("veil2", organicPlaceholder(SHELL, 3), PartPose.offset(0, 3.2F, 0));
            for (int i = 0; i < 4; i++) {
                int sx = i % 2 == 0 ? -1 : 1;
                int sz = i < 2 ? -1 : 1;
                var tendril = body.addOrReplaceChild("move" + i, organicPlaceholder(DETAIL, 3),
                        PartPose.offsetAndRotation(sx * 3.15F, 3.6F, sz * 2.55F,
                                sz * 0.14F, 0, sx * -0.20F));
                tendril.addOrReplaceChild("tip", organicPlaceholder(DETAIL, 3),
                        PartPose.offsetAndRotation(0, 5.6F, sz * 0.22F,
                                sz * 0.28F, 0, sx * 0.22F));
            }
        }

        private static void warden(PartDefinition root) {
            // Connected tapered body and independently animated posterior segments.
            var body = root.addOrReplaceChild("body", organicPlaceholder(SKIN, 5), PartPose.offset(0, 18, 2));
            var middle = body.addOrReplaceChild("move0", organicPlaceholder(SKIN, 4),
                    PartPose.offset(0, 0.4F, 5.4F));
            var back = body.addOrReplaceChild("move1", organicPlaceholder(SKIN, 4),
                    PartPose.offset(0, 1.0F, 11.5F));
            var tail = back.addOrReplaceChild("tail", organicPlaceholder(SKIN, 4),
                    PartPose.offsetAndRotation(0, 1.8F, 4.8F, -0.04F, 0, 0));
            var neck = body.addOrReplaceChild("move2", organicPlaceholder(SKIN, 6),
                    PartPose.offsetAndRotation(0, -2.2F, -4.2F, 0.12F, 0, 0));
            var head = body.addOrReplaceChild("head", organicPlaceholder(SKIN, 5),
                    PartPose.offset(0, -12.5F, -5));
            head.addOrReplaceChild("muzzle", organicPlaceholder(DETAIL, 4), PartPose.ZERO);
            head.addOrReplaceChild("brow", organicPlaceholder(SHELL, 4), PartPose.offset(0, 0.25F, 0));
            for (int side : new int[]{-1,1}) {
                head.addOrReplaceChild("eye" + side, box(LIGHT, -0.35F, -0.55F, 0, 0.7F, 1.1F, 2.4F),
                        PartPose.offsetAndRotation(side * 4.05F, -0.65F, -4.25F,
                                -0.12F, side * 0.12F, 0));
                head.addOrReplaceChild("horn" + side, organicPlaceholder(SHELL, 3),
                        PartPose.offsetAndRotation(side*2.8F,-1.1F,1.20F,-0.52F,0,side*0.38F));
            }
            // The plates follow their local bone rather than remaining behind when the serpent slithers.
            body.addOrReplaceChild("armor", organicPlaceholder(SHELL, 4), PartPose.offset(0,-2.7F,1.0F));
            middle.addOrReplaceChild("armor", organicPlaceholder(SHELL, 4), PartPose.offset(0,-1.7F,1.0F));
            back.addOrReplaceChild("armor", organicPlaceholder(SHELL, 4), PartPose.offset(0,-0.95F,1.3F));
            tail.addOrReplaceChild("armor", organicPlaceholder(SHELL, 3), PartPose.offset(0,0.15F,1.6F));
            for (int i = 0; i < 3; i++) {
                neck.addOrReplaceChild("armor" + i, organicPlaceholder(SHELL, 4),
                        PartPose.offsetAndRotation(0,-9.35F+i*3.65F,4.3F-i*0.66F,
                                -0.10F+i*0.20F,0,0));
            }
        }

        /**
         * Regolith Crawler (R1 board): wide low rock — irregular inclined base, faceted shoulder
         * band, contiguous offset steps, an inclined frontal plate covering the recessed head,
         * and exactly four stout graphite feet that fold away under the skirt at rest.
         */
        private static void regolith(PartDefinition root) {
            // Low neutral rock mimic: broad irregular stone silhouette and four tucked legs.
            var body = root.addOrReplaceChild("body", organicPlaceholder(SHELL,5), PartPose.offset(0,14,0));
            body.addOrReplaceChild("slab_front", organicPlaceholder(SKIN,4),
                    PartPose.offsetAndRotation(-1.1F,-2.6F,-5.4F,.06F,.13F,.15F));
            body.addOrReplaceChild("slab_back", organicPlaceholder(SHELL,4),
                    PartPose.offsetAndRotation(1.2F,-4.0F,3.3F,-.18F,-.15F,-.09F));
            body.addOrReplaceChild("slab_upper", organicPlaceholder(SKIN,4),
                    PartPose.offsetAndRotation(-1.0F,-4.5F,1.4F,-.19F,.28F,.13F));
            body.addOrReplaceChild("skirtL", organicPlaceholder(SHELL,3),
                    PartPose.offsetAndRotation(-5.9F,1.1F,-.4F,.11F,.16F,.30F));
            body.addOrReplaceChild("skirtR", organicPlaceholder(SHELL,3),
                    PartPose.offsetAndRotation(5.9F,1.4F,.3F,-.08F,-.26F,-.30F));
            var head=body.addOrReplaceChild("head",organicPlaceholder(DETAIL,3),PartPose.offset(0,2.5F,-9));
            // Separate tiny light boxes retain the emissive atlas and don't wash out the camouflage.
            for (int side : new int[]{-1, 1})
                head.addOrReplaceChild("eye"+side,box(LIGHT,-.46F,-.54F,-.48F,.92F,1.04F,.30F),
                        PartPose.offset(side*1.6F,-.3F,-2.45F));
            for(int i=0;i<4;i++){
                int side=i%2==0?-1:1;
                var leg=body.addOrReplaceChild("move"+i,organicPlaceholder(DETAIL,3),
                        PartPose.offset(side*5.9F,3,i<2?-5.5F:5.5F));
                leg.addOrReplaceChild("foot",organicPlaceholder(DETAIL,3),PartPose.offset(0,0,-.35F));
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
            // Compact lunar installation guard: ceramic shell over graphite articulation.
            var body=root.addOrReplaceChild("body",organicPlaceholder(SKIN,5),PartPose.offset(0,14,0));
            body.addOrReplaceChild("waist",organicPlaceholder(SHELL,3),PartPose.offset(0,1.0F,0));
            body.addOrReplaceChild("pelvis",organicPlaceholder(SHELL,3),PartPose.offset(0,3.2F,0));
            body.addOrReplaceChild("rearPlate",organicPlaceholder(SKIN,3),PartPose.offset(0,-5.2F,3.2F));
            body.addOrReplaceChild("reactorRecess",box(SHELL,-2.35F,-2.2F,-.58F,4.7F,4.4F,1.15F),PartPose.offset(0,-3.5F,-4.05F));
            body.addOrReplaceChild("reactor",CubeListBuilder.create().texOffs(LIGHT,32)
                    .addBox(-1.42F,-1.5F,-.9F,2.84F,3.0F,.44F),PartPose.offset(0,-3.5F,-4.05F));
            var head=body.addOrReplaceChild("head",organicPlaceholder(SKIN,5),PartPose.offset(0,-10,0));
            head.addOrReplaceChild("visorBand",box(SHELL,-5.4F,-2.6F,-.48F,10.8F,2.5F,.96F),
                    PartPose.offset(0,0,-4.65F));
            head.addOrReplaceChild("visor",box(LIGHT,-3.92F,-1.96F,-.55F,7.84F,1.08F,.20F),
                    PartPose.offset(0,0,-5.18F));
            head.addOrReplaceChild("chin",organicPlaceholder(SKIN,3),PartPose.offset(0,1.6F,-2.4F));
            for(int side:new int[]{-1,1}){
                head.addOrReplaceChild("helmetCheek"+side,organicPlaceholder(SKIN,3),
                        PartPose.offsetAndRotation(side*4.9F,-.1F,0,0,side*.14F,side*.19F));
                head.addOrReplaceChild("marker"+side,CubeListBuilder.create().texOffs(LIGHT,32)
                        .addBox(-.54F,-.15F,-.46F,1.08F,.68F,.31F),PartPose.offset(side*4.5F,-2.9F,-4.65F));
            }
            for(int i=0;i<2;i++){
                int side=i==0?-1:1;
                var arm=body.addOrReplaceChild("move"+(i+2),organicPlaceholder(SHELL,3),
                        PartPose.offset(side*8.2F,-7.5F,0));
                arm.addOrReplaceChild("shoulder",organicPlaceholder(SKIN,4),
                        PartPose.offsetAndRotation(0,.25F,0,0,0,-side*.19F));
                arm.addOrReplaceChild("elbow",organicPlaceholder(SHELL,3),PartPose.offset(0,4.25F,.15F));
                var forearm=arm.addOrReplaceChild("forearm",organicPlaceholder(SKIN,4),
                        PartPose.offsetAndRotation(0,4.9F,0,.18F,0,side*.04F));
                forearm.addOrReplaceChild("cuff",organicPlaceholder(SHELL,3),PartPose.offset(0,3.7F,0));
                forearm.addOrReplaceChild("claw",box(SHELL,-1.52F,0,-1.55F,3.04F,1.50F,2.6F),PartPose.offset(0,4.75F,0));
                for(int digit:new int[]{-1,1})forearm.addOrReplaceChild("finger"+digit,
                        box(SHELL,-.42F,0,-.75F,.84F,1.25F,1.3F),PartPose.offset(digit*.92F,5.8F,-.65F));
                var leg=body.addOrReplaceChild("move"+i,organicPlaceholder(SHELL,3),PartPose.offset(side*3.4F,4,0));
                leg.addOrReplaceChild("thigh",organicPlaceholder(SKIN,3),PartPose.offset(0,.9F,0));
                leg.addOrReplaceChild("knee",organicPlaceholder(SHELL,3),PartPose.offset(0,3.1F,-.12F));
                leg.addOrReplaceChild("shin",organicPlaceholder(SKIN,3),PartPose.offset(0,4.2F,-.2F));
                leg.addOrReplaceChild("foot",organicPlaceholder(SHELL,3),PartPose.offset(0,0,-.45F));
            }
        }

        private static void addSideEyes(PartDefinition head, float x, float y, float z) {
            for (int side : new int[]{-1, 1}) {
                head.addOrReplaceChild("eye" + side, box(LIGHT, -0.25F, 0, 0, 0.5F, 2, 2),
                        PartPose.offset(side * x, y, z));
            }
        }

        private static void cryolume(PartDefinition root) {
            // Curved, glassy 8-sided bell and individually flexing tapered tendrils.
            // Dedicated lower-bell UV band: soft surface luminescence remains visible through water
            // even when the shell's translucent depth pass occludes the interior EyesLayer.
            var bell=CubeListBuilder.create();
            for(int i=0;i<48;i++){
                int v=(i>=16 && i<32 || i>=40 ? 48:0)+(i%3)*12;
                bell.texOffs(SHELL+(i%4)*8,v).addBox(0,0,0,4,4,4,java.util.Set.of(net.minecraft.core.Direction.NORTH));
            }
            var body=root.addOrReplaceChild("body",bell,PartPose.offset(0,20,0));
            body.addOrReplaceChild("rim",organicPlaceholder(DETAIL,3),PartPose.ZERO);
            body.addOrReplaceChild("eyeL",box(LIGHT,-.93F,-.93F,-.2F,1.86F,1.86F,.4F),PartPose.offset(-4.3F,-7.8F,-10.55F));
            body.addOrReplaceChild("eyeR",box(LIGHT,-.93F,-.93F,-.2F,1.86F,1.86F,.4F),PartPose.offset(4.3F,-7.8F,-10.55F));
            body.addOrReplaceChild("core",organicPlaceholder(LIGHT,4),PartPose.offset(0,-.7F,0));
            int[][] tent={{-7,-7},{7,-7},{-7,7},{7,7}};
            for(int i=0;i<4;i++){
                var tendril=body.addOrReplaceChild("move"+i,organicPlaceholder(SKIN,4),
                        PartPose.offset(tent[i][0],-1.4F,tent[i][1]));
                tendril.addOrReplaceChild("tip",organicPlaceholder(SKIN,3),PartPose.offsetAndRotation(0,6.3F,.4F,i%2==0?.24F:-.20F,0,i<2?.12F:-.12F));
            }
        }

        private static void hunter(PartDefinition root) {
            // Four articulated flippers, a tall swept dorsal membrane, fusiform body and true jaw.
            var body=root.addOrReplaceChild("body",organicPlaceholder(SKIN,6),PartPose.offset(0,14,0));
            body.addOrReplaceChild("crest",organicPlaceholder(SHELL,4),PartPose.ZERO);
            var head=body.addOrReplaceChild("head",organicPlaceholder(SKIN,4),PartPose.offset(0,-.5F,-16.0F));
            var jawPart=head.addOrReplaceChild("jaw",organicPlaceholder(SHELL,4),PartPose.ZERO);
            for(int side:new int[]{-1,1}){
                head.addOrReplaceChild("eye"+side,box(LIGHT,-.22F,-.55F,-1.30F,.44F,1.12F,2.60F),
                        PartPose.offsetAndRotation(side*5.12F,-1.05F,-5.65F,0,side*-.31F,0));
                head.addOrReplaceChild("cheek"+side,organicPlaceholder(SHELL,3),
                        PartPose.offsetAndRotation(side*5.15F,-.7F,-.55F,0,side*.15F,0));
                for(int i=0;i<4;i++){
                    float z=-7.35F+i*1.65F,x=side*(2.85F+i*.20F);
                    head.addOrReplaceChild("fangU"+side+"_"+i,organicPlaceholder(DETAIL,2),
                            PartPose.offsetAndRotation(x,1.40F+i*.21F,z,.05F,0,side*.08F));
                    jawPart.addOrReplaceChild("fangL"+side+"_"+i,organicPlaceholder(DETAIL,2),
                            PartPose.offsetAndRotation(x*.97F,4.08F,z+.25F,-.05F,0,-side*.10F));
                }
            }
            var tail=body.addOrReplaceChild("tail",organicPlaceholder(SKIN,4),PartPose.offset(0,0,17));
            tail.addOrReplaceChild("tailfinUpper",organicPlaceholder(SHELL,3),PartPose.offset(0,0,9.2F));
            tail.addOrReplaceChild("tailfinLower",organicPlaceholder(SHELL,3),PartPose.offset(0,0,9.2F));
            for(int i=0;i<4;i++){
                int side=i%2==0?-1:1;boolean front=i<2;
                body.addOrReplaceChild("move"+i,organicPlaceholder(SHELL,4),
                        PartPose.offsetAndRotation(side*(front?6.45F:5.45F),1.7F,front?-9.6F:7.8F,
                                -.11F,0,-side*1.07F));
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
                case PRISMATIC_GRAZER, BASALT_GRAZER, ICEBREAKER -> {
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
                case VOID_GUARDIAN, VAULT_CUSTODIAN -> {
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





