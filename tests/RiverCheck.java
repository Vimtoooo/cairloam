import java.util.*;
public class RiverCheck {
    static void check(boolean ok,String msg) { if(!ok) throw new AssertionError(msg); }
    static void fishing() throws Exception {
        var w=SkiffCheck.launch();
        w.bag.add(TripWorld.ROD,1); w.equip(TripWorld.ROD);
        var f=w.fishing;
        check(Skiff.use(w,0,-.69) && !Skiff.use(w,0,-.69) && f.floatAt==null,"early reel");
        check(f.use(w,0,-.69),"cast");
        check(StageCCheck.reopen(w).fishing.floatAt==null,"saved line");
        w.meadow.ticks=f.bite;
        check(f.dipping(w) && f.use(w,0,-.69) && w.bag.count(TripWorld.FISH)==1,"bite");
        w.bag.take(TripWorld.FISH,1,0);
        w.bag.add(TripWorld.SOIL,FieldBag.SIZE*FieldBag.LIMIT);
        check(f.use(w,0,-.69),"recast");
        w.meadow.ticks=f.bite;
        check(!f.use(w,0,-.69) && f.floatAt==null && w.bag.count(TripWorld.FISH)==0,"full");
        w=SkiffCheck.launch();
        check(Skiff.use(w,0,-.69),"board");
        w.bag.add(TripWorld.ROD,1); w.equip(TripWorld.ROD);
        check(w.fishing.use(w,0,-.69),"boat cast");
        for(int i=0;i<6;i++) w.playerStep(1,0,0,false,false,false);
        w.fishing.tick(w);
        check(w.fishing.floatAt==null && !w.fishing.use(w,0,-.69),"moving skiff");
    }
    static void salvage() throws Exception {
        check(StageCCheck.world(23).barges.isEmpty(),"legacy wreck");
        for(int seed:new int[]{41027,7}) {
            var w=VarietyCheck.start(seed,0);
            var b=w.barges.get(0);
            var c=b.chest();
            System.out.println("Seed "+seed+" salvage "+c+" sites "+w.barges.size());
            w.x=c.x()+.5; w.y=c.y()+1; w.z=c.z()+.5;
            check(w.water(c.x(),c.y(),c.z()) && Barge.target(w,0,-1.55)==b,"visible underwater chest");
            check(Skiff.use(w,0,-1.55) && !Skiff.use(w,0,-1.55),"single claim");
            var restored=StageCCheck.reopen(w);
            check(restored.barges.get(0).empty(restored) && restored.bag.count(TripWorld.BELL)==1,"loot persisted");
        }
    }
    static void claims() throws Exception {
        var w=StageCCheck.world();
        var b=StageCCheck.world();
        var c=w.barges.get(0).chest();
        for(var p:List.of(w,b)) { p.x=c.x()+.5; p.y=c.y()+1; p.z=c.z()+.5; }
        var dir=java.nio.file.Files.createTempDirectory("barge-");
        var file=dir.resolve("game.shared");
        try(var save=new SharedSave(file,n->{})) { save.commit(new TripWorld[]{w,b},new int[2],List.of()); }
        var entry=new WorldLibrary.Entry(file,"Salvage",41027,true,0);
        for(int pass=0;pass<2;pass++) try(var host=new MenuHost(entry,0)) {
            var a=new SharedDesktop(host.port(),1);
            var d=new SharedDesktop(host.port(),2);
            try {
                d.prepare(); a.prepare();
                if(pass==0) {
                    SkiffCheck.claim(a,0,-1.55);
                    SkiffCheck.claim(d,0,-1.55);
                }
                check(a.world.bag.count(TripWorld.BELL)+d.world.bag.count(TripWorld.BELL)==1 &&
                    d.world.meadow.salvaged==1,"two salvage claims or restart");
            } finally { a.closeSocket(); d.closeSocket(); }
        }
        java.nio.file.Files.deleteIfExists(file);
        java.nio.file.Files.deleteIfExists(dir.resolve("game.shared.lock"));
        java.nio.file.Files.delete(dir);
    }
    public static void main(String[] args) throws Exception {
        fishing(); salvage(); claims();
        System.out.println("River expedition checks passed");
    }
}
