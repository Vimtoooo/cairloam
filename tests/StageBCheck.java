import com.badlogic.gdx.utils.JsonReader;
import java.nio.file.*;
import java.util.*;

public class StageBCheck {
    static TripWorld world(int version) {
        return new TripWorld(new JsonReader().parse(StageBCheck.class.getResourceAsStream("/m1-trip.json")),41027,version);
    }
    static TripWorld world() { return world(TripWorld.CURRENT); }
    static void check(boolean ok,String reason) { if (!ok) throw new AssertionError(reason); }
    static TripWorld reopen(TripWorld w) throws Exception {
        var path=Files.createTempFile("meadow-", ".save");
        try {
            w.save(path,()->{});
            var restored=world(w.version);
            restored.load(path);
            return restored;
        } finally { Files.deleteIfExists(path); }
    }
    public static void main(String[] args) throws Exception {
        for (int k=1;k<TripWorld.BLOCK_NAMES.length;k++) {
            check(PlayerPack.storedX(k)+36<=622 && PlayerPack.storedY(k)>84,"Storage slot bounds");
        }
        check(reopen(world(9)).meadow.patches.isEmpty(),"Old world changed");
        var w=world();
        for (int kind:new int[]{TripWorld.BERRIES,TripWorld.MUSHROOM}) {
            var c=w.meadow.patches.entrySet().stream().filter(e->e.getValue().kind()==kind).findFirst().orElseThrow().getKey();
            var full=world();
            full.bag.add(TripWorld.SOIL,999);
            check(!full.meadow.gather(full,c) && full.meadow.patches.get(c).ready()==0,"Full pack");
            check(w.meadow.gather(w,c) && !w.meadow.gather(w,c),"Duplicate harvest");
            w.selectSlot(w.bag.first(kind));
            check(!w.place(new TripWorld.Cell(0,8,0),kind) && !w.eat(),"Place or waste food");
            w.food=5;
            check(w.eat() && w.food==6,"Eat");
            var saved=reopen(w);
            check(!saved.meadow.gather(saved,c),"Cooldown lost");
            for (int i=0;i<7200;i++) saved.advanceClock();
            check(saved.meadow.gather(saved,c),"Regrowth");
        }
        System.out.println("Stage B checks passed");
    }
}
