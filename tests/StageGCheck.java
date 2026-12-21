import com.badlogic.gdx.utils.JsonReader;
import java.nio.file.Files;

final class StageGCheck {
    static void check(boolean ok,String what) { if (!ok) throw new AssertionError(what); }
    static TripWorld world(int version) {
        try (var f=StageGCheck.class.getResourceAsStream("/m1-trip.json")) {
            return new TripWorld(new JsonReader().parse(f),41027,version);
        } catch (Exception e) { throw new AssertionError(e); }
    }
    static void mainChecks() throws Exception {
        var w=world(TripWorld.CURRENT);
        var old=world(TripWorld.SITES);
        check(w.meadow.patches.values().stream().anyMatch(p->p.kind()==TripWorld.SQUASH_SEED),"Wild seeds");
        check(old.meadow.patches.values().stream().noneMatch(p->p.kind()==TripWorld.SQUASH_SEED),"Legacy terrain");
        var c=new TripWorld.Cell(15,5,0);
        for (int i=0;i<=2;i++) {
            w.setTile(StageE.offset(c,i,0,0),i==2?0:TripWorld.SOIL);
            w.setTile(StageE.offset(c,i,1,0),0);
        }
        w.bag.copyFrom(new FieldBag());
        w.bag.add(TripWorld.SQUASH_SEED,1);
        w.selectSlot(0);
        check(w.meadow.gather(w,c),"Plant");
        check(w.bag.count(TripWorld.SQUASH_SEED)==0 && !w.meadow.gather(w,c),"Early harvest");
        long initial=w.meadow.patches.get(c).ready();
        var water=StageE.offset(c,2,0,0);
        w.runoff.wet.add(water);
        check(Meadow.irrigated(w,c),"Wet across section");
        w.meadow.tick(w,w,null);
        check(w.meadow.patches.get(c).ready()==initial-3,"Wet growth");
        w.setTile(StageE.offset(c,1,0,0),TripWorld.STONE);
        check(!Meadow.irrigated(w,c),"Blocked irrigation");
        w.meadow.tick(w,w,null);
        check(w.meadow.patches.get(c).ready()==initial-5,"Dry growth");
        w.setTile(StageE.offset(c,1,0,0),TripWorld.SOIL);
        w.runoff.wet.remove(water);
        w.meadow.patches.put(c,new Meadow.Patch(TripWorld.SQUASH,2));
        var file=Files.createTempFile("cairloam-stage-g",".save");
        try {
            w.save(file,()->{});
            var copy=world(TripWorld.CURRENT); copy.load(file);
            check(copy.meadow.patches.get(c).ready()==2,"Resume growth");
            copy.meadow.tick(copy,copy,null);
            check(copy.meadow.patches.get(c).ready()==0,"World clock growth");
            copy.bag.copyFrom(new FieldBag());
            copy.bag.add(TripWorld.STONE,FieldBag.SIZE*FieldBag.LIMIT);
            check(!copy.meadow.gather(copy,c) && copy.meadow.patches.containsKey(c),"Full pack");
            copy.bag.copyFrom(new FieldBag());
            check(copy.meadow.gather(copy,c) && !copy.meadow.gather(copy,c)
                && copy.bag.count(TripWorld.SQUASH)==2 && copy.bag.count(TripWorld.SQUASH_SEED)==1,"Single yield");
        } finally { Files.deleteIfExists(file); }
    }
    public static void main(String[] args) throws Exception {
        mainChecks();
        System.out.println("Stage G crop, irrigation, persistence and cooking checks passed.");
    }
}
