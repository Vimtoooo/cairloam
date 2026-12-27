import com.badlogic.gdx.utils.JsonReader;
import java.nio.file.*;
import java.util.Arrays;

public class StrataCheck {
    public static void main(String[] args) throws Exception {
        var fixture = new JsonReader().parse(Files.readString(Path.of(args[0])));
        var path = Path.of(args[1]);
        var w = new TripWorld(fixture, 41027, TripWorld.STRATA);
        TripReplay.check(w.minY == -16, "Wrong foundation depth");
        var floor = new TripWorld.Cell(3,w.minY,0);
        for (int y=6;y>=4;y--) w.mine(new TripWorld.Cell(3,y,0));
        var stone = new TripWorld.Cell(3,3,0);
        w.mine(stone);
        TripReplay.check(w.tile(stone)==TripWorld.STONE && w.bag.count(TripWorld.SOIL)==3
            && w.bag.count(TripWorld.STONE)==0,"Wrong soil depth or bare-hand harvest");
        w.mine(w.flintCell);
        w.craft(1,null,TripWorld.Recipe.PICK);
        for (int y=3;y>w.minY;y--) {
            var cell = new TripWorld.Cell(3,y,0);
            TripReplay.check(w.tile(cell)==TripWorld.STONE,"Gap in shaft at "+y);
            w.act(2+3-y,"mine",cell);
        }
        int[] totals=w.bag.totals();
        for (int i=0;i<3;i++) w.act(30+i,"mine",floor);
        TripReplay.check(w.tile(floor)==TripWorld.FOUNDATION && w.blocked(3.5,-15.01,.5)
            && Arrays.equals(totals,w.bag.totals()) && totals[TripWorld.STONE]==19,"Floor yielded or leaked");
        var step=new TripWorld.Cell(3,-15,0);
        w.equip(TripWorld.STONE);
        TripReplay.check(w.place(step,TripWorld.STONE),"Cannot build on foundation");
        w.mine(step);
        var box=new TripWorld.Cell(4,7,0);
        w.bag.add(TripWorld.BOX,1);
        w.place(box,TripWorld.BOX);
        w.depositSlot(40,box,w.hand,true);
        TripReplay.check(w.clockLabel().equals("09:00"),"Expected morning");
        for (int i=0;i<15*TripWorld.HOUR;i++) w.advanceClock();
        TripReplay.check(w.clockLabel().equals("00:00"),"Midnight rollover");
        w.advanceClock();
        w.save(path,()->{});
        var copy=new TripWorld(fixture,w.seed,TripWorld.soloGenerator(path));
        copy.load(path);
        TripReplay.check(copy.boxes.get(box)[TripWorld.STONE]==10 && copy.bag.count(TripWorld.STONE)==9
            && copy.tile(floor)==TripWorld.FOUNDATION && copy.tile(step)==0 && copy.pick,"Shaft restart");
        TripReplay.check(copy.timeOfDay==1,"Lost the saved time");
        byte[] bytes=Files.readAllBytes(path);
        // Remove wide slots and wear before deriving the older generator's layout.
        TripReplay.check(bytes[3]==18 && bytes[bytes.length-1]==w.pickWear,"Wear trailer");
        bytes=Arrays.copyOf(bytes,bytes.length-1);
        // Strip the final box kind and pack aggregate added in format 10.
        int hand=bytes.length-4-2*FieldBag.SIZE-1;
        System.arraycopy(bytes,bytes.length-4,bytes,bytes.length-40,4);
        bytes=Arrays.copyOf(bytes,bytes.length-36);
        int extras=8+18+6+24+10*w.chest(box).runs.size();
        System.arraycopy(bytes,hand,bytes,hand-extras,bytes.length-hand);
        bytes=Arrays.copyOf(bytes,bytes.length-extras);
        hand-=extras;
        int afterBox=hand-4*7-1; // empty pile count, bench, vein, chisel, flag, marker, stone, torch
        System.arraycopy(bytes,afterBox,bytes,afterBox-4,hand-4-afterBox);
        System.arraycopy(bytes,hand,bytes,hand-8,bytes.length-hand);
        bytes=Arrays.copyOf(bytes,bytes.length-8);
        bytes[3]=9;
        Files.write(path,bytes);
        copy.load(path);
        TripReplay.check(copy.timeOfDay==1 && copy.boxes.get(box)[TripWorld.STONE]==10,"Legacy clock");
        bytes[3]=8;
        Files.write(path,Arrays.copyOf(bytes,bytes.length-4));
        copy.load(path);
        TripReplay.check(copy.timeOfDay==TripWorld.MORNING && copy.bag.count(TripWorld.STONE)==9,"Legacy morning");
        copy.bag.take(TripWorld.AMBER,copy.bag.count(TripWorld.AMBER),0);
        int soil=copy.bag.count(TripWorld.SOIL);
        TripReplay.check(!copy.applyRecipe(null,TripWorld.Recipe.LEGACY_LIGHT) && copy.bag.count(TripWorld.SOIL)==soil,
            "Failed torch craft consumed soil");
        copy.bag.add(TripWorld.AMBER,1);
        copy.craft(45,null,TripWorld.Recipe.LEGACY_LIGHT);
        copy.equip(TripWorld.TORCH);
        TripReplay.check(!copy.place(box,TripWorld.TORCH) && copy.bag.count(TripWorld.TORCH)==1,"Blocked placement consumed torch");
        TripReplay.check(copy.place(step,TripWorld.TORCH),"Torch placement");
        copy.save(path,()->{});
        w.load(path);
        TripReplay.check(w.tile(step)==TripWorld.TORCH,"Lost torch");
        w.mine(step);
        TripReplay.check(w.bag.count(TripWorld.TORCH)==1,"Torch recovery");
        var old=new TripWorld(fixture,41027,TripWorld.WILD);
        TripReplay.check(old.minY==0 && old.tile(stone)==TripWorld.SOIL,"Changed generator 4");
        System.out.println("Three soil, 19 stone, solid foundation, placement, storage and restart passed.");
    }
}
