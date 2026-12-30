package dev.astralindustries.client;

import dev.astralindustries.manual.FieldManualPages;
import dev.astralindustries.manual.FieldManualPages.Page;
import dev.astralindustries.manual.FieldManualRecipes;
import dev.astralindustries.manual.FieldManualRecipes.Recipe;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.util.FormattedCharSequence;

public final class FieldManualScreen extends Screen {
    private static final int CASE=0xff111c22, SPINE=0xff1d2e36, PAPER=0xff24363e,
        CARD=0xff1c2b32, BORDER=0xff4a686c, CYAN=0xff79ddd6, WHITE=0xffe9eddf,
        MUTED=0xffa4b9b7, AMBER=0xffdbb275, RULE=0xff405a5c;
    private static final String[] CHAPTER_ICONS={"coal_generator","modular_rocket","pressure_helmet","survey_satellite","dyson_controller","aris_control_station"};
    private int x,y,w,h,side,article,articleW,index,scroll,chapter=-1,top,bodyTop,refsY,footerY;
    private boolean compact,recipeMode;
    private int recipeIndex; private String selectedReference;
    private List<Page> visible=FieldManualPages.ALL;
    private EditBox search;
    private Button prev,next,recipes;
    // Screen-local caches avoid allocations each frame without sharing mutable item stacks.
    private final Map<String, ItemStack> items = new HashMap<>();
    private final Map<Page, List<Recipe>> pageRecipes = new HashMap<>();
    private final Map<String, List<Recipe>> itemRecipes = new HashMap<>();
    private record WrapKey(Component component, int width) {}
    private final Map<WrapKey, List<FormattedCharSequence>> wrapped = new HashMap<>();
    private net.minecraft.locale.Language cachedLanguage;
    public FieldManualScreen(){super(tr("title"));}
    public static void open(){Minecraft.getInstance().setScreen(new FieldManualScreen());}
    private static Component tr(String key){return Component.translatable("manual.astral_industries."+key);}
    private static Component text(Page p,String field){return tr("page."+p.id()+"."+field);}
    private ItemStack item(String id){return items.computeIfAbsent(id, key -> new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(key))));}
    private List<Recipe> currentRecipes(){return selectedReference!=null?itemRecipes.computeIfAbsent(selectedReference,FieldManualRecipes::forItem):visible.isEmpty()?List.of():pageRecipes.computeIfAbsent(visible.get(index),FieldManualRecipes::forPage);}
    private List<FormattedCharSequence> wrapped(Component component, int width){
        var language = net.minecraft.locale.Language.getInstance();
        if (language != cachedLanguage) { wrapped.clear(); cachedLanguage = language; }
        return wrapped.computeIfAbsent(new WrapKey(component,width),k->font.split(k.component(),k.width()));
    }
    private final class ManualButton extends Button {
        private final java.util.function.BooleanSupplier chosen;
        private final int section;
        ManualButton(int x,int y,int w,int h,Component label,OnPress action,java.util.function.BooleanSupplier chosen,int section){
            super(x,y,w,h,label,action,DEFAULT_NARRATION);this.chosen=chosen;this.section=section;
        }
        @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float p){
            int xx=getX(),yy=getY(),ww=getWidth(),hh=getHeight();boolean on=active&&chosen.getAsBoolean(),hover=active&&isHoveredOrFocused();
            box(g,xx,yy,ww,hh,on?CYAN:hover?BORDER:RULE);box(g,xx+1,yy+1,ww-2,hh-2,!active?CASE:on?0xff294848:hover?0xff32484d:CARD);
            if(on)box(g,xx+1,yy+2,2,hh-4,CYAN);
            String label=getMessage().getString();
            if(section>=0&&hh>=19&&ww>=100){
                box(g,xx+6,yy+2,20,hh-4,CASE);g.fakeItem(item("astral_industries:"+CHAPTER_ICONS[section]),xx+8,yy+(hh-16)/2);
                int sep=label.indexOf(" · ");if(sep>=0)label=label.substring(sep+3);
                int tx=xx+31;g.text(font,shorten(label,ww-36),tx,yy+(hh-8)/2,on?CYAN:WHITE,false);
            }else{
                g.centeredText(font,Component.literal(shorten(label,ww-8)),xx+ww/2,yy+(hh-8)/2,!active?0xff71888a:on?CYAN:WHITE);
            }
        }
    }
    private String shorten(String label,int width){return font.width(label)<=width?label:font.plainSubstrByWidth(label,Math.max(1,width-7))+"…";}
    private Button button(Component c,int xx,int yy,int ww,int hh,Button.OnPress f,java.util.function.BooleanSupplier chosen){return addRenderableWidget(new ManualButton(xx,yy,ww,hh,c,f,chosen,-1));}
    @Override protected void init(){
        wrapped.clear();
        w=Math.min(500,width-12);h=Math.min(294,height-12);x=(width-w)/2;y=(height-h)/2;compact=h<220||w<360;
        int header=compact?27:38;top=y+header+3;footerY=y+h-23;
        side=Math.min(151,Math.max(92,w*31/100));article=x+side+17;articleW=w-side-29;
        bodyTop=top+(compact?36:43);refsY=footerY-(compact?47:65);
        search=new EditBox(font,x+12,top+19,side-17,compact?14:18,tr("search"));
        search.setHint(tr("search"));search.setMaxLength(64);addRenderableWidget(search);search.setResponder(this::filter);
        int start=top+(compact?37:43), step=Math.min(29,Math.max(11,(footerY-5-start)/6));
        for(int i=0;i<6;i++){
            final int target=i;addRenderableWidget(new ManualButton(x+11,start+i*step,side-14,step-3,tr("chapter."+i),
                b->{search.setValue("");chapter=target;filter("");},()->!visible.isEmpty()&&visible.get(index).chapter()==target,i));
        }
        button(tr("all"),x+11,footerY,side-14,17,b->{chapter=-1;search.setValue("");filter("");},()->chapter<0&&search.getValue().isBlank());
        int bw=Math.max(33,Math.min(64,(articleW-8)/3));
        prev=button(tr("previous"),article,footerY,bw,17,b->navigate(-1),()->false);
        next=button(tr("next"),article+articleW-bw,footerY,bw,17,b->navigate(1),()->false);
        recipes=button(tr("recipes"),x+w-79,y+(compact?6:9),70,18,b->{recipeMode=!recipeMode;selectedReference=null;recipeIndex=0;updateButtons();},()->recipeMode);
        filter("");
    }
    private void filter(String value){
        String q=FieldManualPages.normalize(value);
        visible=FieldManualPages.ALL.stream().filter(p->q.isEmpty()?(chapter<0||p.chapter()==chapter):
            FieldManualPages.normalize(tr("chapter."+p.chapter()).getString()+" "+text(p,"title").getString()+" "+text(p,"body").getString()+" "+p.items().stream().map(s->item(s).getHoverName().getString()).reduce("",(a,b)->a+" "+b)).contains(q)).toList();
        index=0;scroll=0;recipeMode=false;selectedReference=null;recipeIndex=0;updateButtons();
    }
    private void updateButtons(){if(prev!=null)prev.active=(recipeMode?recipeIndex:index)>0;if(next!=null)next.active=recipeMode?recipeIndex+1<currentRecipes().size():index+1<visible.size();if(recipes!=null){recipes.setMessage(tr(recipeMode?"guide":"recipes"));recipes.active=recipeMode||!currentRecipes().isEmpty();}}
    private void navigate(int step){if(visible.isEmpty())return;if(recipeMode){var rs=currentRecipes();if(!rs.isEmpty())recipeIndex=Math.clamp(recipeIndex+step,0,rs.size()-1);}else{index=Math.clamp(index+step,0,visible.size()-1);scroll=0;}updateButtons();}
    private int referenceTile(Page p){return Math.min(compact?27:50,Math.max(20,(articleW-10)/Math.max(1,p.items().size())));}
    private int referenceSize(){return compact?19:26;}
    private String referenceAt(Page p,double mx,double my){
        int tile=referenceTile(p),size=referenceSize(),yy=refsY+17;
        if(my<yy||my>=yy+size)return null;
        for(int j=0;j<p.items().size();j++){
            int px=article+5+j*tile;if(px+size>article+articleW)break;
            if(mx>=px&&mx<px+size)return p.items().get(j);
        }
        return null;
    }
    @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event,boolean doubleClick){
        if(!recipeMode&&!visible.isEmpty()&&event.button()==0){
            String id=referenceAt(visible.get(index),event.x(),event.y());
            if(id!=null){selectedReference=id;recipeMode=true;recipeIndex=0;updateButtons();return true;}
        }
        return super.mouseClicked(event,doubleClick);
    }
    private int lineStep(){return compact?10:12;}
    private int bodyRows(){return Math.max(1,(refsY-bodyTop-6)/lineStep());}
    @Override public boolean mouseScrolled(double mx,double my,double sx,double sy){
        if(!recipeMode&&!visible.isEmpty()&&mx>=article&&mx<article+articleW&&my>=bodyTop&&my<refsY){
            int lines=wrapped(text(visible.get(index),"body"),articleW-12).size();
            scroll=Math.clamp(scroll+(sy<0?2:-2),0,Math.max(0,lines-bodyRows()));return true;
        }
        return super.mouseScrolled(mx,my,sx,sy);
    }
    private void box(GuiGraphicsExtractor g,int xx,int yy,int ww,int hh,int col){if(ww>0&&hh>0)g.fill(xx,yy,xx+ww,yy+hh,col);}
    private void large(GuiGraphicsExtractor g,String value,int xx,int yy,float size,int color,int maxWidth){
        size=Math.min(size,(float)Math.max(1,maxWidth)/Math.max(1,font.width(value)));g.pose().pushMatrix();g.pose().translate(xx,yy);g.pose().scale(size);g.text(font,value,0,0,color,false);g.pose().popMatrix();
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float pt){
        // Cover, binding and page edges: one coherent field notebook, not a machine inventory.
        box(g,x-3,y-3,w+6,h+6,0xff071115);box(g,x,y,w,h,BORDER);box(g,x+2,y+2,w-4,h-4,CASE);
        box(g,x+5,y+5,w-10,top-y-8,SPINE);box(g,x+6,y+6,3,top-y-10,CYAN);
        g.fakeItem(item("astral_industries:field_manual"),x+13,y+(compact?6:10));
        int hx=x+34;
        if(!compact){g.text(font,tr("footer"),hx,y+8,MUTED,false);large(g,title.getString(),hx,y+19,1.2f,WHITE,w-123);}
        else large(g,title.getString(),hx,y+11,1f,WHITE,w-115);
        box(g,x+7,top,side-5,h-(top-y)-5,SPINE);
        box(g,x+side+4,top,4,h-(top-y)-5,0xff101e25);
        for(int j=0;j<3;j++){int yy=top+18+j*Math.max(14,(footerY-top-36)/2);box(g,x+side+2,yy,7,3,0xff688385);}
        box(g,article-7,top,articleW+13,footerY-top-3,RULE);box(g,article-6,top+1,articleW+11,footerY-top-5,PAPER);
        box(g,article-6,top+1,3,footerY-top-5,0xff36545a);
        g.text(font,tr("index"),x+12,top+7,CYAN,false);
        if(visible.isEmpty()){g.text(font,tr("empty"),article+4,top+11,WHITE,false);}
        else {
            Page p=visible.get(index);
            g.text(font,shorten(tr("chapter."+p.chapter()).getString(),articleW-Math.max(12,articleW/4)-12),article+4,top+6,MUTED,false);
            int progress=(int)((long)(index+1)*Math.max(12,articleW/4)/visible.size());
            box(g,article+articleW-Math.max(12,articleW/4)-3,top+8,Math.max(12,articleW/4),2,RULE);
            box(g,article+articleW-Math.max(12,articleW/4)-3,top+8,progress,2,CYAN);
            large(g,text(p,"title").getString(),article+4,top+20,compact?1f:1.35f,WHITE,articleW-9);
            box(g,article+3,bodyTop-7,articleW-6,1,RULE);
            if(recipeMode)renderRecipe(g,mx,my);
            else renderArticle(g,p,mx,my);
            int current=recipeMode?recipeIndex+1:index+1, total=recipeMode?Math.max(1,currentRecipes().size()):visible.size();
            g.centeredText(font,Component.literal(String.format("%02d / %02d",current,total)),article+articleW/2,footerY+5,MUTED);
        }
        super.extractRenderState(g,mx,my,pt);
    }
    private void renderArticle(GuiGraphicsExtractor g,Page p,int mx,int my){
        var lines=wrapped(text(p,"body"),articleW-12);int max=Math.max(0,lines.size()-bodyRows());scroll=Math.clamp(scroll,0,max);
        for(int j=0;j<bodyRows()&&scroll+j<lines.size();j++)g.text(font,lines.get(scroll+j),article+4,bodyTop+j*lineStep(),WHITE,false);
        if(max>0){int track=bodyRows()*lineStep(),bar=Math.max(10,track*bodyRows()/lines.size());box(g,article+articleW-3,bodyTop,2,track,RULE);box(g,article+articleW-3,bodyTop+(track-bar)*scroll/max,2,bar,CYAN);}
        // Dedicated reference card with actual inventory models and full names on hover.
        box(g,article,refsY,articleW,footerY-refsY-5,CARD);box(g,article,refsY,articleW,1,RULE);
        g.text(font,tr("references"),article+5,refsY+4,MUTED,false);
        int tile=referenceTile(p),size=referenceSize();
        int yy=refsY+17;
        for(int j=0;j<p.items().size();j++){
            int px=article+5+j*tile;if(px+size>article+articleW)break;
            boolean hover=mx>=px&&mx<px+size&&my>=yy&&my<yy+size;box(g,px,yy,size,size,hover?CYAN:BORDER);box(g,px+1,yy+1,size-2,size-2,hover?SPINE:CASE);
            var stack=item(p.items().get(j));g.fakeItem(stack,px+(size-16)/2,yy+(size-16)/2);
            if(mx>=px&&mx<px+size&&my>=yy&&my<yy+size)g.setTooltipForNextFrame(font,stack,mx,my);
        }
        int tipY=footerY-(compact?10:15);
        if(!compact){var tip=wrapped(tr("recipe_note"),articleW-10);for(int j=0;j<Math.min(tip.size(),1);j++)g.text(font,tip.get(j),article+5,tipY,AMBER,false);}
        if(mx>=article&&mx<article+articleW&&my>=footerY-12&&my<footerY)g.setTooltipForNextFrame(font,tr("recipe_note"),mx,my);
    }
    private void renderRecipe(GuiGraphicsExtractor g,int mx,int my){
        var rs=currentRecipes();
        if(rs.isEmpty()){
            if(selectedReference!=null){
                var stack=item(selectedReference);g.fakeItem(stack,article+6,bodyTop+2);
                g.text(font,shorten(stack.getHoverName().getString(),articleW-30),article+26,bodyTop+6,WHITE,false);
                var lines=wrapped(tr("no_recipe"),articleW-12);
                for(int j=0;j<lines.size()&&bodyTop+26+j*lineStep()<footerY-8;j++)g.text(font,lines.get(j),article+5,bodyTop+26+j*lineStep(),MUTED,false);
            }
            return;
        }
        Recipe r=rs.get(Math.clamp(recipeIndex,0,rs.size()-1));
        int rowWidth=Math.max(1,r.width()),step=compact?17:24,size=compact?16:22;
        int startX=article+7,startY=bodyTop+15;
        g.text(font,tr("kind."+r.kind()),article+5,bodyTop,AMBER,false);
        int gridW=rowWidth*step,gridH=Math.max(1,r.height())*step;
        box(g,startX-3,startY-3,gridW+4,gridH+4,CARD);
        for(int j=0;j<r.inputs().size();j++)itemBox(g,r.inputs().get(j),startX+(j%rowWidth)*step,startY+(j/rowWidth)*step,size,mx,my,1);
        int outX=startX+gridW+12,outY=startY+Math.max(0,(gridH-size)/2);
        g.text(font,Component.literal("→"),outX-10,outY+size/2-4,CYAN,false);
        itemBox(g,r.output(),outX,outY,size,mx,my,r.count());
        var nameLines=wrapped(item(r.output()).getHoverName(),Math.max(12,article+articleW-outX-size-4));
        for(int j=0;j<Math.min(nameLines.size(),4);j++)g.text(font,nameLines.get(j),outX+size+4,outY+j*10,WHITE,false);
        int textY=Math.min(footerY-21,startY+gridH+8);var labels=wrapped(tr("baseline"),articleW-8);
        for(int j=0;j<Math.min(labels.size(),2);j++)g.text(font,labels.get(j),article+5,textY+j*10,MUTED,false);
    }
    private void itemBox(GuiGraphicsExtractor g,String id,int xx,int yy,int size,int mx,int my,int count){
        box(g,xx,yy,size,size,BORDER);box(g,xx+1,yy+1,size-2,size-2,CASE);
        if(id.isEmpty())return;var stack=item(id);g.fakeItem(stack,xx+(size-16)/2,yy+(size-16)/2);
        if(count>1)g.text(font,Component.literal("x"+count),xx+size-12,yy+size-9,WHITE,true);
        if(mx>=xx&&mx<xx+size&&my>=yy&&my<yy+size)g.setTooltipForNextFrame(font,stack,mx,my);
    }
    @Override public boolean isPauseScreen(){return false;}
}
