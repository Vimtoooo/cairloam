import java.util.*;

/** A broken hull on the bank and a chest on the adjacent submerged shelf. */
record Barge(int id,TripWorld.Cell chest,int side,int bankY) {
    static List<Barge> sites(TripWorld w) {
        if(w.version<TripWorld.BARGES) return List.of();
        var result=new ArrayList<Barge>();
        var map=w.landscape.rivers;
        for(var spring:map.springs) {
            if(spring.radius()!=2) continue;
            var r=spring;
            for(int step=0;step<400 && !r.lake();step++) {
                var next=map.at(r.x()+r.dx(),r.z()+r.dz());
                if(next==null) break;
                boolean bend=next.dz()!=r.dz();
                r=next;
                if(!bend || r.radius()<3 || r.lake()) continue;
                var site=bank(w,r,result.size());
                if(site!=null) { result.add(site); break; }
            }
        }
        return List.copyOf(result);
    }
    static Barge bank(TripWorld w,RiverMap.Reach r,int id) {
        for(int sign:new int[]{1,-1}) {
            int z=r.z()+sign*(r.radius()-1),x=r.x(),level=r.level();
            var c=new TripWorld.Cell(x,level-1,z);
            if(!w.water(x,level,z) || !w.water(x,level-1,z) || w.water(x,level+1,z)) continue;
            int shore=z+3*sign,base=w.height(x,shore)+1;
            if(Math.abs(base-level)>3) continue;
            boolean free=true;
            for(int i=-3;i<=3;i++) {
                int y=w.height(x+i,shore);
                if(Math.abs(y+1-base)>1 || w.landscape.rivers.at(x+i,shore)!=null) free=false;
                for(int j=y+1;j<=base+3;j++) if(w.tile(new TripWorld.Cell(x+i,j,shore))!=0) free=false;
            }
            if(free) return new Barge(id,c,sign,base);
        }
        return null;
    }
    static Barge target(TripWorld w,double yaw,double pitch) {
        if(w.barges.isEmpty()) return null;
        double dx=Math.cos(yaw)*Math.cos(pitch),dz=Math.sin(yaw)*Math.cos(pitch),dy=Math.sin(pitch);
        for(var b:w.barges) {
            var c=b.chest;
            double x=c.x()+.5-w.x,z=c.z()+.5-w.z,y=c.y()+.4-w.y-(w.crouched?.78:1.6);
            double t=x*dx+y*dy+z*dz;
            if(t<=0 || t>5 || x*x+y*y+z*z-t*t>.24 || w.tile(c)!=0) continue;
            if(w.trace((float)w.x,(float)(w.y+(w.crouched?.78:1.6)),(float)w.z,
                    (float)dx,(float)dy,(float)dz,(float)t)==null) return b;
        }
        return null;
    }
    boolean empty(TripWorld w) { return (w.meadow.salvaged & 1<<id)!=0; }
    boolean claim(TripWorld w) {
        if(empty(w)) return false;
        var trial=new FieldBag();
        trial.copyFrom(w.bag);
        if(trial.add(TripWorld.BELL,1)!=1 || trial.add(TripWorld.CU_BAR,2)!=2 || trial.add(TripWorld.PLANKS,4)!=4) {
            w.stage.notice="Make room for the bell, bars and planks"; return false;
        }
        w.bag.copyFrom(trial);
        w.meadow.salvaged|=1<<id;
        w.stage.notice="Salvaged a brass bell, two copper bars and four planks";
        return true;
    }
}
