import java.util.*;
import java.io.*;

public class WildernessCheck extends WeatherCheck {
    static void fauna() throws Exception {
        var w=start(7,0);
        var b=start(7,1);
        var seen=new HashSet<RegionalFauna.Species>();
        var fauna=w.stage.land.habitat.fauna;
        var pet=w.meadow.hares[0];
        pet.tame=true;
        double original=pet.px();
        move(b,-32,310);
        for(var pair:new int[][]{{198,284},{-198,-120},{84,254},{-32,310}}) {
            move(w,pair[0],pair[1]);
            for(int i=0;i<12;i++) {
                w.meadow.ticks+=180;
                fauna.tick(w,w,b);
                for(var a:fauna.animals) {
                    var kind=RegionalFauna.kinds[a.kind];
                    check(Storm.region(w,a.home.x(),a.home.z()).equals(kind.region),"wrong habitat");
                    seen.add(kind);
                }
            }
        }
        check(seen.size()==6,"species "+seen);
        check(fauna.animals.stream().map(a->a.kind).distinct().count()==fauna.animals.size(),"reunion duplicate");
        check(pet.px()==original,"moved pet");
        w.timeOfDay=0;
        for(var kind:RegionalFauna.kinds) {
            var a=new Wildlife.Actor(kind.ordinal(),new TripWorld.Cell(0,40,0));
            w.setTile(new TripWorld.Cell(0,39,0),TripWorld.STONE);
            w.meadow.ticks=kind==RegionalFauna.Species.FOX?40:10;
            w.x=1; w.y=40; w.z=.5;
            RegionalFauna.advance(w,a,w);
            check(switch(kind) {
                case BEAR -> a.charge==1;
                case WOLF -> a.charge==2;
                case FOX -> a.charge==3;
                case DEER -> a.x<.45;
                case FROG -> a.y>40.3;
                case EAGLE -> a.z!=.5;
            },"behavior "+kind);
        }
        var bytes=new ByteArrayOutputStream();
        fauna.write(new DataOutputStream(bytes));
        var replica=new RegionalFauna();
        replica.read(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())),b);
        check(!replica.animals.isEmpty() && replica.animals.size()==fauna.animals.size(),"animal snapshot");
    }

    static void sites() throws Exception {
        var w=start(7,0);
        var found=new EnumMap<Outposts.Kind,Outposts.Site>(Outposts.Kind.class);
        for(int x=-512;x<512;x+=128) for(int z=-512;z<512;z+=128) {
            var site=w.outposts.at(w,x,z);
            if(site!=null) found.putIfAbsent(site.kind(),site);
        }
        check(found.size()==5,"ruin variety "+found.keySet());
        UnderCheck.contest(start(7,0),start(7,1),List.of(),found.get(Outposts.Kind.HAMLET).cache(),TripWorld.GOLD_BAR);
        w.bag.copyFrom(new FieldBag());
        for(var site:found.values()) {
            System.out.println(site.kind()+" "+site.cache());
            if(site.kind()==Outposts.Kind.SHRINE) continue;
            int count=w.bag.count(TripWorld.GOLD_BAR);
            w.mine(site.cache()); w.mine(site.cache());
            check(w.bag.count(TripWorld.GOLD_BAR)==count+1,"duplicate "+site.kind());
        }
        w=StageCCheck.reopen(w);
        var shrine=found.get(Outposts.Kind.SHRINE);
        var center=shrine.center();
        w.x=center.x()+2.5; w.y=center.y(); w.z=center.z()+.5;
        w.stage.land.rules=WorldRules.defaults(0,0);
        w.advanceClock();
        check(w.stage.land.wildlife.actors.stream().noneMatch(a->a.kind==Wildlife.ELDER),"peaceful guardian");
        w.stage.land.rules=WorldRules.defaults(2,0);
        w.mine(shrine.cache());
        check(w.tile(shrine.cache())==TripWorld.RELIQUARY,"early loot");
        w.advanceClock();
        var elder=w.stage.land.wildlife.actors.stream().filter(a->a.kind==Wildlife.ELDER).findFirst().orElseThrow();
        check(elder.charge==70,"warning");
        w.z+=3;
        for(int i=0;i<70;i++) w.advanceClock();
        check(w.health==6 && elder.charge<0,"sidestep");
        w.z-=3;
        w.bag.add(TripWorld.STAR_BLADE,1); w.equip(TripWorld.STAR_BLADE);
        for(int i=0;i<5;i++) {
            if(i==1) w=StageCCheck.reopen(w);
            check(PlayActions.aim(w,Math.PI,Math.atan2(-.75,2)).attack(w),"counter "+i);
            for(int j=0;j<13;j++) w.advanceClock();
        }
        w.mine(shrine.cache());
        w=StageCCheck.reopen(w);
        w.mine(shrine.cache());
        check(w.bag.count(TripWorld.CORE)==1 && w.meadow.combat.dead(Outposts.guardian(center)),"shrine restart");
        var bench=Runoff.shift(center,2,0,2);
        w.setTile(bench,TripWorld.BENCH); w.bag.add(TripWorld.STICK,1);
        check(w.applyRecipe(bench,recipe(TripWorld.CINDER_BLADE,TripWorld.CORE)),"forge");
        for(var site:found.values()) check(w.tile(site.cache())==0,"restored cache");
    }

    static void layers() throws Exception {
        var w=start(7,0);
        var other=start(7,1);
        var open=w.caves.region(-12,70).path.get(84);
        check(FieldMap.cavernColor(w,open.x(),open.z(),2)!=0x302f39ff,"hidden tunnel");
        move(w,198,284);
        int i=0;
        for(int op:new int[]{Survey.ADD,Survey.CAVERN,Survey.DEEP}) {
            w.y=16-i*25;
            w.survey.explore(w);
            w.survey.apply(w,new Survey.Command(op,0,198,284,""),null);
            check(w.survey.layer(++i)==i-1,"wrong pin layer");
        }
        w=StageCCheck.reopen(w);
        w.survey.apply(w,new Survey.Command(Survey.SHARE,3,0,0,""),other.survey);
        check(w.survey.pins.size()==3 && w.survey.known(w,198,284,2) &&
              other.survey.layer(1)==2 && !other.survey.known(other,198,284,2),"private map");
    }

    static void climate() throws Exception {
        var w=start(7,0);
        move(w,84,254);
        for(int i=0;i<44;i++) { w.meadow.ticks+=60; Seasons.tick(w); }
        check(w.health==6 && w.weatherLabel().contains("Cold"),"cold warning");
        w.meadow.ticks+=60; Seasons.tick(w);
        check(w.health==5,"exposure damage");
        var fire=new TripWorld.Cell(85,(int)w.y,254);
        w.setTile(fire,TripWorld.CAMPFIRE);
        check(Seasons.exposure(w)==0,"campfire");
        w.setTile(fire,0);
        w.stage.armor[1]=5; w.stage.worn=2;
        check(Seasons.exposure(w)==0,"vest");
        move(w,90,196); w.timeOfDay=12*TripWorld.HOUR;
        check(Seasons.exposure(w)==1,"heat");
        w.stage.armor[0]=5; w.stage.worn=1;
        check(Seasons.exposure(w)==0,"cap");
        w.stage.worn=0;
        w.setTile(new TripWorld.Cell(90,14,196),TripWorld.ROSE_PANEL);
        check(Seasons.exposure(w)==0,"roof");
        w.meadow.ticks=3*Seasons.LENGTH-1;
        var copy=StageCCheck.reopen(w);
        w.advanceClock(); copy.advanceClock();
        check(Seasons.season(copy)==3 && Seasons.winter(copy)==Seasons.winter(w),"season reload");
        copy.meadow.ticks+=Seasons.LENGTH/2;
        phase(copy,TripWorld.HOUR);
        check(Storm.snowAt(copy,-32,310)>0 && Seasons.growth(copy)==-1,"winter");
        var desert=Ambience.mix(copy);
        move(copy,198,284);
        copy.timeOfDay=18*TripWorld.HOUR;
        check(WorldDust.drift(copy)==TripWorld.TORCH && Ambience.mix(copy).calls()>desert.calls(),"meadow dusk");
        copy.timeOfDay=10*TripWorld.HOUR;
        check(WorldDust.drift(copy)<0,"daylight fireflies");
    }

    static void motion() {
        var w=start(7,0);
        for(int x=-3;x<10;x++) w.setTile(new TripWorld.Cell(x,x==2?40:39,0),TripWorld.STONE);
        var a=new Wildlife.Actor(Wildlife.GOAT,new TripWorld.Cell(1,40,0));
        boolean up=false,down=false;
        for(int i=0;i<160;i++) {
            double last=a.y;
            GroundMotion.walk(w,a,.042,.29,1.35);
            check(Math.abs(a.y-last)<.4 && !GroundMotion.blocked(w,a.x,a.y,a.z,.29,1.35),"collision");
            up|=a.y>40 && a.y<41 && a.vy>0;
            down|=a.y>40 && a.y<41 && a.vy<0;
        }
        check(up && down && a.x>4 && a.y==40,"step");
        a=new Wildlife.Actor(Wildlife.GOAT,new TripWorld.Cell(1,40,0));
        for(int x=-1;x<=2;x++) for(int z=-2;z<=2;z++) w.setTile(new TripWorld.Cell(x,39,z),TripWorld.STONE);
        w.setTile(new TripWorld.Cell(1,42,0),TripWorld.STONE);
        for(int i=0;i<30;i++) GroundMotion.walk(w,a,.042,.29,1.35);
        check(a.x<2 && a.y==40,"low ceiling");
        w.x=5; w.y=40; w.z=.5;
        w.guardTicks=5; w.guardYaw=Math.PI; w.shield=2;
        check(w.deflect("Test",4,.5) && w.red()==0 && w.recoilTicks==0,"blocked recoil");
        w.creatureHit("Test",4,.5);
        double peak=w.y;
        for(int i=0;i<36;i++) { w.playerStep(0,0,0,false,false,false); peak=Math.max(peak,w.y); }
        check(w.x>5 && peak>40.2 && peak<=40.4 && w.y==40,"recoil");
        var target=new Frontier.Target(Frontier.GRAZER,Frontier.ENEMY,6,40,.5,"Grazer");
        var combat=w.meadow.combat;
        check(combat.hit(w,target,null) && !combat.hit(w,target,null),"duplicate attack");
        for(int i=0;i<8;i++) w.advanceClock();
        var r=combat.response(w,Frontier.GRAZER,6,40,.5);
        check(r.x()>.5 && r.y()==0 && r.red()>0 && r.red()<1,"mob recoil");
        for(int i=0;i<24;i++) w.advanceClock();
        var landed=combat.response(w,Frontier.GRAZER,6,40,.5);
        check(landed.red()==0 && landed.x()>r.x(),"fade reset knockback");
    }

    static void obstacles() throws Exception {
        var w=start(7,0);
        for(int x=-3;x<=8;x++) for(int z=-2;z<=2;z++) {
            w.setTile(new TripWorld.Cell(x,x<2?41:38,z),TripWorld.STONE);
            for(int y=39;y<45;y++) w.setTile(new TripWorld.Cell(6,y,z),TripWorld.STONE);
        }
        for(int kind:new int[]{Wildlife.GOAT,Wildlife.STONE,Wildlife.CRAB,Wildlife.PROWLER}) {
            var a=new Wildlife.Actor(kind,new TripWorld.Cell(1,42,0));
            double radius=kind==Wildlife.STONE?.37:.29,height=kind==Wildlife.CRAB?.65:1.35;
            boolean falling=false,landed=false;
            for(int i=0;i<130;i++) {
                double previous=a.y;
                GroundMotion.walk(w,a,.055,radius,height);
                check(!GroundMotion.blocked(w,a.x,a.y,a.z,radius,height) && a.x+radius<=6,"wall "+kind);
                check(Math.abs(a.y-previous)<.37,"snap "+kind);
                falling|=a.vy<0 && a.y<42 && a.y>39;
                landed|=falling && a.y==39 && a.vy==0;
            }
            check(landed,"ledge "+kind);
        }
        w.x=5.65; w.y=39; w.z=.5;
        w.setTile(new TripWorld.Cell(5,41,0),TripWorld.STONE);
        w.creatureHit("Crab",4,.5);
        for(int i=0;i<32;i++) {
            w.playerStep(0,0,0,false,false,false);
            check(w.x<=5.7 && w.y<=39.200001 && !w.blocked(w.x,w.y,w.z),"wall recoil");
        }
        check(w.y==39,"landing after blocked hop");
        w.recordHit("Lightning",Float.NaN,false);
        check(w.red()==0 && w.recoilTicks==0,"environmental response");
    }

    static int channel(boolean lava) throws Exception {
        var w=start(7,0);
        var c=w.caves.region(-500,-500).basins.getLast();
        w.setTile(c,TripWorld.STONE);
        for(int dx=-1;dx<=4;dx++) for(int dz=-1;dz<=3;dz++) for(int dy=-2;dy<=0;dy++)
            w.setTile(Runoff.shift(c,dx,dy,dz),TripWorld.STONE);
        var path=List.of(Runoff.shift(c,1,0,0),Runoff.shift(c,2,0,0),Runoff.shift(c,2,0,1),
            Runoff.shift(c,2,-1,1),Runoff.shift(c,2,-1,2));
        for(var cell:path) w.setTile(cell,0);
        w.setTile(c,0);
        if(!lava) {
            w.caves.region(c.x(),c.z()).basins.clear();
            w.caves.region(c.x(),c.z()).flow=null;
            w.runoff.placed.add(c);
        }
        for(int tick=1;tick<=72;tick++) {
            w.meadow.ticks=tick;
            w.timeOfDay=tick;
            w.runoff.tick(w);
            w.caves.pulse();
            if(lava && tick==19) w=StageCCheck.reopen(w);
            for(int i=0;i<path.size();i++) {
                var cell=path.get(i);
                boolean filled=lava?w.lava(cell.x(),cell.y(),cell.z()):w.runoff.wet.contains(cell);
                check(filled==(tick>=(i+1)*(lava?12:6)),"channel "+lava+" "+tick+" "+cell);
            }
            if(tick==path.size()*(lava?12:6)) {
                if(lava) {
                    w.setTile(path.get(1),TripWorld.STONE);
                    check(!w.lava(c.x()+2,c.y()-1,c.z()+2),"lava ignored wall");
                    w.setTile(path.get(1),0);
                    w.meadow.ticks+=48;
                    check(w.lava(c.x()+2,c.y()-1,c.z()+2),"lava reroute");
                }
                return tick;
            }
        }
        throw new AssertionError("dry channel");
    }

    static void deposits() {
        for(int seed:new int[]{7,41027,8191}) {
            var old=world(seed,28);
            var w=start(seed,0);
            int[] faces=new int[2],gaps=new int[2],gap=new int[2];
            int total=0;
            var layouts=new HashSet<Integer>();
            for(int x=-512;x<512;x+=128) for(int z=-512;z<512;z+=128) {
                var r=w.caves.region(x,z);
                if(r.path.isEmpty()) continue;
                layouts.add(r.layout);
                for(var c:r.path) {
                    int y=c.y()-1;
                    if(y>=0 || y< -61) continue;
                    total++;
                    for(int k=0;k<2;k++) {
                        var sample=k==0?old:w;
                        int ore=sample.caves.ore(c.x(),y,c.z());
                        if(ore==0) ore=sample.landscape.ore(c.x(),y,c.z());
                        if(ore!=0) { faces[k]++; gap[k]=0; }
                        else if(++gap[k]>=10) gaps[k]++;
                    }
                }
                Arrays.fill(gap,0);
            }
            System.out.println("Seed "+seed+" floor samples "+total+" ore "+Arrays.toString(faces)+" gaps "+Arrays.toString(gaps));
            check(layouts.size()==4 && faces[1]<faces[0] && gaps[1]>gaps[0],"variety and scarcity");
        }
    }

    static void roam() {
        var w=start(7,0);
        var life=w.stage.land.wildlife;
        w.x=0; w.y=40; w.z=.5;
        for(int x=-10;x<=10;x++) for(int z=-10;z<=10;z++)
            w.setTile(new TripWorld.Cell(x,39,z),TripWorld.STONE);
        var a=new Wildlife.Actor(Wildlife.GOAT,new TripWorld.Cell(0,40,0));
        var b=new Wildlife.Actor(Wildlife.GOAT,new TripWorld.Cell(2,40,0));
        life.actors.add(a); life.actors.add(b);
        var turns=new HashSet<Double>();
        int idle=0,independent=0;
        for(int i=1;i<900;i++) {
            w.meadow.ticks=i;
            double ax=a.x,bx=b.x;
            life.tick(w,w,null);
            if(a.x==ax) idle++;
            if((a.x==ax)!=(b.x==bx)) independent++;
            turns.add(a.angle);
        }
        check(turns.size()>4 && idle>20 && independent>20,"lockstep roaming");
    }

    public static void main(String[] args) throws Exception {
        fauna(); sites(); layers(); climate(); motion(); obstacles(); roam(); deposits();
        check(channel(true)==2*channel(false),"flow ratio");
        System.out.println("Wilderness checks passed.");
    }
}
