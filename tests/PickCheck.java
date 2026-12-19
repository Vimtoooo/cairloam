import com.badlogic.gdx.utils.JsonReader;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public class PickCheck {
    static TripWorld world() {
        return new TripWorld(new JsonReader().parse(PickCheck.class.getResourceAsStream("/m1-trip.json")),41027,TripWorld.WATERWAYS);
    }
    static void check(boolean ok,String message) { if (!ok) throw new AssertionError(message); }

    public static void main(String[] args) throws Exception {
        var w=world();
        var block=new TripWorld.Cell(0,7,1);
        var bench=new TripWorld.Cell(1,7,1);
        w.setTile(bench,TripWorld.BENCH);
        w.setTile(block,TripWorld.SHALE);
        w.bag.add(TripWorld.FLINT,1);
        check(w.applyRecipe(null,TripWorld.Recipe.PICK) && w.pickRemaining()==64,"Fresh pick");
        w.act(1,"mine",block);
        w.setTile(block,TripWorld.SHALE);
        w.act(1,"mine",block);
        check(w.pickRemaining()==63 && w.tile(block)==TripWorld.SHALE,"Replayed edit");
        var sharpen=TripWorld.Recipe.SHARPEN;
        check(TripWorld.Recipe.shared.contains(sharpen) && sharpen.matches(new int[]{0,0,0,0,4,4,0,0,0},3),"Bench pattern");
        check(!w.applyRecipe(bench,sharpen) && w.bag.count(TripWorld.SHALE)==1,"Shortage");
        w.pickWear=51;
        check(w.conditionWarning().isEmpty(),"Early warning");
        w.pickWear=52;
        check(!w.conditionWarning().isEmpty() && w.equipmentDetail().endsWith("12/64"),"Low warning");
        w.pickWear=63;
        w.mine(block);
        check(w.conditionWarning().contains("Dull") && w.dull() && w.miningMillis(TripWorld.SHALE)==1600 && w.miningMillis(TripWorld.SOIL)==300,"Dull speed");
        w.setTile(block,TripWorld.SHALE);
        w.mine(block);
        check(w.pickRemaining()==0 && w.bag.count(TripWorld.SHALE)==3,"Dull recovery");
        Path path=Files.createTempFile("pick-test-", ".save");
        try {
            w.save(path,()->{});
            var loaded=world();
            loaded.load(path);
            check(loaded.dull(),"Wear lost on load");
            var bytes=Files.readAllBytes(path);
            bytes[bytes.length-1]=65;
            Files.write(path,bytes);
            try { world().load(path); throw new AssertionError("Invalid wear accepted"); }
            catch (IOException expected) { check(expected.getMessage().contains("condition"),"Unexpected load failure"); }
            // Remove the two-byte recovery timer immediately before wear.
            bytes=Arrays.copyOf(bytes,bytes.length-2);
            bytes[3]=12;
            int hand=bytes.length-81;
            System.arraycopy(bytes,hand,bytes,hand-32,81);
            bytes=Arrays.copyOf(bytes,bytes.length-32);
            System.arraycopy(bytes,bytes.length-8,bytes,bytes.length-44,7);
            Files.write(path,Arrays.copyOf(bytes,bytes.length-37));
            loaded.load(path);
            check(loaded.pickRemaining()==64 && loaded.bag.count(TripWorld.SHALE)==3,"Format 12 recovery");
        } finally { Files.deleteIfExists(path); }
        check(!w.applyRecipe(null,sharpen) && w.applyRecipe(bench,sharpen),"Station gate");
        w.bag.add(TripWorld.SHALE,1);
        check(!w.applyRecipe(bench,sharpen) && w.pickRemaining()==64 && w.bag.count(TripWorld.SHALE)==2,"Sharp retry");
        w.pickWear=20;
        w.bag.add(TripWorld.COPPER,2);
        w.bag.add(TripWorld.STONE,1);
        check(w.applyRecipe(bench,TripWorld.Recipe.UPGRADE) && w.pickRemaining()==128,"Copper upgrade");
        check(w.equipmentDetail().equals("Copper pick 128/128") && w.conditionWarning().isEmpty(),"Clean upgrade");
        w.setTile(block,TripWorld.COBALT);
        w.bag.add(TripWorld.SOIL,FieldBag.SIZE*FieldBag.LIMIT);
        w.mine(block);
        check(w.pickRemaining()==128 && w.tile(block)==TripWorld.COBALT,"Full pack");
        System.out.println("Pick wear, sharpening, migration, invalid saves and rejected harvests passed.");
    }
}
