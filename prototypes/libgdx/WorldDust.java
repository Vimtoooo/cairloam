import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g3d.*;
import com.badlogic.gdx.graphics.g3d.attributes.TextureAttribute;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.math.Vector3;

/** Bounded client-only billboards. No particle state enters the simulation. */
final class WorldDust {
    private static final int LIMIT=64;
    private final Texture sheet;
    private final ModelInstance[] shapes=new ModelInstance[TripWorld.BLOCK_NAMES.length];
    private final Particle[] particles=new Particle[LIMIT];
    boolean weather=true;
    private int cursor, scan;
    private float timer;

    private static final class Particle {
        final Vector3 pos=new Vector3(), velocity=new Vector3();
        int kind;
        float life, gravity, size;
    }

    WorldDust() {
        for (int i=0;i<LIMIT;i++) particles[i]=new Particle();
        var pixels=new Pixmap(32,8,Pixmap.Format.RGBA8888);
        pixels.setBlending(Pixmap.Blending.None);
        for (int i=0;i<3;i++) for (int x=0;x<8;x++) for (int y=0;y<8;y++) {
            int dx=Math.abs(7-2*x), dy=Math.abs(7-2*y);
            boolean inside=switch(i) {
                case 1 -> dx+dy<7;
                case 2 -> Math.abs(x+y-7)<3 && dx+dy<=10;
                default -> dx+dy<11 && x+y>3;
            };
            pixels.drawPixel(i*8+x,y,inside ? PixelAtlas.gray(y<3 ? 255 : x<4 ? 203 : 160) : 0);
        }
        sheet=new Texture(pixels);
        pixels.dispose();
    }

    private ModelInstance shape(int k) {
        if (shapes[k]==null) {
            var builder=new ModelBuilder();
            builder.begin();
            var part=builder.part("dust",GL20.GL_TRIANGLES,PixelAtlas.ATTRIBUTES,
                new Material(TextureAttribute.createDiffuse(sheet)));
            int tile=k==TripWorld.TORCH ? 1 : k==TripWorld.LEAVES ? 2 : 0;
            part.setUVRange(tile*.25f,0,(tile+1)*.25f,1);
            part.setColor(new Color(k==0 ? 0xb3efffff : k==TripWorld.TORCH ? 0xffce52ff : PlayerPack.MATERIAL[k]));
            part.rect(-.5f,-.5f,0,.5f,-.5f,0,.5f,.5f,0,-.5f,.5f,0,0,0,1);
            shapes[k]=new ModelInstance(builder.end());
        }
        return shapes[k];
    }

    private Particle spawn(int k,float x,float y,float z,float life,float gravity,float size) {
        var p=particles[cursor];
        cursor=(cursor+1)%LIMIT;
        p.kind=k; p.life=life; p.gravity=gravity; p.size=size;
        p.pos.set(x,y,z);
        return p;
    }

    void chips(TripWorld.Cell c,int k) {
        if (k<=0 || k>=shapes.length) return;
        for (int i=0;i<8;i++) {
            float angle=i*.7853982f;
            var p=spawn(k,c.x()+.5f,c.y()+.65f,c.z()+.5f,.42f,10,.11f);
            p.velocity.set((float)Math.cos(angle)*1.4f,1+i%3*.6f,(float)Math.sin(angle)*1.4f);
        }
    }

    static int drift(TripWorld w) {
        if(w.version<TripWorld.WILDS || w.y<0 || w.submerged() || w.sheltered()) return -1;
        return switch(Storm.region(w,TripWorld.floor(w.x),TripWorld.floor(w.z))) {
            case "Swamp","Flowering Meadow" -> w.timeOfDay>=17*TripWorld.HOUR || w.timeOfDay<5*TripWorld.HOUR?TripWorld.TORCH:-1;
            case "Desert" -> TripWorld.SAND;
            default -> -1;
        };
    }

    private void ambient(TripWorld w) {
        int kind=weather?drift(w):-1;
        if(kind>=0) {
            int x=TripWorld.floor(w.x)+scan%13-6,z=TripWorld.floor(w.z)+scan/13%13-6;
            int y=w.height(x,z)+1;
            if(w.tile(new TripWorld.Cell(x,y,z))==0) {
                boolean glow=kind==TripWorld.TORCH;
                spawn(kind,x+.5f,y+(glow?1.15f:.18f),z+.5f,1.9f,glow?.29f:0,glow?.083f:.045f)
                    .velocity.set(glow?.17f:1.6f,glow?.38f:.05f,.16f);
            }
        }
        for (var c:w.storm.fires.keySet()) {
            if (Math.hypot(c.x()-w.x,c.z()-w.z)>34) continue;
            spawn(TripWorld.TORCH,c.x()+.5f,c.y()+1,c.z()+.5f,.55f,0,.32f).velocity.set(0,weather?1:0,0);
        }
        int spray=0;
        if (weather) for (var c:w.runoff.wet) {
            if (Math.abs(c.x()-w.x)>16 || Math.abs(c.z()-w.z)>16 ||
                !w.water(c.x(),c.y()+1,c.z()) || w.tile(new TripWorld.Cell(c.x(),c.y()-1,c.z()))==0) continue;
            float angle=w.timeOfDay*.4f+spray;
            spawn(0,c.x()+.5f,c.y()+.55f,c.z()+.5f,.48f,8,.09f)
                .velocity.set(2*(float)Math.cos(angle),2,2*(float)Math.sin(angle));
            if (++spray==4) break;
        }
        if(weather && w.landscape!=null && w.landscape.rivers!=null) {
            for(int dx=-7;dx<=7 && spray<4;dx++) for(int dz=-7;dz<=7 && spray<4;dz++) {
                int x=TripWorld.floor(w.x)+dx,z=TripWorld.floor(w.z)+dz;
                var r=w.landscape.rivers.at(x,z);
                if(r==null || !w.water(x,r.level(),z) || !WaterArt.landing(w,new TripWorld.Cell(x,r.level(),z))) continue;
                spawn(0,x+.5f,r.level()+.94f,z+.5f,.44f,8,.08f).velocity.set(r.dx(),1.6f,r.dz());
                spray++;
            }
        }
        // Visit a slice of the local volume each time, independent of the number of edits.
        for (int i=0;i<110;i++) {
            scan=(scan+137)%1210;
            int x=TripWorld.floor(w.x)+scan%11-5, z=TripWorld.floor(w.z)+scan/11%11-5;
            int y=TripWorld.floor(w.y)+scan/121-2;
            int k=w.tile(new TripWorld.Cell(x,y,z));
            if (k==TripWorld.TORCH) {
                spawn(k,x+.5f,y+.92f,z+.5f,.64f,.2f,.085f).velocity.set(.09f,.73f,-.08f);
            } else if (weather && k==TripWorld.LEAVES && w.tile(new TripWorld.Cell(x,y-1,z))==0) {
                spawn(k,x+.5f,y-.05f,z+.5f,2.2f,.26f,.16f).velocity.set(.27f,-.57f,.08f);
                return;
            }
        }
    }

    void draw(ModelBatch batch,Camera camera,TripWorld w) {
        float dt=Math.min(.08f,Gdx.graphics.getDeltaTime());
        timer-=dt;
        if (timer<=0) { timer=.1f; ambient(w); }
        for (var p:particles) {
            if (p.life<=0) continue;
            p.life=Math.max(0,p.life-dt);
            p.velocity.y-=dt*p.gravity;
            p.pos.mulAdd(p.velocity,dt);
            float s=p.size*Math.min(1,p.life*6);
            var item=shape(p.kind);
            item.transform.setToTranslation(p.pos).rotate(Vector3.Y,
                (float)Math.toDegrees(Math.atan2(-camera.direction.x,-camera.direction.z)))
                .rotate(Vector3.Z,p.life*175).scale(s,s,s);
            batch.render(item);
        }
    }

    int count() {
        int count=0;
        for (var p:particles) if (p.life>0) count++;
        return count;
    }

    void dispose() {
        for (var item:shapes) if (item!=null) item.model.dispose();
        sheet.dispose();
    }
}
