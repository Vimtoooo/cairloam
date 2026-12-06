import com.badlogic.gdx.utils.JsonReader;
import java.io.*;
import java.nio.file.*;
import java.util.Arrays;

public final class FieldBagCheck {
    static void check(boolean test,String message) { TripReplay.check(test,message); }
    public static void main(String[] args) throws Exception {
        var fixture=new JsonReader().parse(Files.readString(Path.of(args[0])));
        var w=new TripWorld(fixture);
        int capacity=FieldBag.SIZE*FieldBag.LIMIT;
        check(w.bag.first(TripWorld.SOIL)==-1,"Pack should start empty");
        w.bag.add(TripWorld.SOIL,capacity-1);
        var c=w.resources.get(0);
        w.mine(c);
        check(w.tile(c)==TripWorld.AMBER && w.bag.count(TripWorld.AMBER)==0,"New type entered a full pack");
        var feet=new TripWorld.Cell(TripWorld.floor(w.x),TripWorld.floor(w.y),TripWorld.floor(w.z));
        int[] pile=new int[TripWorld.BLOCK_NAMES.length];
        pile[TripWorld.SOIL]=3; w.piles.put(feet,pile); w.collectAtFeet();
        check(w.bag.count(TripWorld.SOIL)==capacity && pile[TripWorld.SOIL]==2,"Partial pickup lost overflow");
        w.craft(1,null,TripWorld.Recipe.TABLE);
        check(w.bag.count(TripWorld.SOIL)==capacity,"No room for crafted output");
        w.bag.take(TripWorld.SOIL,32,4);
        w.mine(c);
        check(w.bag.kind[4]==TripWorld.AMBER && w.bag.quantity[4]==1 && w.tile(c)==0,"Vacated slot was not reused");
        w.bag.swap(4,12); w.selectSlot(4);
        var saved=Path.of(args[1]);
        w.save(saved,()->{});
        var restored=new TripWorld(fixture); restored.load(saved);
        check(restored.hand==4 && Arrays.equals(w.bag.kind,restored.bag.kind)
            && Arrays.equals(w.bag.quantity,restored.bag.quantity),"Slot order lost on restart");

        // A format-5 first-trip save could carry arbitrarily large material totals.
        try (var out=new DataOutputStream(Files.newOutputStream(saved))) {
            out.writeInt(5); out.writeInt(w.seed); out.writeInt(1);
            out.writeDouble(w.x); out.writeDouble(w.y); out.writeDouble(w.z);
            for (int n:new int[]{0,0,0,0,0,capacity+17,0,TripWorld.SOIL,0,0,0,0,0,-1}) out.writeInt(n);
            out.writeBoolean(false);
        }
        restored.load(saved);
        check(restored.bag.count(TripWorld.SOIL)==capacity && restored.piles.get(feet)[TripWorld.SOIL]==17,
            "Legacy migration lost overflow");
        restored.save(saved,()->{}); restored.load(saved);
        check(restored.piles.get(feet)[TripWorld.SOIL]==17,"Migration duplicated overflow");
        int[] grid={0,4,4,0,0,0,0,0,0};
        check(!TripWorld.Recipe.CUT.matches(grid,3),"Incomplete pattern accepted");
        grid[0]=4;
        check(TripWorld.Recipe.CUT.matches(grid,3),"Three-shale pattern missing");
        restored.bag.take(TripWorld.SOIL,64,0);
        restored.bag.add(TripWorld.SHALE,3);
        restored.craft(2,null,TripWorld.Recipe.CUT);
        check(restored.bag.count(TripWorld.SHALE)==3,"Bench recipe crafted in hand");
        var bench=new TripWorld.Cell(3,7,0);
        restored.edits.put(bench,TripWorld.BENCH);
        restored.craft(3,bench,TripWorld.Recipe.CUT); restored.craft(3,bench,TripWorld.Recipe.CUT);
        check(restored.bag.count(TripWorld.MASONRY)==1 && restored.bag.count(TripWorld.SHALE)==0,"Bench output mismatch");
        System.out.println("Pack capacity, partial pickup, atomic crafting, slot order and legacy overflow passed.");
    }
}
