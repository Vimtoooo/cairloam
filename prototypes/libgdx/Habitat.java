import java.util.*;
import java.io.*;

final class Habitat {
    final RegionalFauna fauna=new RegionalFauna();

    int population(TripWorld w) {
        return w.stage.land.wildlife.actors.size()+otters.size()+fauna.animals.size();
    }

    // Transient wildlife never enters the target list used by the pasture trade.
    final List<Wildlife.Actor> otters=new ArrayList<>();

    static boolean sheltered(TripWorld w,TripWorld.Cell c) {
        if(c.y()<1 || !w.source(c) || w.runoff.placed.contains(c) || !safe(w,c) ||
           !w.water(c.x(),c.y()-1,c.z())) return false;
        for(var v:w.meadow.frontier.villages)
            if(Math.hypot(v.center.x()-c.x(),v.center.z()-c.z())<32) return false;
        var flow=w.runoff.current(w,c);
        if(Math.hypot(flow.x(),flow.z())>.03) return false;
        int wet=0;
        boolean margin=false;
        for(var d:Runoff.sides) {
            var n=Runoff.side(c,d);
            if(safe(w,n)) {
                wet++;
                if(w.tile(Runoff.shift(n,0,-1,0))!=0) margin=true;
            } else if(w.tile(n)!=0) margin=true;
        }
        return margin && wet>=2;
    }

    final Set<TripWorld.Cell> schools=new LinkedHashSet<>();

    final Set<TripWorld.Cell> refuges=new LinkedHashSet<>();
    private final Set<TripWorld.Cell> candidates=new LinkedHashSet<>();

    boolean feeding(TripWorld.Cell c) {
        return schools.contains(c) || refuges.contains(c);
    }

    void school(TripWorld.Cell c) {
        if(schools.size()>=8) return;
        for(var s:schools) if(Math.hypot(c.x()-s.x(),c.z()-s.z())<9) return;
        schools.add(c);
    }

    static boolean nearby(TripWorld p,TripWorld.Cell c) {
        return p!=null && Math.hypot(p.x-c.x(),p.z-c.z())<=32;
    }

    void discover(TripWorld w,TripWorld p) {
        if(p==null) return;
        int x=TripWorld.floor(p.x)+(int)(w.meadow.ticks%33)-16;
        if(x<w.minX || x>w.maxX) return;
        for(int z=TripWorld.floor(p.z)-16;z<=TripWorld.floor(p.z)+16;z++) {
            if(z<w.minZ || z>w.maxZ) continue;
            int y=w.landscape.waterLevel(x,z);
            if(y<1 || y<=w.height(x,z)+1) continue;
            var c=new TripWorld.Cell(x,y,z);
            if(!sheltered(w,c)) continue;
            school(c);
            if(otters.size()>=2 || population(w)>=120 ||
               otters.stream().anyMatch(a->a.range(p)<32 || Math.hypot(a.x-x,a.z-c.z())<32)) return;
            otters.add(new Wildlife.Actor(-1,c));
            return;
        }
    }

    // Rebuild from excavation evidence and a bounded wet route, never from bucket count.
    static boolean pocket(TripWorld w,TripWorld.Cell c) {
        // A short spill into a supported basin can feed fish below the lip.
        return w.depth(c)>=.4 && w.tile(c)==0 && w.tile(Pieces.above(c))==0 &&
            !w.water(c.x(),c.y()+1,c.z()) && w.water(c.x(),c.y()-1,c.z()) &&
            w.tile(Runoff.shift(c,0,-2,0))!=0;
    }

    boolean connected(TripWorld w,TripWorld.Cell c) {
        var under=Runoff.shift(c,0,-1,0);
        if(!Integer.valueOf(0).equals(w.edits.get(under)) || !pocket(w,c) ||
           w.source(c) && !w.runoff.placed.contains(c)) return false;
        boolean shallow=false,bank=false;
        for(var d:Runoff.sides) {
            var n=Runoff.side(c,d);
            if(w.tile(n)!=0) bank=true;
            if(safe(w,n) && w.tile(Runoff.shift(n,0,-1,0))!=0) shallow=true;
        }
        if(!shallow || !bank) return false;
        var seen=new HashSet<TripWorld.Cell>();
        seen.add(c);
        var queue=new ArrayDeque<TripWorld.Cell>();
        queue.add(c);
        for(int distance=1;distance<=12 && !queue.isEmpty();distance++) {
            for(int i=queue.size();i>0;i--) {
                var current=queue.remove();
                for(var d:Runoff.sides) {
                    var n=Runoff.side(current,d);
                    if(!seen.add(n) || !safe(w,n)) continue;
                    if(schools.contains(n)) return true;
                    queue.add(n);
                }
            }
        }
        return false;
    }

    void refresh(TripWorld w,TripWorld first,TripWorld second) {
        // Distant runoff can keep changing. Require this inlet to qualify on two scans.
        var previous=new HashSet<>(candidates);
        candidates.clear();
        refuges.clear();
        if(schools.isEmpty()) return;
        for(var e:w.edits.entrySet()) {
            if(e.getValue()!=0 || e.getKey().y()<0 || e.getKey().y()>=RiverMap.MAX_LEVEL) continue;
            var c=Pieces.above(e.getKey());
            if(!nearby(first,c) && !nearby(second,c) || !connected(w,c)) continue;
            if(candidates.stream().noneMatch(r->Math.hypot(r.x()-c.x(),r.z()-c.z())<5)) candidates.add(c);
            if(candidates.size()==4) break;
        }
        for(var c:candidates) if(previous.contains(c)) refuges.add(c);
    }

    void tick(TripWorld w,TripWorld first,TripWorld second) {
        schools.removeIf(c->!nearby(first,c) && !nearby(second,c) || !sheltered(w,c));
        refuges.removeIf(c->!pocket(w,c) || w.runoff.rebuild && !connected(w,c));
        otters.removeIf(a->Math.min(a.range(first),a.range(second))>40);
        discover(w,first);
        discover(w,second);
        if(w.meadow.ticks%30==0) refresh(w,first,second);
        for(var a:otters) swim(w,a,null);
        fauna.tick(w,first,second);
        observe(first);
        observe(second);
    }

    static boolean visible(TripWorld w,TripWorld.Cell c) {
        if(StageE.distance(w,c)>36) return false;
        float eye=(float)w.y+1.55f;
        return w.trace((float)w.x,eye,(float)w.z,(float)(c.x()+.5-w.x),
            (float)(c.y()+w.depth(c)-eye),(float)(c.z()+.5-w.z),.999f)==null;
    }

    TripWorld.Cell localRefuge(TripWorld w) {
        for(var c:refuges) if(visible(w,c)) return c;
        return null;
    }

    void observe(TripWorld p) {
        if(p==null) return;
        for(var a:otters) if(visible(p,cell(a))) p.stage.observe(StageE.OTTER);
        for(var c:schools) if(visible(p,c)) p.stage.observe(StageE.SCHOOL);
        if(localRefuge(p)!=null) {
            p.stage.observe(StageE.SCHOOL);
            p.stage.observe(StageE.REFUGE);
        }
    }

    String conditions(TripWorld w) {
        if(localRefuge(w)!=null) return "Refuge feeding";
        for(var c:schools) if(visible(w,c)) return "School feeding";
        return "No feeding in sight";
    }

    void write(DataOutput out) throws IOException {
        out.writeByte(refuges.size());
        for(var c:refuges) Runoff.put(out,c);
        out.writeByte(schools.size());
        for(var c:schools) Runoff.put(out,c);
        out.writeByte(otters.size());
        for(var a:otters) {
            Runoff.put(out,a.home);
            out.writeDouble(a.x); out.writeDouble(a.y); out.writeDouble(a.z); out.writeDouble(a.angle);
        }
        fauna.write(out);
    }

    void read(DataInput in,TripWorld w) throws IOException {
        refuges.clear();
        int inlets=in.readUnsignedByte();
        if(inlets>4) throw new IOException("Refuge limit");
        while(inlets-->0) refuges.add(Runoff.get(in,w));
        schools.clear();
        int sites=in.readUnsignedByte();
        if(sites>8) throw new IOException("School limit");
        while(sites-->0) schools.add(Runoff.get(in,w));
        otters.clear();
        int count=in.readUnsignedByte();
        if(count>2) throw new IOException("Otter limit");
        while(count-->0) {
            var a=new Wildlife.Actor(-1,Runoff.get(in,w));
            a.x=in.readDouble(); a.y=in.readDouble(); a.z=in.readDouble(); a.angle=in.readDouble();
            if(!Double.isFinite(a.x+a.y+a.z+a.angle) || !w.inside(cell(a))) throw new IOException("Otter position");
            otters.add(a);
        }
        fauna.read(in,w);
    }

    static TripWorld.Cell cell(Wildlife.Actor a) {
        return new TripWorld.Cell(TripWorld.floor(a.x),TripWorld.floor(a.y),TripWorld.floor(a.z));
    }

    static boolean safe(TripWorld w,TripWorld.Cell c) {
        if(w.depth(c)<.4 || w.tile(c)!=0 || w.tile(Pieces.above(c))!=0 ||
           w.water(c.x(),c.y()+1,c.z()) || w.runoff.current(w,c).fall()) return false;
        var under=Runoff.shift(c,0,-1,0);
        if(w.tile(under)==0 && w.depth(under)==0) return false;
        for(var d:Runoff.sides) {
            var n=Runoff.side(c,d);
            if(Runoff.open(w,n) && w.depth(n)==0 && Runoff.open(w,Runoff.shift(n,0,-1,0))) return false;
        }
        return true;
    }

    // Only retain the first edge. Recheck it while crossing, including after edits.
    static TripWorld.Cell next(TripWorld w,Wildlife.Actor a,TripWorld.Cell start,TripWorld flee) {
        var queue=new ArrayDeque<TripWorld.Cell>();
        var first=new HashMap<TripWorld.Cell,TripWorld.Cell>();
        queue.add(start);
        first.put(start,start);
        double best=-Double.MAX_VALUE;
        var step=start;
        while(!queue.isEmpty() && first.size()<80) {
            var c=queue.remove();
            for(var d:Runoff.sides) {
                var n=Runoff.side(c,d);
                if(first.containsKey(n) || !safe(w,n)) continue;
                first.put(n,c.equals(start)?n:first.get(c));
                queue.add(n);
                double dx=n.x()-start.x(),dz=n.z()-start.z();
                double range=Math.hypot(n.x()-a.home.x(),n.z()-a.home.z());
                double score=flee!=null?StageE.distance(flee,n):
                    Math.hypot(dx,dz)+.35*(dx*Math.cos(a.angle)+dz*Math.sin(a.angle))-2*Math.max(0,range-6);
                if(first.get(n).equals(a.previous)) score-=20;
                if(score>best) { best=score; step=first.get(n); }
            }
        }
        return step;
    }

    static void swim(TripWorld w,Wildlife.Actor a,TripWorld flee) {
        var c=cell(a);
        if(w.depth(c)==0 || w.tile(c)!=0 || w.water(c.x(),c.y()+1,c.z())) {
            a.step=null;
            int y=c.y();
            while(y>w.minY && w.tile(c)==0 && w.tile(new TripWorld.Cell(c.x(),y-1,c.z()))==0 && !w.water(c.x(),y,c.z())) y--;
            while(y<w.maxY && (w.tile(new TripWorld.Cell(c.x(),y,c.z()))!=0 || w.water(c.x(),y+1,c.z()))) y++;
            a.y=y;
            if(w.depth(cell(a))==0 || w.tile(cell(a))!=0) { a.previous=null; return; }
            c=cell(a);
        }
        if(a.step!=null && !safe(w,a.step)) a.step=c;
        if(a.step==null) {
            if(w.meadow.ticks%6!=0) return;
            if(flee==null) {
                long seed=Objects.hash(w.seed,a.home,a.kind);
                if(a.previous!=null && Math.floorMod(w.meadow.ticks+seed,173)<23) return;
                var random=new Random(seed+w.meadow.ticks*1000003L);
                a.angle+=random.nextDouble()*3-1.5;
            }
            a.step=next(w,a,c,flee);
            a.previous=c;
        }
        double dx=a.step.x()+.5-a.x,dz=a.step.z()+.5-a.z;
        double dist=Math.hypot(dx,dz),speed=flee==null?.015:.045;
        if(dist>0) {
            a.angle=Math.atan2(dz,dx);
            a.x+=dx*Math.min(1,speed/dist);
            a.z+=dz*Math.min(1,speed/dist);
        }
        if(dist<=speed) a.step=null;
    }
}
