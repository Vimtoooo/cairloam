import java.io.*;
import java.util.*;

/** A resident walks one village lane at a time. Only the host advances work. */
final class Resident {
    static final int STEP=24;
    final Frontier.Village town;
    final int role;
    TripWorld.Cell cell,next;
    int progress;
    long worked=-1;

    Resident(Frontier.Village town,int role) {
        this.town=town; this.role=role;
        cell=next=town.post(role,false);
    }
    double x() { return cell.x()+.5+(next.x()-cell.x())*progress/(double)STEP; }
    double z() { return cell.z()+.5+(next.z()-cell.z())*progress/(double)STEP; }
    float facing(TripWorld w) {
        if (!cell.equals(next)) return (float)-Math.toDegrees(Math.atan2(next.z()-cell.z(),next.x()-cell.x()));
        if (StageE.night(w)) return -90;
        if (Math.hypot(x()-w.x,z()-w.z)<4) return (float)-Math.toDegrees(Math.atan2(w.z-z(),w.x-x()));
        return role==Frontier.GROWER?90:-90;
    }

    enum Task { HOME, WORK, MARKET, MEET }
    Task task(TripWorld w) {
        int hour=w.timeOfDay/TripWorld.HOUR;
        if (StageE.night(w)) return Task.HOME;
        if (hour<8 || hour>=11 && hour<13 || hour>=15 && hour<17) return Task.WORK;
        return hour==13 || hour==18?Task.MEET:Task.MARKET;
    }
    TripWorld.Cell goal(TripWorld w) {
        int side=role==Frontier.GROWER?-town.side:town.side;
        int shift=(w.timeOfDay%TripWorld.HOUR)/450;
        return switch(task(w)) {
            case HOME -> town.post(role,true);
            case WORK -> role==Frontier.GROWER?town.at(side*(4+shift%3),1,-3):town.at(5*side,1,6);
            case MEET -> town.at(side,1,5*town.dock);
            case MARKET -> town.at(side*(5-shift%3),1,1);
        };
    }
    String label(TripWorld w) {
        String name=role==Frontier.GROWER?"Grower":"Smith";
        if (StageE.night(w)) return name+(cell.equals(goal(w))?" / Sleeping":" / Going home");
        String work=switch(task(w)) {
            case WORK -> role==Frontier.GROWER?"Tending":"Forging";
            case MEET -> "Meeting";
            default -> "Market";
        };
        if (role==Frontier.GROWER && w.version>=TripWorld.GALLERIES && town.supply(w.bag.kind[w.hand]))
            return town.project();
        if (role==Frontier.SMITH && w.beltTools && w.bag.kind[w.hand]==FieldBag.COPPER)
            return "1 cobalt bar / "+(w.crouched?"Swift pick":"Braced pick (crouch for speed)");
        if (role==Frontier.SMITH && w.meadow.frontier.vaults.size()>=2 && w.bag.kind[w.hand]==TripWorld.AMBER)
            return w.meadow.frontier.survey==0?"Smith / 1 amber for quarry survey":w.meadow.frontier.directions();
        int count=town.reputation>=2?4:2;
        String offer=role==Frontier.GROWER?"2 grain for "+count+" torches":"1 copper bar for "+count+" tiles";
        return name+" / "+work+" / "+(town.left[role]==0?"Sold out":offer+" / "+town.left[role]+" left");
    }
    boolean inBounds(TripWorld.Cell c) {
        return Math.abs(c.x()-town.center.x())<=9 && c.z()>=town.center.z()-7 &&
            c.z()<=town.center.z()+8 && c.y()==town.center.y()+1;
    }
    boolean open(TripWorld w,TripWorld.Cell c,TripWorld a,TripWorld b) {
        var neighbor=town.people[1-role];
        return inBounds(c) && !neighbor.cell.equals(c) && !neighbor.next.equals(c) &&
            (a==null || !a.overlaps(c)) && (b==null || !b.overlaps(c)) && StageE.clear(w,c);
    }

    // Bounded breadth-first search. Recheck the next step if a player builds across the path.
    TripWorld.Cell stepTo(TripWorld w,TripWorld.Cell goal,TripWorld a,TripWorld b) {
        if (!open(w,goal,a,b)) return cell;
        var queue=new ArrayDeque<TripWorld.Cell>();
        var first=new HashMap<TripWorld.Cell,TripWorld.Cell>();
        queue.add(cell); first.put(cell,cell);
        while (!queue.isEmpty()) {
            var here=queue.remove();
            for (var d:Runoff.sides) {
                var c=StageE.offset(here,d[0],0,d[1]);
                if (first.containsKey(c) || !open(w,c,a,b)) continue;
                var step=here.equals(cell)?c:first.get(here);
                if (c.equals(goal)) return step;
                first.put(c,step); queue.add(c);
            }
        }
        return cell;
    }
    void work(TripWorld w) {
        long day=w.meadow.ticks/TripWorld.DAY;
        if (worked==day) return;
        if (role==Frontier.GROWER) {
            boolean tended=false;
            TripWorld.Cell empty=null;
            for (int i=3;i<=7;i++) for (int j=-5;j<=-4;j++) {
                var c=town.at(-i*town.side,0,j);
                if (!Meadow.clear(w,c)) continue;
                var patch=w.meadow.patches.get(c);
                if (patch==null) {
                    if (empty==null && w.tile(c)==TripWorld.SOIL) empty=c;
                } else if (patch.kind()==TripWorld.GRAIN && patch.ready()>w.meadow.ticks) {
                    w.meadow.patches.put(c,new Meadow.Patch(patch.kind(),Math.max(w.meadow.ticks,patch.ready()-900)));
                    tended=true;
                } else if (Meadow.crop(patch.kind()) && patch.ready()>0) {
                    w.meadow.patches.put(c,new Meadow.Patch(patch.kind(),Math.max(0,patch.ready()-1800)));
                    tended=true;
                }
            }
            if (empty!=null && w.meadow.patches.size()<Meadow.LIMIT) {
                w.meadow.patches.put(empty,new Meadow.Patch(TripWorld.GRAIN,w.meadow.ticks+Meadow.GROW));
                tended=true;
            }
            if (!tended) return;
        } else {
            if (town.left[role]>=2 || w.tile(town.at(5*town.side+1,1,6))!=TripWorld.BENCH) return;
            town.left[role]=Math.min(2,town.left[role]+1);
        }
        worked=day;
    }
    void tick(TripWorld w,TripWorld a,TripWorld b) {
        if (cell.equals(next)) {
            if (w.meadow.ticks%12!=0) return;
            var dest=goal(w);
            if (cell.equals(dest)) {
                if (task(w)==Task.WORK && StageE.clear(w,cell)) work(w);
                return;
            }
            next=stepTo(w,dest,a,b);
            if (cell.equals(next)) return;
        }
        if (!open(w,next,a,b)) { next=cell; progress=0; return; }
        if (++progress==STEP) { cell=next; progress=0; }
    }
    void write(DataOutput out) throws IOException {
        for (var c:new TripWorld.Cell[]{cell,next}) {
            out.writeByte(c.x()-town.center.x()); out.writeByte(c.z()-town.center.z());
        }
        out.writeByte(progress); out.writeLong(worked);
    }
    void read(DataInput in) throws IOException {
        cell=town.at(in.readByte(),1,in.readByte());
        next=town.at(in.readByte(),1,in.readByte());
        progress=in.readUnsignedByte(); worked=in.readLong();
        int length=Math.abs(cell.x()-next.x())+Math.abs(cell.z()-next.z());
        if (!inBounds(cell) || !inBounds(next) || length>1 || progress>=STEP ||
            (progress==0)!=(length==0) || worked< -1) throw new IOException("Invalid resident");
    }
}
