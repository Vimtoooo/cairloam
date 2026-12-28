import java.util.*;

/** Recompute connectivity after edits, not on each frame. Only solid edits in a channel can cut supply. */
final class RiverSupply {
    static void update(TripWorld w,Runoff f,ArrayDeque<TripWorld.Cell> runoff) {
        if(w.version<TripWorld.WATERWAYS) return;
        var previous=new HashSet<>(f.disconnected);
        f.disconnected.clear();
        f.pooled.clear();
        boolean blocked=false;
        for(var c:w.edits.keySet()) if(f.river(w,c) && !Runoff.open(w,c)) { blocked=true; break; }
        if(blocked) {
            var channels=new HashSet<TripWorld.Cell>();
            var front=new ArrayDeque<TripWorld.Cell>();
            var network=w.landscape.rivers;
            if(network!=null) {
                for(var e:network.channel.entrySet()) if(!e.getValue().lake()) {
                    int x=e.getKey()/1024-512,z=e.getKey()%1024-512;
                    column(w,x,z,channels,front,e.getValue().spring());
                }
            } else {
                for(int x=w.minX;x<=w.maxX;x++) for(int z=16;z<=42;z++)
                    if(w.landscape.at(x,z).region().equals("River")) column(w,x,z,channels,front,x==w.minX);
            }
            var fed=new HashSet<TripWorld.Cell>();
            while(!front.isEmpty()) {
                var c=front.remove();
                if(!fed.add(c)) continue;
                for(var d:Runoff.sides) {
                    var n=Runoff.side(c,d);
                    if(channels.remove(n)) front.add(n);
                    else if(!fed.contains(n) && w.edits.containsKey(n) && Runoff.open(w,n)) front.add(n);
                }
                var down=Runoff.shift(c,0,-1,0);
                if(channels.remove(down)) front.add(down);
            }
            f.disconnected.addAll(channels);
            for(var c:channels) {
                if(!previous.contains(c)) f.dirty.add(c);
            }
            retainHollows(w,f,channels);
            // Walk the whole wall so a two-block-thick dam also backs up.
            var walls=new HashSet<TripWorld.Cell>();
            for(var c:w.edits.keySet()) if(f.river(w,c) && !Runoff.open(w,c)) walls.add(c);
            for(var start:new ArrayList<>(walls)) {
                if(!walls.remove(start)) continue;
                var wall=new ArrayList<TripWorld.Cell>();
                wall.add(start);
                boolean cut=false;
                var upstream=new HashSet<TripWorld.Cell>();
                for(int i=0;i<wall.size();i++) {
                    var c=wall.get(i);
                    for(var d:Runoff.sides) {
                        var n=Runoff.side(c,d);
                        if(walls.remove(n)) wall.add(n);
                        if(channels.contains(n)) cut=true;
                        if(fed.contains(n) && f.river(w,n) && n.y()==w.landscape.waterLevel(n.x(),n.z()))
                            upstream.add(n);
                    }
                    for(int dy:new int[]{-1,1}) {
                        var n=Runoff.shift(c,0,dy,0);
                        if(walls.remove(n)) wall.add(n);
                    }
                }
                if(cut) for(var c:upstream) backUp(w,f,c,runoff);
            }
        }
        for(var c:previous) if(!f.disconnected.contains(c)) f.dirty.add(c);
    }
    static void column(TripWorld w,int x,int z,Set<TripWorld.Cell> cells,Deque<TripWorld.Cell> front,boolean spring) {
        for(int y=w.landscape.waterLevel(x,z);y>w.height(x,z);y--) {
            var c=new TripWorld.Cell(x,y,z);
            if(Runoff.open(w,c)) {
                if(spring) front.add(c); else cells.add(c);
            }
        }
    }
    // A connected layer stays only if every path out at this height is sealed.
    // Walk from the floor up so a drained layer never holds a floating pool.
    static void retainHollows(TripWorld w,Runoff f,Set<TripWorld.Cell> channels) {
        var pending=new HashSet<>(channels);
        var ordered=new ArrayList<>(channels);
        ordered.sort(Comparator.comparingInt(TripWorld.Cell::y));
        for(var start:ordered) {
            if(!pending.remove(start)) continue;
            var layer=new ArrayList<TripWorld.Cell>();
            layer.add(start);
            boolean enclosed=true;
            for(int i=0;i<layer.size();i++) {
                var c=layer.get(i);
                var below=Runoff.shift(c,0,-1,0);
                if(Runoff.open(w,below) && !f.pooled.contains(below)) enclosed=false;
                for(var d:Runoff.sides) {
                    var n=Runoff.side(c,d);
                    if(pending.remove(n)) layer.add(n);
                    else if(!channels.contains(n) && Runoff.open(w,n)) enclosed=false;
                }
            }
            if(enclosed) f.pooled.addAll(layer);
        }
    }
    static void backUp(TripWorld w,Runoff f,TripWorld.Cell start,ArrayDeque<TripWorld.Cell> runoff) {
        // Fill each contour before raising the surface. Stop at the first escape over a bank.
        var base=start;
        while(base.y()<w.maxY) {
            var top=Runoff.shift(base,0,1,0);
            if(!Runoff.open(w,top) || f.routes.containsKey(top) || w.source(top)) return;
            var layer=new ArrayDeque<TripWorld.Cell>();
            layer.add(top);
            f.routes.put(top,new Runoff.Path(0,base,true));
            boolean outlet=false;
            while(!layer.isEmpty()) {
                var c=layer.remove();
                for(var d:Runoff.sides) {
                    var n=Runoff.side(c,d);
                    if(!Runoff.open(w,n) || f.routes.containsKey(n)) continue;
                    if(w.source(n)) continue;
                    var below=Runoff.shift(n,0,-1,0);
                    if(Runoff.open(w,below) && !f.live(w,below) && !f.routes.containsKey(below)) {
                        outlet=true;
                        f.offer(w,runoff,n,0,c,true);
                    } else {
                        f.routes.put(n,new Runoff.Path(0,c,true));
                        layer.add(n);
                    }
                }
            }
            if(outlet) return;
            base=top;
        }
    }
    static boolean drain(TripWorld w,Runoff f) {
        int highest=Integer.MIN_VALUE;
        for(var c:f.disconnected) if(!f.dry.contains(c) && !f.pooled.contains(c))
            highest=Math.max(highest,c.y());
        if(highest==Integer.MIN_VALUE) return false;
        for(var c:f.disconnected) if(c.y()==highest && !f.pooled.contains(c) && f.dry.add(c)) f.dirty.add(c);
        return true;
    }
}
