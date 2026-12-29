import java.util.*;
import java.nio.file.*;

public class WaterCheck {
    static void check(boolean ok,String why) { if(!ok) throw new AssertionError(why); }
    static TripWorld.Cell c(int x,int y,int z) { return new TripWorld.Cell(x,y,z); }
    static void ticks(TripWorld w,int n) { for(int i=0;i<n;i++) w.advanceClock(); }
    static void trough(TripWorld w,int y,int z) {
        for(int x=14;x<=46;x++) {
            w.setTile(c(x,y-1,z),TripWorld.STONE);
            w.setTile(c(x,y,z),x==14?TripWorld.STONE:0);
            for(int s:new int[]{-1,1}) w.setTile(c(x,y,z+s),TripWorld.STONE);
        }
    }
    static void bucket() throws Exception {
        var w=StageCCheck.world();
        var bench=c(12,42,0);
        w.setTile(bench,TripWorld.BENCH);
        check(!w.runoff.dirty.contains(bench),"dry edit must not invalidate water mesh");
        var recipe=TripWorld.Recipe.shared.stream().filter(r->r.output==TripWorld.BUCKET && r!=TripWorld.Recipe.EARLY_BUCKET).findFirst().orElseThrow();
        w.bag.add(TripWorld.CU_BAR,3);
        check(w.applyRecipe(bench,recipe),"craft copper bucket");
        w.selectSlot(0);
        w.x=16.5; w.z=-31.5; w.y=7;
        check(Bucket.use(w,0,-1.56) && !w.water(16,6,-32),"scoop lake");
        ticks(w,12);
        check(w.water(16,6,-32),"lake refills");
        w.x=15.5; w.z=.5; w.y=42;
        trough(w,42,0);
        check(!Bucket.use(w,0,1.56) && w.bag.kind[0]==TripWorld.WATER_BUCKET,"miss keeps water");
        check(Bucket.use(w,0,-1.56),"pour high");
        ticks(w,80);
        for(int i=0;i<=8;i++)
            check(Math.abs(w.depth(c(15+i,42,0))-(9-i)*.1)<1e-6,"depth "+i);
        check(!w.water(24,42,0) && w.immersed(15.5,42.89,.5) && !w.immersed(15.5,42.91,.5),"surface");
        check(Meadow.irrigated(w,c(16,42,1)),"irrigation above six");
        check(!Bucket.valid(w,c(16,42,0)),"running water");
        w.setTile(c(21,41,0),0);
        trough(w,40,0);
        ticks(w,150);
        check(w.water(29,40,0) && !w.water(30,40,0) && !Bucket.valid(w,c(21,41,0)),"drop reset");
        w=StageCCheck.reopen(w);
        check(w.runoff.placed.contains(c(15,42,0)) && w.water(29,40,0),"reload");
        check(Bucket.use(w,0,-1.56),"recover source");
        ticks(w,90);
        check(!w.water(29,40,0),"drain");
        for(int i:new int[]{15,17}) w.runoff.placed.add(c(i,42,0));
        w.runoff.rebuild=true;
        ticks(w,20);
        check(w.runoff.placed.contains(c(16,42,0)),"renewable");
        w.setTile(c(16,42,0),TripWorld.STONE);
        w.setTile(c(16,42,0),0);
        w.setTile(c(16,41,0),0);
        ticks(w,40);
        check(!w.runoff.placed.contains(c(16,42,0)),"no unsupported renewal");
    }
    static void network(int seed) throws Exception {
        var w=new TripWorld(new com.badlogic.gdx.utils.JsonReader().parse(WaterCheck.class.getResourceAsStream("/m1-trip.json")),seed,TripWorld.CURRENT);
        var map=w.landscape.rivers;
        check(map.springs.size()>=2,"springs");
        var r=map.springs.get(0);
        int drops=0,steps=0;
        while(!r.lake() && steps++<400) {
            var n=map.at(r.x()+r.dx(),r.z()+r.dz());
            check(n!=null && n.level()<=r.level(),"connected downstream "+r);
            if(n.level()<r.level()) drops++;
            check(w.water(r.x(),r.level(),r.z()),"channel at "+r);
            r=n;
        }
        check(r.lake() && drops>0,"reach lake");
        var source=map.springs.get(0);
        var still=w.runoff.current(w,c(r.x(),r.level(),r.z()));
        check(still.equals(Runoff.STILL),"calm lake");
        var bend=map.channel.values().stream().filter(a->a.dx()<0 && a.dz()!=0 && a.radius()==2).findFirst().orElseThrow();
        w.x=bend.x()+.5; w.y=bend.level(); w.z=bend.z()+.5;
        w.playerStep(0,0,0,false,false,false);
        check(w.x<bend.x()+.5 && Math.signum(w.z-bend.z()-.5)==bend.dz(),"drift follows bend");
        var dam=map.at(source.x()+source.dx()*55, map.channel.values().stream()
            .filter(a->a.x()==source.x()+source.dx()*55 && a.radius()==2 && Math.abs(a.z()-source.z())<120)
            .findFirst().orElseThrow().z());
        int x=dam.x(), z=dam.z();
        for(int dz=-6;dz<=6;dz++) for(int y=dam.level()-5;y<=dam.level()+2;y++)
            if(w.tile(c(x,y,z+dz))==0) w.setTile(c(x,y,z+dz),TripWorld.STONE);
        ticks(w,6);
        if(seed==41027) sharedDam(w);
        ticks(w,144);
        check(!w.runoff.dry.isEmpty(),"dry downstream "+seed);
        check(!w.runoff.wet.isEmpty(),"backwater "+seed);
        int dry=w.runoff.dry.size();
        w=StageCCheck.reopen(w);
        check(w.runoff.dry.size()==dry,"saved dam");
        for(int dz=-6;dz<=6;dz++) for(int y=dam.level()-5;y<=dam.level()+2;y++)
            if(w.edits.containsKey(c(x,y,z+dz))) w.setTile(c(x,y,z+dz),0);
        ticks(w,150);
        check(w.runoff.dry.isEmpty(),"supply returns");
        System.out.println("Seed "+seed+" reached lake in "+steps+" with "+drops+" drops, drained "+dry+" cells");
    }
    static void sharedDam(TripWorld w) throws Exception {
        var dir=Files.createTempDirectory("dam-restart-");
        var file=dir.resolve("game.shared");
        var edits=new ArrayList<SharedEdit>();
        for(var e:w.edits.entrySet()) edits.add(new SharedEdit(e.getKey(),e.getValue()));
        var other=StageCCheck.world();
        try(var save=new SharedSave(file,n->{})) {
            save.commit(new TripWorld[]{w,other},new int[2],edits);
        }
        var entry=new WorldLibrary.Entry(file,"Diversion",41027,true,0);
        var cut=w.runoff.disconnected.stream().filter(c->!w.runoff.pooled.contains(c)).findFirst().orElseThrow();
        var spring=w.landscape.rivers.springs.get(0);
        try(var host=new MenuHost(entry,0)) {
            var a=new SharedDesktop(host.port(),1);
            var b=new SharedDesktop(host.port(),2);
            try {
                b.prepare(); a.prepare();
                long deadline=System.nanoTime()+5_000_000_000L;
                for(var seat:List.of(a,b)) {
                    while(seat.world.water(cut.x(),cut.y(),cut.z()) && System.nanoTime()<deadline) {
                        Thread.sleep(50);
                        seat.exchange(0,SharedDesktop.Interaction.LOOK);
                    }
                    check(!seat.world.water(cut.x(),cut.y(),cut.z()),"shared downstream drainage");
                    check(seat.world.water(spring.x(),spring.level(),spring.z()),"shared spring retained");
                    check(seat.world.runoff.disconnected.equals(w.runoff.disconnected),"same disconnected reach");
                }
            } finally { a.closeSocket(); b.closeSocket(); }
        }
        Files.deleteIfExists(file);
        Files.deleteIfExists(dir.resolve("game.shared.lock"));
        Files.delete(dir);
    }
    static void canal() {
        var w=StageCCheck.world(21);
        int z=20;
        while(!w.water(15,6,z)) z++;
        while(w.water(15,6,z)) z--;
        for(int i=0;i<=30;i++) {
            w.setTile(c(15,5,z-i),TripWorld.STONE);
            w.setTile(c(15,6,z-i),0);
            for(int d:new int[]{-1,1}) w.setTile(c(15+d,6,z-i),TripWorld.STONE);
        }
        w.setTile(c(15,6,z-31),TripWorld.STONE);
        ticks(w,220);
        check(w.water(15,6,z-30) && w.runoff.active.get(c(15,6,z-30)).river(),"30 block canal");
        check(Bucket.valid(w,c(15,6,z-20))==false,"no item equipped");
        w.bag.add(TripWorld.BUCKET,1); w.selectSlot(0);
        check(Bucket.valid(w,c(15,6,z-20)),"deep canal scoop");
        w.setTile(c(15,6,z),TripWorld.STONE);
        ticks(w,150);
        check(!w.water(15,6,z-30),"closed intake");
        w.setTile(c(15,6,z),0); ticks(w,210);
        check(w.water(15,6,z-30),"reopened intake");
    }
    static void oldWorld() throws Exception {
        var w=StageCCheck.world(9);
        var bench=c(15,7,0);
        w.setTile(bench,TripWorld.BENCH);
        w.bag.add(TripWorld.COPPER,3);
        check(w.applyRecipe(bench,TripWorld.Recipe.EARLY_BUCKET),"pre-furnace recipe");
        w.x=16.5; w.y=7; w.z=-31.5; w.selectSlot(0);
        check(Bucket.use(w,0,-1.56),"old lake scoop");
        w=StageCCheck.reopen(w);
        check(w.bag.count(TripWorld.WATER_BUCKET)==1 && !w.water(16,6,-32),"old lake restart");
        ticks(w,15);
        check(w.water(16,6,-32),"old lake refill");
    }
    static void shared() throws Exception {
        var dir=Files.createTempDirectory("bucket-restart-");
        var path=dir.resolve("game.shared");
        var a=StageCCheck.world(); var b=StageCCheck.world();
        var pool=c(10,7,0);
        a.runoff.placed.add(pool);
        for(var w:List.of(a,b)) {
            w.x=w==a?8.5:12.5; w.z=.5; w.y=7;
            w.bag.add(TripWorld.BUCKET,1); w.selectSlot(0);
        }
        try(var save=new SharedSave(path,n->{})) {
            save.commit(new TripWorld[]{a,b},new int[2],List.of());
        }
        var entry=new WorldLibrary.Entry(path,"Scoop",41027,true,0);
        for(int pass=0;pass<2;pass++) try(var host=new MenuHost(entry,0)) {
            var one=new SharedDesktop(host.port(),1); var two=new SharedDesktop(host.port(),2);
            try {
                if(pass==0) {
                    one.prepare(); two.prepare();
                    for(var seat:List.of(one,two)) {
                        seat.yaw=seat==one?0:Math.PI;
                        seat.pitch=-.36;
                        check(pool.equals(Bucket.target(seat.world,seat.yaw,seat.pitch)),"same target");
                        seat.fieldAction=new SharedMining.Move(Bucket.targetKey(seat.world,seat.yaw,seat.pitch),
                                seat.world.bag.token(0),0,false,SharedMining.BUCKET);
                    }
                    one.exchange(0,SharedDesktop.Interaction.LOOK);
                    two.exchange(0,SharedDesktop.Interaction.LOOK);
                } else { two.prepare(); one.prepare(); }
                check(one.world.bag.count(TripWorld.WATER_BUCKET)==1 && two.world.bag.count(TripWorld.BUCKET)==1,
                    "one scoop after restart "+pass);
                for(var seat:List.of(one,two)) check(!seat.world.runoff.placed.contains(pool),"source removed");
            } finally { one.closeSocket(); two.closeSocket(); }
        }
        Files.deleteIfExists(path);
        Files.deleteIfExists(dir.resolve("game.shared.lock"));
        Files.delete(dir);
    }
    static void migration(Path file) throws Exception {
        var w=StageCCheck.world(21);
        w.load(file);
        check(w.edits.size()==129 && w.water(27,6,-19),"old terrain and transient flow");
        var edits=Map.copyOf(w.edits);
        ticks(w,150);
        check(w.water(19,6,-19) && !w.water(20,6,-19) && !w.water(27,6,-19),"shorter reach");
        w.runoff.placed.add(c(19,6,-19)); w.runoff.rebuild=true;
        ticks(w,120);
        w=StageCCheck.reopen(w);
        check(w.version==21 && w.edits.equals(edits) && w.water(27,6,-19),"restored reach and preserved terrain");
        System.out.println("Generator 21 channel upgrade passed");
    }
    static void naturalOutlet() throws Exception {
        var w=StageCCheck.world();
        var source=c(378,6,-408); var lip=c(378,6,-407);
        var peer=StageCCheck.world();
        peer.x=378.5; peer.z=-407.5;
        check(w.source(source) && !w.water(378,6,-407),"unmodified pond");
        for(int i=0;i<120;i++) w.advanceClock(null,peer);
        check(w.water(378,6,-407) && w.water(378,5,-407),"untouched natural spill");
        check(w.runoff.current(w,lip).fall() && WaterArt.tile(w,lip,0)==PixelAtlas.Tile.CASCADE,"cascade face");
        check(w.runoff.current(w,c(15,6,-32)).equals(Runoff.STILL),"still lake");
        w=StageCCheck.reopen(w);
        ticks(w,60);
        check(w.water(378,5,-407),"remote outlet after reload");
        w.setTile(lip,TripWorld.STONE); ticks(w,60);
        check(!w.water(378,6,-407),"closed outlet");
        w.setTile(lip,0); ticks(w,60);
        check(w.water(378,6,-407) && w.water(378,5,-407),"reopened original air");
    }
    static void visual() {
        for(var tile:List.of(PixelAtlas.Tile.POOL,PixelAtlas.Tile.DEEP,PixelAtlas.Tile.CASCADE,
                PixelAtlas.Tile.FAST_W,PixelAtlas.Tile.EAST,PixelAtlas.Tile.FOAM)) {
            int changes=0;
            for(int x=0;x<16;x++) for(int y=0;y<16;y++)
                if(WaterArt.pixel(tile,x,y,0)!=WaterArt.pixel(tile,x,y,7)) changes++;
            check(changes>0,"animated "+tile);
        }
        for(int x=0;x<16;x++) for(int y=0;y<16;y++) {
            check(WaterArt.pixel(PixelAtlas.Tile.EAST,x,y,0)==WaterArt.pixel(PixelAtlas.Tile.EAST,(x+1)%16,y,2),"east");
            check(WaterArt.pixel(PixelAtlas.Tile.FAST_W,x,y,0)==WaterArt.pixel(PixelAtlas.Tile.FAST_W,(x+14)%16,y,1),"west");
        }
    }
    public static void main(String[] args) throws Exception {
        if(args.length>0) migration(Path.of(args[0]));
        naturalOutlet(); visual(); oldWorld(); bucket(); shared(); canal(); network(41027); network(7);
        System.out.println("Water checks passed");
    }
}
