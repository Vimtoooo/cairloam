import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.*;

/** Both desktops send the same selection. Only the simulation resolves the aimed cell. */
final class Hammer {
    boolean open,typing;
    int shape,dye,pattern;
    String text="";
    private String savedText="";
    Survey.Command pending;
    boolean key(int k) { return Gdx.input.isKeyJustPressed(k); }
    boolean input(TripWorld w) {
        pending=null;
        if(w.version<TripWorld.KARST) return false;
        if(typing) {
            if(key(Keys.ESCAPE)) { text=savedText; typing=false; }
            else if(key(Keys.ENTER)) typing=false;
            else if(key(Keys.BACKSPACE) && !text.isEmpty()) text=text.substring(0,text.length()-1);
            else if(text.length()<24) {
                for(int k=Keys.A;k<=Keys.Z;k++) if(key(k)) { text+=(char)('A'+k-Keys.A); break; }
                for(int k=Keys.NUM_0;k<=Keys.NUM_9 && text.length()<24;k++) if(key(k)) text+=(char)('0'+k-Keys.NUM_0);
                if(key(Keys.SPACE) && text.length()<24) text+=" ";
            }
            return true;
        }
        if(key(Keys.F7)) { open=!open; w.survey.notice=""; return true; }
        int op=key(Keys.F8)?Joinery.USE:0;
        if(open) {
            if(key(Keys.LEFT) || key(Keys.RIGHT))
                shape=Math.floorMod(shape+(key(Keys.LEFT)?-1:1),Joinery.Form.values().length);
            if(key(Keys.UP)) dye=(dye+1)%Joinery.colors.length;
            if(key(Keys.DOWN)) pattern=(pattern+1)%4;
            if(key(Keys.F6)) { savedText=text; typing=true; return true; }
            if(key(Keys.ENTER)) op=Joinery.BUILD;
            if(key(Keys.PAGE_UP)) op=Joinery.TURN;
            if(key(Keys.PAGE_DOWN)) op=Joinery.RESHAPE;
            if(key(Keys.FORWARD_DEL)) op=Joinery.REMOVE;
            if(key(Keys.HOME)) op=Joinery.MARK;
            if(key(Keys.END)) op=Joinery.COPY;
            if(key(Keys.INSERT)) op=Joinery.PRINT;
            if(key(Keys.F9)) op=Joinery.PAINT;
            if(op==0) return key(Keys.LEFT) || key(Keys.RIGHT) || key(Keys.UP) || key(Keys.DOWN);
        }
        if(op==0) return false;
        pending=new Survey.Command(op,shape,dye,pattern,text);
        return true;
    }
    static TripWorld.RayHit look(TripWorld w,double yaw,double pitch) {
        return w.trace((float)w.x,(float)w.y+(w.crouched?.78f:1.6f),(float)w.z,
            (float)(Math.cos(yaw)*Math.cos(pitch)),(float)Math.sin(pitch),(float)(Math.sin(yaw)*Math.cos(pitch)));
    }
    void draw(TripWorld w,double yaw,double pitch,SpriteBatch batch,BitmapFont font,Texture pixel) {
        if(w.version<TripWorld.KARST) return;
        var ray=look(w,yaw,pitch);
        var builds=w.pieces.builds;
        var target=ray==null?null:builds.parts.get(ray.cell());
        float y=Gdx.graphics.getHeight()-140;
        if(open) {
            var form=Joinery.Form.values()[shape];
            batch.setColor(.055f,.095f,.11f,.95f);
            batch.draw(pixel,12,y-170,365,183);
            batch.setColor(new Color(Joinery.colors[dye]));
            batch.draw(pixel,12,y-170,4,183);
            batch.setColor(Color.WHITE);
            font.setColor(new Color(Joinery.colors[dye]));
            font.draw(batch,"HAMMER    <  "+form.label()+"  >   "+(shape+1)+"/"+Joinery.Form.values().length,26,y);
            font.setColor(Color.WHITE);
            font.draw(batch,"Enter   "+TripWorld.BLOCK_NAMES[w.bag.kind[w.hand]]+(form.light()?" + torch":"")+"     F8   Use",26,y-23);
            font.draw(batch,"PgUp   Rotate    PgDn   Reshape    Del   Salvage",26,y-45);
            font.draw(batch,"Up   Dye "+(dye+1)+"    Down   Stripe "+(pattern+1)+"    F9   Paint",26,y-67);
            String label=(typing?"Enter   Save   ":"F6   Label   ")+text+(typing?"_":"");
            font.draw(batch,label,26,y-89,0,label.length(),340,com.badlogic.gdx.utils.Align.left,false,"...");
            font.draw(batch,"Home / End   Mark corners    Ins   Print "+builds.plan.size(),26,y-111);
            font.draw(batch,typing?"Esc   Cancel label":"F7   Close      "+builds.supplies(w.bag),26,y-133);
            font.draw(batch,w.survey.notice,26,y-152);
        }
        if(target!=null) {
            String line=target.form().label()+"  "+target.text()+(target.item()==0?"":"  "+TripWorld.BLOCK_NAMES[target.item()])+"   F8 Use";
            float x=Gdx.graphics.getWidth()/2f,top=Gdx.graphics.getHeight()/2f-35;
            float width=new GlyphLayout(font,line).width;
            batch.setColor(.04f,.07f,.08f,.9f); batch.draw(pixel,x-width/2-8,top-19,width+16,25);
            batch.setColor(Color.WHITE); font.setColor(new Color(Joinery.colors[target.dye()]));
            font.draw(batch,line,x-width/2,top); font.setColor(Color.WHITE);
        }
    }
}
