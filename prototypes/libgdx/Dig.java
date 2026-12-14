import com.badlogic.gdx.graphics.g3d.ModelBatch;

/** Continuous contact with one block. The host owns shared completion. */
final class Dig {
    TripWorld.Cell cell;
    int material;
    float progress;
    String hint="";

    boolean blocked(TripWorld world,TripWorld.Cell target) {
        hint=target==null ? "" : world.miningHint(world.tile(target));
        if (hint.isEmpty()) return false;
        face=null; cell=null;
        progress=0;
        return true;
    }
    private long start, last;
    private BlockCracks cracks;
    TripWorld.RayHit face;

    void cancel() { face=null; cell=null; progress=0; hint=""; }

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

    void draw(ModelBatch batch) {
        if (progress<=0 || face==null || !face.cell().equals(cell)) return;
        if (cracks==null) cracks=new BlockCracks();
        cracks.draw(batch,face,progress);
    }

    void dispose() { if (cracks!=null) cracks.dispose(); }
}
