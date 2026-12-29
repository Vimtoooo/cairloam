import java.util.*;

public class DeepCheck extends VarietyCheck {
    static void descent(int seed) {
        var w=start(seed,0);
        check(w.minY==-64 && StageCCheck.world(24).minY==-16,"versioned floor");
        int routes=0,walkable=0;
        for(int x=-512;x<512;x+=128) for(int z=-512;z<512;z+=128) {
            var r=w.caves.region(x,z);
            if(r.path.isEmpty()) continue;
            routes++;
            var first=r.path.get(0);
            if(routes==1) System.out.println("Seed "+seed+" cave entrance "+first+" chamber "+r.basins.get(r.basins.size()-1));
            int narrow=100,wide=0;
            boolean clear=true;
            var prev=first;
            for(var c:r.path) {
                check(Math.abs(c.y()-prev.y())<=1 && Math.abs(c.z()-prev.z())<=1,"ramp grade");
                check(r.open(c.x(),c.y(),c.z()) && r.open(c.x(),c.y()+2,c.z()),"clearance");
                int width=1;
                for(int s:new int[]{-1,1}) for(int j=1;j<=16 && r.open(c.x(),c.y(),c.z()+j*s);j++) width++;
                narrow=Math.min(narrow,width); wide=Math.max(wide,width);
                if(w.tile(Runoff.shift(c,0,-1,0))==0 || w.blocked(c.x()+.5,c.y(),c.z()+.5)) clear=false;
                prev=c;
            }
            if(clear) walkable++;
            check(narrow<=4 && wide>=12 && prev.y()<=-59,"varying cross-section");
            for(var mask:r.cuts) if(mask!=null) check(mask.nextSetBit(0)>=3*256,"cut protection");
        }
        check(walkable>=32,"obstructed ramps "+walkable);
        check(routes>=32,"scarce entrances "+routes);
        for(int x=-512;x<512;x+=7) for(int z=-512;z<512;z+=7) {
            check(w.tile(new TripWorld.Cell(x,-64,z))==TripWorld.FOUNDATION,"foundation");
            for(int y=-63;y<=-62;y++) check(w.tile(new TripWorld.Cell(x,y,z))==TripWorld.STONE,"buffer");
        }
    }
    public static void main(String[] args) throws Exception {
        descent(41027);
        descent(7);
    }
}
