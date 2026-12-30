import java.util.*;

/** Seeded surface ruins and pine shrines. Edits always take precedence. */
final class Outposts {
    enum Kind { WATCHTOWER, CABIN, TEMPLE, HAMLET, SHRINE }
    record Site(Kind kind,TripWorld.Cell center,TripWorld.Cell cache,Map<TripWorld.Cell,Integer> blocks) {}
    private final Map<Integer,Optional<Site>> regions=new HashMap<>();
    static int index(int x,int z) { return ((x+512)>>7)*8+((z+512)>>7); }
    static int guardian(TripWorld.Cell c) { return Underground.FIRST_BOSS+64+index(c.x(),c.z()); }

    Site at(TripWorld w,int x,int z) {
        if(w.version<TripWorld.WILDS || x<w.minX || z<w.minZ || x>w.maxX || z>w.maxZ) return null;
        int id=index(x,z);
        return regions.computeIfAbsent(id,k->Optional.ofNullable(generate(w,k))).orElse(null);
    }

    private Site generate(TripWorld w,int id) {
        var random=new Random(w.seed*7919L+id*104729L);
        int ox=(id/8)*128-512,oz=(id%8)*128-512;
        for(int attempt=0;attempt<96;attempt++) {
            int x=ox+16+random.nextInt(96),z=oz+16+random.nextInt(96),y=w.height(x,z)+1;
            if(Math.abs(z)<45 || y<9 || y+9>w.maxY) continue;
            boolean pine=Storm.region(w,x,z).equals("Pine Forest");
            if(attempt<32 && !pine) continue;
            boolean clear=true;
            for(int i=-5;i<=5 && clear;i++) for(int j=-5;j<=5;j++) {
                int h=w.height(x+i,z+j);
                if(Math.abs(h-y+1)>2 || w.landscape.waterLevel(x+i,z+j)>=h) { clear=false; break; }
            }
            if(!clear) continue;
            Kind kind=pine?Kind.SHRINE:Kind.values()[Math.floorMod(w.seed+id,4)];
            return build(kind,new TripWorld.Cell(x,y,z));
        }
        return null;
    }

    private Site build(Kind kind,TripWorld.Cell center) {
        var blocks=new HashMap<TripWorld.Cell,Integer>();
        int base=kind==Kind.TEMPLE?-3:0;
        int top=kind==Kind.WATCHTOWER?7:3;
        int wall=kind==Kind.CABIN?TripWorld.WOOD:TripWorld.MASONRY;
        for(int x=-5;x<=5;x++) for(int z=-5;z<=5;z++) {
            int r=Math.max(Math.abs(x),Math.abs(z));
            for(int y=-4;y<=9;y++) {
                int block=y<base?wall:0;
                if(kind==Kind.SHRINE) {
                    if(y>=0 && Math.abs(x)==4 && Math.abs(z)==4 && y<=3)
                        block=y==3?TripWorld.CRYSTAL:TripWorld.WOOD;
                } else if(kind==Kind.HAMLET) {
                    if(y>=0 && Math.abs(x)>=2 && (Math.abs(x)==4 || Math.abs(z)==3) &&
                        y<=Math.floorMod(x*7+z,4) && z!=0) block=y==3?TripWorld.LEAVES:wall;
                    if(y==0 && Math.abs(x)==3 && z==-2) block=TripWorld.LEAVES;
                } else if(y>=base && y<=top) {
                    if(r==3 && !(x==0 && z==-3 && y<=base+2) &&
                        !(y%3==1 && (x==0 || z==0))) block=wall;
                    if(kind==Kind.WATCHTOWER && y==top && r==3 && (x+z)%2==0) block=0;
                    if(kind==Kind.CABIN && r<=4 && y==top) block=TripWorld.PLANKS;
                    if(kind==Kind.TEMPLE) {
                        if(y==0 && r<=3) block=TripWorld.SAND;
                        if(z<=-3 && x==0) block=y< -6-z?wall:0;
                        if(r>3 && x!=0 && y<0) block=TripWorld.SAND;
                    }
                }
                blocks.put(Runoff.shift(center,x,y,z),block);
            }
        }
        var cache=Runoff.shift(center,1,base,1);
        blocks.put(cache,kind==Kind.SHRINE?TripWorld.RELIQUARY:TripWorld.SUPPLIES);
        return new Site(kind,center,cache,blocks);
    }

    void awaken(TripWorld w,TripWorld p,List<Wildlife.Actor> actors) {
        if(p==null || w.rules().local()==0 || actors.size()>=128) return;
        var site=at(w,TripWorld.floor(p.x),TripWorld.floor(p.z));
        if(site==null || site.kind!=Kind.SHRINE || !Underground.near(p,site.center,14) ||
           w.meadow.combat.dead(guardian(site.center)) || w.tile(site.cache)!=TripWorld.RELIQUARY ||
           actors.stream().anyMatch(a->a.kind==Wildlife.ELDER && a.home.equals(site.center))) return;
        if(StageE.clear(w,site.center)) actors.add(new Wildlife.Actor(Wildlife.ELDER,site.center));
    }

    boolean claim(TripWorld w,Site site) {
        boolean shrine=site.kind==Kind.SHRINE;
        if(shrine && w.rules().local()!=0 && !w.meadow.combat.dead(guardian(site.center))) {
            w.stage.notice="Defeat the Briar Elder to open the shrine";
            return false;
        }
        var trial=new FieldBag();
        trial.copyFrom(w.bag);
        if(trial.add(shrine?TripWorld.CORE:TripWorld.GOLD_BAR,1)!=1 ||
           trial.add(shrine?TripWorld.STAR_BAR:TripWorld.TORCH,2)!=2) {
            w.stage.notice="Make room for the whole cache";
            return false;
        }
        w.bag.copyFrom(trial);
        w.stage.notice=shrine?"Briar Elder / forge Heartcoal with starsteel":site.kind+" / recovered gold and torches";
        return true;
    }
}
