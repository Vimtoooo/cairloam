import com.badlogic.gdx.utils.JsonReader;
import java.nio.file.*;

public class PlayerMovementCheck {
    public static void main(String[] args) throws Exception {
        var fixture = new JsonReader().parse(Files.readString(Path.of(args[0])));
        var w = new TripWorld(fixture,41027,2);
        for (int mode=0; mode<3; mode++) {
            w.x = -10.5;
            for (int i=0; i<60; i++) w.playerStep(1,0,0,mode>0,mode==2,false);
            double expected = new double[]{5,7.5,1.8}[mode];
            TripReplay.check(Math.abs(w.x+10.5-expected)<1e-8, "Wrong movement speed");
        }
        w.x = 1.5; w.y = 8; w.z = .5;
        w.edits.put(new TripWorld.Cell(1,7,0),TripWorld.SOIL);
        for (int i=0; i<90; i++) w.playerStep(1,0,0,false,true,false);
        TripReplay.check(w.x>2 && w.x<2.31 && w.y==8,"Sneak left supported edge");
        for (int i=0; i<60; i++) w.playerStep(1,0,0,false,false,false);
        TripReplay.check(w.x>6 && w.y==7,"Walk failed to leave ledge");
        w.x = 4.5;
        w.edits.put(new TripWorld.Cell(5,8,0),TripWorld.SOIL);
        for (int i=0; i<24; i++) w.playerStep(1,0,0,false,false,false);
        TripReplay.check(w.x<5,"Standing player entered low tunnel");
        for (int i=0; i<27; i++) w.playerStep(1,0,0,false,true,false);
        TripReplay.check(w.x>5 && w.crouched,"Crouching player failed to enter tunnel");
        w.playerStep(0,0,0,false,false,false);
        TripReplay.check(w.crouched,"Stood inside low ceiling");
        Path save = Path.of(args[1]);
        w.save(save, () -> {});
        var restored = new TripWorld(fixture,41027,2);
        restored.load(save);
        TripReplay.check(restored.crouched && !restored.blocked(restored.x,restored.y,restored.z),"Unsafe tunnel restart");
        for (int i=0; i<80; i++) restored.playerStep(1,0,0,false,false,false);
        TripReplay.check(!restored.crouched && restored.x>7,"Failed to stand after leaving tunnel");
        System.out.println("B2 walking, sprint, crouch, edge guard and tunnel restart passed.");
    }
}
