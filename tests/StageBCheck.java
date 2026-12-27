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
    static void hunt() throws Exception {
        var w=world();
        var h=w.meadow.hares[0];
        h.x=3; h.y=7; h.z=0;
        w.x=.5; w.y=7; w.z=.5;
        double pitch=Math.atan2(-1.23,3);
        check(w.meadow.target(w,0,pitch)==h,"Visible hare");
        w.setTile(new TripWorld.Cell(2,7,0),TripWorld.STONE);
        w.setTile(new TripWorld.Cell(2,8,0),TripWorld.STONE);
        check(w.meadow.target(w,0,pitch)==null,"Hare behind wall");
        w.bag.add(TripWorld.SOIL,FieldBag.SIZE*FieldBag.LIMIT);
        check(!h.claim(w) && h.dropped,"Full pack lost meat");
        w=reopen(w);
        h=w.meadow.hares[0];
        w.bag.take(TripWorld.SOIL,32,0);
        check(h.dropped && h.claim(w) && !h.claim(w) && w.bag.count(TripWorld.RAW_MEAT)==1,"Duplicate meat");
        w=reopen(w);
        check(!w.meadow.hares[0].alive(),"Early respawn");
        for (int i=0;i<10800;i++) w.advanceClock();
        check(w.meadow.hares[0].alive(),"Recovery");
    }

    static void sharedHunt() throws Exception {
        var dir=Files.createTempDirectory("hare-session-");
        var path=dir.resolve("game.shared");
        var a=world(); var b=world();
        a.x=-.5; b.x=1.5; a.z=b.z=-1.0; a.y=b.y=7;
        var h=a.meadow.hares[0];
        h.x=0; h.y=7; h.z=2;
        a.bag.add(TripWorld.SPEAR,1); a.equip(TripWorld.SPEAR);
        a.meadow.combat.wounds.put(0,new Combat.Health(1,0));
        var ripe=new TripWorld.Cell(0,6,0);
        a.meadow.patches.put(ripe,new Meadow.Patch(TripWorld.GRAIN,0));
        var planted=new TripWorld.Cell(2,6,0);
        b.bag.add(TripWorld.SEED,1);
        try (var save=new SharedSave(path,n->{})) {
            save.commit(new TripWorld[]{a,b},new int[2],List.of());
        }
        var entry=new WorldLibrary.Entry(path,"Grove",41027,true,0);
        for (int pass=0;pass<2;pass++) {
            try (var host=new MenuHost(entry,0)) {
                var first=new SharedDesktop(host.port(),1);
                var second=new SharedDesktop(host.port(),2);
                try {
                    if (pass==0) { first.prepare(); second.prepare(); }
                    else { second.prepare(); first.prepare(); }
                    if (pass==0) {
                        for (var seat:List.of(first,second)) {
                            seat.exchange(0,SharedDesktop.Interaction.LOOK);
                            var target=seat.world.meadow.hares[0];
                            double dx=target.px()-seat.world.x,dz=target.pz()-seat.world.z;
                            seat.yaw=Math.atan2(dz,dx);
                            seat.pitch=Math.atan2(target.y+.37+target.hop()-seat.world.y-1.6,Math.hypot(dx,dz));
                            check(seat.world.meadow.targetId(seat.world,seat.yaw,seat.pitch)==0,"Shared aim");
                        }
                        for (var seat:List.of(first,second)) seat.exchange(0,SharedDesktop.Interaction.ATTACK);
                        // Both clients still see ripe grain. B has seed selected and must not replant it.
                        for (var seat:List.of(first,second)) {
                            seat.yaw=Math.atan2(1.5,.5-seat.world.x);
                            seat.pitch=Math.atan2(-1.61,Math.hypot(1.5,.5-seat.world.x));
                            seat.exchange(0,SharedDesktop.Interaction.PLACE);
                        }
                        check(second.world.bag.count(TripWorld.SEED)==1 && !second.world.meadow.patches.containsKey(ripe),
                            "Stale harvest replanted");
                        second.yaw=Math.atan2(1.5,1);
                        second.exchange(0,SharedDesktop.Interaction.PLACE);
                        first.exchange(0,SharedDesktop.Interaction.LOOK);
                    }
                    check(first.world.bag.count(TripWorld.GRAIN)==1 && second.world.bag.count(TripWorld.GRAIN)==0
                        && second.world.bag.count(TripWorld.SEED)==0 && first.world.meadow.patches.containsKey(planted)
                        && second.world.meadow.patches.containsKey(planted),"Shared crops or restart");
                    check(first.world.meadow.combat.loot.values().stream().mapToInt(s->s[TripWorld.RAW_MEAT]).sum()==1
                        && !second.world.meadow.hares[0].alive(),"Shared duplicate or restart");
                } finally { first.closeSocket(); second.closeSocket(); }
            }
        }
        Files.deleteIfExists(path);
        Files.deleteIfExists(dir.resolve("game.shared.lock"));
        Files.delete(dir);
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
        w.bag.add(TripWorld.SOIL,FieldBag.SIZE*FieldBag.LIMIT);
        check(!w.applyRecipe(fire,soup) && w.bag.count(TripWorld.GRAIN)==2,"Output full");
        w.bag.take(TripWorld.SOIL,32,0);
        check(w.applyRecipe(fire,soup) && w.bag.count(TripWorld.MUSHROOM)==1,"Cook");
        w.selectSlot(w.bag.first(TripWorld.STEW)); w.food=1;
        check(w.eat() && w.food==5,"Stew");
        w.bag.take(TripWorld.SOIL,64,0);
        w.bag.add(TripWorld.RAW_MEAT,2);
        w.selectSlot(w.bag.first(TripWorld.RAW_MEAT));
        w.food=1;
        check(w.eat() && w.food==2,"Raw meat");
        check(!w.applyRecipe(null,TripWorld.Recipe.GRILL) && w.applyRecipe(fire,TripWorld.Recipe.GRILL),"Grill");
        w.selectSlot(w.bag.first(TripWorld.ROAST));
        check(w.eat() && w.food==5 && w.bag.count(TripWorld.RAW_MEAT)==0,"Roast meat");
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
        w.bag.add(TripWorld.SOIL,FieldBag.SIZE*FieldBag.LIMIT);
        check(!w.meadow.gather(w,c) && w.meadow.patches.containsKey(c),"Full pack lost crop");
        w.bag.copyFrom(bag);
        check(w.meadow.gather(w,c) && !w.meadow.patches.containsKey(c) &&
            w.bag.count(TripWorld.GRAIN)==1 && w.bag.count(TripWorld.SEED)==1,"Ripe yield");
    }

    public static void main(String[] args) throws Exception {
        for (int k=0;k<27;k++) {
            check(PlayerPack.storedX(k)+36<=370 && PlayerPack.storedY(k)>190,"Storage slot bounds");
        }
        check(reopen(world(9)).meadow.patches.isEmpty(),"Old world changed");
        var w=world();
        for (int kind:new int[]{TripWorld.BERRIES,TripWorld.MUSHROOM}) {
            var c=w.meadow.patches.entrySet().stream().filter(e->e.getValue().kind()==kind).findFirst().orElseThrow().getKey();
            var first=world();
            var second=world();
            int[] stock=new int[TripWorld.BLOCK_NAMES.length];
            stock[1]=7;
            var chest=new TripWorld.Chest(stock);
            var move=new SharedMining.Page(0,chest.id,new SharedMining.Move(36,263,0,false));
            move.apply(first,chest); move.apply(second,chest);
            check(first.bag.amount==7 && second.bag.amount==0 && stock[1]==0,"Contested stack");
            var split=new SharedMining.Move(9,0,263,false,SharedMining.DISTRIBUTE,java.util.Map.of(9,0,36,0,37,0));
            var packet=new java.io.ByteArrayOutputStream();
            split.write(new java.io.DataOutputStream(packet));
            var request=SharedMining.Move.read(new java.io.DataInputStream(new java.io.ByteArrayInputStream(packet.toByteArray())));
            var drag=new SharedMining.Page(0,chest.id,request);
            chest.put(1,257);
            drag.apply(first,chest);
            check(first.bag.amount==7 && first.bag.token(9)==0 && stock[1]==1,"Stale drag mutated pack");
            chest.put(1,0);
            drag.apply(first,chest);
            drag.apply(first,chest);
            check(first.bag.amount==1 && first.bag.token(9)==258 && stock[1]==4,"Drag across pack and chest");
            var grid=new SharedMining.Move(64,0,257,true,SharedMining.DISTRIBUTE,java.util.Map.of(64,0));
            grid.apply(first);
            check(first.bag.cells[0]==257 && first.bag.amount==0,"Drag to crafting grid");
            stock[1]=7;
            move.apply(second,new TripWorld.Chest(stock));
            check(second.bag.amount==0 && stock[1]==7,"Replacement chest");
            var full=world();
            full.bag.add(TripWorld.SOIL,FieldBag.SIZE*FieldBag.LIMIT);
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
        hunt();
        sharedHunt();
        System.out.println("Stage B checks passed");
    }
}
