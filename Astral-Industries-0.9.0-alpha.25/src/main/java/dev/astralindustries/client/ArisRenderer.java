package dev.astralindustries.client;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.aris.*;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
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
import org.joml.Vector3f;
import java.util.*;

/** Original segmented ceramic service robot; independent limbs, faceted shell and emissive optics. */
@EventBusSubscriber(modid=AstralIndustries.MOD_ID,value=Dist.CLIENT)
public final class ArisRenderer extends MobRenderer<ArisEntity,ArisRenderer.State,ArisRenderer.Model>{
 private static final Identifier TEXTURE=Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"textures/entity/aris_mk1.png");
 private static final Identifier EMISSIVE=Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"textures/entity/aris_mk1_emissive.png");
 public ArisRenderer(EntityRendererProvider.Context c){super(c,new Model(),.34F);addLayer(new EyesLayer<>(this){@Override public RenderType renderType(){return RenderTypes.eyes(EMISSIVE);}});}
 @Override public State createRenderState(){return new State();}
 @Override public Identifier getTextureLocation(State s){return TEXTURE;}
 @Override public void extractRenderState(ArisEntity e,State s,float pt){super.extractRenderState(e,s,pt);s.standby=e.standby();}
 @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers e){e.registerEntityRenderer(ArisContent.TYPE.get(),ArisRenderer::new);}
 static final class State extends LivingEntityRenderState{boolean standby;}
 static final class Model extends EntityModel<State>{
  private static final int CERAMIC=0,GRAPHITE=1,JOINT=2,VISOR=3,CYAN=4,BLUE=5,AMBER=6,FRAME=7,BRIGHT=8,GLASS=9,WHITE=10;
  private final ModelPart body,head;private final ModelPart[] arms=new ModelPart[2],forearms=new ModelPart[2],legs=new ModelPart[2],shins=new ModelPart[2],feet=new ModelPart[2];
  Model(){super(layer().bakeRoot(),RenderTypes::entityCutout);body=root().getChild("body");head=body.getChild("head");for(int i=0;i<2;i++){arms[i]=body.getChild("arm"+i);forearms[i]=arms[i].getChild("forearm");legs[i]=body.getChild("leg"+i);shins[i]=legs[i].getChild("shin");feet[i]=shins[i].getChild("foot");}form();}
  private static CubeListBuilder box(int mat,float x,float y,float z,float w,float h,float d){return CubeListBuilder.create().texOffs((mat%4)*64,(mat/4)*64).addBox(x,y,z,w,h,d);}
  private static void add(PartDefinition part,String name,int mat,float x,float y,float z,float w,float h,float d){part.addOrReplaceChild(name,box(mat,x,y,z,w,h,d),PartPose.ZERO);}
  private static PartDefinition at(PartDefinition part,String name,int mat,float x,float y,float z,float w,float h,float d,float px,float py,float pz){return part.addOrReplaceChild(name,box(mat,x,y,z,w,h,d),PartPose.offset(px,py,pz));}
  private static CubeListBuilder facets(int mat,int rings){var b=CubeListBuilder.create();for(int i=0;i<8*(rings+1);i++)b.texOffs((mat%4)*64+(i%3)*12,(mat/4)*64+(i%3)*10).addBox(0,0,0,4,4,4,Set.of(net.minecraft.core.Direction.NORTH));return b;}
  private static PartDefinition shape(PartDefinition parent,String name,int mat,int rings,float x,float y,float z){return parent.addOrReplaceChild(name,facets(mat,rings),PartPose.offset(x,y,z));}
  private static Vector3f ring(float[] r,int k){float y=r[0],x=r[1],z=r[2],c=r[3];return switch(k%8){case 0->new Vector3f(-x+c,y,-z);case 1->new Vector3f(x-c,y,-z);case 2->new Vector3f(x,y,-z+c);case 3->new Vector3f(x,y,z-c);case 4->new Vector3f(x-c,y,z);case 5->new Vector3f(-x+c,y,z);case 6->new Vector3f(-x,y,z-c);default->new Vector3f(-x,y,-z+c);};}
  private static ModelPart.Polygon polygon(Vector3f[] v,Vector3f outward,ModelPart.Polygon before){var n=new Vector3f(v[1]).sub(v[0]).cross(new Vector3f(v[2]).sub(v[0])).normalize();if(n.dot(outward)<0){var t=v[1];v[1]=v[3];v[3]=t;n.negate();}var old=before.vertices();var out=new ModelPart.Vertex[4];for(int j=0;j<4;j++)out[j]=new ModelPart.Vertex(v[j].x,v[j].y,v[j].z,old[j].u(),old[j].v());return new ModelPart.Polygon(out,n);}
  private static void formShape(ModelPart part,float[][] r){var faces=new ArrayList<Vector3f[]>();var normals=new ArrayList<Vector3f>();for(int y=0;y<r.length-1;y++)for(int k=0;k<8;k++){var a=ring(r[y],k);var b=ring(r[y],k+1);var c=ring(r[y+1],k+1);var d=ring(r[y+1],k);faces.add(new Vector3f[]{a,b,c,d});normals.add(new Vector3f(a.x+b.x,0,a.z+b.z));}for(int end=0;end<2;end++)for(int k=0;k<8;k++){var q=r[end==0?0:r.length-1];var a=ring(q,k);var b=ring(q,k+1);var c=new Vector3f(0,q[0],0);faces.add(new Vector3f[]{a,b,c,c});normals.add(new Vector3f(0,end==0?-1:1,0));}FacetedModelPart.detach(part);part.visit(new com.mojang.blaze3d.vertex.PoseStack(),(pose,path,index,cube)->{if(!path.isEmpty())return;FacetedCubeMarker.mark(cube);cube.polygons[0]=polygon(faces.get(index),normals.get(index),cube.polygons[0]);});}
  private static LayerDefinition layer(){
   var mesh=new MeshDefinition();var base=mesh.getRoot();var body=base.addOrReplaceChild("body",CubeListBuilder.create(),PartPose.offset(0,24,0));
   // Torso chassis and waist, separate armored breastplate.
   shape(body,"torso",GRAPHITE,4,0,-10.4F,0);
   shape(body,"chestplate",CERAMIC,4,0,-10.7F,-1.95F);
   add(body,"waist",JOINT,-2.55F,-7.9F,-1.75F,5.1F,1.25F,3.5F);
   add(body,"waistBelt",GRAPHITE,-2.9F,-7.65F,-1.95F,5.8F,.6F,3.9F);
   add(body,"neck",JOINT,-1.45F,-14.1F,-1.25F,2.9F,1.7F,2.5F);
   for(int i=0;i<2;i++)body.addOrReplaceChild("logo"+i,box(BLUE,-.31F,-1.05F,-.09F,.62F,2.1F,.18F),PartPose.offsetAndRotation(-1.6F+i*.86F,-10.65F,-2.74F,0,0,-.43F));
   add(body,"amberBezel",GRAPHITE,1.75F,-12.3F,-2.8F,1.45F,.95F,.3F);add(body,"amberStatus",AMBER,1.94F,-12.13F,-2.99F,1.07F,.62F,.12F);
   // Wide head, ceramic beveled shell around a dark recessed visor.
   var head=body.addOrReplaceChild("head",CubeListBuilder.create(),PartPose.offset(0,-13.85F,0));
   shape(head,"helmet",CERAMIC,4,0,0,0);shape(head,"chin",GRAPHITE,3,0,0,0);
   add(head,"visorFrame",FRAME,-4.37F,-5.1F,-3.94F,8.74F,4.25F,.55F);
   add(head,"visorSeal",GRAPHITE,-4.08F,-4.87F,-4.12F,8.16F,3.82F,.45F);
   add(head,"visorGlass",VISOR,-3.68F,-4.56F,-4.35F,7.36F,3.22F,.23F);
   for(int side:new int[]{-1,1}){
    float x=side*1.7F-.65F;add(head,"optic"+side,GLASS,x-.14F,-4.05F,-4.39F,1.58F,2.18F,.12F);add(head,"eye"+side,CYAN,x,-3.91F,-4.56F,1.3F,1.91F,.17F);add(head,"eyeCore"+side,BRIGHT,x+.15F,-3.77F,-4.62F,1.0F,1.57F,.06F);
    var pod=shape(head,"ear"+side,CERAMIC,3,side*5.05F,-3.1F,0);
    add(head,"earDark"+side,GRAPHITE,side>0?5.49F:-6.02F,-4.63F,-1.45F,.53F,3.02F,2.9F);
    add(head,"earLight"+side,CYAN,side>0?5.99F:-6.09F,-4.14F,-.32F,.11F,2.01F,.68F);
    add(head,"earFront"+side,GRAPHITE,side>0?4.80F:-5.76F,-4.45F,-1.89F,.96F,2.7F,.34F);
    add(head,"earFrontLed"+side,CYAN,side>0?5.10F:-5.48F,-4.03F,-1.98F,.38F,1.90F,.10F);
   }
   add(head,"headStripe",BLUE,.62F,-6.57F,-2.63F,1.05F,.10F,4.96F);add(head,"rearAccess",FRAME,-1.15F,-4.25F,3.36F,2.3F,1.64F,.43F);add(head,"rearAccessInset",JOINT,-.72F,-3.95F,3.76F,1.44F,1.0F,.1F);
   // Battery backpack, three cyan bars facing aft.
   shape(body,"pack",GRAPHITE,4,0,-10.6F,3.02F);
   add(body,"packPanel",FRAME,-2.35F,-12.3F,4.43F,4.7F,3.51F,.24F);
   add(body,"packInset",JOINT,-1.95F,-12.0F,4.67F,3.9F,2.91F,.14F);
   for(int i=0;i<3;i++){add(body,"battery"+i,CYAN,-1.57F+i*1.1F,-11.78F,4.82F,.75F,2.41F,.10F);add(body,"batteryCore"+i,BRIGHT,-1.44F+i*1.1F,-11.65F,4.93F,.49F,2.15F,.07F);}
   for(int n=0;n<2;n++){
    int side=n==0?-1:1;var arm=body.addOrReplaceChild("arm"+n,CubeListBuilder.create(),PartPose.offsetAndRotation(side*4.12F,-12.25F,0,0,0,side*-.16F));
    shape(arm,"shoulder",CERAMIC,3,0,0,0);add(arm,"shoulderJoint",JOINT,-.82F,.72F,-.82F,1.64F,2.54F,1.64F);shape(arm,"upperJoint",GRAPHITE,3,0,1.65F,0);
    var fore=arm.addOrReplaceChild("forearm",CubeListBuilder.create(),PartPose.offset(0,2.72F,0));shape(fore,"foreShell",CERAMIC,4,0,0,0);add(fore,"cuff",BLUE,-1.34F,2.19F,-1.14F,2.68F,.51F,2.28F);add(fore,"wrist",JOINT,-.8F,2.70F,-.76F,1.6F,.54F,1.52F);
    add(fore,"clawBase",GRAPHITE,-1.10F,3.10F,-.64F,2.2F,.62F,1.28F);
    for(int claw:new int[]{-1,1}){var jaw=fore.addOrReplaceChild("claw"+claw,box(GRAPHITE,-.41F,0,-.6F,.82F,1.12F,1.20F),PartPose.offsetAndRotation(claw*.94F,3.52F,0,0,0,-claw*.26F));jaw.addOrReplaceChild("tip",box(FRAME,-.35F,0,-.58F,.70F,.84F,1.16F),PartPose.offsetAndRotation(0,1.0F,0,0,0,claw*.55F));}
    var leg=body.addOrReplaceChild("leg"+n,CubeListBuilder.create(),PartPose.offset(side*1.9F,-7.1F,0));shape(leg,"thigh",CERAMIC,3,0,0,0);add(leg,"thighJoint",JOINT,-.85F,1.18F,-.90F,1.7F,1.45F,1.8F);
    var shin=leg.addOrReplaceChild("shin",CubeListBuilder.create(),PartPose.offset(0,2.38F,0));shape(shin,"knee",GRAPHITE,3,0,0,0);add(shin,"kneeCap",FRAME,-.74F,-.13F,-1.35F,1.48F,1.30F,.5F);add(shin,"lower",JOINT,-.75F,.94F,-.82F,1.5F,2.04F,1.64F);
    var foot=shin.addOrReplaceChild("foot",CubeListBuilder.create(),PartPose.offset(0,3.12F,0));shape(foot,"boot",CERAMIC,4,0,0,-.45F);add(foot,"sole",GRAPHITE,-1.68F,.98F,-2.27F,3.36F,.6F,4.28F);add(foot,"toeInset",BLUE,-.69F,.43F,-2.29F,1.38F,.56F,.09F);
   }
   return LayerDefinition.create(mesh,256,256);
  }
  private void form(){
   formShape(body.getChild("torso"),new float[][]{{-2.3F,2.8F,1.8F,.45F},{-1.85F,3.4F,2.25F,.45F},{1.72F,3.4F,2.25F,.45F},{2.35F,2.7F,1.78F,.45F}});
   formShape(body.getChild("chestplate"),new float[][]{{-2.15F,2.67F,.49F,.22F},{-1.69F,3.10F,.73F,.32F},{1.44F,3.10F,.73F,.32F},{1.85F,2.70F,.49F,.22F}});
   formShape(head.getChild("helmet"),new float[][]{{-6.5F,4.12F,2.89F,.62F},{-5.77F,4.95F,3.67F,.68F},{-.76F,4.95F,3.67F,.68F},{0,4.16F,2.91F,.62F}});
   formShape(head.getChild("chin"),new float[][]{{-.58F,4.30F,3.15F,.6F},{-.02F,4.05F,2.83F,.55F},{.23F,3.65F,2.55F,.45F}});
   for(int side:new int[]{-1,1})formShape(head.getChild("ear"+side),new float[][]{{-1.9F,.98F,1.58F,.18F},{-1.65F,1.04F,1.85F,.19F},{1.52F,.98F,1.63F,.22F}});
   formShape(body.getChild("pack"),new float[][]{{-2.2F,2.27F,1.3F,.35F},{-1.8F,2.65F,1.43F,.4F},{1.71F,2.65F,1.43F,.4F},{2.12F,2.27F,1.3F,.35F}});
   for(int i=0;i<2;i++){
    formShape(arms[i].getChild("shoulder"),new float[][]{{-.65F,1.19F,1.26F,.25F},{-.25F,1.45F,1.40F,.27F},{.92F,1.22F,1.18F,.28F}});
    formShape(arms[i].getChild("upperJoint"),new float[][]{{-.42F,.91F,.95F,.2F},{0,1.06F,1.05F,.25F},{.55F,.88F,.93F,.24F}});
    formShape(forearms[i].getChild("foreShell"),new float[][]{{-.12F,1.10F,.97F,.25F},{.22F,1.38F,1.16F,.28F},{1.79F,1.38F,1.16F,.29F},{2.26F,1.23F,1.08F,.23F}});
    formShape(legs[i].getChild("thigh"),new float[][]{{-.23F,1.14F,1.17F,.25F},{.13F,1.39F,1.42F,.27F},{1.47F,1.27F,1.21F,.22F}});
    formShape(shins[i].getChild("knee"),new float[][]{{-.52F,.96F,.94F,.25F},{.25F,1.10F,1.1F,.25F},{.95F,.92F,.94F,.25F}});
    formShape(feet[i].getChild("boot"),new float[][]{{-.1F,1.20F,1.39F,.33F},{.28F,1.50F,1.78F,.33F},{.85F,1.60F,1.82F,.33F},{1.02F,1.56F,1.73F,.33F}});
   }
  }
  @Override public void setupAnim(State s){super.setupAnim(s);float stride=s.standby?0:Math.min(1,s.walkAnimationSpeed),phase=s.walkAnimationPos*1.23F;body.y+=Mth.sin(phase*2)*stride*.32F;head.yRot+=Mth.clamp(s.yRot*Mth.DEG_TO_RAD,-.65F,.65F)*.7F;head.xRot+=Mth.clamp(s.xRot*Mth.DEG_TO_RAD,-.2F,.28F)*.65F+(s.standby?.055F:Mth.sin(s.ageInTicks*.055F)*.025F);for(int i=0;i<2;i++){float a=Mth.cos(phase+i*Mth.PI),b=Mth.sin(phase+i*Mth.PI);legs[i].xRot+=a*stride*.49F;shins[i].xRot+=Math.max(0,-b)*stride*.42F;feet[i].xRot-=Math.max(0,-b)*stride*.25F;arms[i].xRot-=a*stride*.38F;forearms[i].xRot-=.11F+Math.max(0,b)*stride*.13F;}}
 }
}
