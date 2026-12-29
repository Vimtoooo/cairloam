import java.io.*;
import java.util.*;

/** Keys are the supporting floor blocks. A cart occupies exactly one track. */
final class Freight {
    static final int[][] STEP={{1,0},{0,1},{-1,0},{0,-1}};
    static class Cart {
        int cargo, direction=-1;
    }
    static class Track {
        Cart cart;
        int axis, route=-1;
        boolean plate,bell;
        TripWorld.Cell partner;
        long arrival=-1;
        boolean lit(long now) { return arrival>=0 && now-arrival<120; }
    }
    final Map<TripWorld.Cell,Track> rails=new LinkedHashMap<>();
    int revision;
    long discovered;
    boolean hasState() { return discovered!=0 || !rails.isEmpty(); }
    static boolean ore(int k) { return k>=TripWorld.COAL && k<=TripWorld.STARSTEEL || k==TripWorld.COPPER || k==TripWorld.COBALT || k==TripWorld.STONE; }
    static int location(TripWorld.Cell c) { return (c.x()&2047)<<21 | (c.z()&2047)<<10 | (c.y()&1023); }
    static int facing(double yaw) { return (int)Math.round(yaw*2/Math.PI)&3; }
    boolean handles(TripWorld w,TripWorld.Cell c) {
        return c!=null && w.version>=TripWorld.GALLERIES && (rails.containsKey(c) ||
            w.crouched && w.bag.kind[w.hand]==TripWorld.CU_BAR && StageE.clear(w,Pieces.above(c)));
    }
    static boolean pier(TripWorld w,TripWorld.Cell c) {
        if(w.tile(c)!=TripWorld.PLANKS) return false;
        for(var d:STEP) for(int y=-1;y<=1;y++)
            if(w.water(c.x()+d[0],c.y()+y,c.z()+d[1])) return true;
        return false;
    }
    String hint(TripWorld.Cell c) {
        Track t=rails.get(c);
        if (t==null) return "Lay rail";
        if (t.route>=0) return "Exit "+new String[]{"east","south","west","north"}[t.route]+" / torch resets";
        if(t.bell) return "Ferry bell / crouch empty to take";
        if(t.partner!=null) return "Ferry station / use a brass bell";
        if (t.plate) return t.cart==null?"Station ready":"Cart arrived";
        if (t.cart==null) return "Box for cart / crouch empty to lift rail";
        return "Cargo "+(t.cart.cargo&255)+" / ore to load / empty to push / crouch empty to collect";
    }
    void use(TripWorld w,TripWorld.Cell c,double yaw) {
        if (!handles(w,c)) return;
        Track t=rails.get(c);
        int k=w.bag.kind[w.hand];
        var boat=Skiff.aboard(w);
        if(boat!=null && boat.pilot==w.seat && boat.cargo!=0 && k==0) {
            if(t==null || t.cart==null || t.cart.cargo!=0 || t.cart.direction!=-1 ||
                w.meadow.ticks<boat.movingUntil || !pier(w,c) ||
                Math.hypot(boat.x-c.x()-.5,boat.z-c.z()-.5)>3.5 || Math.abs(boat.y-c.y()-1)>1.4) {
                w.stage.notice="Stop at an empty pier cart"; return;
            }
            t.cart.cargo=boat.cargo;
            boat.cargo=0;
            revision++;
            return;
        }
        if (t==null) {
            if (rails.size()>=512) return;
            w.bag.take(k,1,w.hand);
            t=new Track(); t.axis=facing(yaw)&1; rails.put(c,t);
        } else if(k==TripWorld.BELL && !t.bell && t.plate && pier(w,c)) {
            w.bag.take(k,1,w.hand); t.bell=true;
        } else if(t.bell && k==0 && w.crouched) {
            if(w.bag.add(TripWorld.BELL,1)!=1) return;
            t.bell=false;
        } else if (k==TripWorld.TORCH) {
            t.route=t.route==facing(yaw)?-1:facing(yaw);
        } else if (k==TripWorld.PLANKS) {
            if(t.bell) { w.stage.notice="Take down the bell first"; return; }
            if(t.plate) Ferry.unlink(w,c);
            t.plate=!t.plate;
        } else if (t.cart==null) {
            if (k==TripWorld.BOX) { w.bag.take(k,1,w.hand); t.cart=new Cart(); }
            else if (k==0 && w.crouched && w.bag.add(TripWorld.CU_BAR,1)==1) { Ferry.unlink(w,c); rails.remove(c); }
            else return;
        } else {
            Cart cart=t.cart;
            if (ore(k) && cart.cargo==0) {
                cart.cargo=w.bag.token(w.hand);
                w.bag.take(k,cart.cargo&255,w.hand);
            } else if (k==0 && !w.crouched) cart.direction=facing(yaw);
            else if (k==0 && cart.cargo!=0) {
                int count=cart.cargo&255;
                cart.cargo-=w.bag.add(cart.cargo>>>8,count);
                if ((cart.cargo&255)==0) cart.cargo=0;
            } else if (k==0 && w.bag.add(TripWorld.BOX,1)==1) t.cart=null;
            else return;
        }
        w.selectSlot(w.hand);
        revision=rails.isEmpty()?0:revision+1;
    }
    void tick(TripWorld w) {
        Set<Cart> moved=new HashSet<>();
        for (var entry:rails.entrySet()) {
            var c=entry.getKey();
            Track t=entry.getValue();
            Cart cart=t.cart;
            if (cart==null || !moved.add(cart)) continue;
            if (w.tile(c)==TripWorld.HOPPER && cart.cargo!=0) {
                cart.direction=-1;
                if (Workshop.insert(w,StageE.offset(c,0,-1,0),cart.cargo>>>8)) {
                    if ((--cart.cargo&255)==0) cart.cargo=0;
                    revision++;
                }
            } else if (cart.direction>=0) {
                if (t.route>=0) cart.direction=t.route;
                int[] d=STEP[cart.direction];
                for (int dy:new int[]{0,1,-1}) {
                    var to=StageE.offset(c,d[0],dy,d[1]);
                    Track next=rails.get(to);
                    if (next==null) continue;
                    if (next.cart==null && w.tile(Pieces.above(to))==0) {
                        next.cart=cart; t.cart=null;
                    }
                    break;
                }
                if (t.cart!=null) cart.direction=-1;
                revision++;
            }
        }
    }
    void signals(TripWorld w,TripWorld first,TripWorld second) {
        Map<TripWorld.Cell,Boolean> gates=new HashMap<>();
        for (var e:rails.entrySet()) if (e.getValue().plate) {
            for (int[] d:STEP) {
                var door=StageE.offset(e.getKey(),d[0],1,d[1]);
                if (w.tile(door)==TripWorld.DOOR && (w.pieces.at(door)&Pieces.TOP)==0)
                    gates.merge(door,e.getValue().cart!=null,Boolean::logicalOr);
            }
        }
        for (var e:gates.entrySet()) {
            var c=e.getKey();
            if (((w.pieces.at(c)&Pieces.OPEN)!=0)!=e.getValue())
                w.pieces.toggleDoor(w,c,first,second);
        }
    }
    void write(DataOutput out) throws IOException {
        out.writeShort(revision); out.writeShort(rails.size() | (discovered==0?0:32768));
        if(discovered!=0) out.writeLong(discovered);
        for (var entry:rails.entrySet()) {
            Runoff.put(out,entry.getKey());
            Track t=entry.getValue();
            out.writeByte(t.axis | (t.route+1)<<1 | (t.plate?16:0) | (t.bell?32:0) | (t.partner!=null?64:0));
            if(t.partner!=null) { Runoff.put(out,t.partner); out.writeLong(t.arrival); }
            out.writeBoolean(t.cart!=null);
            if (t.cart!=null) { out.writeShort(t.cart.cargo); out.writeByte(t.cart.direction); }
        }
    }
    void read(DataInput in,TripWorld w) throws IOException {
        revision=in.readUnsignedShort();
        int count=in.readUnsignedShort();
        if(w.version>=TripWorld.UNDERGROUND && (count&32768)!=0) {
            discovered=in.readLong();
            count&=32767;
        }
        if (count>512) throw new IOException("Too many rails");
        for (int i=0;i<count;i++) {
            var c=Runoff.get(in,w);
            Track t=new Track(); int flags=in.readUnsignedByte();
            t.axis=flags&1; t.route=((flags>>1)&7)-1; t.plate=(flags&16)!=0;
            t.bell=(flags&32)!=0;
            if((flags&64)!=0) { t.partner=Runoff.get(in,w); t.arrival=in.readLong(); }
            if (flags>127 || !t.plate && (t.bell || t.partner!=null) || t.arrival< -1 || t.route>3 || rails.put(c,t)!=null) throw new IOException("Invalid rail");
            if (in.readBoolean()) {
                Cart a=t.cart=new Cart();
                a.cargo=in.readUnsignedShort(); a.direction=in.readByte();
                if (a.direction< -1 || a.direction>3 || a.cargo!=0 && (!ore(a.cargo>>>8) ||
                    (a.cargo&255)<1 || (a.cargo&255)>FieldBag.LIMIT)) throw new IOException("Invalid cart");
            }
        }
        for(var e:rails.entrySet()) {
            var end=e.getValue().partner;
            if(end!=null && (end.equals(e.getKey()) || !rails.containsKey(end) || !e.getKey().equals(rails.get(end).partner)))
                throw new IOException("Broken ferry pair");
        }
    }
}
