import com.badlogic.gdx.graphics.g3d.ModelBatch;

/** Continuous contact with one block. The host owns shared completion. */
final class Dig {
    TripWorld.Cell cell;
    int material;
    private int tool,slot;
    float progress;
    String hint="";

    boolean blocked(TripWorld world,TripWorld.Cell target) { return blocked(world,target,"T"); }
    boolean blocked(TripWorld world,TripWorld.Cell target,String toolKey) {
        hint=target==null ? "" : world.miningHint(world.tile(target),toolKey);
        if (hint.isEmpty()) return false;
        face=null; cell=null;
        progress=0;
        return true;
    }
    private long start, last;
    private BlockCracks cracks;
    TripWorld.RayHit face;

    void cancel() { face=null; cell=null; progress=0; hint=""; }

    // Losing the block ends contact. PlayActions owns the button until release or interruption.
    boolean target(TripWorld world,TripWorld.RayHit ray,String toolKey) {
        if (ray==null) { cancel(); return false; }
        if (blocked(world,ray.cell(),toolKey)) return false;
        face=ray;
        return true;
    }

    float hold(TripWorld world,TripWorld.Cell hit,int kind,long now) {
        if (hit==null || kind==0) { cancel(); return 0; }
        int equipped=world.equippedTool();
        if (!hit.equals(cell) || kind!=material || tool!=equipped || slot!=world.hand || now-last>300_000_000L) {
            cell=hit;
            material=kind;
            tool=equipped;
            slot=world.hand;
            start=now;
        }
        last=now;
        int millis=world.miningMillis(world.version>=TripWorld.KARST?world.miningMaterial(hit,kind):kind);
        return progress=Math.max(.001f,Math.min(1,(now-start)/(millis*1_000_000f)));
    }

    void draw(ModelBatch batch) {
        if (progress<=0 || face==null || !face.cell().equals(cell)) return;
        if (cracks==null) cracks=new BlockCracks();
        cracks.draw(batch,face,progress);
    }

    void dispose() { if (cracks!=null) cracks.dispose(); }
}
