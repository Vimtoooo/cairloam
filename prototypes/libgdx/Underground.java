import java.util.*;

/** One pair of galleries per descent. All offsets are local to the signed branch. */
final class Underground {
    final Map<TripWorld.Cell,Integer> blocks=new HashMap<>();
    final TripWorld.Cell mine,ruin,pool,supplies,vault;
    final TripWorld.Cell[] seals=new TripWorld.Cell[3];
    final List<TripWorld.Cell> sleepers=new ArrayList<>();
    final int id;

    static TripWorld.Cell at(TripWorld.Cell c,int x,int y,int z) {
        return Runoff.shift(c,x,y,z);
    }
    static boolean near(TripWorld w,TripWorld.Cell c,int range) {
        return w!=null && Math.abs(c.y()-w.y)<range && Math.hypot(c.x()+.5-w.x,c.z()+.5-w.z)<range;
    }
    private TripWorld.Cell branch(TripWorld.Cell start,int oz) {
        return at(start,-2,0,start.z()<oz+64?25:-25);
    }
    Underground(DeepCaves.Region r,int oz) {
        var fork=r.path.get(44);
        mine=branch(fork,oz);
        ruin=branch(r.path.get(75),oz);
        pool=r.basins.get(r.basins.size()-1);
        id=((mine.x()+512)>>7)*8+((mine.z()+512)>>7);
        int sign=Integer.signum(mine.z()-fork.z());
        // Open the drift underneath three timber arches. Leave both shoulders walkable.
        for(int j=5;j<=19;j++) {
            var c=at(fork,0,0,j*sign);
            for(int dx=-2;dx<=2;dx++) {
                blocks.put(at(c,dx,-1,0),TripWorld.PLANKS);
                for(int h=0;h<=3;h++)
                    blocks.put(at(c,dx,h,0),j%6==0 && (Math.abs(dx)==2 || h==3)?TripWorld.WOOD:0);
            }
            if(j==6 || j==18) blocks.put(at(c,0,3,0),TripWorld.LANTERN);
            if(j>=7 && j<=12) sleepers.add(at(c,0,-1,0));
        }
        supplies=at(fork,r.layout%2==0?1:-1,0,(10+r.layout)*sign);
        for(int n=0;n<r.layout;n++) {
            var shelf=at(mine,n%2==0?6:-6,0,n<2?3:-3);
            for(int dx=-1;dx<=1;dx++) {
                blocks.put(at(shelf,dx,-1,0),TripWorld.PLANKS);
                blocks.put(at(shelf,dx,3,0),TripWorld.WOOD);
            }
            blocks.put(shelf,TripWorld.LANTERN);
        }
        blocks.put(supplies,TripWorld.SUPPLIES);
        for(int side:new int[]{-1,1}) for(int j=-3;j<=3;j+=3) {
            var c=at(mine,4*side,0,j);
            for(int h=0;h<=Math.floorMod(c.hashCode(),3)+1;h++)
                blocks.put(at(c,0,h,0),TripWorld.CRYSTAL);
            blocks.put(at(c,-side,0,0),TripWorld.CRYSTAL);
        }
        for(int x=-4;x<=4;x++) for(int z=-4;z<=4;z++) {
            blocks.put(at(ruin,x,-1,z),(x+z)%2==0?TripWorld.MASONRY:TripWorld.SLATE);
            if(Math.abs(x)==3 && Math.abs(z)==3) blocks.put(at(ruin,x,-1,z),TripWorld.FISSURE);
            if(Math.abs(x)==4 && z%4==0) for(int h=0;h<3+Math.floorMod(x+z,3);h++)
                blocks.put(at(ruin,x,h,z),h==2+Math.floorMod(x+z,3)?TripWorld.CRYSTAL:TripWorld.MASONRY);
        }
        int back=Integer.signum(ruin.z()-r.path.get(75).z());
        for(int step:new int[]{44,75}) {
            var start=r.path.get(step);
            int toward=step==44?sign:back;
            blocks.put(at(start,1,2,3*toward),TripWorld.CRYSTAL);
        }
        int[] order=switch(r.layout) {
            case 1,3 -> new int[]{-3,3,0};
            case 2,4 -> new int[]{3,0,-3};
            default -> new int[]{0,3,-3};
        };
        for(int i=0;i<3;i++) {
            seals[i]=at(ruin,order[i],1,back*3);
            blocks.put(at(seals[i],0,-1,0),TripWorld.MASONRY);
            blocks.put(seals[i],TripWorld.SEAL_ONE+i);
        }
        vault=at(ruin,1,0,back*4);
        blocks.put(vault,TripWorld.RELIQUARY);
        // Preserve the ramp, openings and source levels. Replace only the chamber lining.
        var center=r.path.get(96);
        for(int x=-10;x<=10;x++) for(int z=-10;z<=10;z++) {
            var c=at(pool,x,-1,z);
            if(Math.abs(c.z()-center.z())<4 || x*x+z*z>96 || r.open(c.x(),c.y(),c.z())) continue;
            blocks.put(c,Math.floorMod(c.hashCode(),11)==0?TripWorld.FISSURE:TripWorld.BASALT);
            if(x*x+z*z>50 && Math.floorMod(c.hashCode(),7)==0)
                for(int h=1;h<=2+Math.floorMod(x,3);h++) blocks.put(at(c,0,h,0),TripWorld.BASALT);
        }
    }

    static void discover(TripWorld w,TripWorld p) {
        if(p==null || p.y>=0) return;
        var site=w.caves.region(TripWorld.floor(p.x),TripWorld.floor(p.z)).site;
        if(site==null || !near(p,site.supplies,14)) return;
        var f=w.meadow.freight;
        long bit=1L<<site.id;
        if((f.discovered&bit)!=0) return;
        f.discovered|=bit;
        for(var c:site.sleepers) if(f.rails.size()<512 && w.tile(c)==TripWorld.PLANKS &&
                w.tile(Pieces.above(c))==0 && !w.edits.containsKey(c)) {
            var t=new Freight.Track(); t.axis=1;
            f.rails.putIfAbsent(c,t);
        }
        f.revision++;
        p.stage.notice="Old timber drift / salvage the striped supply crate";
    }

    static final int FIRST_BOSS=9_000_000;
    static boolean boss(int id) { return id>=FIRST_BOSS && id<FIRST_BOSS+128; }
    int guardianId() { return FIRST_BOSS+id; }

    static void awaken(TripWorld w,TripWorld p,List<Wildlife.Actor> actors) {
        if(p==null || p.y>=0 || w.rules().local()==0) return;
        var site=w.caves.region(TripWorld.floor(p.x),TripWorld.floor(p.z)).site;
        if(site==null || !near(p,site.ruin,9) || Math.abs(p.y-site.ruin.y())>3 ||
            site.next(w)!=3 || w.tile(site.vault)!=TripWorld.RELIQUARY ||
            w.meadow.combat.dead(site.guardianId()) || actors.size()>=128 ||
            actors.stream().anyMatch(a->a.kind==Wildlife.KILN && a.home.equals(site.ruin))) return;
        actors.add(new Wildlife.Actor(Wildlife.KILN,site.ruin));
    }

    // The guardian commits to a direction before firing. Step across the line or use cover.
    static void attack(TripWorld w,Wildlife.Actor a,TripWorld first,TripWorld second) {
        String name=a.kind==Wildlife.ELDER?"Briar Elder":"Kilnheart";
        var target=a.range(first)<a.range(second)?first:second;
        if(a.charge<0) { a.charge++; return; }
        if(a.charge==0) {
            if(a.range(target)>9 || Math.abs(target.y-a.y)>2) return;
            a.angle=Math.atan2(target.z-a.z,target.x-a.x);
            a.charge=w.meadow.combat.hp(Frontier.enemyId(a),Frontier.ENEMY)<=12?42:70;
            for(var p:new TripWorld[]{first,second}) if(a.range(p)<=10)
                p.stage.notice=name+" / sidestep the blast, then strike!";
            return;
        }
        if(--a.charge>0) return;
        for(var p:new TripWorld[]{first,second}) {
            if(a.range(p)>10 || Math.abs(p.y-a.y)>2 || p.graceTicks!=0) continue;
            double dx=p.x-a.x,dz=p.z-a.z,along=dx*Math.cos(a.angle)+dz*Math.sin(a.angle);
            if(along<0 || Math.abs(dz*Math.cos(a.angle)-dx*Math.sin(a.angle))>1.3) continue;
            boolean clear=true;
            for(double t=.25;t<along;t+=.25) {
                var c=new TripWorld.Cell(TripWorld.floor(a.x+t*Math.cos(a.angle)),(int)a.y+1,
                    TripWorld.floor(a.z+t*Math.sin(a.angle)));
                if(!w.passable(c)) { clear=false; break; }
            }
            if(clear) p.deflect(name,a.x,a.z);
        }
        a.charge=-110;
        for(var p:new TripWorld[]{first,second}) if(a.range(p)<=10) p.stage.notice=name+" exposed / attack now";
    }

    int next(TripWorld w) {
        for(int i=0;i<3;i++) if(w.tile(seals[i])==TripWorld.SEAL_ONE+i) return i;
        return 3;
    }
    boolean claim(TripWorld w,TripWorld.Cell c,int kind) {
        var trial=new FieldBag();
        trial.copyFrom(w.bag);
        boolean fits;
        if(kind==TripWorld.SUPPLIES)
            fits=trial.add(TripWorld.TORCH,4)==4 && trial.add(TripWorld.COAL,2)==2 && trial.add(TripWorld.STICK,3)==3;
        else if(kind==TripWorld.RELIQUARY) {
            if(next(w)<3) { w.stage.notice="Break the three seals in order"; return false; }
            if(w.rules().local()!=0 && !w.meadow.combat.dead(guardianId())) {
                w.stage.notice="Defeat Kilnheart to unlock the cache";
                return false;
            }
            fits=trial.add(TripWorld.RUBY,2)==2 && trial.add(TripWorld.GOLD_BAR,3)==3 && trial.add(TripWorld.CORE,1)==1;
        } else {
            int i=next(w);
            if(i==3 || !seals[i].equals(c)) {
                w.stage.notice="Dart trap! Read the bars / next "+(i+1);
                if(w.rules().local()!=0 && w.graceTicks==0) w.creatureHit("Dart trap",ruin.x()+.5,ruin.z()+.5);
                return false;
            }
            w.stage.notice=i==2?"The vault stirs":"Seal broken / next "+(i+2);
            return true;
        }
        if(!fits) { w.stage.notice="Make room for the whole cache"; return false; }
        w.bag.copyFrom(trial);
        w.stage.notice=kind==TripWorld.SUPPLIES?"Recovered torches, coal and sticks":"Recovered Heartcoal, rubies and gold";
        return true;
    }
}
