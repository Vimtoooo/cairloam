import com.badlogic.gdx.utils.JsonReader;
import java.nio.file.*;
import java.util.*;

public class StageCCheck {
    static TripWorld world(int version) {
        return new TripWorld(new JsonReader().parse(StageCCheck.class.getResourceAsStream("/m1-trip.json")),41027,version);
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
    static void water() throws Exception {
        var w=world();
        int z=-32;
        while (w.water(15,6,z)) z++;
        z+=3;
        for (int i=0;i<=18;i++) {
            int x=15+i;
            for (int dz=-1;dz<=1;dz++) {
                w.setTile(new TripWorld.Cell(x,5,z+dz),TripWorld.STONE);
                w.setTile(new TripWorld.Cell(x,6,z+dz),dz==0 && i<18?0:TripWorld.STONE);
            }
        }
        for (int k=z;k>=z-6;k--) {
            w.setTile(new TripWorld.Cell(14,6,k),TripWorld.STONE);
            w.setTile(new TripWorld.Cell(16,6,k-1),TripWorld.STONE);
            w.setTile(new TripWorld.Cell(15,6,k),0);
            w.setTile(new TripWorld.Cell(15,5,k),TripWorld.STONE);
        }
        for (int y=5;y>=-9;y--) w.setTile(new TripWorld.Cell(23,y,z),0);
        for (int i=0;i<6;i++) w.advanceClock();
        check(!w.water(23,6,z),"no instant fill");
        for (int i=0;i<200;i++) w.advanceClock();
        check(w.water(23,-9,z) && !w.water(32,6,z),"fall and range");
        var dam=new TripWorld.Cell(15,6,z);
        w.setTile(dam,TripWorld.STONE);
        w=reopen(w);
        check(w.water(23,-9,z),"persist transient water");
        for (int i=0;i<400;i++) w.advanceClock();
        check(!w.water(23,-9,z),"drain");
        w.setTile(dam,0);
        for (int i=0;i<200;i++) w.advanceClock();
        check(w.water(23,-9,z),"reopen across boundary");
    }

    public static void main(String[] args) throws Exception {
        water();
        System.out.println("Stage C passed");
    }
}
