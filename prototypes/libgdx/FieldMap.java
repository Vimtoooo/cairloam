import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g2d.*;
import java.util.ArrayList;

/** North stays at the top. The center reticle is the placement point. */
final class FieldMap {
    static final int[] COLORS={0xffcd70ff,0x74def5ff,0xf67772ff,0xa8e398ff,0xd3a4ffff};
    KeyBindings keys=new KeyBindings();
    boolean open;
    private int x,z,scale=8,id,layer;
    private String editing;
    private TripWorld.Cell departure;
    Survey.Command pending;

    private boolean key(int code) { return Gdx.input.isKeyJustPressed(code); }
    void showPin(Survey.Pin pin,int layer) {
        this.layer=layer;
        open=true;
        id=pin.id();
        x=pin.x();
        z=pin.z();
        Gdx.input.setCursorCatched(false);
    }
    private void center(TripWorld w) { x=TripWorld.floor(w.x); z=TripWorld.floor(w.z); }
    void focusRefuge(TripWorld w) {
        center(w);
        var c=w.stage.land.habitat.localRefuge(w);
        if(c!=null) { x=c.x(); z=c.z(); }
    }
    private void issue(TripWorld w,boolean shared,int op,String name) {
        var cmd=new Survey.Command(op,id,x,z,name);
        if (shared) pending=cmd;
        else w.survey.apply(w,cmd,null);
    }

    boolean input(TripWorld w,boolean shared) {
        if (w.version<TripWorld.EXPANSION) return false;
        if (editing!=null) {
            if (key(Keys.ESCAPE)) editing=null;
            else if (key(Keys.ENTER)) {
                if (Survey.valid(editing)) issue(w,shared,Survey.RENAME,editing.strip());
                editing=null;
            } else if (key(Keys.BACKSPACE) && !editing.isEmpty()) editing=editing.substring(0,editing.length()-1);
            else {
                String alphabet="ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789 -";
                for (int i=0;i<alphabet.length() && editing.length()<18;i++) {
                    int code=i<26?Keys.A+i:i<36?Keys.NUM_0+i-26:i==36?Keys.SPACE:Keys.MINUS;
                    if (key(code)) editing+=alphabet.charAt(i);
                }
            }
            return true;
        }
        if (keys.tap(Bind.MAP) || open && key(Keys.ESCAPE)) {
            open=!open;
            Gdx.input.setCursorCatched(!open);
            if(open) {
                layer=Survey.depth(w);
                if(layer==0) focusRefuge(w); else center(w);
            }
            return true;
        }
        if (!open) return false;
        if (keys.tap(Bind.CENTER)) center(w);
        if(w.version>=TripWorld.WILDS && key(Keys.PAGE_DOWN)) { layer=(layer+1)%3; id=0; }
        if (keys.tap(Bind.ZOOM) || keys.tap(Bind.PLUS)) scale=Math.min(16,scale*2);
        if (keys.tap(Bind.OUT)) scale=Math.max(1,scale/2);
        int step=keys.pressed(Bind.FAST)?8:1;
        if (keys.tap(Bind.WEST)) x=Math.max(w.minX,x-step);
        if (keys.tap(Bind.EAST)) x=Math.min(w.maxX,x+step);
        if (keys.tap(Bind.NORTH)) z=Math.max(w.minZ,z-step);
        if (keys.tap(Bind.SOUTH)) z=Math.min(w.maxZ,z+step);
        var pins=w.survey.pins;
        if(layer==0 && keys.tap(Bind.FERRY)) {
            var station=Ferry.station(w,x,z);
            if(station==null) w.survey.notice="Aim the map center at an explored pier station";
            else if(departure==null) {
                departure=station;
                w.survey.notice="Select a second pier and press "+keys.name(Bind.FERRY);
            } else {
                var cmd=new Survey.Command(Survey.FERRY,Freight.location(departure),x,z,"");
                if(shared) pending=cmd; else w.survey.apply(w,cmd,null);
                departure=null;
            }
            return true;
        }
        if (keys.tap(Bind.PIN)) {
            if (w.survey.known(w,x,z,layer) && pins.size()<Survey.LIMIT) id=w.survey.sequence+1;
            issue(w,shared,layer==0?Survey.ADD:layer==1?Survey.CAVERN:Survey.DEEP,"");
        } else if (!pins.isEmpty()) {
            var ids=new ArrayList<>(pins.keySet());
            ids.removeIf(k->w.survey.layer(k)!=layer);
            if(ids.isEmpty()) return true;
            if (!ids.contains(id)) id=ids.get(0);
            if (keys.tap(Bind.NEXT)) {
                id=ids.get((ids.indexOf(id)+1)%ids.size());
                x=pins.get(id).x(); z=pins.get(id).z();
            } else if (keys.tap(Bind.LABEL)) editing="";
            else if (keys.tap(Bind.COLOR)) issue(w,shared,Survey.COLOR,"");
            else if (keys.tap(Bind.TRACK)) issue(w,shared,Survey.TRACK,"");
            else if (keys.tap(Bind.DELETE)) issue(w,shared,Survey.DELETE,"");
            else if (shared && keys.tap(Bind.SHARE)) issue(w,true,Survey.SHARE,"");
        }
        return true;
    }

    private static void rect(SpriteBatch batch,Texture dot,int color,int x,int y,int width,int height) {
        batch.setColor(new Color(color));
        batch.draw(dot,x,y,width,height);
        batch.setColor(Color.WHITE);
    }
    private static String route(TripWorld w,Survey.Pin p) {
        double dx=p.x()+.5-w.x,dz=p.z()+.5-w.z;
        long distance=Math.round(Math.hypot(dx,dz));
        return p.name()+(w.survey.layer(p.id())==1?" [Cavern]":w.survey.layer(p.id())==2?" [Deep]":"")+"   "+(distance==0?"Here":ExpeditionGuide.bearing(Math.atan2(dz,dx))+"  "+distance+" blocks");
    }

    static int cavernColor(TripWorld w,int x,int z,int layer) {
        int top=layer==1?-1:-31,bottom=layer==1?-30:-61;
        // Sample only discovered columns. A brighter patch has more open headroom.
        int open=0;
        for(int y=top;y>=bottom;y--) {
            var c=new TripWorld.Cell(x,y,z);
            Integer edit=w.edits.get(c);
            if(edit!=null?edit==0:w.caves.open(x,y,z)) open++;
        }
        if(open==0) return 0x302f39ff;
        return (layer==1?0x826648ff:0x5d5183ff)+Math.min(open,12)*0x06060500;
    }

    void draw(SpriteBatch b,BitmapFont f,Texture dot,TripWorld w,double yaw,boolean shared) {
        if (w.version<TripWorld.EXPANSION) return;
        int width=Gdx.graphics.getWidth(),height=Gdx.graphics.getHeight();
        int cx=width/2,cy=height/2+12;
        b.begin();
        f.setColor(Color.WHITE);
        if (!open) {
            int line=0;
            var destination=Ferry.destination(w);
            if(destination!=null) {
                double dx=destination.x()+.5-w.x,dz=destination.z()+.5-w.z;
                f.draw(b,"Ferry "+ExpeditionGuide.bearing(Math.atan2(dz,dx))+"  "+Math.round(Math.hypot(dx,dz))+
                    " blocks   "+destination.x()+", "+destination.z(),width-290,height-144);
                line++;
            }
            for (var p:w.survey.pins.values()) if (p.track()) {
                if (line>=Math.max(1,(height-240)/20)) break;
                f.setColor(new Color(COLORS[p.color()]));
                f.draw(b,route(w,p),width-274,height-144-line++*20);
            }
            f.setColor(Color.WHITE);
            b.end();
            return;
        }
        rect(b,dot,0x13232aff,0,0,width,height);
        int span=Survey.CELL*scale;
        for (int i=Math.floorMod(cx-x*scale,span*2);i<width;i+=span*2)
            rect(b,dot,0x1b3037ff,i,0,1,height);
        for (int j=Math.floorMod(cy+z*scale,span*2);j<height;j+=span*2)
            rect(b,dot,0x1b3037ff,0,j,width,1);
        for (int u=Math.floorDiv(x-cx/scale,4)*4;u<=x+cx/scale;u+=4)
            for (int v=Math.floorDiv(z-cy/scale,4)*4;v<=z+cy/scale;v+=4) {
                if (!w.survey.known(w,u,v,layer)) continue;
                var col=w.landscape.at(u+2,v+2);
                int color=layer!=0?cavernColor(w,u+2,v+2,layer):switch(col.region()) {
                    case "Lake","River" -> 0x4386a5ff;
                    case "Reedfen" -> 0x47998cff;
                    case "Snowy Mountains","Desert","Swamp","Pine Forest","Flowering Meadow" -> col.grass();
                    case "Windscar" -> 0x7975a6ff;
                    case "Sunstep Terraces" -> 0xc68658ff;
                    default -> col.height()>15?0x89959aff:col.grass();
                };
                int a=cx+(u-x)*scale,d=cy-(v-z)*scale-span;
                rect(b,dot,color,a,d,span,span);
                if (scale>=4) {
                    rect(b,dot,0x173d3833,a,d,span,1);
                    rect(b,dot,0x173d3833,a,d,1,span);
                }
            }
        if(layer==0) for (var c:new TripWorld.Cell[]{w.flintCell,w.glassCell,new TripWorld.Cell(0,0,0)}) {
            if (!w.survey.known(w,c.x(),c.z())) continue;
            int a=cx+(c.x()-x)*scale,d=cy-(c.z()-z)*scale;
            String label=c==w.flintCell?"Flint seam":c==w.glassCell?"Ridgeglass":"Camp";
            int length=label.length()*8+16;
            rect(b,dot,0x15292ce6,a-length,d-34,length,21);
            f.draw(b,label,a-length+6,d-17);
        }
        var frontier=w.meadow.frontier;
        if (layer==0 && frontier.survey>0) {
            var q=frontier.vaults.get(1);
            int u=cx+(q.village.center.x()-x)*scale,v=cy-(q.z-z)*scale;
            int end=cx+(q.x-q.length-x)*scale;
            rect(b,dot,0xffc264ff,u-4,v-4,9,9);
            for (int i=u+6;i<end;i+=8) rect(b,dot,0xffc264ff,i,v,4,2);
            if (frontier.survey==2) rect(b,dot,0xff9650ff,end-5,v-5,11,11);
            f.draw(b,frontier.survey==1?"South square  >  search east":"Quarry stair",u-8,v+22);
        }
        for (var c:w.stage.graves.keySet()) {
            int u=cx+(int)((c.x()-x)*scale),v=cy-(int)((c.z()-z)*scale);
            rect(b,dot,0xffbc55ff,u-6,v-2,13,5);
            rect(b,dot,0xffbc55ff,u-2,v-6,5,13);
        }
        int px=cx+(int)((w.x-x)*scale),py=cy-(int)((w.z-z)*scale);
        rect(b,dot,0x112334ff,px-6,py-6,13,13);
        rect(b,dot,0xffffffff,px-4,py-4,9,9);
        for (int i=6;i<16;i++)
            rect(b,dot,0xffffffff,px+(int)(i*Math.cos(yaw)),py-(int)(i*Math.sin(yaw)),2,2);
        var pins=w.survey.pins;
        if(!pins.containsKey(id) || w.survey.layer(id)!=layer)
            id=pins.keySet().stream().filter(k->w.survey.layer(k)==layer).findFirst().orElse(0);
        for (var p:pins.values()) {
            if(w.survey.layer(p.id())!=layer) continue;
            int a=cx+(p.x()-x)*scale,d=cy-(p.z()-z)*scale;
            int color=COLORS[p.color()];
            rect(b,dot,0x17262aff,a-5,d-5,11,11);
            rect(b,dot,color,a-3,d-3,7,7);
            if (w.stage.complete(0)) rect(b,dot,color,a-5,d+5,11,3);
            if (w.stage.complete(1)) rect(b,dot,color,a-1,d-8,3,17);
            if (w.stage.complete(2)) for (int side:new int[]{-1,1}) rect(b,dot,color,a+side*7-1,d-1,3,5);
            if (p.id()==id) {
                rect(b,dot,0x15292cee,a+8,d-10,p.name().length()*9+14,21);
                f.setColor(new Color(color));
                f.draw(b,p.name(),a+14,d+6);
            }
        }
        if(layer==0) for(var e:w.meadow.freight.rails.entrySet()) {
            var c=e.getKey();
            if(!e.getValue().plate || !w.survey.known(w,c.x(),c.z()) || !Freight.pier(w,c)) continue;
            int u=cx+(c.x()-x)*scale,v=cy-(c.z()-z)*scale;
            var peer=e.getValue().partner;
            if(peer!=null && Freight.location(c)<Freight.location(peer) && w.survey.known(w,peer.x(),peer.z())) {
                int dx=(peer.x()-c.x())*scale,dz=(peer.z()-c.z())*scale;
                int dots=Math.max(1,Math.max(Math.abs(dx),Math.abs(dz))/9);
                for(int i=1;i<dots;i++) {
                    int dotX=u+dx*i/dots,dotZ=v-dz*i/dots;
                    if(dotX>0 && dotX<width && dotZ>0 && dotZ<height) rect(b,dot,0xffeea5ff,dotX-1,dotZ-1,3,3);
                }
            }
            rect(b,dot,c.equals(departure)?0xffffffff:e.getValue().partner==null?0xffbc42ff:0x48ffccff,u-6,v-6,13,13);
            rect(b,dot,0x142a3aff,u-3,v-3,7,7);
        }
        rect(b,dot,0xffe2a5ff,cx-9,cy,19,1);
        rect(b,dot,0xffe2a5ff,cx,cy-9,1,19);
        rect(b,dot,0x20363bff,0,height-62,width,62);
        rect(b,dot,0x20363bff,0,0,width,90);
        f.setColor(new Color(0xffdf9aff));
        String region=layer==1?"Caverns -1 to -30":layer==2?"Depths below -30":w.survey.known(w,x,z,layer)?w.landscape.at(x,z).region():"Unexplored";
        if (region.isBlank()) region=w.height(x,z)>=15?"Highlands":"Meadow";
        f.draw(b,(w.version>=TripWorld.WILDS?"PgDn Layers / ":"FIELD MAP / ")+region+"     X "+x+"    Z "+z,18,height-13);
        f.draw(b,"NORTH  ^      Facing "+ExpeditionGuide.bearing(yaw)+"      "+scale+"x",width-244,height-13);
        f.setColor(Color.WHITE);
        f.draw(b,keys.name(Bind.WEST)+"/"+keys.name(Bind.EAST)+"/"+keys.name(Bind.NORTH)+"/"+keys.name(Bind.SOUTH)+" Pan   "+keys.name(Bind.FAST)+" Fast   "+keys.name(Bind.ZOOM)+"/"+keys.name(Bind.OUT)+" Zoom   "+keys.name(Bind.CENTER)+" Center   "+keys.name(Bind.PIN)+" Pin   "+keys.name(Bind.MAP)+" Close",18,height-37);
        var pin=pins.get(id);
        if (editing!=null) f.draw(b,"Name    "+editing+"_       Enter  Save     Esc  Cancel",18,73);
        else if (pin!=null) {
            f.setColor(new Color(COLORS[pin.color()]));
            f.draw(b,route(w,pin)+(pin.track()?"    Tracking":"")+"     "+pins.size()+"/32",18,73);
        } else if(Ferry.station(w,x,z)!=null) f.draw(b,"Pier station   /   "+x+", "+z,18,73);
        else f.draw(b,"No waypoints yet. Press "+keys.name(Bind.PIN)+" over explored terrain.",18,73);
        f.setColor(Color.WHITE);
        f.draw(b,keys.name(Bind.NEXT)+" Next pin   "+keys.name(Bind.LABEL)+" Rename   "+keys.name(Bind.COLOR)+" Color   "+keys.name(Bind.TRACK)+" Track   "+keys.name(Bind.DELETE)+" Remove"+(shared?"   "+keys.name(Bind.SHARE)+" Share copy":""),18,48);
        var station=Ferry.station(w,x,z);
        var end=station==null?null:w.meadow.freight.rails.get(station).partner;
        String ferry=end!=null?"Ferry to "+end.x()+", "+end.z():keys.name(Bind.FERRY)+" Pair piers";
        f.draw(b,ferry+"    "+w.survey.notice,18,23);
        if(w.version>=TripWorld.CAMP)
            f.draw(b,w.stage.land.habitat.conditions(w),width-180,23);
        b.end();
    }
}
