import java.io.*;
import java.util.*;

/** Only moving water needs a record. A falling column costs time but no horizontal range. */
final class Runoff {
    record Path(int distance,int steps,TripWorld.Cell parent) {}
    final Map<TripWorld.Cell,Path> routes=new HashMap<>();
    final Set<TripWorld.Cell> wet=new HashSet<>(), dirty=new HashSet<>();
    boolean rebuild=true, settled;
    static final int[][] sides={{1,0},{-1,0},{0,1},{0,-1}};

    void edit(TripWorld.Cell c,int kind) {
        if (kind!=0 && wet.remove(c)) dirty.add(c);
        rebuild=true;
    }

    static boolean open(TripWorld w,TripWorld.Cell c) {
        return w.inside(c) && c.y()<=6 && (w.tile(c)==0 || w.pieces.porous(w.tile(c),c));
    }

    void plan(TripWorld w) {
        routes.clear();
        var queue=new ArrayDeque<TripWorld.Cell>();
        for (var c:w.edits.keySet()) {
            if (!open(w,c) || w.source(c)) continue;
            for (int i=0;i<=4;i++) {
                var p=i==4?new TripWorld.Cell(c.x(),c.y()+1,c.z()):
                    new TripWorld.Cell(c.x()+sides[i][0],c.y(),c.z()+sides[i][1]);
                if (open(w,p) && w.source(p)) {
                    routes.put(c,new Path(i==4?0:1,1,p));
                    queue.add(c);
                    if (i==4) break;
                }
            }
        }
        while (!queue.isEmpty()) {
            var c=queue.remove();
            var route=routes.get(c);
            var down=new TripWorld.Cell(c.x(),c.y()-1,c.z());
            if (open(w,down)) {
                offer(w,queue,down,route.distance,route.steps+1,c);
            } else if (route.distance<16) {
                for (var d:sides) offer(w,queue,new TripWorld.Cell(c.x()+d[0],c.y(),c.z()+d[1]),
                    route.distance+1,route.steps+1,c);
            }
        }
        rebuild=false;
        settled=false;
    }

    void offer(TripWorld w,Queue<TripWorld.Cell> q,TripWorld.Cell n,int distance,int steps,TripWorld.Cell p) {
        if (!open(w,n) || w.source(n)) return;
        var prior=routes.get(n);
        if (prior!=null && prior.distance<=distance) return;
        routes.put(n,new Path(distance,steps,p));
        q.add(n);
    }

    void tick(TripWorld w) {
        if (w.timeOfDay%6!=0) return;
        if (rebuild) plan(w);
        if (settled) return;
        var add=new ArrayList<TripWorld.Cell>();
        for (var e:routes.entrySet()) {
            var parent=e.getValue().parent;
            if (!wet.contains(e.getKey()) && (wet.contains(parent)||w.source(parent))) add.add(e.getKey());
        }
        // Drain the lowest layer first, one ring per step on level ground.
        int bottom=Integer.MAX_VALUE;
        for (var c:wet) if (!routes.containsKey(c)) bottom=Math.min(bottom,c.y());
        int front=Integer.MIN_VALUE;
        for (var c:wet) if (c.y()==bottom && !routes.containsKey(c)) front=Math.max(front,c.x()+c.z());
        var remove=new ArrayList<TripWorld.Cell>();
        for (var c:wet) if (c.y()==bottom && !routes.containsKey(c)) {
            if (c.x()+c.z()==front) {
                remove.add(c);
                break;
            }
        }
        if (!remove.isEmpty() || !add.isEmpty()) w.meadow.invalidateIrrigation();
        wet.removeAll(remove);
        wet.addAll(add);
        dirty.addAll(remove);
        dirty.addAll(add);
        settled=remove.isEmpty() && add.isEmpty();
    }

    static void put(DataOutput out,TripWorld.Cell c) throws IOException {
        out.writeInt(c.x()); out.writeInt(c.y()); out.writeInt(c.z());
    }
    static TripWorld.Cell get(DataInput in,TripWorld w) throws IOException {
        var c=new TripWorld.Cell(in.readInt(),in.readInt(),in.readInt());
        if (!w.inside(c)) throw new IOException("Outside world");
        return c;
    }
    void write(DataOutput out) throws IOException {
        out.writeInt(wet.size());
        for (var c:wet) put(out,c);
    }
    void read(DataInput in,TripWorld w) throws IOException {
        int count=in.readInt();
        if (count<0 || count>1000000) throw new IOException("Water count");
        var next=new HashSet<TripWorld.Cell>();
        for (int i=0;i<count;i++) {
            var c=get(in,w);
            if (!open(w,c) || w.source(c) || !next.add(c)) throw new IOException("Water cell");
            if (!wet.contains(c)) dirty.add(c);
        }
        w.meadow.invalidateIrrigation();
        wet.removeAll(next);
        dirty.addAll(wet);
        wet.clear();
        wet.addAll(next);
        rebuild=true;
    }
}
