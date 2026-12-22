import java.util.*;

/** One ordered set per world, rebuilt from placed blocks on load. */
final class Workshop {
    static final Comparator<TripWorld.Cell> ORDER=Comparator.comparingInt(TripWorld.Cell::y)
        .thenComparingInt(TripWorld.Cell::x).thenComparingInt(TripWorld.Cell::z);
    final Set<TripWorld.Cell> machines=new TreeSet<>(ORDER);

    static boolean machine(int kind) { return kind==TripWorld.HOPPER; }
    void edit(TripWorld.Cell c,int kind) {
        if (machine(kind)) machines.add(c);
        else machines.remove(c);
    }

    void tick(TripWorld w) {
        if (w.meadow.ticks%60!=0) return;
        for (var c:machines) transfer(w,c);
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

    static void transfer(TripWorld w,TripWorld.Cell c) {
        var from=Pieces.above(c);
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
            if (token!=0 && insert(w,to,token>>>8)) {
                chest.put(i,(token&255)==1?0:token-1);
                return;
            }
        }
    }

    static String prompt(TripWorld w,TripWorld.Cell c) {
        return w.tile(c)==TripWorld.HOPPER ? "Hopper / Above to below" : "";
    }
}
