import java.io.*;
import java.util.*;

/** Health and loot belong to the expedition, never to a client view. */
final class Combat {
    record Health(int hp,long until,float angle) {
        Health(int hp,long until) { this(hp,until,Float.NaN); }
    }
    record Response(double x,double y,double z,float red) {}
    static final Response NONE=new Response(0,0,0,0);
    // Scripted walkers keep their displacement relative to their normal route.
    // Free actors and hares consume the impulse directly into their own positions.
    static final class Momentum {
        double x,z,vx,vz,baseX,baseY,baseZ;
        void write(DataOutput out) throws IOException {
            for(double n:new double[]{x,z,vx,vz,baseX,baseY,baseZ}) out.writeDouble(n);
        }
        void read(DataInput in) throws IOException {
            x=in.readDouble(); z=in.readDouble(); vx=in.readDouble(); vz=in.readDouble();
            baseX=in.readDouble(); baseY=in.readDouble(); baseZ=in.readDouble();
            if(!Double.isFinite(x+z+vx+vz+baseX+baseY+baseZ) || Math.hypot(vx,vz)>.4)
                throw new IOException("Invalid momentum");
        }
    }
    final Map<Integer,Momentum> momentum=new HashMap<>();
    void push(TripWorld w,int id,double x,double y,double z) {
        var m=momentum.computeIfAbsent(id,k->new Momentum());
        m.baseX=x-m.x; m.baseY=y; m.baseZ=z-m.z;
        double angle=Math.atan2(z-w.z,x-w.x);
        double speed=Underground.boss(id)?.023:.17;
        m.vx=speed*Math.cos(angle); m.vz=speed*Math.sin(angle);
    }
    void advance(TripWorld w) {
        for(var it=momentum.entrySet().iterator();it.hasNext();) {
            var e=it.next();
            int id=e.getKey();
            var m=e.getValue();
            if(!wounds.containsKey(id)) { it.remove(); continue; }
            if(m.vx==0 && m.vz==0) continue;
            ReedHare hare=id<w.meadow.hares.length?w.meadow.hares[id]:null;
            Wildlife.Actor mob=null;
            if(id>=10000) for(var a:w.stage.land.wildlife.actors)
                if(Frontier.enemyId(a)==id) { mob=a; break; }
            double x=m.baseX+m.x,y=m.baseY,z=m.baseZ+m.z,r=.3,h=1.35;
            if(hare!=null) {
                x=hare.px(); y=hare.y+hare.hop(); z=hare.pz(); r=.21; h=.65;
            } else if(mob!=null) {
                x=mob.x; y=mob.y; z=mob.z;
                r=mob.kind==Wildlife.STONE?.37:.29;
                if(mob.kind==Wildlife.CRAB) h=.65;
            }
            double nx=x,nz=z;
            for(int i=0;i<4;i++) {
                if(GroundMotion.blocked(w,nx+m.vx/4,y,nz,r,h)) m.vx=0;
                if(GroundMotion.blocked(w,nx+m.vx/4,y,nz+m.vz/4,r,h)) m.vz=0;
                nx+=m.vx/4; nz+=m.vz/4;
            }
            if(hare!=null) hare.displace(nx,nz);
            else if(mob!=null) { mob.x=nx; mob.z=nz; }
            else { m.x=nx-m.baseX; m.z=nz-m.baseZ; }
            m.vx*=.84; m.vz*=.84;
            if(Math.hypot(m.vx,m.vz)<.004) {
                m.vx=m.vz=0;
                if(hare!=null || mob!=null) it.remove();
            }
        }
    }
    Response response(TripWorld w,int id,double x,double y,double z) {
        var hit=wounds.get(id);
        if(hit==null || !Float.isFinite(hit.angle)) return NONE;
        double t=Math.clamp((w.meadow.ticks-hit.until+12)/24.0,0,1);
        var m=momentum.get(id);
        float red=(float)((1-t)*(1-t)*(1+2*t));
        return m==null?(red==0?NONE:new Response(0,0,0,red)):new Response(m.x,0,m.z,red);
    }
    Frontier.Target shifted(TripWorld w,Frontier.Target a) {
        var r=response(w,key(a),a.x(),a.y(),a.z());
        return r==NONE?a:new Frontier.Target(a.id(),a.kind(),a.x()+r.x,a.y()+r.y,a.z()+r.z,a.label());
    }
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
        if(a!=null && Livestock.animal(a.kind())) return false;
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
            double dx=(a==null?h.px():a.x())-w.x,dz=(a==null?h.pz():a.z())-w.z;
            wounds.put(id,new Health(left,now+12,(float)Math.atan2(dz,dx)));
            push(w,id,w.x+dx,a==null?h.y:a.y()+(id==Frontier.GRAZER?.3:id==Frontier.PATROL?.59:0),w.z+dz);
            if (h!=null) h.fleeing=true;
            else if(kind==Frontier.ENEMY && id>=10000) {
                for(var mob:w.stage.land.wildlife.actors) if(Frontier.enemyId(mob)==id &&
                        (mob.kind==Wildlife.GOAT || Wildlife.hostile(mob.kind)) &&
                        GroundMotion.blocked(w,mob.x,mob.y-.001,mob.z,.29,.65)) mob.vy=.062;
            }
            return true;
        }
        wounds.remove(id);
        momentum.remove(id);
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
                    if(Wildlife.boss(mob.kind)) {
                        wounds.put(id,new Health(0,Long.MAX_VALUE));
                        w.stage.notice=mob.kind==Wildlife.ELDER?"Briar Elder defeated / open the shrine":"Kilnheart defeated / mine the gold-bound cache";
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
            out.writeInt(e.getKey()); var health=e.getValue();
            boolean directed=Float.isFinite(health.angle);
            var m=momentum.get(e.getKey());
            out.writeByte(health.hp|(directed?128:0)|(m==null?0:64)); out.writeLong(health.until);
            if(directed) out.writeFloat(health.angle);
            if(m!=null) m.write(out);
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
            float angle=Float.NaN;
            if(hp>=128) {
                hp-=128; angle=in.readFloat();
                if(!Float.isFinite(angle)) throw new IOException("Invalid impact");
            }
            if(hp>=64) {
                hp-=64;
                var m=new Momentum(); m.read(in); momentum.put(id,m);
            }
            if (id<0 || hp>(w.version>=TripWorld.UNDERGROUND && Underground.boss(id)?30:12) || until<0 || wounds.put(id,new Health(hp,until,angle))!=null) throw new IOException("Invalid health");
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
