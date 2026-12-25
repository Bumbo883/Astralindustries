package dev.astralindustries.client;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.moon.LunarAlienEntity;
import dev.astralindustries.registry.Machines;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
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
public final class LunarAlienRenderer extends MobRenderer<LunarAlienEntity, LivingEntityRenderState, LunarAlienRenderer.AlienModel> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,
            "textures/entity/lunar_alien.png");
    private static final Identifier EYES = Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,
            "textures/entity/lunar_alien_eyes.png");

    public LunarAlienRenderer(EntityRendererProvider.Context context) {
        super(context, new AlienModel(), 0.5F);
        addLayer(new EyesLayer<>(this) {
            @Override public RenderType renderType() {
                return RenderTypes.eyes(EYES);
            }
        });
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    @Override
    public Identifier getTextureLocation(LivingEntityRenderState state) {
        return TEXTURE;
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(Machines.LUNAR_ALIEN.get(), LunarAlienRenderer::new);
    }

    static final class AlienModel extends EntityModel<LivingEntityRenderState> {
        private final ModelPart head;
        private final ModelPart crest;
        private final ModelPart[] legs = new ModelPart[6];
        private final ModelPart[] feet = new ModelPart[6];

        AlienModel() {
            super(createLayer().bakeRoot());
            head = root().getChild("head");
            crest = root().getChild("crest");
            for (int i = 0; i < legs.length; i++) {
                legs[i] = root().getChild("leg" + i);
                feet[i] = legs[i].getChild("foot");
            }
            formAlien();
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
            part.visit(new com.mojang.blaze3d.vertex.PoseStack(),(pose,path,index,cube)->{
                if(!path.isEmpty())return;
                FacetedCubeMarker.mark(cube);
                cube.polygons[0]=organicFace(faces.get(index),normals.get(index),cube.polygons[0]);
            });
        }
        private static CubeListBuilder shellFaces(int palette,int rings) {
            var b=CubeListBuilder.create();
            for(int i=0;i<8*(rings+1);i++)b.texOffs(palette+(i%3)*8,(i%4)*13)
                    .addBox(0,0,0,4,4,4,java.util.Set.of(net.minecraft.core.Direction.NORTH));
            return b;
        }
        private static final int CHITIN=0, CREST=32, ARMOR=64, JOINT=96;
        private static LayerDefinition createLayer() {
            var mesh=new MeshDefinition();
            var root=mesh.getRoot();
            var body=root.addOrReplaceChild("body",shellFaces(CHITIN,6),PartPose.offset(0,12,0));
            body.addOrReplaceChild("carapace",shellFaces(CHITIN,5),PartPose.offset(0,-2.2F,.2F));
            for(int side:new int[]{-1,1})for(int i=0;i<3;i++){
                body.addOrReplaceChild("flank"+side+"_"+i,shellFaces(CHITIN,3),
                        PartPose.offsetAndRotation(side*(4.0F-i*.35F),-.8F,-2+i*4.1F,.15F,0,side*-.36F));
            }
            var crest=root.addOrReplaceChild("crest",shellFaces(CREST,4),PartPose.offsetAndRotation(0,7,2,-.16F,0,0));
            for(int i=0;i<4;i++)crest.addOrReplaceChild("spike"+i,shellFaces(CREST,4),
                    PartPose.offsetAndRotation(0,-.4F+i*.3F,-3+i*3.4F,-.10F-i*.1F,0,0));
            var head=root.addOrReplaceChild("head",shellFaces(CHITIN,4),PartPose.offset(0,10,-4));
            head.addOrReplaceChild("muzzle",shellFaces(JOINT,3),PartPose.offset(0,.25F,-6.3F));
            for(int side:new int[]{-1,1}){
                head.addOrReplaceChild("horn"+side,shellFaces(ARMOR,4),
                        PartPose.offsetAndRotation(side*2.7F,-3.0F,-4.65F,-.19F,0,side*.31F));
                head.addOrReplaceChild("socket"+side,CubeListBuilder.create().texOffs(JOINT,55)
                        .addBox(-1.27F,-1.0F,-.46F,2.54F,2.0F,.72F),
                        PartPose.offsetAndRotation(side*2.0F,-.84F,-7.65F,0,side*-.29F,side*.10F));
                head.addOrReplaceChild("eye"+side,CubeListBuilder.create().texOffs(112,96)
                        .addBox(-.87F,-.65F,-.52F,1.74F,1.3F,.40F),
                        PartPose.offsetAndRotation(side*2.0F,-.84F,-8.05F,0,side*-.29F,side*.10F));
                head.addOrReplaceChild("claw"+side,shellFaces(ARMOR,3),
                        PartPose.offsetAndRotation(side*2.1F,1.4F,-6.55F,.29F,side*.22F,-side*.38F));
            }
            for(int i=0;i<6;i++){
                int side=i%2==0?-1:1;
                boolean front=i<2;
                var leg=root.addOrReplaceChild("leg"+i,shellFaces(CHITIN,4),
                        PartPose.offsetAndRotation(side*4.35F,13.4F,-4+5*(i/2),
                                front?-.44F:.2F,0,-side*.68F));
                leg.addOrReplaceChild("knee",shellFaces(JOINT,3),PartPose.offset(0,5.0F,0));
                leg.addOrReplaceChild("guard",shellFaces(CHITIN,3),PartPose.offsetAndRotation(0,1.2F,-.2F,.18F,0,0));
                leg.addOrReplaceChild("foot",shellFaces(ARMOR,4),
                        PartPose.offsetAndRotation(0,5.5F,0,front?.67F:-.31F,0,side*.9F));
            }
            return LayerDefinition.create(mesh,128,128);
        }
        private void formAlien() {
            var body=root().getChild("body");
            organic(body,false,new float[][]{{-7.15F,2.6F,2.5F,-.2F},{-4.6F,5.65F,3.55F,-.55F},{.2F,5.9F,4.05F,-.6F},{5.9F,4.65F,3.2F,-.4F},{11.4F,2.8F,2.0F,-.3F},{16.0F,.65F,.65F,-.5F}});
            organic(body.getChild("carapace"),false,new float[][]{{-5.9F,2.8F,1.65F,-1.55F},{-3.75F,4.45F,2.65F,-1.65F},{1.1F,5.15F,2.2F,-1.8F},{6.2F,4.0F,1.8F,-1.35F},{10.75F,2.1F,1.3F,-.7F}});
            for(int side:new int[]{-1,1})for(int i=0;i<3;i++)organic(body.getChild("flank"+side+"_"+i),false,
                    new float[][]{{-2.95F,1.45F,1.5F,0},{-.25F,2.0F,1.9F,.15F},{3.0F,1.2F,1.1F,0}});
            organic(crest,false,new float[][]{{-5.4F,1.1F,1.1F,.2F},{-1.25F,2.0F,1.6F,0},{4.4F,1.6F,1.7F,.25F},{9.9F,.55F,.75F,.55F}});
            for(int i=0;i<4;i++) {
                float h=new float[]{4.9F,6.25F,5.3F,3.4F}[i];
                organic(crest.getChild("spike"+i),true,new float[][]{{-h,.23F,.35F,1.5F},{-h*.6F,1.0F,1.0F,1.05F},{-h*.2F,1.28F,1.7F,.6F},{1.25F,1.45F,1.8F,0}});
            }
            organic(head,false,new float[][]{{-8.2F,2.85F,1.8F,-.2F},{-5.65F,4.55F,2.8F,-.6F},{-2.6F,4.15F,3.2F,-.2F},{.9F,2.75F,2.35F,0}});
            organic(head.getChild("muzzle"),false,new float[][]{{-2.3F,1.8F,1.1F,.1F},{-.1F,2.4F,1.45F,.15F},{2.15F,2.6F,1.55F,.2F}});
            for(int side:new int[]{-1,1}){
                organic(head.getChild("horn"+side),true,new float[][]{{-8.95F,.2F,.2F,-1.85F},{-6.5F,.72F,.62F,-1.05F},{-3.3F,1.05F,.86F,-.35F},{.5F,1.15F,1.1F,0}});
                organic(head.getChild("claw"+side),false,new float[][]{{-3.7F,.22F,.27F,-.2F},{-1.2F,.74F,.65F,.1F},{.7F,1.0F,.85F,0}});
            }
            for(int i=0;i<6;i++){
                var leg=legs[i];
                organic(leg,true,new float[][]{{-.95F,1.38F,1.4F,0},{1.8F,1.54F,1.35F,.1F},{4.2F,1.15F,1.1F,.1F},{5.6F,.83F,.9F,0}});
                organic(leg.getChild("guard"),true,new float[][]{{-.65F,1.45F,1.55F,.05F},{.9F,1.65F,1.65F,0},{2.25F,1.25F,1.25F,.1F}});
                organic(leg.getChild("knee"),true,new float[][]{{-.9F,.91F,.95F,0},{0,1.15F,1.15F,.05F},{.8F,.84F,.9F,0}});
                organic(feet[i],true,new float[][]{{-.45F,1.0F,1.1F,.05F},{1.3F,1.1F,1.1F,-.15F},{4.1F,.65F,.77F,-.48F},{6.3F,.37F,.59F,-.8F}});
            }
        }

        @Override
        public void setupAnim(LivingEntityRenderState state) {
            super.setupAnim(state);
            head.yRot = state.yRot * Mth.DEG_TO_RAD;
            head.xRot = state.xRot * Mth.DEG_TO_RAD * 0.5F;
            crest.xRot += Mth.sin(state.ageInTicks * 0.11F) * 0.10F;
            for (int i = 0; i < legs.length; i++) {
                float phase = state.walkAnimationPos * 0.91F + ((i + i / 2) % 2) * Mth.PI;
                legs[i].xRot += Mth.cos(phase) * state.walkAnimationSpeed * 0.52F;
                feet[i].xRot += Math.max(0, Mth.sin(phase)) * state.walkAnimationSpeed * 0.6F;
            }
        }
    }
}

