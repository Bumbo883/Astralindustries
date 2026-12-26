package dev.astralindustries.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** A code-native pixel-art celestial schematic. Transparent outside the
 * luminous accretion disk; no background rectangle or misleading orbit markers. */
final class HorizonGlyph {
    private static final int WIDTH=112, HEIGHT=76, CX=56, CY=38;
    private static final int[] HEAT={
        0x00ffffff,0x19633b84,0x386c385a,0x746b263b,0xafad3b36,
        0xffcb5024,0xfff2772a,0xffffa23e,0xffffcb63,0xffffe7a8,0xfffff6dd
    };
    private record Span(int x,int y,int end,int color){}
    private static final List<Span> INK=build();
    private HorizonGlyph(){}
    static void draw(GuiGraphicsExtractor g,int centerX,int centerY){
        int left=centerX-CX,top=centerY-CY;
        for(var s:INK)g.fill(left+s.x(),top+s.y(),left+s.end(),top+s.y()+1,s.color());
    }
    private static List<Span> build(){
        var out=new ArrayList<Span>();
        for(int y=0;y<HEIGHT;y++){
            int start=0,color=pixel(0,y);
            for(int x=1;x<=WIDTH;x++){
                int next=x==WIDTH?0:pixel(x,y);
                if(next!=color||x==WIDTH){if((color>>>24)!=0)out.add(new Span(start,y,x,color));start=x;color=next;}
            }
        }
        return List.copyOf(out);
    }
    private static int pixel(int px,int py){
        double x=px-CX+.5,y=py-CY+.5;
        double xx=x*.984-y*.178,yy=y*.984+x*.178;
        double radius=Math.hypot(x,y),ellipse=Math.hypot(xx/53.0,yy/14.0);
        double halo=Math.hypot(xx/54.0,yy/31.0);
        int level=0;
        if(halo<1&&halo>.25)level=(int)Math.round(1.7*Math.pow(1-halo,1.2));
        // Thin, turbulent accretion rings in the plane of the disk.
        if(ellipse<1.0&&ellipse>.27){
            double edge=Math.min(1,Math.min((1-ellipse)/.14,(ellipse-.27)/.12));
            double grain=.8+.2*Math.sin(ellipse*47+xx*.13);
            level=Math.max(level,(int)Math.round(2+6*edge*grain*(.55+.45*(1-ellipse))));
        }
        // Gravitational lensing makes an arc rise behind the black shadow.
        double photon=Math.abs(radius-20.1);
        if(photon<5.0){
            double side=y<0?1.0:.64;
            level=Math.max(level,(int)Math.round(8.5*side*Math.pow(1-photon/5,1.5)));
        }
        if(radius<18.3) {
            // Actual opaque event-horizon silhouette; it occludes stars and the rear disk.
            return 0xff03050d;
        }
        // Bright front edge of the accretion flow, drawn over the lower lensing arc.
        double arc=5.4+6.8*Math.sqrt(Math.max(0,1-(xx*xx)/(53*53)));
        double distance=Math.abs(yy-arc);
        if(Math.abs(xx)<52&&distance<4.6){
            double taper=Math.min(1,(52-Math.abs(xx))/12);
            level=Math.max(level,(int)Math.round(10*taper*Math.pow(1-distance/4.6,.66)));
        }
        return HEAT[Math.clamp(level,0,HEAT.length-1)];
    }
}