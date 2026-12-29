import java.util.*;

final class Habitat {
    static TripWorld.Cell cell(Wildlife.Actor a) {
        return new TripWorld.Cell(TripWorld.floor(a.x),(int)a.y,TripWorld.floor(a.z));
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
            while(y>w.minY && w.tile(new TripWorld.Cell(c.x(),y-1,c.z()))==0 && !w.water(c.x(),y,c.z())) y--;
            while(y<w.maxY && (w.tile(new TripWorld.Cell(c.x(),y,c.z()))!=0 || w.water(c.x(),y+1,c.z()))) y++;
            a.y=y;
            if(w.depth(cell(a))==0 || w.tile(cell(a))!=0) return;
            c=cell(a);
        }
        if(a.step!=null && !safe(w,a.step)) a.step=c;
        if(a.step==null) {
            if(w.meadow.ticks%6!=0) return;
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
