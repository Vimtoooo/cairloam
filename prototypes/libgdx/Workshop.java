import java.util.*;
import java.io.*;

/** One ordered set per world, rebuilt from placed blocks on load. */
final class Workshop {
    static final Comparator<TripWorld.Cell> ORDER=Comparator.comparingInt(TripWorld.Cell::y)
        .thenComparingInt(TripWorld.Cell::x).thenComparingInt(TripWorld.Cell::z);
    final Set<TripWorld.Cell> machines=new TreeSet<>(ORDER);

    static boolean machine(int kind) { return kind>=TripWorld.HOPPER && kind<=TripWorld.MILL; }
    static final int BATCH=300;
    final Map<TripWorld.Cell,Integer> jobs=new TreeMap<>(ORDER);

    static final int BAR_GOAL=2, MILL_GOAL=3;
    int bars,batches;
    boolean complete() { return bars==BAR_GOAL && batches==MILL_GOAL; }
    String tier() { return complete()?"Trade post":bars==BAR_GOAL?"Foundry":"Outpost"; }
    String barGoal() { return "Hopper bars   "+bars+" / "+BAR_GOAL; }
    String millGoal() { return "Mill batches   "+batches+" / "+MILL_GOAL; }
    String nextGoal() { return bars<BAR_GOAL?barGoal():millGoal(); }

    void write(DataOutput out) throws IOException {
        out.writeInt(jobs.size());
        for (var job:jobs.entrySet()) {
            Runoff.put(out,job.getKey());
            out.writeShort(job.getValue());
        }
        out.writeByte(bars);
        out.writeByte(batches);
    }

    void read(DataInput in,TripWorld w,int format) throws IOException {
        jobs.clear();
        int count=format>=6?StageE.size(in):0;
        if (count>machines.size()) throw new IOException("Too many mill jobs");
        for (int i=0;i<count;i++) {
            var c=Runoff.get(in,w);
            int progress=in.readUnsignedShort();
            if (w.tile(c)!=TripWorld.MILL || progress<1 || progress>BATCH || jobs.put(c,progress)!=null)
                throw new IOException("Invalid mill job");
        }
        bars=format>=7?in.readUnsignedByte():0;
        batches=format>=7?in.readUnsignedByte():0;
        if (bars>BAR_GOAL || batches>MILL_GOAL) throw new IOException("Invalid settlement progress");
    }

    void edit(TripWorld.Cell c,int kind) {
        if (kind!=TripWorld.MILL) jobs.remove(c);
        if (machine(kind)) machines.add(c);
        else machines.remove(c);
    }

    static boolean generating(TripWorld w,TripWorld.Cell c) {
        if (w.tile(c)!=TripWorld.WIND_DRIVE) return false;
        for (int y=c.y()+1;y<=w.maxY;y++)
            if (w.tile(new TripWorld.Cell(c.x(),y,c.z()))!=0) return false;
        return true;
    }

    static boolean powered(TripWorld w,TripWorld.Cell c) {
        for (var d:Runoff.sides)
            if (generating(w,StageE.offset(c,d[0],0,d[1]))) return true;
        return false;
    }

    void tick(TripWorld w) {
        for (var c:machines) {
            int kind=w.tile(c);
            if (kind==TripWorld.MILL) mill(w,c);
            else if (kind!=TripWorld.WIND_DRIVE && w.meadow.ticks%60==0) transfer(w,c);
        }
    }

    boolean takeStone(TripWorld w,TripWorld.Cell from) {
        if (!w.boxes.containsKey(from)) return false;
        var chest=w.chest(from);
        for (int i=0;i<27;i++) {
            int token=chest.get(i);
            if (token>>>8!=TripWorld.STONE) continue;
            chest.put(i,(token&255)==1?0:token-1);
            return true;
        }
        return false;
    }

    void mill(TripWorld w,TripWorld.Cell c) {
        if (!powered(w,c)) return;
        int progress=jobs.getOrDefault(c,0);
        if (progress==0 && !takeStone(w,Pieces.above(c))) return;
        if (progress<BATCH) jobs.put(c,++progress);
        if (progress<BATCH) return;
        var to=StageE.offset(c,0,-1,0);
        if (!w.boxes.containsKey(to)) return;
        var chest=w.chest(to);
        int slot=destination(chest,TripWorld.SAND,2);
        if (slot<0) return;
        chest.put(slot,TripWorld.SAND*256+(chest.get(slot)&255)+2);
        jobs.remove(c);
        if (batches<MILL_GOAL) batches++;
    }

    // Only the first page is exposed to automation. Never allocate more pages.
    static int destination(TripWorld.Chest chest,int kind,int amount) {
        if (chest.totals[kind]>Integer.MAX_VALUE-amount) return -1;
        int empty=-1;
        for (int i=0;i<27;i++) {
            int token=chest.get(i);
            if (token>>>8==kind && (token&255)+amount<=FieldBag.LIMIT) return i;
            if (token==0 && empty<0) empty=i;
        }
        return empty;
    }

    static boolean insert(TripWorld w,TripWorld.Cell to,int kind) {
        var furnace=w.stage.land.furnaces.get(to);
        if (furnace!=null) {
            int slot=furnace.accepts(0,kind)?0:1;
            int old=furnace.slots[slot];
            if (!furnace.accepts(slot,kind) || old!=0 && (old>>>8!=kind || (old&255)>=FieldBag.LIMIT)) return false;
            furnace.slots[slot]=kind*256+(old&255)+1;
            return true;
        }
        if (!w.boxes.containsKey(to)) return false;
        var chest=w.chest(to);
        int slot=destination(chest,kind,1);
        if (slot<0) return false;
        chest.put(slot,kind*256+(chest.get(slot)&255)+1);
        return true;
    }

    static boolean accepts(int machine,int item) {
        return switch (machine) {
            case TripWorld.ORE_FILTER -> item>=TripWorld.COAL && item<=TripWorld.STARSTEEL || item==TripWorld.COPPER || item==TripWorld.COBALT;
            case TripWorld.HARVEST_FILTER -> Meadow.crop(item) || item==TripWorld.GRAIN;
            default -> machine==TripWorld.HOPPER;
        };
    }

    static TripWorld.Cell sideInput(TripWorld w,TripWorld.Cell c) {
        TripWorld.Cell input=null;
        for (var d:Runoff.sides) {
            var n=StageE.offset(c,d[0],0,d[1]);
            if (!TripWorld.storage(w.tile(n))) continue;
            if (input!=null) return null;
            input=n;
        }
        return input;
    }

    void transfer(TripWorld w,TripWorld.Cell c) {
        int machine=w.tile(c);
        var from=machine==TripWorld.HOPPER ? Pieces.above(c) : sideInput(w,c);
        if (from==null) return;
        var to=StageE.offset(c,0,-1,0);
        var furnace=w.stage.land.furnaces.get(from);
        if (furnace!=null) {
            int result=furnace.slots[2]>>>8;
            if (result!=0 && insert(w,to,result)) {
                furnace.spend(2);
                if ((result==TripWorld.CU_BAR || result==TripWorld.CO_BAR) && bars<BAR_GOAL) bars++;
            }
            return;
        }
        if (!w.boxes.containsKey(from)) return;
        var chest=w.chest(from);
        for (int i=0;i<27;i++) {
            int token=chest.get(i);
            if (token!=0 && accepts(machine,token>>>8) && insert(w,to,token>>>8)) {
                chest.put(i,(token&255)==1?0:token-1);
                return;
            }
        }
    }

    static String prompt(TripWorld w,TripWorld.Cell c) {
        int k=w.tile(c);
        if (k==TripWorld.MILL) {
            if (!powered(w,c)) return "Mill / Need wind beside";
            int done=w.meadow.workshop.jobs.getOrDefault(c,0);
            if (done==0) return "Mill / Need stone above";
            return done==BATCH?"Mill / Need room below":"Mill / "+(100*done/BATCH)+"%";
        }
        if (k==TripWorld.WIND_DRIVE) return generating(w,c)?"Wind drive / Running":"Wind drive / Clear roof";
        if (k==TripWorld.HOPPER) return "Hopper / Above to below";
        return TripWorld.BLOCK_NAMES[k]+(sideInput(w,c)==null?" / Need one side cabinet":" / Side to below");
    }
}
