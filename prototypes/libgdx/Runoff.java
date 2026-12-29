import java.io.*;
import java.util.*;

/** Persistent sources and transient cells are separate. Only a live river feeds a long canal. */
final class Runoff {
    record Path(int distance,TripWorld.Cell parent,boolean river) {}
    record Flow(double x,double z,boolean fall) {}
    static final Flow STILL=new Flow(0,0,false);
    final Map<TripWorld.Cell,Path> routes=new HashMap<>(), active=new HashMap<>();
    final Set<TripWorld.Cell> wet=new HashSet<>(), dirty=new HashSet<>(), placed=new HashSet<>(),
        dry=new HashSet<>(), disconnected=new HashSet<>(), pooled=new HashSet<>();
    // Discover natural spill edges once per visited 16-block region on the simulation host.
    final Set<Integer> surveyed=new HashSet<>();
    final Set<TripWorld.Cell> outlets=new LinkedHashSet<>(), openings=new HashSet<>();
    boolean rebuild=true,settled;

    void explore(TripWorld w,TripWorld player) {
        if(player==null) return;
        int cx=TripWorld.floor(player.x)>>4, cz=TripWorld.floor(player.z)>>4;
        int radius=Math.max(2,(w.mobRange+15)/16);
        for(int i=cx-radius;i<=cx+radius;i++) for(int j=cz-radius;j<=cz+radius;j++) {
            if(!surveyed.add(RiverMap.key(i,j))) continue;
            for(int x=i*16;x<i*16+16;x++) for(int z=j*16;z<j*16+16;z++) {
                if(x<w.minX || x>w.maxX || z<w.minZ || z>w.maxZ) continue;
                var col=w.landscape.at(x,z);
                int level=w.landscape.waterLevel(x,z);
                if(col.height()<level && (col.region().equals("Lake") || col.region().equals("Reedfen") || col.region().equals("River")))
                    for(int y=level;y>col.height();y--) inspect(w,new TripWorld.Cell(x,y,z));
                var pasture=w.meadow.frontier.pasture;
                if(pasture!=null && pasture.pond(x,z)) inspect(w,new TripWorld.Cell(x,pasture.pool.y(),z));
                if(w.version>=TripWorld.VAULTS && w.meadow.frontier.flooded(x,z))
                    inspect(w,new TripWorld.Cell(x,Vault.FLOOR+1,z));
            }
        }
    }
    void inspect(TripWorld w,TripWorld.Cell c) {
        if(!w.source(c) || placed.contains(c)) return;
        for(int i=0;i<=4;i++) {
            var next=i==4?shift(c,0,-1,0):side(c,sides[i]);
            if(open(w,next) && !w.source(next)) {
                if(outlets.add(c)) rebuild=true;
                return;
            }
        }
    }
    static final int[][] sides={{1,0},{-1,0},{0,1},{0,-1}};
    static TripWorld.Cell shift(TripWorld.Cell c,int dx,int dy,int dz) {
        return new TripWorld.Cell(c.x()+dx,c.y()+dy,c.z()+dz);
    }
    static TripWorld.Cell side(TripWorld.Cell c,int[] d) { return shift(c,d[0],0,d[1]); }
    static boolean open(TripWorld w,TripWorld.Cell c) {
        return w.inside(c) && (w.tile(c)==0 || w.pieces.porous(w.tile(c),c));
    }
    int distance(TripWorld.Cell c) {
        var path=active.get(c);
        return path==null?0:path.distance;
    }
    void edit(TripWorld.Cell c,int kind) {
        if(kind==0) openings.add(c);
        if(kind!=0) {
            // The block edit already refreshes terrain. A second invalidation would
            // cancel a newer mesh request, even on dry land.
            if(wet.remove(c)) dirty.add(c);
            if(placed.remove(c)) dirty.add(c);
            active.remove(c);
            dry.remove(c);
            pooled.remove(c);
        }
        rebuild=true;
    }
    boolean river(TripWorld w,TripWorld.Cell c) {
        if(w.version<TripWorld.WATERWAYS || !w.inside(c)) return false;
        var col=w.landscape.at(c.x(),c.z());
        return col.region().equals("River") && c.y()>col.height() && c.y()<=w.landscape.waterLevel(c.x(),c.z());
    }
    Flow current(TripWorld w,TripWorld.Cell c) {
        var path=active.get(c);
        if(path!=null) {
            var p=path.parent;
            if(p.y()>c.y()) return new Flow(0,0,open(w,shift(c,0,-1,0)));
            double speed=path.river?.021:.012;
            return new Flow((c.x()-p.x())*speed,(c.z()-p.z())*speed,open(w,shift(c,0,-1,0)));
        }
        if(placed.contains(c) || disconnected.contains(c) || pooled.contains(c) || !river(w,c)) return STILL;
        var map=w.landscape.rivers;
        if(map==null) {
            int dz=0;
            for(int[] d:sides) if(d[1]!=0 && river(w,shift(c,2,0,d[1]*3))) dz+=d[1];
            return new Flow(.012,.006*dz,false);
        }
        var r=map.at(c.x(),c.z());
        var next=map.at(c.x()+r.dx(),c.z()+r.dz());
        boolean drop=next!=null && next.level()<r.level();
        double speed=(drop?.064:r.radius()==1?.041:r.radius()==2?.024:.012)/Math.hypot(r.dx(),r.dz());
        return new Flow(r.dx()*speed,r.dz()*speed,drop && c.y()>next.level());
    }
    boolean live(TripWorld w,TripWorld.Cell c) {
        return placed.contains(c) || (!dry.contains(c) && !disconnected.contains(c) && w.source(c));
    }
    boolean renewable(TripWorld w,TripWorld.Cell c) {
        var floor=shift(c,0,-1,0);
        if(!open(w,c) || !w.inside(floor) || open(w,floor)) return false;
        int n=0;
        for(var d:sides) {
            var p=side(c,d);
            if(placed.contains(p) || (live(w,p) && !river(w,p))) n++;
        }
        return n>=2;
    }

    void plan(TripWorld w) {
        routes.clear();
        var queue=new ArrayDeque<TripWorld.Cell>();
        RiverSupply.update(w,this,queue);
        for(var c:w.edits.keySet()) {
            if(!open(w,c) || w.source(c)) continue;
            for(int i=0;i<=4;i++) {
                var p=i==4?shift(c,0,1,0):side(c,sides[i]);
                if(live(w,p)) offer(w,queue,c,i==4?0:1,p,river(w,p) && !placed.contains(p));
            }
        }
        // Removing a dam can restore generated air, which disappears from the edit map.
        for(var c:openings) {
            inspect(w,c);
            inspect(w,shift(c,0,1,0));
            for(var d:sides) inspect(w,side(c,d));
        }
        openings.clear();
        for(var c:outlets) if(!placed.contains(c) && live(w,c)) spread(w,queue,c,0,false);
        for(var c:placed) spread(w,queue,c,0,false);
        while(!queue.isEmpty()) {
            var c=queue.remove();
            var path=routes.get(c);
            spread(w,queue,c,path.distance,path.river);
        }
        rebuild=false;
        settled=false;
    }
    void spread(TripWorld w,ArrayDeque<TripWorld.Cell> queue,TripWorld.Cell c,int distance,boolean supplied) {
        var down=shift(c,0,-1,0);
        // Only a full source column can overflow sideways. A spill entering
        // another body of water ends there instead of paving over its surface.
        if(open(w,down) && !(w.source(c) && w.source(down))) {
            offer(w,queue,down,0,c,supplied);
            return;
        }
        if(distance>=8 && !supplied) return;
        for(var d:sides) {
            var n=side(c,d);
            boolean canal=supplied && (w.edits.containsKey(n) ||
                !open(w,shift(n,d[1],0,d[0])) && !open(w,shift(n,-d[1],0,-d[0])));
            offer(w,queue,n,canal?0:distance+1,c,canal);
        }
    }
    void offer(TripWorld w,ArrayDeque<TripWorld.Cell> queue,TripWorld.Cell c,int distance,TripWorld.Cell parent,boolean river) {
        if(!open(w,c) || w.source(c)) return;
        var prior=routes.get(c);
        if(prior!=null && (prior.river || !river && prior.distance<=distance)) return;
        routes.put(c,new Path(river?0:distance,parent,river));
        queue.add(c);
    }
    void legacyEdit(TripWorld w) {
        if(!placed.isEmpty()) return;
        plan(w);
        dirty.addAll(wet);
        wet.clear(); active.clear();
        wet.addAll(routes.keySet()); active.putAll(routes); dirty.addAll(wet);
    }
    void tick(TripWorld w) {
        if(w.timeOfDay%6!=0) return;
        if(rebuild) plan(w);
        if(settled) return;
        boolean changed=RiverSupply.drain(w,this);
        for(var it=dry.iterator();it.hasNext();) {
            var c=it.next();
            if(disconnected.contains(c)) continue;
            if(!w.source(c) || renewable(w,c) || river(w,c) || suppliedNeighbor(w,c)) {
                it.remove(); dirty.add(c); rebuild=changed=true;
            }
        }
        var add=new ArrayList<TripWorld.Cell>();
        for(var e:routes.entrySet()) {
            var c=e.getKey(); var path=e.getValue();
            if(wet.contains(c)) {
                if(!path.equals(active.put(c,path))) dirty.add(c);
            } else if(wet.contains(path.parent) || live(w,path.parent)) add.add(c);
        }
        int bottom=Integer.MAX_VALUE;
        for(var c:wet) if(!routes.containsKey(c)) bottom=Math.min(bottom,c.y());
        for(var it=wet.iterator();it.hasNext();) {
            var c=it.next();
            if(c.y()==bottom && !routes.containsKey(c)) {
                it.remove(); active.remove(c); dirty.add(c); changed=true;
            }
        }
        for(var c:add) {
            if(renewable(w,c)) { placed.add(c); rebuild=true; }
            else { wet.add(c); active.put(c,routes.get(c)); }
            dirty.add(c); changed=true;
        }
        for(var c:new ArrayList<>(wet)) if(renewable(w,c)) {
            wet.remove(c); active.remove(c); placed.add(c); dirty.add(c); rebuild=changed=true;
        }
        if(changed) w.meadow.invalidateIrrigation();
        settled=!changed;
    }
    boolean suppliedNeighbor(TripWorld w,TripWorld.Cell c) {
        for(var d:sides) if(live(w,side(c,d))) return true;
        return false;
    }

    static void put(DataOutput out,TripWorld.Cell c) throws IOException {
        out.writeInt(c.x()); out.writeInt(c.y()); out.writeInt(c.z());
    }
    static TripWorld.Cell get(DataInput in,TripWorld w) throws IOException {
        var c=new TripWorld.Cell(in.readInt(),in.readInt(),in.readInt());
        if(!w.inside(c)) throw new IOException("Outside world");
        return c;
    }
    boolean hasChanges() {
        return !wet.isEmpty() || !placed.isEmpty() || !dry.isEmpty() || !disconnected.isEmpty();
    }
    void write(DataOutput out) throws IOException {
        out.writeInt(-2);
        for(var set:List.of(placed,dry,disconnected,pooled,wet)) {
            out.writeInt(set.size());
            for(var c:set) put(out,c);
        }
        out.writeInt(active.size());
        for(var e:active.entrySet()) {
            put(out,e.getKey()); put(out,e.getValue().parent);
            out.writeByte(e.getValue().distance); out.writeBoolean(e.getValue().river);
        }
    }
    static int count(int n) throws IOException {
        if(n<0 || n>1000000) throw new IOException("Water count");
        return n;
    }
    void read(DataInput in,TripWorld w) throws IOException {
        int tag=in.readInt();
        for(var set:List.of(placed,dry,disconnected,pooled,wet)) {
            int n=count(tag==-2?in.readInt():set==wet?tag:0);
            var next=new HashSet<TripWorld.Cell>();
            for(int i=0;i<n;i++) {
                var c=get(in,w);
                if(!next.add(c) || (set==placed || set==wet) && !open(w,c) || set==wet && placed.contains(c)) throw new IOException("Water cell");
                if(!set.contains(c)) dirty.add(c);
            }
            set.removeAll(next); dirty.addAll(set); set.clear(); set.addAll(next);
        }
        var paths=new HashMap<TripWorld.Cell,Path>();
        int n=tag==-2?count(in.readInt()):0;
        for(int i=0;i<n;i++) {
            var c=get(in,w); var p=get(in,w);
            var path=new Path(in.readUnsignedByte(),p,in.readBoolean());
            if(!wet.contains(c) || path.distance>8 || paths.put(c,path)!=null) throw new IOException("Water path");
            if(!path.equals(active.get(c))) dirty.add(c);
        }
        active.clear(); active.putAll(paths);
        // Saved flow paths identify natural roots even outside either player's view.
        for(var path:paths.values()) if(!wet.contains(path.parent) && !placed.contains(path.parent))
            outlets.add(path.parent);
        w.meadow.invalidateIrrigation();
        rebuild=true;
    }
}
