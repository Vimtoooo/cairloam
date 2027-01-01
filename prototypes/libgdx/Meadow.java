import java.io.*;
import java.util.*;

/** One active-time clock and one set of resources per expedition, shared by both seats. */
final class Meadow {
    record Patch(int kind,long ready) {}
    final Map<TripWorld.Cell,Patch> patches=new LinkedHashMap<>();
    long ticks;
    final List<Skiff> skiffs=new ArrayList<>();
    int nextHull=1, salvaged;
    final Freight freight=new Freight();
    final Combat combat=new Combat();
    private final Map<TripWorld.Cell,Boolean> waterAccess=new HashMap<>();
    private int wetCount=-1;

    void invalidateIrrigation() { waterAccess.clear(); wetCount=-1; }
    final Frontier frontier=new Frontier();
    boolean settlement;
    ReedHare[] hares=new ReedHare[ReedHare.COUNT];

    // The player selects a visible hare or dropped portion. Terrain limits the interaction ray.
    ReedHare target(TripWorld w,double yaw,double pitch) {
        if (w.version<TripWorld.HOMESTEAD) return null;
        double eye=w.y+(w.crouched?.78:1.6);
        double dx=Math.cos(yaw)*Math.cos(pitch),dy=Math.sin(pitch),dz=Math.sin(yaw)*Math.cos(pitch);
        double best=Math.max(4,Frontier.reach(w));
        ReedHare nearest=null;
        for (var h:hares) {
            if (!h.alive() && !h.dropped) continue;
            var r=combat.response(w,h.id,h.px(),h.y,h.pz());
            double x=h.px()+r.x()-w.x,y=h.y+r.y()+(h.dropped?.16:.37+h.hop())-eye,z=h.pz()+r.z()-w.z;
            double t=dx*x+dy*y+dz*z;
            if (t<=0 || t>best || x*x+y*y+z*z-t*t>.18) continue;
            if (w.trace((float)w.x,(float)eye,(float)w.z,(float)dx,(float)dy,(float)dz,(float)t)!=null) continue;
            nearest=h;
            best=t;
        }
        return nearest;
    }

    int targetId(TripWorld w,double yaw,double pitch) {
        var h=target(w,yaw,pitch);
        return h==null ? -1 : h.id;
    }

    String prompt(TripWorld w,double yaw,double pitch) { return prompt(w,yaw,pitch,"H"); }
    String prompt(TripWorld w,double yaw,double pitch,String hunt) {
        var a=frontier.aim(w,yaw,pitch);
        if (a!=null) return hunt+"  "+a.label();
        var h=target(w,yaw,pitch);
        if (h==null) {
            if (w.version<TripWorld.GARDENS) return "";
            double eye=w.y+(w.crouched?.78:1.6);
            var hit=w.trace((float)w.x,(float)eye,(float)w.z,(float)(Math.cos(yaw)*Math.cos(pitch)),
                (float)Math.sin(pitch),(float)(Math.sin(yaw)*Math.cos(pitch)),5);
            if (hit!=null && Workshop.machine(w.tile(hit.cell()))) return Workshop.prompt(w,hit.cell());
            var p=hit==null?null:patches.get(hit.cell());
            if (p==null || !clear(w,hit.cell())) return "";
            boolean grain=p.kind==TripWorld.GRAIN && w.version>=TripWorld.KARST;
            if (!grain && !crop(p.kind)) return "";
            boolean ripe=grain ? ticks>=p.ready : p.ready==0;
            String status=ripe?"Ripe":w.bag.kind[w.hand]==TripWorld.COMPOST?"Use compost":"Growing";
            return (irrigated(w,hit.cell())?"Irrigated":"Dry soil")+"   /   "+status;
        }
        return hunt+"  "+h.action(w);
    }

    boolean feed(TripWorld w,ReedHare h) {
        if (!h.readyToFeed(w)) {
            w.stage.notice=h.action(w);
            return false;
        }
        int feed=w.bag.kind[w.hand];
        if (!h.tame) {
            h.tame=true;
            h.fleeing=false;
            w.stage.notice="Tamed / Feed two adults nearby";
        } else {
            ReedHare mate=null;
            for (var other:hares) if (other!=h && other.tame && other.fedUntil>ticks
                    && Math.abs(h.y-other.y)<=1 && Math.hypot(h.px()-other.px(),h.pz()-other.pz())<=5) {
                mate=other;
                break;
            }
            if (hares.length>=24) { w.stage.notice="Hare limit reached"; return false; }
            if (mate==null) {
                int seconds=feed==TripWorld.ROOT?60:30;
                h.fedUntil=ticks+seconds*60;
                w.stage.notice="Feed another tame adult nearby within "+seconds+"s";
            } else {
                ReedHare child=null;
                for (var side:Runoff.sides) {
                    var c=new TripWorld.Cell(h.x+side[0],h.y,h.z+side[1]);
                    if (!ReedHare.dry(w,c.x(),c.y(),c.z()) || occupied(c) || w.overlaps(c)) continue;
                    child=new ReedHare(hares.length);
                    child.tame=true; child.adultAt=ticks+7200;
                    child.x=c.x(); child.y=c.y(); child.z=c.z(); child.period=30;
                    break;
                }
                if (child==null) { w.stage.notice="Clear soil beside this hare"; return false; }
                hares=Arrays.copyOf(hares,hares.length+1);
                hares[child.id]=child;
                h.fedUntil=mate.fedUntil=0;
                h.coolUntil=mate.coolUntil=ticks+3600;
                w.stage.notice="Young reed hare born";
            }
        }
        w.bag.take(feed,1,w.hand);
        w.selectSlot(w.hand);
        return true;
    }

    boolean occupied(TripWorld.Cell cell) {
        for (var hare:hares) if (hare!=null && hare.occupies(cell)) return true;
        return frontier.pasture!=null && frontier.pasture.stock.occupied(cell);
    }

    void tick(TripWorld world,TripWorld first,TripWorld second) {
        ticks++;
        if (ticks%12==0 && !freight.rails.isEmpty()) {
            freight.tick(world);
            freight.signals(world,first,second);
        }
        combat.wounds.values().removeIf(v->v.hp()==0 && ticks>=v.until());
        combat.advance(world);
        combat.collect(first);
        combat.collect(second);
        if (world.version>=TripWorld.VILLAGES) frontier.tick(world,first,second);
        if (ticks%60==0 && !combat.wounds.isEmpty()) combat.wounds.keySet().removeIf(id->
            Underground.boss(id)?false:id>=10000 ? world.stage.land.wildlife.actors.stream().noneMatch(m->Frontier.enemyId(m)==id) :
            id>=1000 && frontier.encounters!=null && frontier.encounters.mobs.stream().noneMatch(m->m.id==id));
        if (wetCount!=world.runoff.wet.size()) {
            waterAccess.clear();
            wetCount=world.runoff.wet.size();
        }
        // Garden crops store remaining half-ticks so a dam never rounds away growth.
        for (var e:patches.entrySet()) {
            Patch p=e.getValue();
            // Grain saves an absolute deadline, unlike the half-ticks of garden vegetables.
            if (p.kind==TripWorld.GRAIN && world.version>=TripWorld.KARST && p.ready>ticks &&
                ticks%2==0 && waterAccess.computeIfAbsent(e.getKey(),c->irrigated(world,c))) {
                e.setValue(new Patch(p.kind,p.ready-1));
            } else if (crop(p.kind) && p.ready>0) {
                int growth=waterAccess.computeIfAbsent(e.getKey(),c->irrigated(world,c))?3:2;
                if (p.kind==TripWorld.SQUASH && frontier.pasture!=null && frontier.pasture.pollinated(e.getKey())) growth++;
                e.setValue(new Patch(p.kind,Math.max(0,p.ready-growth-Seasons.growth(world))));
            }
        }
        for (var hare:hares) hare.tick(world,first,second,ticks);
    }

    static boolean plantableProduce(int k) { return k==TripWorld.MAIZE || k==TripWorld.CLOVER; }
    static boolean crop(int k) { return plantableProduce(k) || k==TripWorld.BEAN || k==TripWorld.ROOT || k==TripWorld.SQUASH; }
    static boolean seed(int k) { return plantableProduce(k) || k==TripWorld.SEED || k==TripWorld.BEAN_SEED || k==TripWorld.ROOT_SEED || k==TripWorld.SQUASH_SEED; }
    static int gardenTime(int k) {
        return switch(k) {
            case TripWorld.CLOVER -> 7200;
            case TripWorld.BEAN -> 10800;
            case TripWorld.ROOT,TripWorld.MAIZE -> 14400;
            case TripWorld.SQUASH -> 18000;
            default -> throw new IllegalArgumentException("Unknown garden crop");
        };
    }
    static boolean irrigated(TripWorld w,TripWorld.Cell c) {
        if (c.y()>w.maxY) return false;
        var seen=new HashSet<TripWorld.Cell>();
        var queue=new ArrayDeque<TripWorld.Cell>();
        seen.add(c); queue.add(c);
        for (int step=0;step<4;step++) for (int i=queue.size();i>0;i--) {
            var cell=queue.remove();
            for (var side:Runoff.sides) {
                var next=StageE.offset(cell,side[0],0,side[1]);
                if (!seen.add(next)) continue;
                if (w.water(next.x(),next.y(),next.z())) return true;
                if (w.tile(next)==TripWorld.SOIL && w.tile(Pieces.above(next))==0) queue.add(next);
            }
        }
        return false;
    }

    private void populateHares(TripWorld w) {
        for (int i=0;i<hares.length;i++) {
            hares[i]=new ReedHare(i);
            hares[i].spawn(w);
        }
    }
    static final int LIMIT=256, GROW=5400;

    void populate(TripWorld w) {
        if (w.version<TripWorld.HOMESTEAD) return;
        settlement=w.version>=TripWorld.SETTLEMENT;
        populateHares(w);
        var rng=new Random(w.seed);
        if (w.version>=TripWorld.DISTRICTS) {
            var wild=new Random(w.seed+1759L);
            int beans=0,roots=0;
            for (int i=0;i<2400 && (beans<44 || roots<44);i++) {
                int x=wild.nextInt(-480,481),z=wild.nextInt(-480,481);
                var c=new TripWorld.Cell(x,w.height(x,z),z);
                String region=w.landscape.at(x,z).region();
                if (!clear(w,c) || patches.containsKey(c)) continue;
                if (region.equals("Reedfen") && beans<44) { patches.put(c,new Patch(TripWorld.BEAN_SEED,0)); beans++; }
                if (region.equals("Windscar") && roots<44) { patches.put(c,new Patch(TripWorld.ROOT_SEED,0)); roots++; }
            }
        }
        int berries=0,caps=0;
        for (int i=0;i<1800 && (berries<18 || caps<12);i++) {
            int x=rng.nextInt(49)-24,z=(rng.nextBoolean()?1:-1)*(3+rng.nextInt(15));
            var c=new TripWorld.Cell(x,w.height(x,z),z);
            if (!clear(w,c) || patches.containsKey(c)) continue;
            boolean canopy=false;
            for (int dy=2;dy<=9;dy++)
                if (w.tile(new TripWorld.Cell(x,c.y()+dy,z))==TripWorld.LEAVES) canopy=true;
            if (canopy ? caps>=12 : berries>=18) continue;
            int kind=canopy ? TripWorld.MUSHROOM : berries%3==2 ? TripWorld.SEED : TripWorld.BERRIES;
            patches.put(c,new Patch(kind,0));
            if (canopy) caps++; else berries++;
        }
        if (w.version>=TripWorld.GARDENS) {
            var squash=new Random(w.seed+4217L);
            int count=0;
            for (int i=0;i<500 && count<12;i++) {
                int x=squash.nextInt(-24,25),z=squash.nextInt(-18,19);
                var c=new TripWorld.Cell(x,w.height(x,z),z);
                if (w.tile(c)==TripWorld.SOIL && clear(w,c) && !patches.containsKey(c)) {
                    patches.put(c,new Patch(TripWorld.SQUASH_SEED,0)); count++;
                }
            }
        }
    }

    static boolean clear(TripWorld w,TripWorld.Cell c) {
        var above=new TripWorld.Cell(c.x(),c.y()+1,c.z());
        return (w.tile(c)==TripWorld.SOIL || w.tile(c)==TripWorld.SLATE || w.tile(c)==TripWorld.CLAY) && w.inside(above) && w.tile(above)==0
            && !w.water(c.x(),c.y()+1,c.z());
    }

    boolean handles(TripWorld w,TripWorld.Cell c) {
        return w.version>=TripWorld.HOMESTEAD && (patches.containsKey(c)
            || seed(w.bag.kind[w.hand]) && w.tile(c)==TripWorld.SOIL);
    }

    boolean gather(TripWorld w,TripWorld.Cell c) {
        if (!clear(w,c)) return false;
        var patch=patches.get(c);
        if (patch==null) {
            int k=w.bag.kind[w.hand];
            if (!seed(k) || plantableProduce(k) && w.version<TripWorld.KARST ||
                k==TripWorld.SQUASH_SEED && w.version<TripWorld.GARDENS || w.tile(c)!=TripWorld.SOIL || patches.size()>=LIMIT) return false;
            w.bag.take(k,1,w.hand);
            int plant=switch(k) {
                case TripWorld.SEED -> TripWorld.GRAIN;
                case TripWorld.BEAN_SEED -> TripWorld.BEAN;
                case TripWorld.SQUASH_SEED -> TripWorld.SQUASH;
                case TripWorld.ROOT_SEED -> TripWorld.ROOT;
                default -> k;
            };
            patches.put(c,new Patch(plant,plant==TripWorld.GRAIN?ticks+GROW:gardenTime(plant)));
            w.selectSlot(w.hand);
            return true;
        }
        if (w.version>=TripWorld.KARST && w.bag.kind[w.hand]==TripWorld.COMPOST &&
            (crop(patch.kind) || patch.kind==TripWorld.GRAIN)) {
            boolean grain=patch.kind==TripWorld.GRAIN;
            long floor=grain?ticks:0;
            if (patch.ready<=floor) return false;
            patches.put(c,new Patch(patch.kind,Math.max(floor,patch.ready-(grain?900:1800))));
            w.bag.take(TripWorld.COMPOST,1,w.hand);
            w.selectSlot(w.hand);
            return true;
        }
        if (crop(patch.kind)) {
            if (patch.ready>0) return false;
            var trial=new FieldBag(); trial.copyFrom(w.bag);
            int stock=switch(patch.kind) {
                case TripWorld.BEAN -> TripWorld.BEAN_SEED;
                case TripWorld.SQUASH -> TripWorld.SQUASH_SEED;
                case TripWorld.ROOT -> TripWorld.ROOT_SEED;
                default -> patch.kind;
            };
            if (trial.add(patch.kind,2)!=2 || trial.add(stock,1)!=1) return false;
            w.bag.copyFrom(trial); w.selectSlot(w.hand);
            w.stage.credit(2);
            patches.remove(c);
            waterAccess.remove(c);
            return true;
        }
        if (ticks<patch.ready) return false;
        if (patch.kind==TripWorld.GRAIN) {
            var trial=new FieldBag();
            trial.copyFrom(w.bag);
            if (trial.add(TripWorld.GRAIN,1)!=1 || trial.add(TripWorld.SEED,1)!=1) return false;
            w.bag.copyFrom(trial);
            w.selectSlot(w.hand);
            w.stage.credit(2);
            patches.remove(c);
            waterAccess.remove(c);
            return true;
        }
        if (w.bag.add(patch.kind,1)!=1) return false;
        w.storm.fires.remove(c);
        patches.put(c,new Patch(patch.kind,ticks+7200));
        w.selectSlot(w.hand);
        return true;
    }

    int stage(Patch p) {
        if (p.kind==TripWorld.SQUASH) return p.ready==0 ? -22 : p.ready>9000 ? -20 : -21;
        if (crop(p.kind) && p.ready>0) return p.ready>gardenTime(p.kind)/2?-1:-2;
        if (ticks>=p.ready) return p.kind;
        if (p.kind!=TripWorld.GRAIN) return 0;
        return p.ready-ticks>GROW/2 ? -1 : -2;
    }

    final Workshop workshop=new Workshop();

    void write(DataOutput out) throws IOException {
        boolean health=!combat.wounds.isEmpty() || !combat.loot.isEmpty();
        out.writeByte((skiffs.isEmpty()?0:16) | (freight.hasState()?32:0) | (frontier.survey>0?64:0) | (health?128:0) | (frontier.villages.isEmpty()?settlement?7:patches.values().stream().anyMatch(p->p.kind==TripWorld.SQUASH || p.kind==TripWorld.SQUASH_SEED)?4:3:frontier.projects()?10:9));
        out.writeLong(ticks);
        out.writeShort(patches.size() | salvaged<<9);
        for (var entry:patches.entrySet()) {
            var c=entry.getKey();
            out.writeInt(c.x()); out.writeInt(c.y()); out.writeInt(c.z());
            out.writeByte(entry.getValue().kind); out.writeLong(entry.getValue().ready);
        }
        if (settlement) out.writeByte(hares.length);
        for (var hare:hares) {
            hare.write(out);
            if (settlement) {
                out.writeBoolean(hare.tame);
                out.writeLong(hare.fedUntil); out.writeLong(hare.adultAt); out.writeLong(hare.coolUntil);
            }
        }
        if (settlement) workshop.write(out);
        frontier.write(out);
        if (health) combat.write(out);
        if (frontier.survey>0) out.writeByte(frontier.survey);
        if (freight.hasState()) freight.write(out);
        if(!skiffs.isEmpty()) Skiff.write(out,this);
    }

    void read(DataInput in,TripWorld w) throws IOException {
        int format=in.readUnsignedByte();
        boolean chart=(format&64)!=0,health=(format&128)!=0; boolean tracks=(format&32)!=0; boolean boats=(format&16)!=0; format&=15;
        if (format<1 || format>10 || (format>=8)!=(w.version>=TripWorld.VILLAGES) || (format>=5)!=settlement) throw new IOException("Unsupported meadow state");
        ticks=in.readLong();
        int count=in.readUnsignedShort();
        salvaged=count>>>9; count&=511;
        if(salvaged>=(1<<w.barges.size())) throw new IOException("Unknown wreck");
        if (ticks<0 || count>LIMIT) throw new IOException("Invalid meadow");
        patches.clear();
        invalidateIrrigation();
        for (int i=0;i<count;i++) {
            var c=new TripWorld.Cell(in.readInt(),in.readInt(),in.readInt());
            int kind=in.readUnsignedByte();
            long ready=in.readLong();
            if (!w.inside(c) || ready<0 || (kind==TripWorld.SQUASH || kind==TripWorld.SQUASH_SEED) && (format<4 || w.version<TripWorld.GARDENS) || ((kind<TripWorld.BERRIES || kind>TripWorld.GRAIN) && !(w.version>=TripWorld.CAMP && (seed(kind) || crop(kind))))
                || plantableProduce(kind) && w.version<TripWorld.KARST
                || patches.put(c,new Patch(kind,ready))!=null) throw new IOException("Invalid forage patch");
        }
        if (format==1) populateHares(w);
        else {
            int n=settlement?in.readUnsignedByte():ReedHare.COUNT;
            if (n<ReedHare.COUNT || n>24) throw new IOException("Invalid herd size");
            hares=Arrays.copyOf(hares,n);
            for (int i=0;i<n;i++) {
                if (hares[i]==null) hares[i]=new ReedHare(i);
                var h=hares[i];
                h.read(in,w,format);
                if (settlement) {
                    h.tame=in.readBoolean();
                    h.fedUntil=in.readLong(); h.adultAt=in.readLong(); h.coolUntil=in.readLong();
                    if (h.tame && !health && !h.alive() || i>=ReedHare.COUNT && !h.tame ||
                        h.fedUntil<0 || h.adultAt<0 || h.coolUntil<0) throw new IOException("Invalid herd");
                }
            }
        }
        if (settlement) workshop.read(in,w,format);
        frontier.read(in,w,format);
        combat.momentum.clear(); combat.wounds.clear(); combat.loot.clear();
        if (health) combat.read(in,w);
        freight.rails.clear();
        freight.revision=0; freight.discovered=0;
        frontier.survey=chart?in.readUnsignedByte():0;
        if (tracks) freight.read(in,w);
        skiffs.clear(); nextHull=1;
        if(boats) Skiff.read(in,w,this);
        if (chart && (frontier.survey<1 || frontier.survey>2 || frontier.vaults.size()<2))
            throw new IOException("Invalid quarry survey");
    }
}
