import java.io.*;
import java.util.*;

/** Directions run east, south, west, north. Bit 4 opens a door or raises a slab.
 * Bit 8 marks the top of a door or a doubled slab. */
final class Pieces {
    final Dynamics dynamics=new Dynamics();
    final Joinery builds=new Joinery();
    final Map<TripWorld.Cell,Integer> state=new HashMap<>();
    final Set<TripWorld.Cell> dirty=new HashSet<>();
    static final int OPEN=4, TOP=8;

    static boolean shaped(int k) { return k==TripWorld.FLOWER || k==TripWorld.RUG || k==TripWorld.BANNER || k==TripWorld.STAR || k==TripWorld.ROPE || k>=TripWorld.CHAIR && k<=TripWorld.SHELF || k==TripWorld.BED || k>=TripWorld.DOOR && k<=TripWorld.SLAB; }
    int at(TripWorld.Cell c) { return state.getOrDefault(c,0); }
    static TripWorld.Cell above(TripWorld.Cell c) { return new TripWorld.Cell(c.x(),c.y()+1,c.z()); }
    TripWorld.Cell other(TripWorld.Cell c) {
        return (at(c)&TOP)==0?above(c):new TripWorld.Cell(c.x(),c.y()-1,c.z());
    }
    boolean porous(int k,TripWorld.Cell c) {
        if(k==TripWorld.STAIRS && builds.parts.containsKey(c)) return builds.parts.get(c).porous();
        return k==TripWorld.FENCE || k==TripWorld.DOOR && (at(c)&OPEN)!=0;
    }

    record Box(float x,float y,float z,float a,float b,float d) {
        Box turn(int direction) {
            if ((direction&3)==0) return this;
            return new Box(1-d,y,x,1-z,b,a).turn((direction&3)-1);
        }
        boolean hit(TripWorld.Cell c,float[] p,float[] v,float range) {
            double lo=0,hi=range;
            float[] start={x+c.x(),y+c.y(),z+c.z()},end={a+c.x(),b+c.y(),d+c.z()};
            for (int i=0;i<3;i++) {
                if (v[i]==0) {
                    if (p[i]<start[i] || p[i]>end[i]) return false;
                } else {
                    double t=(start[i]-p[i])/v[i],u=(end[i]-p[i])/v[i];
                    lo=Math.max(lo,Math.min(t,u));
                    hi=Math.min(hi,Math.max(t,u));
                }
            }
            return lo<=hi;
        }
    }

    List<Box> boxes(TripWorld w,TripWorld.Cell c,int k) {
        if(k==TripWorld.STAIRS && builds.parts.containsKey(c)) return builds.parts.get(c).boxes();
        int s=at(c);
        return switch(k) {
            case TripWorld.RUG -> List.of(new Box(0,0,0,1,.06f,1));
            case TripWorld.BANNER -> List.of(new Box(.45f,0,.08f,.55f,1,.92f).turn(s));
            case TripWorld.FLOWER -> List.of(new Box(.46f,0,.46f,.54f,.42f,.54f),new Box(.27f,.38f,.27f,.73f,.62f,.73f));
            case TripWorld.STAR -> List.of(new Box(.2f,0,.2f,.8f,.14f,.8f),
                new Box(.44f,.14f,.44f,.56f,1,.56f),
                new Box(.1f,.6f,.44f,.9f,.72f,.56f),new Box(.44f,.6f,.1f,.56f,.72f,.9f),
                new Box(.32f,.48f,.32f,.68f,.84f,.68f));
            case TripWorld.ROPE -> List.of(new Box(.83f,0,.14f,.93f,1,.22f).turn(s),
                new Box(.83f,0,.78f,.93f,1,.86f).turn(s),
                new Box(.8f,.19f,.1f,.91f,.29f,.9f).turn(s),new Box(.8f,.69f,.1f,.91f,.79f,.9f).turn(s));
            case TripWorld.DOOR -> List.of(((s&OPEN)==0?new Box(0,0,0,.14f,1,1):
                new Box(0,0,0,1,1,.14f)).turn(s));
            case TripWorld.WINDOW -> List.of(new Box(.42f,0,0,.58f,1,1).turn(s));
            case TripWorld.STAIRS -> List.of(new Box(0,0,0,1,.5f,1),new Box(.5f,.5f,0,1,1,1).turn(s));
            case TripWorld.CHAIR -> List.of(new Box(.1f,.4f,.1f,.9f,.52f,.9f),
                new Box(.75f,.52f,.1f,.9f,1,.9f).turn(s),new Box(.28f,0,.28f,.72f,.4f,.72f));
            case TripWorld.LOW_TABLE -> List.of(new Box(0,.56f,0,1,.7f,1),
                new Box(.08f,0,.08f,.22f,.56f,.22f),new Box(.78f,0,.08f,.92f,.56f,.22f),
                new Box(.08f,0,.78f,.22f,.56f,.92f),new Box(.78f,0,.78f,.92f,.56f,.92f));
            case TripWorld.SHELF -> List.of(new Box(.49f,.45f,0,1,.56f,1).turn(s),
                new Box(.8f,.21f,.1f,1,.45f,.21f).turn(s),new Box(.8f,.21f,.79f,1,.45f,.9f).turn(s));
            // The step and landing grid resolves surfaces in half blocks.
            case TripWorld.BED -> List.of(new Box(0,0,0,1,.5f,1));
            case TripWorld.SLAB -> List.of(new Box(0,s==OPEN?.5f:0,0,1,s==0?.5f:1,1));
            case TripWorld.FENCE -> {
                var rails=new ArrayList<Box>();
                rails.add(new Box(.38f,0,.38f,.62f,1,.62f));
                for (int[] dir:Runoff.sides) {
                    var n=new TripWorld.Cell(c.x()+dir[0],c.y(),c.z()+dir[1]);
                    if (w.tile(n)==0) continue;
                    int turn=dir[0]>0?0:dir[0]<0?2:dir[1]>0?1:3;
                    for (float y:new float[]{.27f,.71f})
                        rails.add(new Box(.5f,y,.43f,1,y+.17f,.57f).turn(turn));
                }
                yield rails;
            }
            default -> List.of(new Box(0,0,0,1,1,1));
        };
    }
    boolean solid(TripWorld w,TripWorld.Cell c,double x,double y,double z,double height) {
        int k=w.tile(c);
        if (k==TripWorld.ROPE || k==TripWorld.TORCH || k==TripWorld.CHALK) return false;
        if (!shaped(k)) return k!=0;
        for (var b:boxes(w,c,k))
            if (x+.3>c.x()+b.x && x-.3<c.x()+b.a && y+height>c.y()+b.y &&
                y<c.y()+b.b && z+.3>c.z()+b.z && z-.3<c.z()+b.d) return true;
        return false;
    }

    boolean toggleDoor(TripWorld w,TripWorld.Cell c,TripWorld first,TripWorld peer) {
        var n=other(c);
        if (first!=null && (first.overlaps(c)||first.overlaps(n))||peer!=null && (peer.overlaps(c)||peer.overlaps(n))) return false;
        for (var part:List.of(c,n)) {
            state.put(part,at(part)^OPEN);
            dirty.add(part);
            w.runoff.edit(part,porous(TripWorld.DOOR,part)?0:TripWorld.DOOR);
        }
        return true;
    }

    boolean interact(TripWorld w,TripWorld.Cell c,TripWorld peer) {
        int k=w.tile(c);
        if (k==TripWorld.DOOR && !w.crouched) {
            return toggleDoor(w,c,w,peer);
        }
        if (k==TripWorld.SLAB && w.bag.kind[w.hand]==k && at(c)!=TOP && !w.overlaps(c)
                && (peer==null || !peer.overlaps(c))) {
            state.put(c,TOP);
            dirty.add(c);
            w.bag.take(k,1,w.hand);
            return true;
        }
        return false;
    }

    void write(DataOutput out) throws IOException {
        out.writeInt(~state.size());
        builds.write(out);
        dynamics.write(out);
        for (var e:state.entrySet()) { Runoff.put(out,e.getKey()); out.writeByte(e.getValue()); }
    }
    void read(DataInput in,TripWorld w) throws IOException {
        int count=in.readInt();
        if(count<0) { count=~count; builds.read(in,w); dynamics.read(in,w); }
        else { builds.parts.clear(); builds.plan.clear(); }
        if (count<0 || count>w.edits.size()) throw new IOException("Structure size");
        var next=new HashMap<TripWorld.Cell,Integer>();
        for (int i=0;i<count;i++) {
            var c=Runoff.get(in,w);
            int s=in.readUnsignedByte(),k=w.tile(c);
            if ((k!=TripWorld.CHALK && k!=TripWorld.TORCH && !shaped(k)) || s>15 || (k==TripWorld.CHALK?s>11:k==TripWorld.TORCH?s>4:k==TripWorld.SLAB?s!=0 && s!=4 && s!=8:k!=TripWorld.DOOR && s>3)
                || next.put(c,s)!=null) throw new IOException("Structure state");
            if (!Objects.equals(state.get(c),s)) dirty.add(c);
        }
        state.clear();
        state.putAll(next);
        for (var e:state.entrySet()) if (w.tile(e.getKey())==TripWorld.DOOR) {
            var n=other(e.getKey());
            if (w.tile(n)!=TripWorld.DOOR || at(n)!=(e.getValue()^TOP)) throw new IOException("Door pair");
        }
    }
}
