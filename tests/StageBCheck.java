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
    static void roam() throws Exception {
        var w=world();
        var h=w.meadow.hares[0];
        h.x=3; h.y=7; h.z=0;
        w.x=2.5; w.y=7; w.z=.5;
        w.advanceClock();
        check(h.fleeing && h.px()>3.5,"Flee");
        var restored=reopen(w).meadow.hares[0];
        check(restored.px()==h.px() && restored.pz()==h.pz(),"Hare restart");
        w.setTile(new TripWorld.Cell(4,7,0),TripWorld.STONE);
        w.advanceClock();
        check(h.steps==0 && h.x==3,"Barrier");
        for (int i=0;i<600;i++) {
            w.advanceClock();
            for (var animal:w.meadow.hares)
                check(ReedHare.dry(w,animal.x,animal.y,animal.z),"Unsafe roam");
        }
    }

    static void cooking() throws Exception {
        var w=world();
        var fire=new TripWorld.Cell(2,7,0);
        w.bag.add(TripWorld.WOOD,2); w.bag.add(TripWorld.STONE,2);
        check(w.applyRecipe(null,TripWorld.Recipe.FIRE) && w.place(fire,TripWorld.CAMPFIRE),"Campfire");
        w=reopen(w);
        w.bag.add(TripWorld.GRAIN,2); w.bag.add(TripWorld.MUSHROOM,2);
        var soup=TripWorld.Recipe.SOUP;
        check(!w.applyRecipe(null,soup),"Missing fire");
        w.bag.add(TripWorld.SOIL,999);
        check(!w.applyRecipe(fire,soup) && w.bag.count(TripWorld.GRAIN)==2,"Output full");
        w.bag.take(TripWorld.SOIL,32,0);
        check(w.applyRecipe(fire,soup) && w.bag.count(TripWorld.MUSHROOM)==1,"Cook");
        w.selectSlot(w.bag.first(TripWorld.STEW)); w.food=1;
        check(w.eat() && w.food==5,"Stew");
        w.setTile(fire,0);
        check(!w.applyRecipe(fire,soup),"Stale fire");
    }

    static void crops() throws Exception {
        var w=world();
        var seed=w.meadow.patches.entrySet().stream().filter(e->e.getValue().kind()==TripWorld.SEED).findFirst().orElseThrow().getKey();
        check(w.meadow.gather(w,seed),"Wild seed");
        var c=new TripWorld.Cell(2,6,0);
        w.selectSlot(w.bag.first(TripWorld.SEED));
        check(w.meadow.gather(w,c) && !w.meadow.gather(w,c),"Plant once");
        check(w.meadow.stage(w.meadow.patches.get(c))==-1,"Sprout");
        for (int i=0;i<Meadow.GROW/2;i++) w.advanceClock();
        w=reopen(w);
        check(w.meadow.stage(w.meadow.patches.get(c))==-2,"Mid-growth");
        for (int i=0;i<Meadow.GROW/2;i++) w.advanceClock();
        var bag=new FieldBag();
        bag.copyFrom(w.bag);
        w.bag.add(TripWorld.SOIL,999);
        check(!w.meadow.gather(w,c) && w.meadow.patches.containsKey(c),"Full pack lost crop");
        w.bag.copyFrom(bag);
        check(w.meadow.gather(w,c) && !w.meadow.patches.containsKey(c) &&
            w.bag.count(TripWorld.GRAIN)==1 && w.bag.count(TripWorld.SEED)==1,"Ripe yield");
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
        crops();
        cooking();
        roam();
        System.out.println("Stage B checks passed");
    }
}
