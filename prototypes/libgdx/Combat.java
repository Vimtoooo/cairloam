import java.io.*;
import java.util.*;

/** Health and loot belong to the expedition, never to a client view. */
final class Combat {
    record Health(int hp,long until) {}
    final Map<Integer,Health> wounds=new HashMap<>();
    final Map<TripWorld.Cell,int[]> loot=new HashMap<>();
    static int key(Frontier.Target a) { return a.kind()==Pasture.YAK?303:a.id(); }
    boolean dead(int id) { return wounds.containsKey(id) && wounds.get(id).hp==0; }
    static int maximum(int kind) {
        return switch(kind) {
            case -1, Pasture.FINCH, Pasture.BEE -> 4;
            case Encounters.SENTINEL,Pasture.YAK -> 12;
            default -> 8;
        };
    }
    int hp(int id,int kind) { return wounds.containsKey(id)?wounds.get(id).hp:Underground.boss(id)?30:maximum(kind); }
    static int damage(TripWorld w) {
        return switch(w.bag.kind[w.hand]) {
            case TripWorld.CINDER_BLADE -> 9;
            case TripWorld.MACE -> 4;
            case TripWorld.RUBY_BLADE -> 5;
            case TripWorld.STAR_BLADE -> 7;
            case TripWorld.SWORD -> 4;
            case TripWorld.SPEAR,TripWorld.BOW -> 3;
            default -> 1;
        };
    }
    static double peer(TripWorld w,double yaw,double pitch,double x,double y,double z,boolean crouched) {
        double dx=Math.cos(yaw)*Math.cos(pitch),dy=Math.sin(pitch),dz=Math.sin(yaw)*Math.cos(pitch);
        double eye=w.y+(w.crouched?.78:1.6);
        double rx=x-w.x,rz=z-w.z;
        double t=rx*dx+rz*dz+(y+(crouched?.55:.9)-eye)*dy;
        if (t<=0 || t>Math.max(3,Frontier.reach(w)) || Math.hypot(rx-t*dx,rz-t*dz)>.45 ||
                eye+t*dy<y || eye+t*dy>y+(crouched?1.2:1.9)) return Double.POSITIVE_INFINITY;
        return w.trace((float)w.x,(float)eye,(float)w.z,(float)dx,(float)dy,(float)dz,(float)t)==null ?
            t : Double.POSITIVE_INFINITY;
    }
    static boolean duel(TripWorld w,TripWorld other,double yaw,double pitch) {
        if (!w.rules().pvp() || other.graceTicks>0 ||
            !Double.isFinite(peer(w,yaw,pitch,other.x,other.y,other.z,other.crouched))) return false;
        if (Frontier.reach(w)>0 && !Frontier.armed(w)) return false;
        other.deflect("Player",w.x,w.z);
        return true;
    }
    boolean hit(TripWorld w,Frontier.Target a,ReedHare h) {
        int id=a==null?h.id:key(a),kind=a==null?-1:a.kind();
        long now=w.meadow.ticks;
        var old=wounds.get(id);
        if (old!=null && (old.hp==0 || now<old.until) || h!=null && !h.alive()) return false;
        var frontier=w.meadow.frontier;
        if (kind==Frontier.ENEMY && id>=10000 && w.stage.land.wildlife.actors.stream().noneMatch(m->Frontier.enemyId(m)==id))
            return false;
        if(Underground.boss(id) && w.stage.land.wildlife.actors.stream()
                .noneMatch(m->Frontier.enemyId(m)==id && m.charge<0)) {
            w.stage.notice="Armored / sidestep the blast first";
            return false;
        }
        if (kind>=Encounters.BURROW && frontier.encounters.mobs.stream().noneMatch(m->m.id==id && m.exposed())) {
            w.stage.notice="Armored / dodge first"; return false;
        }
        if (Frontier.reach(w)>0 && !Frontier.armed(w)) return false;
        int left=Math.max(0,hp(id,kind)-damage(w));
        w.stage.notice=left+" HP";
        if (left>0) {
            wounds.put(id,new Health(left,now+12));
            if (h!=null) h.fleeing=true;
            return true;
        }
        wounds.remove(id);
        if (h!=null) {
            h.returnsAt=now+10800;
            drop(h.px(),h.y,h.pz(),TripWorld.RAW_MEAT,1);
        } else if (kind>=Encounters.BURROW) {
            frontier.encounters.mobs.removeIf(m->m.id==id);
            w.stage.sightings|=1<<Encounters.page(kind);
        } else if (kind==Frontier.ENEMY) {
            if (id>=Frontier.GRAZER && id<Frontier.PATROL+TripWorld.Patrol.values().length) {
                wounds.put(id,new Health(0,now+10800));
                if (id==Frontier.GRAZER) drop(a.x(),a.y()+.3,a.z(),TripWorld.RAW_MEAT,1);
            } else {
                for (var it=w.stage.land.wildlife.actors.iterator();it.hasNext();) {
                    var mob=it.next();
                    if (Frontier.enemyId(mob)!=id) continue;
                    if(mob.kind==Wildlife.KILN) {
                        wounds.put(id,new Health(0,Long.MAX_VALUE));
                        w.stage.notice="Kilnheart defeated / mine the gold-bound cache";
                    }
                    if (mob.kind==Wildlife.CRAB) drop(a.x(),a.y(),a.z(),TripWorld.COAL,1);
                    if (mob.kind==Wildlife.DUCK || mob.kind==Wildlife.GOAT) drop(a.x(),a.y(),a.z(),TripWorld.RAW_MEAT,1);
                    it.remove();
                    break;
                }
            }
        } else {
            wounds.put(id,new Health(0,now+10800));
            if (kind==Pasture.RAM || kind==Pasture.YAK) drop(a.x(),a.y(),a.z(),TripWorld.RAW_MEAT,1);
            if (kind==Pasture.YAK) {
                var p=frontier.pasture;
                if (p.fitted) drop(a.x(),a.y(),a.z(),TripWorld.PANNIERS,1);
                if (p.cargo!=0) drop(a.x(),a.y(),a.z(),p.cargo>>>8,p.cargo&255);
                p.cargo=0; p.fitted=false;
            }
        }
        return true;
    }
    void drop(double x,double y,double z,int item,int count) {
        var cell=new TripWorld.Cell(TripWorld.floor(x),TripWorld.floor(y),TripWorld.floor(z));
        loot.computeIfAbsent(cell,c->new int[TripWorld.BLOCK_NAMES.length])[item]+=count;
    }
    long waitUntil;
    void collect(TripWorld w) {
        if (w==null || w.meadow.ticks<waitUntil || loot.isEmpty()) return;
        loot.entrySet().removeIf(e->{
            var c=e.getKey();
            if (Math.abs(w.y-c.y())>1 || Math.hypot(w.x-c.x()-.5,w.z-c.z()-.5)>1.25) return false;
            int[] stack=e.getValue();
            boolean empty=true;
            for (int i=1;i<stack.length;i++) if (stack[i]>0) {
                stack[i]-=w.bag.add(i,stack[i]);
                if (stack[i]>0) empty=false;
            }
            w.selectSlot(w.hand);
            return empty;
        });
    }
    void write(DataOutput out) throws IOException {
        out.writeInt(wounds.size());
        for (var e:wounds.entrySet()) {
            out.writeInt(e.getKey()); out.writeByte(e.getValue().hp); out.writeLong(e.getValue().until);
        }
        out.writeInt(loot.size());
        for (var e:loot.entrySet()) {
            Runoff.put(out,e.getKey());
            for (int k=1;k<e.getValue().length;k++) if (e.getValue()[k]>0) {
                out.writeByte(k); out.writeInt(e.getValue()[k]);
            }
            out.writeByte(0);
        }
    }
    void read(DataInput in,TripWorld w) throws IOException {
        int count=StageE.size(in);
        for (int i=0;i<count;i++) {
            int id=in.readInt(),hp=in.readUnsignedByte(); long until=in.readLong();
            if (id<0 || hp>(w.version>=TripWorld.UNDERGROUND && Underground.boss(id)?30:12) || until<0 || wounds.put(id,new Health(hp,until))!=null) throw new IOException("Invalid health");
        }
        count=StageE.size(in);
        for (int i=0;i<count;i++) {
            var c=Runoff.get(in,w);
            int[] items=new int[TripWorld.BLOCK_NAMES.length];
            if (loot.put(c,items)!=null) throw new IOException("Duplicate pickup");
            for (int k;(k=in.readUnsignedByte())!=0;) {
                if (k>=items.length || items[k]!=0 || (items[k]=in.readInt())<=0) throw new IOException("Invalid pickup");
            }
        }
    }
}
