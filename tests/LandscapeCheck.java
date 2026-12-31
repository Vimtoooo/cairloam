import com.badlogic.gdx.utils.JsonReader;
import java.nio.file.*;
import java.util.Arrays;

/** Compare actual blocks across JVMs, visiting coordinates in opposite orders. */
public class LandscapeCheck {
    public static void main(String[] args) throws Exception {
        var fixture=new JsonReader().parse(Files.readString(Path.of(args[0])));
        boolean reverse=args[1].equals("reverse");
        long[] digest=new long[128*128];
        int[] seeds={0,1,-1,41027,41028,Integer.MIN_VALUE,Integer.MAX_VALUE};
        for (int version : new int[]{TripWorld.WILD,TripWorld.EXPANSION,TripWorld.WILDS,TripWorld.CURRENT}) for (int seed : seeds) {
            var w=new TripWorld(fixture,seed,version);
            var next=new TripWorld(fixture,seed+1,version);
            int terraces=0, hollows=0;
            int changed=0, caves=0, minerals=0, changedMinerals=0, changedCaves=0;
            for (int i=0;i<digest.length;i++) {
                int idx=reverse ? digest.length-1-i : i;
                int x=-512+idx%128*8+(idx/128)%8;
                int z=-512+idx/128*8+(idx%128)%8;
                var col=w.landscape.at(x,z);
                var other=next.landscape.at(x,z);
                if (col.region().equals("Sunstep Terraces")) terraces++;
                if (col.region().equals("Moss Hollow")) hollows++;
                if (col.height()!=other.height()) changed++;
                if (col.material()==TripWorld.AMBER || col.material()==TripWorld.FLINT) {
                    minerals++;
                    if (col.material()!=other.material()) changedMinerals++;
                }
                if (col.hollow()<col.ceiling() && col.ceiling()<=col.height()) {
                    caves++;
                    if (next.tile(new TripWorld.Cell(x,col.hollow(),z))!=0) changedCaves++;
                }
                long hash=col.grass();
                for (int y=w.minY;y<=w.maxY;y++) hash=hash*31+w.tile(new TripWorld.Cell(x,y,z));
                digest[idx]=hash;
                var surface=new TripWorld.Cell(x,col.height(),z);
                if (w.tile(surface)==0 && !(w.caves!=null && w.caves.open(x,surface.y(),z))) {
                    // Terraced foundations and cistern stairs cut at most five levels.
                    var site=w.outposts.at(w,x,z);
                    TripReplay.check(w.stage.terrain.getOrDefault(surface,-1)==0 ||
                        site!=null && site.blocks().getOrDefault(surface,-1)==0,"Missing natural surface");
                    int depth=1;
                    while (depth<=5 && w.tile(StageE.offset(surface,0,-depth,0))==0) depth++;
                    TripReplay.check(depth<=5,"Missing site floor");
                }
            }
            TripReplay.check(changed>digest.length*.75 && (version>=TripWorld.KARST?caves==0:caves>150) && minerals>50
                && (version>=TripWorld.KARST || changedCaves>100) && changedMinerals>40,"Insufficient natural variation for "+seed);
            for (int x=-20;x<108;x++)
                TripReplay.check(Math.abs(w.height(x,0)-w.height(x+1,0))<=1,"Blocked route");
            if (version>=TripWorld.REGIONS) {
                TripReplay.check(terraces>200 && hollows>200,"Missing districts");
                var grove=new TripWorld(fixture,seed,TripWorld.GROVES);
                for (int x=-20;x<=108;x++) for (int z=-2;z<=2;z++)
                    TripReplay.check(grove.landscape.at(x,z).equals(w.landscape.at(x,z)),"Changed teaching route");
                TripReplay.check(grove.regionLabel().isEmpty(),"Old region label");
            }
            var copy=new TripWorld(fixture,seed,version);
            w.mine(w.flintCell);
            TripReplay.check(copy.tile(copy.flintCell)==TripWorld.FLINT && w.tile(w.flintCell)==0,"Shared edits");
            System.out.println("Generator "+version+" "+seed+" "+Arrays.hashCode(digest)+" changed="+changed+" caves="+caves+" minerals="+minerals);
        }
    }
}
