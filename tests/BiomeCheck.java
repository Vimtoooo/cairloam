import com.badlogic.gdx.utils.JsonReader;
import java.nio.file.*;
import java.util.*;

public class BiomeCheck {
    static void check(boolean ok,String reason) { if(!ok) throw new AssertionError(reason); }
    static TripWorld world(int seed,int version) {
        return new TripWorld(new JsonReader().parse(BiomeCheck.class.getResourceAsStream("/m1-trip.json")),seed,version);
    }
    static long fingerprint(TripWorld w) {
        long hash=1;
        for(int x=-504;x<=504;x+=12) for(int z=-504;z<=504;z+=12) {
            var c=w.landscape.at(x,z);
            hash=31*hash+c.hashCode();
            for(int y=1;y<=11;y++) hash=31*hash+w.landscape.tree(x,c.height()+y,z);
        }
        return hash;
    }
    static void legacy(int seed,Path file) throws Exception {
        var edit=new TripWorld.Cell(-1,7,0);
        if(Files.notExists(file)) {
            var old=world(seed,26);
            old.startExpedition(0);
            check(old.tile(edit)==0,"occupied");
            old.setTile(edit,TripWorld.STONE);
            old.save(file,()->{});
        }
        var w=world(seed,TripWorld.soloGenerator(file));
        w.load(file);
        var r=w.caves.region(-12,70);
        System.out.println(seed+" "+fingerprint(w)+" "+r.path.getFirst()+" "+w.x+" "+w.z);
        check(fingerprint(w)==(seed==7?-4569627080643938681L:5709830172438650780L),"changed legacy terrain");
        check(r.path.getFirst().equals(seed==7?new TripWorld.Cell(-12,12,70):new TripWorld.Cell(-117,12,32)),"moved entrance");
        check(w.version==26 && w.tile(edit)==TripWorld.STONE,"legacy edit");
        for(var c:r.path) check(StageE.clear(w,c),"blocked "+c);
    }
    static void legacyHost(int seed,Path dir) throws Exception {
        var file=dir.resolve("control.shared");
        var edit=new TripWorld.Cell(-1,7,0);
        var players=new TripWorld[]{world(seed,26),world(seed,26)};
        for(int i=0;i<2;i++) players[i].startExpedition(i);
        try(var save=new SharedSave(file,n->{})) {
            save.commit(players,new int[2],List.of(new SharedEdit(edit,TripWorld.STONE)));
        }
        var entry=new WorldLibrary.Entry(file,"Control",seed,true,0);
        try(var host=new MenuHost(entry,0)) {
            var b=new SharedDesktop(host.port(),2);
            var a=new SharedDesktop(host.port(),1);
            try {
                b.prepare(); a.prepare();
                for(var client:List.of(b,a)) {
                    client.exchange(0,SharedDesktop.Interaction.LOOK);
                    var w=client.world;
                    check(w.version==26 && w.tile(edit)==TripWorld.STONE,"legacy hosted edit");
                    check(fingerprint(w)==fingerprint(players[0]),"legacy hosted terrain");
                    for(var c:w.caves.region(-12,70).path) check(StageE.clear(w,c),"hosted cave "+c);
                }
            } finally { b.closeSocket(); a.closeSocket(); }
        }
        Files.delete(file);
        Files.deleteIfExists(dir.resolve("control.shared.lock"));
    }
    static void locate(TripWorld w) {
        var found=new TreeMap<String,TripWorld.Cell>();
        int[][] route=w.seed==7
            ? new int[][]{{90,8,196},{198,15,284},{-32,13,310},{84,34,254},{-198,5,-120}}
            : new int[][]{{-88,13,-166},{-52,15,-192},{-22,12,-186},{-30,45,186},{-128,3,-212}};
        for(var p:route) {
            int x=p[0],z=p[2];
            var c=w.landscape.at(x,z);
            check(c.height()==p[1],"route elevation");
            sample(w,found,x,z);
            int count=0;
            for(int dx=-14;dx<=14;dx+=2) for(int dz=-14;dz<=14;dz+=2)
                if(w.landscape.at(x+dx,z+dz).region().equals(c.region())) count++;
            check(count>=100,"isolated patch "+c);
        }
        System.out.println(w.seed+" "+found);
        check(found.size()==5,"missing biome");
    }
    static void sample(TripWorld w,Map<String,TripWorld.Cell> found,int x,int z) {
        var c=w.landscape.at(x,z);
        if(found.containsKey(c.region())) return;
        int h=c.height();
        var ground=new TripWorld.Cell(x,h,z);
        boolean match=switch(c.region()) {
            case "Snowy Mountains" -> h>=23 && w.tile(ground)==TripWorld.SHALE;
            case "Desert" -> w.tile(ground)==TripWorld.SAND;
            case "Swamp" -> w.water(x,h+1,z) && w.tile(ground)==TripWorld.CLAY;
            case "Pine Forest" -> w.tile(new TripWorld.Cell(x,h+8,z))==TripWorld.WOOD
                && w.tile(new TripWorld.Cell(x+1,h+6,z))==TripWorld.LEAVES;
            case "Flowering Meadow" -> w.tile(ground)==TripWorld.SOIL && w.landscape.flower(x,z)
                && w.tile(new TripWorld.Cell(x,h+1,z))==0;
            default -> false;
        };
        if(match) found.put(c.region(),ground);
    }
    static void compare(TripWorld solo,TripWorld w,int seat) {
        check(w.version==TripWorld.WILDERNESS && w.x==solo.x+seat && w.z==solo.z,"camp mismatch");
        check(StageE.clear(w,new TripWorld.Cell(TripWorld.floor(w.x),(int)w.y,TripWorld.floor(w.z))),"wet or blocked camp");
        check(fingerprint(solo)==fingerprint(w),"surface mismatch");
        for(int z=-500;z<=500;z+=50) for(int x=500;x>=-500;x--)
            check(solo.landscape.at(x,z).equals(w.landscape.at(x,z)),"boundary "+x+"/"+z);
    }
    static long fresh(int seed,Path dir) throws Exception {
        var solo=world(seed,TripWorld.CURRENT);
        solo.startExpedition(0);
        locate(solo);
        for(int trial=0;trial<2;trial++) {
            var repeat=world(seed,TripWorld.CURRENT);
            repeat.startExpedition(0);
            compare(solo,repeat,0);
            var snapshot=dir.resolve("repeat.solo");
            repeat.save(snapshot,()->{});
            var restored=world(seed,TripWorld.soloGenerator(snapshot));
            restored.load(snapshot);
            compare(solo,restored,0);
            Files.delete(snapshot);
            var file=dir.resolve(seed+"-"+trial+".shared");
            var entry=new WorldLibrary.Entry(file,"Forest",seed,true,0);
            for(int first:new int[]{1,2}) try(var host=new MenuHost(entry,0)) {
                var a=new SharedDesktop(host.port(),first);
                var b=new SharedDesktop(host.port(),3-first);
                try {
                    a.prepare(); b.prepare();
                    a.exchange(0,SharedDesktop.Interaction.LOOK);
                    b.exchange(0,SharedDesktop.Interaction.LOOK);
                    compare(solo,a.world,first-1);
                    compare(solo,b.world,2-first);
                } finally { a.closeSocket(); b.closeSocket(); }
            }
            Files.deleteIfExists(file);
            Files.deleteIfExists(dir.resolve(file.getFileName()+".lock"));
        }
        return fingerprint(solo);
    }
    public static void main(String[] args) throws Exception {
        var dir=Files.createTempDirectory("biomes-");
        for(int seed:new int[]{7,41027}) {
            var file=(args.length==0?dir:Path.of(args[0])).resolve(seed+".solo");
            if(args.length>0) check(Files.isRegularFile(file),"missing pre-change control");
            legacy(seed,file);
            legacyHost(seed,dir);
            if(args.length==0) Files.delete(file);
        }
        check(fresh(7,dir)!=fresh(41027,dir),"seed ignored");
        Files.delete(dir);
    }
}
