import com.badlogic.gdx.utils.JsonReader;
import java.io.*;
import java.nio.file.*;
import java.util.Arrays;

public final class FieldBagCheck {
    static void check(boolean test,String message) { TripReplay.check(test,message); }
    public static void main(String[] args) throws Exception {
        var fixture=new JsonReader().parse(Files.readString(Path.of(args[0])));
        var w=new TripWorld(fixture);
        check(FieldBag.SIZE==36 && FieldBag.LIMIT==32,"Pack dimensions");
        var random=new java.util.Random(20);
        for (int trial=0;trial<100;trial++) {
            var bag=new FieldBag();
            int[] before=new int[36];
            for (int i=0;i<36;i++) {
                if (random.nextBoolean()) bag.locks|=1L<<i;
                bag.kind[i]=random.nextInt(1,8);
                bag.quantity[i]=random.nextInt(1,33);
                before[i]=bag.token(i);
            }
            var totals=bag.totals();
            bag.sortReserve();
            check(Arrays.equals(totals,bag.totals()),"Sort conservation");
            for (int i=0;i<36;i++) {
                if (i<9 || bag.locked(i)) check(bag.token(i)==before[i],"Sort moved fixed slot");
                before[i]=bag.token(i);
            }
            bag.sortReserve();
            for (int i=0;i<36;i++) check(bag.token(i)==before[i],"Sort unstable");
        }
        var gather=new FieldBag();
        for (int i=0;i<4;i++) { gather.kind[i]=1; gather.quantity[i]=new int[]{7,31,2,1}[i]; }
        gather.locks=8;
        gather.move(0,false);
        gather.collect(0);
        check(gather.amount==32 && gather.quantity[1]==8 && gather.quantity[2]==0 && gather.quantity[3]==1,"Smallest first");
        var remote=new TripWorld.Chest(new int[34]);
        remote.put(0,263); remote.put(1000000,258); remote.put(1000001,258);
        var cursor=new FieldBag();
        remote.move(cursor,0,false);
        remote.collect(cursor);
        check(cursor.amount==11 && remote.totals[1]==0,"Same chest across compressed pages");
        var stores=new TripWorld.Chest(new int[34]);
        var pack=new FieldBag();
        for (int i:new int[]{0,9,10,11}) { pack.kind[i]=i==11 ? 2 : 1; pack.quantity[i]=7; }
        pack.locks=1L<<10;
        check(stores.depositMatching(pack)==0,"Empty chest accepted material");
        stores.put(27,287); stores.put(28,287);
        check(stores.depositMatching(pack)==7 && stores.get(27)==288 && stores.get(28)==288 && stores.get(0)==261
            && pack.token(0)==263 && pack.token(10)==263 && pack.token(11)==519,"Deposit boundaries");
        var maxCounts=new int[34];
        maxCounts[1]=Integer.MAX_VALUE-1;
        var huge=new TripWorld.Chest(maxCounts);
        pack.locks=0;
        check(huge.depositMatching(pack)==1 && huge.runs.size()==3 && pack.token(10)==262,"Compressed chest saturation");
        var pointer=new FieldBag();
        pointer.add(TripWorld.SOIL,7);
        pointer.move(0,true);
        check(pointer.quantity[0]==3 && pointer.amount==4,"Odd split");
        pointer.move(35,true);
        pointer.move(0,false);
        check(pointer.quantity[0]==6 && pointer.quantity[35]==1 && pointer.amount==0,"Place one and merge");
        pointer.move(0,false);
        pointer.recover(); pointer.recover();
        check(pointer.quantity[0]==6 && pointer.count(TripWorld.SOIL)==7,"Cancel twice");
        pointer.shift(0);
        check(pointer.quantity[35]==7 && pointer.kind[0]==0,"Shift fills matching first");
        pointer.shift(35);
        check(pointer.quantity[0]==7 && pointer.amount==0,"Shift back");
        var checkpoint=Path.of(args[1]);
        // Derive a format-13 fixture with all original slots occupied and distinct.
        var legacy=new TripWorld(fixture,41027,2);
        for (int i=0;i<18;i++) { legacy.bag.kind[i]=TripWorld.SOIL; legacy.bag.quantity[i]=i+1; }
        legacy.selectSlot(7); legacy.pick=true; legacy.pickWear=9;
        legacy.save(checkpoint,()->{});
        byte[] bytes=Files.readAllBytes(checkpoint);
        int header=bytes.length-32-1-72-5;
        bytes[3]=13;
        System.arraycopy(bytes,header+32,bytes,header,37);
        System.arraycopy(bytes,bytes.length-5,bytes,header+37,5);
        Files.write(checkpoint,Arrays.copyOf(bytes,header+42));
        var upgraded=new TripWorld(fixture,41027,2);
        upgraded.load(checkpoint);
        check(upgraded.hand==7 && upgraded.pickWear==9 && Arrays.equals(legacy.bag.quantity,upgraded.bag.quantity)
            && Arrays.equals(legacy.bag.kind,upgraded.bag.kind),"Historical slot order or condition");
        check(upgraded.bag.locks==0,"Legacy slots default unlocked");
        upgraded.bag.locks=1L<<35;
        upgraded.save(checkpoint,()->{});
        legacy.load(checkpoint);
        check(legacy.bag.locked(35) && !legacy.bag.locked(3),"High lock bit survives save");
        var moving=new TripWorld(fixture);
        moving.bag.add(TripWorld.SOIL,7);
        moving.bag.move(0,false);
        for (int i=0;i<3;i++) moving.bag.move(35,true);
        moving.save(checkpoint,()->{});
        moving.bag.move(35,false);
        try {
            moving.save(checkpoint,()->{ throw new IllegalStateException("interrupted"); });
            throw new AssertionError("Published interrupted checkpoint");
        } catch (IllegalStateException expected) { }
        moving.load(checkpoint);
        check(moving.bag.quantity[0]==4 && moving.bag.quantity[35]==3 && moving.bag.amount==0,"Interrupted held save");
        var staged=new TripWorld(fixture);
        var b=staged.bag;
        b.add(TripWorld.SOIL,8); b.move(0,false);
        for (int i=0;i<4;i++) for (int n=0;n<2;n++) b.cells[i]=b.exchange(FieldBag.GRID+i,b.cells[i],true);
        check(!staged.takeResult(null,TripWorld.Recipe.MASON,true),"Wrong recipe paid");
        check(staged.takeResult(null,TripWorld.Recipe.LEGACY_TABLE,true) && b.amount==1 && b.held==TripWorld.BENCH,
            "Missing result on pointer");
        for (int i=0;i<4;i++) check(b.cells[i]==257,"Recipe must take one per cell");
        b.amount=32;
        check(!staged.takeResult(null,TripWorld.Recipe.LEGACY_TABLE,true) && b.cells[0]==257,"Full cursor spent inputs");
        b.amount=1;
        staged.save(checkpoint,()->{});
        staged.load(checkpoint);
        check(b.count(TripWorld.BENCH)==1 && b.count(TripWorld.SOIL)==4 && !b.staged() && b.amount==0,
            "Result and cell recovery");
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
        var table=TripWorld.Recipe.LEGACY_TABLE;
        var soil=table.ingredients(w.bag).get(0);
        check(soil.enough() && soil.counts().equals(capacity+"/4") && table.blockedReason(w).equals("Pack full"),
            "Materials alone cannot guarantee capacity");
        w.craft(1,null,table);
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

        // Format 6 used nine counts per stored location and no marker aggregate.
        var oldBox = new TripWorld.Cell(2,7,0);
        try (var out=new DataOutputStream(Files.newOutputStream(saved))) {
            out.writeInt(6); out.writeInt(w.seed); out.writeInt(1);
            out.writeDouble(w.x); out.writeDouble(w.y); out.writeDouble(w.z);
            for (int n : new int[]{1,0,0,9,1,2,7,0,TripWorld.BOX,0,0,TripWorld.AMBER,0,1,2,7,0})
                out.writeInt(n);
            for (int k=1;k<=9;k++) out.writeInt(k==TripWorld.VEINSTONE ? 3 : 0);
            for (int n : new int[]{0,0,0,-1}) out.writeInt(n);
            out.writeBoolean(false); out.writeByte(2);
            var bag=new FieldBag(); bag.add(TripWorld.AMBER,1); bag.swap(0,2); for (int i=0;i<18;i++) { out.writeByte(bag.kind[i]); out.writeByte(bag.quantity[i]); }
        }
        restored.load(saved);
        check(restored.hand==2 && restored.bag.kind[2]==TripWorld.AMBER
            && restored.boxes.get(oldBox)[TripWorld.VEINSTONE]==3,"Format 6 pack or storage migration");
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
        var cairn = new TripWorld.Cell(-3,7,0);
        var box = new TripWorld.Cell(-4,7,0);
        restored.edits.put(box,TripWorld.BOX);
        restored.boxes.put(box,new int[TripWorld.BLOCK_NAMES.length]);
        restored.bag.add(TripWorld.TRAIL_MARKER,4);
        restored.equip(TripWorld.TRAIL_MARKER);
        restored.act(4,"place",cairn);
        restored.act(5,"drop",null);
        restored.depositSlot(6,box,restored.hand,true);
        restored.save(saved,()->{});
        restored.load(saved);
        check(restored.tile(cairn)==TripWorld.TRAIL_MARKER && restored.bag.count(TripWorld.TRAIL_MARKER)==1
            && restored.boxes.get(box)[TripWorld.TRAIL_MARKER]==1
            && restored.piles.values().stream().mapToInt(items -> items[TripWorld.TRAIL_MARKER]).sum()==1,
            "Marker count changed across terrain, pack, box or pile");
        System.out.println("Pack capacity, partial pickup, atomic crafting, slot order and legacy overflow passed.");
    }
}
