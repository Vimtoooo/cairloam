import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

/** Continuous contact with one block. The host owns shared completion. */
final class Dig {
    TripWorld.Cell cell;
    int material;
    float progress;
    String hint="";

    boolean blocked(TripWorld world,TripWorld.Cell target) {
        hint=target==null ? "" : world.miningHint(world.tile(target));
        if (hint.isEmpty()) return false;
        cell=null;
        progress=0;
        return true;
    }
    private long start, last;
    private Texture dot;

    void cancel() { cell=null; progress=0; hint=""; }

    float hold(TripWorld.Cell hit,int kind,long now) {
        if (hit==null || kind==0) { cancel(); return 0; }
        if (!hit.equals(cell) || kind!=material || now-last>300_000_000L) {
            cell=hit;
            material=kind;
            start=now;
        }
        last=now;
        int millis=switch(kind) {
            case TripWorld.SOIL,TripWorld.LEAVES -> 300;
            case TripWorld.STONE,TripWorld.SHALE,TripWorld.COBALT -> 800;
            default -> 500;
        };
        return progress=Math.max(.001f,Math.min(1,(now-start)/(millis*1_000_000f)));
    }

    // Branch from the crosshair, where the targeting ray meets the visible face.
    void draw(SpriteBatch batch,int width,int height) {
        if (progress<=0) return;
        if (dot==null) {
            var pixels=new Pixmap(1,1,Pixmap.Format.RGBA8888);
            pixels.setColor(Color.WHITE);
            pixels.fill();
            dot=new Texture(pixels);
            pixels.dispose();
        }
        batch.setColor(.12f,.08f,.05f,.92f);
        for (int arm=0;arm<5;arm++) {
            double a=arm*1.257+.4;
            for (int i=2;i<3+progress*21;i++) {
                double bend=Math.sin(i*.78+arm)*1.7;
                int dx=(int)(i*Math.cos(a)-bend*Math.sin(a));
                int dy=(int)(i*Math.sin(a)+bend*Math.cos(a));
                batch.draw(dot,width/2+dx,height/2+dy,2,2);
            }
        }
        batch.setColor(Color.WHITE);
    }

    void dispose() { if (dot!=null) dot.dispose(); }
}
