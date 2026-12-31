import java.io.*;
import java.util.*;

/** Host-owned work. Only unsupported cells and moving trunks need per-tick updates. */
final class Dynamics {
    record Change(TripWorld.Cell cell,int kind) {}
    final List<Change> changes=new ArrayList<>();
    final Set<TripWorld.Cell> falling=new LinkedHashSet<>();
    final Map<TripWorld.Cell,Integer> snow=new LinkedHashMap<>();
    final List<Tree> trees=new ArrayList<>();
    final Set<TripWorld.Cell> heatChecks=new LinkedHashSet<>();
    record Tree(TripWorld.Cell base,int dir,int length,int age) {
        double angle() { return Math.PI*.5*Math.pow(age/30.0,2); }
        int dx() { return Runoff.sides[dir][0]; }
        int dz() { return Runoff.sides[dir][1]; }
    }
    static boolean loose(TripWorld w,TripWorld.Cell c) {
        if(w.tile(c)==TripWorld.SAND) return true;
        var part=w.pieces.builds.parts.get(c);
        return part!=null && (part.form()==Joinery.Form.GRAVEL || part.form()==Joinery.Form.LOOSE_ROCK ||
            part.form()==Joinery.Form.BLOCK && part.material()==TripWorld.SAND);
    }
    void edited(TripWorld w,TripWorld.Cell c,int kind) {
        if(snow.remove(c)!=null) w.pieces.dirty.add(c);
        falling.remove(c);
        if(kind==TripWorld.SAND) falling.add(c);
        if(kind==0) {
            var top=Pieces.above(c);
            if(loose(w,top)) falling.add(top);
            if(snow.remove(top)!=null) w.pieces.dirty.add(top);
        }
        if(kind==TripWorld.CAMPFIRE || kind==TripWorld.LEAVES) heatChecks.add(c);
    }
    void change(TripWorld w,TripWorld.Cell c,int kind) {
        w.setTile(c,kind);
        changes.add(new Change(c,kind));
        w.runoff.dirty.add(c);
    }
    void gravity(TripWorld w,TripWorld a,TripWorld b) {
        // Snapshot initial candidates. Each parcel can descend only once per pulse.
        for(var c:falling.stream().limit(128).toList()) {
            falling.remove(c);
            var dest=Runoff.shift(c,0,-1,0);
            if(!loose(w,c) || !w.inside(dest) || w.tile(dest)!=0) continue;
            if(occupied(a,b,dest) || w.meadow.occupied(dest) || w.piles.containsKey(dest)) {
                falling.add(c); continue;
            }
            var part=w.pieces.builds.parts.get(c);
            int kind=w.tile(c);
            change(w,c,0);
            change(w,dest,kind);
            if(part!=null) w.pieces.builds.parts.put(dest,part);
            falling.add(dest);
        }
    }
    static boolean occupied(TripWorld a,TripWorld b,TripWorld.Cell c) {
        return a!=null && a.overlaps(c) || b!=null && b.overlaps(c);
    }
    void cut(TripWorld w,TripWorld.Cell c) {
        if(trees.size()>=16 || w.edits.containsKey(c) || w.landscape.tree(c.x(),c.y(),c.z())!=TripWorld.WOOD) return;
        int n=0;
        for(int i=1;i<=10;i++) {
            var trunk=Runoff.shift(c,0,i,0);
            if(w.tile(trunk)!=TripWorld.WOOD || w.edits.containsKey(trunk) ||
               w.landscape.tree(trunk.x(),trunk.y(),trunk.z())!=TripWorld.WOOD) break;
            n++;
        }
        if(n==0) return;
        double dx=c.x()+.5-w.x,dz=c.z()+.5-w.z;
        int dir=Math.abs(dx)>Math.abs(dz)?(dx>=0?0:1):(dz>=0?2:3);
        trees.add(new Tree(c,dir,n,0));
    }
    void tip(TripWorld w,TripWorld a,TripWorld b) {
        for(var it=trees.listIterator();it.hasNext();) {
            var tree=it.next();
            var base=tree.base;
            int length=tree.length;
            if(tree.age==0) {
                // Detach on the next simulation tick, after the original mining transaction.
                for(int i=1;i<=length;i++) {
                    var trunk=Runoff.shift(base,0,i,0);
                    if(w.tile(trunk)!=TripWorld.WOOD || w.edits.containsKey(trunk)) { length=i-1; break; }
                    change(w,trunk,0);
                }
                if(length==0) { it.remove(); continue; }
                for(int y=Math.max(1,length-5);y<=length+2;y++) for(int x=-2;x<=2;x++) for(int z=-2;z<=2;z++) {
                    var leaf=Runoff.shift(base,x,y,z);
                    if(w.inside(leaf) && !w.edits.containsKey(leaf) && w.tile(leaf)==TripWorld.LEAVES &&
                       w.landscape.tree(leaf.x(),leaf.y(),leaf.z())==TripWorld.LEAVES) change(w,leaf,0);
                }
            }
            if(tree.age<30) {
                it.set(new Tree(base,tree.dir,length,tree.age+1));
                continue;
            }
            // Rest each log on the first support. A wall stops the trunk and piles the remaining logs.
            int reach=0;
            for(int i=1;i<=length;i++) {
                var next=Runoff.shift(base,tree.dx()*i,0,tree.dz()*i);
                if(!w.inside(next) || w.tile(next)!=0 || occupied(a,b,next)) break;
                reach=i;
            }
            for(int i=1;i<=length;i++) {
                int d=Math.min(i,reach);
                var dest=Runoff.shift(base,tree.dx()*d,0,tree.dz()*d);
                while(dest.y()>w.minY+1 && w.tile(Runoff.shift(dest,0,-1,0))==0 &&
                      !occupied(a,b,Runoff.shift(dest,0,-1,0))) dest=Runoff.shift(dest,0,-1,0);
                while(w.inside(dest) && (w.tile(dest)!=0 || occupied(a,b,dest) || w.meadow.occupied(dest) ||
                    w.piles.containsKey(dest))) dest=Pieces.above(dest);
                if(w.inside(dest)) change(w,dest,TripWorld.WOOD);
            }
            it.remove();
        }
    }
    void weather(TripWorld w,TripWorld p,TripWorld covered) {
        if(p==null || p.y<0) return;
        int bx=TripWorld.floor(p.x),bz=TripWorld.floor(p.z);
        for(int x=bx-6;x<=bx+6;x++) for(int z=bz-6;z<=bz+6;z++) {
            // Only skip columns already visited this pulse, even across a diagonal overlap.
            if(covered!=null && covered.y>=0 && Math.abs(x-TripWorld.floor(covered.x))<=6 &&
               Math.abs(z-TripWorld.floor(covered.z))<=6) continue;
            if(x<w.minX || x>w.maxX || z<w.minZ || z>w.maxZ || Storm.snowAt(w,x,z)<.2f) continue;
            int y=w.height(x,z)+1;
            var c=new TripWorld.Cell(x,y,z);
            if(w.tile(c)!=0 || w.tile(Runoff.shift(c,0,-1,0))==0 || w.water(x,y,z)) continue;
            while(y<=w.maxY && w.tile(new TripWorld.Cell(x,y,z))==0) y++;
            if(y<=w.maxY || snow.size()>=2048 && !snow.containsKey(c)) continue;
            int n=snow.getOrDefault(c,0);
            if(n<4) { snow.put(c,n+1); w.runoff.dirty.add(c); }
        }
    }
    void climate(TripWorld w,TripWorld a,TripWorld b) {
        if(Seasons.winter(w)<.5) {
            for(var it=snow.entrySet().iterator();it.hasNext();) {
                var e=it.next();
                w.runoff.dirty.add(e.getKey());
                if(e.getValue()==1) it.remove(); else e.setValue(e.getValue()-1);
            }
        } else {
            weather(w,a,null);
            weather(w,b,a);
        }
    }
    void heat(TripWorld w,TripWorld.Cell lava) {
        for(var d:Storm.offsets) {
            var c=Runoff.shift(lava,d[0],d[1],d[2]);
            if(Storm.fuel(w,c)) w.storm.ignite(w,c,0);
        }
    }
    void tick(TripWorld w,TripWorld a,TripWorld b) {
        changes.clear();
        if(w.meadow.ticks%4==0 && !falling.isEmpty()) gravity(w,a,b);
        tip(w,a,b);
        if(w.meadow.ticks%120==0) climate(w,a,b);
        for(var c:heatChecks) {
            if(w.tile(c)==TripWorld.CAMPFIRE) heat(w,c);
            if(Storm.fuel(w,c)) for(var d:Storm.offsets) {
                var n=Runoff.shift(c,d[0],d[1],d[2]);
                if(w.lava(n.x(),n.y(),n.z()) || w.tile(n)==TripWorld.CAMPFIRE) {
                    w.storm.ignite(w,c,0); break;
                }
            }
        }
        heatChecks.clear();
    }

    void write(DataOutput out) throws IOException {
        out.writeInt(falling.size());
        for(var c:falling) Runoff.put(out,c);
        out.writeInt(snow.size());
        for(var e:snow.entrySet()) { Runoff.put(out,e.getKey()); out.writeByte(e.getValue()); }
        out.writeInt(trees.size());
        for(var tree:trees) {
            Runoff.put(out,tree.base);
            out.writeByte(tree.dir); out.writeByte(tree.length); out.writeByte(tree.age);
        }
    }
    void read(DataInput in,TripWorld w) throws IOException {
        falling.clear();
        for(int n=StageE.size(in);n>0;n--) falling.add(Runoff.get(in,w));
        var before=new HashMap<>(snow);
        snow.clear();
        int count=StageE.size(in);
        if(count>2048) throw new IOException("Snow limit");
        while(count-->0) {
            var c=Runoff.get(in,w);
            int depth=in.readUnsignedByte();
            if(depth<1 || depth>4 || snow.put(c,depth)!=null) throw new IOException("Snow depth");
            if(!Objects.equals(before.remove(c),depth)) w.runoff.dirty.add(c);
        }
        w.runoff.dirty.addAll(before.keySet());
        trees.clear();
        count=StageE.size(in);
        if(count>16) throw new IOException("Tree limit");
        while(count-->0) {
            var tree=new Tree(Runoff.get(in,w),in.readUnsignedByte(),in.readUnsignedByte(),in.readUnsignedByte());
            if(tree.dir>3 || tree.length<1 || tree.length>10 || tree.age>30) throw new IOException("Tree motion");
            trees.add(tree);
        }
    }
}
