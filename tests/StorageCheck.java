import com.badlogic.gdx.utils.JsonReader;
import java.nio.file.*;
import java.io.RandomAccessFile;

public class StorageCheck {
    static void act(TripWorld w, String action, TripWorld.Cell c) { w.act(w.lastIntent+1,action,c); }

    public static void main(String[] args) throws Exception {
        var fixture = new JsonReader().parse(Files.readString(Path.of(args[0])));
        Path save = Path.of(args[1]);
        var w = new TripWorld(fixture,41027,2);
        var box = new TripWorld.Cell(-15,7,0);
        w.selected = TripWorld.SOIL;
        w.stacks[w.selected] = 7;
        SurvivalCheck.legacySave(save,w);
        try (var old = new RandomAccessFile(save.toFile(),"rw")) {
            old.writeInt(3); old.seek(old.length());
            old.writeInt(3); old.writeInt(0); old.writeInt(0);
            old.writeInt(0); old.writeBoolean(false); old.writeInt(0);
            old.writeInt(7); old.writeInt(0); old.writeInt(TripWorld.SOIL);
        }
        w.load(save);
        TripReplay.check(w.stacks[w.selected]==7 && w.boxes.isEmpty() && w.piles.isEmpty(),"B2 migration failed");
        w.stacks[TripWorld.MASONRY] = 1;
        act(w,"craftBox",null); act(w,"craftBox",null);
        w.selected = TripWorld.BOX;
        act(w,"place",box);
        w.selected = TripWorld.SOIL;
        act(w,"depositHalf",box);
        w.act(w.lastIntent,"depositHalf",box);
        act(w,"dropStack",null);
        w.save(save, () -> {});
        var restored = new TripWorld(fixture,41027,2);
        restored.load(save);
        TripReplay.check(restored.boxes.get(box)[TripWorld.SOIL]==4 && restored.stacks[TripWorld.SOIL]==0,
            "Odd split or container restart failed");
        act(restored,"collect",null);
        TripReplay.check(restored.stacks[TripWorld.SOIL]==3,"Dropped stack did not survive restart");
        act(restored,"withdrawHalf",box);
        TripReplay.check(restored.stacks[TripWorld.SOIL]==5 && restored.boxes.get(box)[TripWorld.SOIL]==2,"Half withdrawal failed");
        act(restored,"mine",box); restored.act(restored.lastIntent,"mine",box); act(restored,"mine",box);
        act(restored,"collect",null);
        TripReplay.check(restored.piles.get(box)[TripWorld.SOIL]==2 && restored.stacks[TripWorld.BOX]==1,
            "Box or contents duplicated or collected at a distance");
        restored.x = box.x()+.5;
        act(restored,"collect",null); act(restored,"collect",null);
        TripReplay.check(restored.stacks[TripWorld.SOIL]==7 && restored.piles.isEmpty() && restored.boxes.isEmpty(),
            "Storage round trip failed conservation");
        System.out.println("B3 migration, split, restart, box break and pickup passed.");
    }
}
