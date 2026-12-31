public class HabitatCheck extends VarietyCheck {
    static TripWorld.Cell pond(int x,int z) { return new TripWorld.Cell(120+x,32,100+z); }

    static void fork() {
        var w=start(41027,0);
        w.x=120; w.z=100;
        for(int x=-4;x<=4;x++) for(int z=-1;z<=4;z++) {
            w.setTile(Runoff.shift(pond(x,z),0,-1,0),TripWorld.STONE);
            w.setTile(pond(x,z),TripWorld.STONE);
        }
        for(int[] pair:new int[][]{{0,0},{0,1},{0,2},{1,2},{2,2},{-1,2},{-2,2}}) {
            var c=pond(pair[0],pair[1]);
            w.setTile(c,0);
            w.runoff.placed.add(c);
        }
        var duck=new Wildlife.Actor(Wildlife.DUCK,pond(0,0));
        w.stage.land.wildlife.actors.add(duck);
        for(int side:new int[]{1,-1}) {
            var gate=pond(side,2);
            w.setTile(gate,TripWorld.STONE);
            w.setTile(pond(-side,2),TripWorld.STONE);
            duck.x=120.5; duck.z=102.5; duck.step=null;
            for(int i=1;i<=180;i++) {
                w.meadow.ticks=i;
                Habitat.swim(w,duck,null);
                check(duck.x==120.5,"escaped sealed arms");
            }
            w.setTile(gate,0); w.runoff.placed.add(gate);
            boolean reached=false;
            for(int i=1;i<=600;i++) {
                w.meadow.ticks=i;
                w.stage.land.wildlife.tick(w,side==1?w:null,side==-1?w:null);
                check(Habitat.safe(w,Habitat.cell(duck)),"crossed bank");
                if(Habitat.cell(duck).equals(pond(2*side,2))) { reached=true; break; }
            }
            check(reached,"missed open arm");
        }
        var here=Habitat.cell(duck);
        var lip=Runoff.shift(here,-1,0,0);
        w.setTile(lip,0);
        w.setTile(Runoff.shift(lip,0,-1,0),0);
        check(!Habitat.safe(w,here),"waterfall lip");
        w.setTile(lip,TripWorld.STONE);
        w.runoff.placed.clear();
        Habitat.swim(w,duck,null);
        check(Habitat.cell(duck).equals(here) && duck.step==null,"dry rest");
        w.runoff.placed.add(here);
        w.runoff.placed.add(pond(-1,2));
        w.meadow.ticks=600;
        Habitat.swim(w,duck,null);
        check(pond(-1,2).equals(duck.step),"refilled pond");
    }

    static void settle(TripWorld w) {
        // The inlet also feeds a winding cave. Allow time for that flood front to settle.
        for(int i=0;i<420 || i<1800 && !w.runoff.settled;i++) w.advanceClock();
        check(w.runoff.settled,"water still moving");
    }

    static void reconnect(TripWorld w,Survey.Pin pin) throws Exception {
        var dir=java.nio.file.Files.createTempDirectory("habitat-");
        var file=dir.resolve("river.shared");
        var edits=new java.util.ArrayList<SharedEdit>();
        var base=start(41027,0);
        for(var e:w.edits.entrySet()) {
            if(e.getValue()!=0 && base.tile(e.getKey())!=0) edits.add(new SharedEdit(e.getKey(),0));
            edits.add(new SharedEdit(e.getKey(),e.getValue()));
        }
        try(var save=new SharedSave(file,n->{})) {
            save.commit(new TripWorld[]{w,start(41027,1)},new int[2],edits);
        }
        var entry=new WorldLibrary.Entry(file,"Habitat",41027,true,0);
        for(int pass=0;pass<2;pass++) try(var host=new MenuHost(entry,0)) {
            var a=new SharedDesktop(host.port(),1);
            var b=new SharedDesktop(host.port(),2);
            try {
                if(pass==0) {
                    a.prepare(); b.prepare();
                    a.command=new Survey.Command(Survey.SHARE,pin.id(),0,0,"");
                    a.exchange(0,SharedDesktop.Interaction.LOOK);
                    b.exchange(0,SharedDesktop.Interaction.LOOK);
                } else {
                    b.prepare(); a.prepare();
                }
                check(a.world.survey.pins.containsValue(pin) && (a.world.stage.journal&StageE.REFUGE)!=0,"host lost record");
                check(b.world.survey.pins.size()==1 && (b.world.stage.journal&StageE.REFUGE)==0,"copy or credit");
                for(int i=0;i<240 && a.world.stage.land.habitat.refuges.isEmpty();i++) {
                    Thread.sleep(30);
                    a.exchange(0,SharedDesktop.Interaction.LOOK);
                }
                b.exchange(0,SharedDesktop.Interaction.LOOK);
                var sites=a.world.stage.land.habitat.refuges;
                check(sites.size()==1 && sites.equals(b.world.stage.land.habitat.refuges),"shared inlet pass "+pass);
            } finally { a.closeSocket(); b.closeSocket(); }
        }
        java.nio.file.Files.deleteIfExists(file);
        java.nio.file.Files.deleteIfExists(dir.resolve("river.shared.lock"));
        java.nio.file.Files.delete(dir);
    }

    static void inlet() throws Exception {
        var w=start(41027,0);
        var source=new TripWorld.Cell(-240,6,-160);
        check(Habitat.sheltered(w,source),"missing natural inlet");
        int[] side=java.util.Arrays.stream(Runoff.sides).filter(d->{
            var n=Runoff.side(source,d);
            return w.tile(Runoff.shift(n,0,-1,0))!=0;
        }).findFirst().orElseThrow();
        var gate=Runoff.side(source,side);
        var pocket=Runoff.side(gate,side);
        var bottom=Runoff.shift(pocket,0,-1,0);
        w.x=pocket.x()+.5; w.y=source.y()+1; w.z=pocket.z()+.5;
        for(var c:java.util.List.of(gate,pocket)) {
            for(var d:Runoff.sides) {
                var n=Runoff.side(c,d);
                if(!n.equals(source) && !n.equals(gate) && !n.equals(pocket)) w.setTile(n,TripWorld.STONE);
            }
            w.setTile(c,0); w.setTile(Pieces.above(c),0);
        }
        w.setTile(bottom,0);
        check(w.edits.containsKey(bottom),"excavated floor "+pocket);
        for(int i=0;i<2;i++) {
            w.setTile(gate,TripWorld.STONE);
            w.runoff.placed.add(bottom); w.runoff.placed.add(pocket);
            settle(w);
            check(w.stage.land.habitat.refuges.isEmpty(),"isolated bucket pool");
            w.runoff.placed.remove(bottom); w.runoff.placed.remove(pocket);
            w.setTile(gate,0);
            settle(w);
            check(w.stage.land.habitat.refuges.equals(java.util.Set.of(pocket)),"connected inlet "+pocket+" "+w.stage.land.habitat.schools);
        }
        check((w.stage.journal&StageE.REFUGE)!=0,"no sighting");
        var partner=start(41027,1);
        w.survey.apply(w,new Survey.Command(Survey.ADD,0,pocket.x(),pocket.z(),""),null);
        var pin=w.survey.pins.get(w.survey.sequence);
        check(pin.name().equals("Fen refuge"),"refuge pin");
        w.survey.apply(w,new Survey.Command(Survey.SHARE,pin.id(),0,0,""),partner.survey);
        check(partner.survey.pins.size()==1 && (partner.stage.journal&StageE.REFUGE)==0,"shared credit");
        reconnect(w,pin);
        var copy=StageCCheck.reopen(w);
        check(copy.survey.pins.containsValue(pin) && (copy.stage.journal&StageE.REFUGE)!=0,"lost observation");
        settle(copy);
        check(copy.stage.land.habitat.refuges.contains(pocket),"reload");
        copy.setTile(gate,TripWorld.STONE);
        settle(copy);
        check((copy.stage.journal&StageE.REFUGE)!=0 && copy.stage.land.habitat.localRefuge(copy)==null,"stale sighting");
    }

    public static void main(String[] args) throws Exception {
        fork();
        inlet();
        for(boolean boat:new boolean[]{false,true}) {
            var w=SkiffCheck.launch();
            if(boat) check(Skiff.use(w,0,-.69),"board");
            w.bag.add(TripWorld.ROD,1); w.equip(TripWorld.ROD);
            var f=w.fishing;
            check(f.use(w,0,-.69) && f.bite-w.meadow.ticks>=150,"ordinary cast");
            var c=f.floatAt;
            check(!f.use(w,0,-.69),"early reel");
            w.stage.land.habitat.school(c);
            check(f.use(w,0,-.69) && f.bite-w.meadow.ticks==60,"feeding cast");
            w.meadow.ticks=f.bite;
            w.setTile(c,TripWorld.STONE);
            check(!f.use(w,0,-.69) && w.bag.count(TripWorld.FISH)==0,"drained cast");
        }
        for(int seed:new int[]{41027,7}) {
            var w=start(seed,0);
            var h=w.stage.land.habitat;
            for(int i=0;i<33;i++) { w.meadow.ticks=i; h.tick(w,w,null); }
            check(h.otters.isEmpty(),"dry camp");
            var second=start(seed,1);
            var shores=new java.util.ArrayList<TripWorld.Cell>();
            for(int x=-192;x<=192 && shores.size()<2;x+=32)
                for(int z=-192;z<=192 && shores.size()<2;z+=32) {
                    if(!shores.isEmpty() && Math.hypot(shores.get(0).x()-x,shores.get(0).z()-z)<80) continue;
                    w.x=second.x=x; w.z=second.z=z;
                    h.otters.clear(); h.schools.clear();
                    for(int i=0;i<33;i++) { w.meadow.ticks=i; h.tick(w,w,second); }
                    if(h.otters.isEmpty()) continue;
                    check(h.otters.size()==1,"one shared otter "+seed);
                    var home=h.otters.get(0).home;
                    check(h.feeding(home),"school missing");
                    shores.add(home);
                    h.otters.clear();
                    for(int i=0;i<33;i++) { w.meadow.ticks=i; h.tick(w,w,null); }
                    check(h.otters.get(0).home.equals(home),"repeatable shore");
                }
            check(shores.size()==2,"two suitable shores "+seed);
            System.out.println(seed+" "+shores);
            var home=shores.get(1);
            w.x=home.x()+.5; w.y=home.y()+1; w.z=home.z()+.5;
            h.observe(w);
            check((w.stage.journal&(StageE.OTTER|StageE.SCHOOL))==(StageE.OTTER|StageE.SCHOOL),"wild sightings");
            var copy=StageCCheck.reopen(w);
            check(copy.stage.journal==w.stage.journal,"wild journal recovery");
        }
    }
}
