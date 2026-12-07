import com.badlogic.gdx.utils.JsonReader;
import java.io.DataOutputStream;
import java.nio.file.*;

public final class WorkbenchCheck {
    static void act(TripWorld w, String action, TripWorld.Cell cell) { w.act(w.lastIntent+1,action,cell); }
    static void craft(TripWorld w, TripWorld.Cell bench, TripWorld.Recipe recipe) {
        w.craft(w.lastIntent+1,bench,recipe);
    }
    static TripWorld.Cell surface(TripWorld w,int x,int z) { return new TripWorld.Cell(x,w.height(x,z),z); }
    static void ints(DataOutputStream out, int... values) throws java.io.IOException {
        for (int n : values) out.writeInt(n);
    }

    public static void main(String[] args) throws Exception {
        var fixture = new JsonReader().parse(Files.readString(Path.of(args[0])));
        var w = new TripWorld(fixture,41027,2);
        var bench = new TripWorld.Cell(4,7,0);
        var build = TripWorld.Recipe.CHISEL;
        var repair = TripWorld.Recipe.REPAIR;
        for (int i=0;i<4;i++) act(w,"mine",surface(w,i,0));
        act(w,"craftBench",null);
        w.selected = TripWorld.BENCH;
        act(w,"place",bench);
        TripReplay.check(w.tile(bench)==TripWorld.BENCH && w.bag.count(TripWorld.SOIL)==0,"Bench construction");
        act(w,"mine",w.flintCell); act(w,"upgrade",null);
        act(w,"mine",surface(w,102,0));
        craft(w,bench,build);
        TripReplay.check(build.blockedReason(w).contains("1 more shale") && w.bag.count(TripWorld.SHALE)==1 && w.chiselUses==-1,"Short craft spent shale");
        act(w,"mine",surface(w,103,0));
        craft(w,surface(w,103,0),build);
        TripReplay.check(w.chiselUses==-1,"Crafted away from workbench");
        craft(w,bench,build);
        w.craft(w.lastIntent,bench,build);
        act(w,"switchTool",null);
        act(w,"mine",surface(w,104,2));
        TripReplay.check(w.chiselUses==4 && w.bag.count(TripWorld.VEINSTONE)==0,"Wrong tool harvested vein");
        act(w,"switchTool",null);
        for (int i=104;i<=107;i++) {
            var c = surface(w,i,2);
            act(w,"mine",c); w.act(w.lastIntent,"mine",c); act(w,"mine",c);
        }
        TripReplay.check(w.chiselUses==0 && w.bag.count(TripWorld.VEINSTONE)==4,"Harvest wear or replay");
        w.selected = TripWorld.VEINSTONE;
        var target = surface(w,104,2);
        act(w,"place",target); act(w,"mine",target);
        TripReplay.check(w.tile(target)==TripWorld.VEINSTONE && w.chiselUses==0,"Depleted tool harvested");
        Path save = Path.of(args[1]);
        w.save(save,()->{});
        var restored = new TripWorld(fixture,41027,2);
        restored.load(save);
        TripReplay.check(restored.chiselUses==0 && restored.chiselEquipped && restored.tile(bench)==TripWorld.BENCH
            && restored.bag.count(TripWorld.VEINSTONE)==3,"Tool restart");
        craft(restored,bench,repair);
        TripReplay.check(restored.chiselUses==0,"Free repair");
        act(restored,"switchTool",null); act(restored,"mine",surface(restored,103,1));
        craft(restored,bench,repair);
        act(restored,"mine",target);
        TripReplay.check(restored.chiselUses==3 && restored.bag.count(TripWorld.VEINSTONE)==4,"Repaired tool harvest");

        var marker=TripWorld.Recipe.catalog.stream().filter(r -> r.output==TripWorld.TRAIL_MARKER).findFirst().orElseThrow();
        int[] shifted={0,0,0,0,TripWorld.RIDGEGLASS,0,0,TripWorld.MASONRY,0};
        TripReplay.check(marker.matches(shifted,3),"Shifted marker pattern");
        shifted[4]=0;
        TripReplay.check(!marker.matches(shifted,3),"Marker without a cap");
        restored.bag.add(TripWorld.MASONRY,2);
        craft(restored,bench,marker);
        TripReplay.check(restored.bag.count(TripWorld.MASONRY)==2 && restored.bag.count(TripWorld.TRAIL_MARKER)==0,
            "Missing glass consumed masonry");
        restored.bag.add(TripWorld.RIDGEGLASS,2);
        craft(restored,null,marker);
        craft(restored,bench,marker);
        restored.craft(restored.lastIntent,bench,marker);
        TripReplay.check(restored.bag.count(TripWorld.MASONRY)==1 && restored.bag.count(TripWorld.RIDGEGLASS)==1
            && restored.bag.count(TripWorld.TRAIL_MARKER)==1,"Hand crafting or replay duplicated the marker");

        // B3 stored seven counts per location, including boxes and piles.
        try (var out = new DataOutputStream(Files.newOutputStream(save))) {
            out.writeInt(4); out.writeInt(w.seed); out.writeInt(2);
            out.writeDouble(w.x); out.writeDouble(w.y); out.writeDouble(w.z);
            ints(out,0,0,1,7); // Ore, masonry, milestone, last intent.
            ints(out,1,bench.x(),bench.y(),bench.z(),TripWorld.BOX);
            ints(out,3,0,0,0); // Health, grace, grazer phase, flint.
            out.writeBoolean(true);
            ints(out,1,5,2,TripWorld.BOX,1); // Glass, soil, shale, selection, carried boxes.
            ints(out,1,bench.x(),bench.y(),bench.z());
            ints(out,2,0,0,0,0,0,0); // Two stored soil.
            ints(out,1,5,7,0);
            ints(out,0,0,0,3,0,0,0); // Three loose shale.
        }
        restored.load(save);
        TripReplay.check(restored.chiselUses==-1 && !restored.chiselEquipped && restored.pick
            && restored.boxes.get(bench)[TripWorld.SOIL]==2
            && restored.piles.get(new TripWorld.Cell(5,7,0))[TripWorld.SHALE]==3,"B3 storage migration");
        System.out.println("B4 bench, recipe shortages, tool selection, wear, repair, save and B3 migration passed.");
    }
}
