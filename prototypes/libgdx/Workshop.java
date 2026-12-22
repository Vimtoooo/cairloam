import java.util.*;

/** One ordered set per world, rebuilt from placed blocks on load. */
final class Workshop {
    static final Comparator<TripWorld.Cell> ORDER=Comparator.comparingInt(TripWorld.Cell::y)
        .thenComparingInt(TripWorld.Cell::x).thenComparingInt(TripWorld.Cell::z);
    final Set<TripWorld.Cell> machines=new TreeSet<>(ORDER);

    static boolean machine(int kind) { return kind>=TripWorld.HOPPER && kind<=TripWorld.WIND_DRIVE; }
    void edit(TripWorld.Cell c,int kind) {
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
        if (w.meadow.ticks%60!=0) return;
        for (var c:machines) if (w.tile(c)!=TripWorld.WIND_DRIVE) transfer(w,c);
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
            case TripWorld.ORE_FILTER -> item==TripWorld.COPPER || item==TripWorld.COBALT;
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

    static void transfer(TripWorld w,TripWorld.Cell c) {
        int machine=w.tile(c);
        var from=machine==TripWorld.HOPPER ? Pieces.above(c) : sideInput(w,c);
        if (from==null) return;
        var to=StageE.offset(c,0,-1,0);
        var furnace=w.stage.land.furnaces.get(from);
        if (furnace!=null) {
            int result=furnace.slots[2]>>>8;
            if (result!=0 && insert(w,to,result)) furnace.spend(2);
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
        if (k==TripWorld.WIND_DRIVE) return generating(w,c)?"Wind drive / Running":"Wind drive / Clear roof";
        if (k==TripWorld.HOPPER) return "Hopper / Above to below";
        return TripWorld.BLOCK_NAMES[k]+(sideInput(w,c)==null?" / Need one side cabinet":" / Side to below");
    }
}
