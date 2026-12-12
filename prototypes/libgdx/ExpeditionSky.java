import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Vector3;
import java.util.Random;

/** Draw the distant sky before opaque geometry, then wash the scene before the HUD. */
final class ExpeditionSky {
    private final Texture pixel;
    private final Vector3 point=new Vector3();
    private final Vector3[] stars=new Vector3[340];
    private final Color top=new Color(), horizon=new Color(), band=new Color();
    private static final Color NIGHT=new Color(0x111634ff), DAY=new Color(0x478ed1ff),
        DAWN=new Color(0x86558aff), NIGHT_EDGE=new Color(0x536497ff),
        DAY_EDGE=new Color(0xc6ecf4ff), DAWN_EDGE=new Color(0xff995aff);
    private float darkness, warmth;

    ExpeditionSky() {
        var dot=new Pixmap(1,1,Pixmap.Format.RGBA8888);
        dot.setColor(Color.WHITE);
        dot.fill();
        pixel=new Texture(dot);
        dot.dispose();
        var random=new Random(41027);
        for (int i=0;i<stars.length;i++) {
            double angle=random.nextDouble()*2*Math.PI;
            double y=random.nextDouble(), radius=Math.sqrt(1-y*y);
            stars[i]=new Vector3((float)(Math.cos(angle)*radius),(float)y,(float)(Math.sin(angle)*radius));
        }
    }

    private boolean project(Camera camera) {
        if (point.dot(camera.direction)<.15f) return false;
        camera.project(point.scl(80).add(camera.position));
        return point.x>=-100 && point.x<=camera.viewportWidth+100
            && point.y>=-100 && point.y<=camera.viewportHeight+100;
    }

    void draw(SpriteBatch batch, Camera camera, int time) {
        double angle=(time/(double)TripWorld.DAY-.25)*2*Math.PI;
        float altitude=(float)Math.sin(angle);
        darkness=Math.clamp(.5f-altitude*1.8f,0,1);
        warmth=1-Math.min(1,Math.abs(altitude)*3);
        top.set(DAY).lerp(NIGHT,darkness).lerp(DAWN,warmth);
        horizon.set(DAY_EDGE).lerp(NIGHT_EDGE,darkness).lerp(DAWN_EDGE,warmth);
        int w=Gdx.graphics.getWidth(), h=Gdx.graphics.getHeight();
        batch.begin();
        for (int i=0;i<48;i++) {
            float elevation=camera.direction.y+camera.up.y*1.4f*(i/48f-.5f);
            batch.setColor(band.set(horizon).lerp(top,Math.clamp(elevation*1.25f,0,1)));
            batch.draw(pixel,0,i*h/48,w,(i+1)*h/48-i*h/48);
        }
        if (darkness>.5f) {
            for (int i=0;i<stars.length;i++) {
                point.set(stars[i]);
                if (!project(camera)) continue;
                batch.setColor(.88f,.95f,1,(darkness-.5f)*(1+i%4*.3f));
                int size=i%5==0 ? 3 : 2;
                batch.draw(pixel,point.x,point.y,size,size);
            }
        }
        for (int sign=1;sign>=-1;sign-=2) {
            point.set((float)Math.cos(angle),altitude*.96f,altitude*.28f).scl(sign);
            if (point.y<-.1f || !project(camera)) continue;
            float unit=Math.max(2,Math.round(h/125f));
            float x=Math.round(point.x)-4*unit, y=Math.round(point.y)-4*unit;
            boolean sun=sign==1;
            batch.setColor(1,sun ? .82f : .94f,sun ? .46f : 1,.12f);
            for (int border=1;border<=4;border++)
                batch.draw(pixel,x-border*unit,y-border*unit,(8+2*border)*unit,(8+2*border)*unit);
            batch.setColor(1,1,sun ? .72f : 1,1);
            batch.draw(pixel,x,y,8*unit,8*unit);
            if (!sun) {
                batch.setColor(.64f,.79f,.96f,1);
                batch.draw(pixel,x+unit,y+4*unit,2*unit,2*unit);
                batch.draw(pixel,x+4*unit,y+unit,3*unit,unit);
                batch.draw(pixel,x+5*unit,y+2*unit,unit,unit);
            }
        }
        batch.setColor(Color.WHITE);
        batch.end();
    }

    void shade(SpriteBatch batch) {
        if (warmth==0 && darkness==0) return;
        batch.begin();
        batch.setColor(1,.42f,.16f,.16f*warmth);
        batch.draw(pixel,0,0,Gdx.graphics.getWidth(),Gdx.graphics.getHeight());
        batch.setColor(.035f,.065f,.18f,.56f*darkness);
        batch.draw(pixel,0,0,Gdx.graphics.getWidth(),Gdx.graphics.getHeight());
        batch.setColor(Color.WHITE);
        batch.end();
    }

    void dispose() { pixel.dispose(); }
}
