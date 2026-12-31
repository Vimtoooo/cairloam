import java.nio.file.*;
import java.util.*;

public class RegionalCheck extends BiomeCheck {
    static TripWorld start(int seed,int seat) {
        var w=world(seed,TripWorld.CURRENT);
        w.startExpedition(seat);
        return w;
    }
    static TripWorld.Recipe recipe(int output,int ingredient) {
        return TripWorld.Recipe.shared.stream().filter(r->r.output==output && r.cost[ingredient]>0).findFirst().orElseThrow();
    }
    static TripWorld.Cell swamp(TripWorld w,boolean wood) {
        for(int x=-300;x<=300;x++) for(int z=-300;z<=300;z++) {
            var col=w.landscape.at(x,z);
            if(!col.region().equals("Swamp")) continue;
            var c=new TripWorld.Cell(x,col.height()+(wood?1:0),z);
            if(wood?w.tile(c)==TripWorld.WOOD:w.plantAt(c)==TripWorld.RUSH && w.tile(c)==TripWorld.SOIL) return c;
        }
        throw new AssertionError("no swamp harvest");
    }
    static void harvest(int seed) throws Exception {
        var w=start(seed,0);
        var log=seed==7?new TripWorld.Cell(-32,14,310):new TripWorld.Cell(-22,13,-186);
        var flower=seed==7?new TripWorld.Cell(198,14,284):new TripWorld.Cell(-92,11,-182);
        var rose=recipe(TripWorld.ROSE_PANEL,TripWorld.PINE);
        var old=world(seed,27);
        old.mine(log);
        if(seed!=7) log=new TripWorld.Cell(-33,15,-193);
        check(old.bag.count(TripWorld.WOOD)==1 && !rose.supportedMaterials(old),"older harvest");
        w.bag.copyFrom(new FieldBag());
        w.bag.add(TripWorld.SOIL,FieldBag.SIZE*FieldBag.LIMIT-1);
        w.mine(flower);
        check(w.tile(flower)==TripWorld.SOIL && w.bag.count(TripWorld.SOIL)==FieldBag.SIZE*FieldBag.LIMIT-1,"partial harvest");
        w.bag.copyFrom(new FieldBag());
        w.mine(w.flintCell);
        check(w.applyRecipe(null,TripWorld.Recipe.PICK),"starter pick");
        w.mine(flower);
        check(w.place(flower,TripWorld.SOIL),"replace flower soil");
        w.mine(flower);
        check(w.bag.count(TripWorld.BLOSSOM)==1,"duplicate plant");
        w.mine(log);
        w.mine(Pieces.above(log));
        w.mine(swamp(w,false));
        var willow=swamp(w,true);
        System.out.println(seed+" willow "+willow);
        w.mine(willow); w.mine(Pieces.above(willow));
        for(int kind:new int[]{TripWorld.PINE,TripWorld.WILLOW})
            check(w.applyRecipe(null,recipe(TripWorld.PLANKS,kind)),"ordinary planks "+kind);
        check(w.bag.count(TripWorld.PLANKS)==4,"planks");
        check(w.applyRecipe(null,rose) && w.applyRecipe(null,recipe(TripWorld.RUSH_PANEL,TripWorld.WILLOW)),"panels");
        var wall=new TripWorld.Cell(-1,7,0);
        check(w.place(wall,TripWorld.ROSE_PANEL) && w.place(Pieces.above(wall),TripWorld.RUSH_PANEL),"build");
        var dir=Files.createTempDirectory("panel-");
        var file=dir.resolve("home.solo");
        w.save(file,()->{});
        w=world(seed,TripWorld.soloGenerator(file));
        w.load(file);
        w.mine(Pieces.above(wall)); w.mine(wall);
        check(w.bag.count(TripWorld.ROSE_PANEL)==2 && w.bag.count(TripWorld.RUSH_PANEL)==2,"panel recovery");
        Files.delete(file); Files.delete(dir);
    }
    static void contest() throws Exception {
        var w=start(7,0);
        var peer=start(7,1);
        var log=new TripWorld.Cell(-32,15,310);
        w.x=-32.5; peer.x=-30.5;
        w.z=peer.z=310.5; w.y=peer.y=14;
        var dir=Files.createTempDirectory("pine-");
        var file=dir.resolve("pine.shared");
        try(var save=new SharedSave(file,n->{})) {
            save.commit(new TripWorld[]{w,peer},new int[2],List.of());
        }
        var entry=new WorldLibrary.Entry(file,"Pine",7,true,0);
        for(int pass=0;pass<2;pass++) try(var host=new MenuHost(entry,0)) {
            var a=new SharedDesktop(host.port(),1);
            var b=new SharedDesktop(host.port(),2);
            try {
                if(pass==0) { a.prepare(); b.prepare(); }
                else { b.prepare(); a.prepare(); }
                if(pass==0) for(int i=0;i<60 && a.world.tile(log)!=0;i++) {
                    for(var seat:List.of(a,b)) {
                        var p=seat.world;
                        double dx=log.x()+.5-p.x,dz=log.z()+.5-p.z;
                        seat.yaw=Math.atan2(dz,dx);
                        seat.pitch=Math.atan2(log.y()+.5-p.y-1.6,Math.hypot(dx,dz));
                        seat.exchange(0,SharedDesktop.Interaction.MINE);
                    }
                    Thread.sleep(30);
                }
                a.exchange(0,SharedDesktop.Interaction.LOOK);
                b.exchange(0,SharedDesktop.Interaction.LOOK);
                check(a.world.tile(log)==0 && b.world.tile(log)==0,"intact pine");
                check(a.world.bag.count(TripWorld.PINE)+b.world.bag.count(TripWorld.PINE)==1,"duplicate log");
            } finally { a.closeSocket(); b.closeSocket(); }
        }
        Files.delete(file); Files.deleteIfExists(dir.resolve("pine.shared.lock")); Files.delete(dir);
    }
    public static void main(String[] args) throws Exception {
        harvest(7); harvest(41027); contest();
    }
}
