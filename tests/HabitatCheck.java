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
        w.runoff.placed.clear();
        Habitat.swim(w,duck,null);
        check(Habitat.cell(duck).equals(here) && duck.step==null,"dry rest");
    }

    static void settle(TripWorld w) {
        for(int i=0;i<420;i++) w.advanceClock();
        check(w.runoff.settled,"water still moving");
    }

    static void inlet() throws Exception {
        var w=start(41027,0);
        var source=new TripWorld.Cell(-208,5,-200);
        int[] side=java.util.Arrays.stream(Runoff.sides).filter(d->{
            var n=Runoff.side(source,d);
            return w.tile(Runoff.shift(n,0,-1,0))!=0;
        }).findFirst().orElseThrow();
        var gate=Runoff.side(source,side);
        var pocket=Runoff.side(gate,side);
        var bottom=Runoff.shift(pocket,0,-1,0);
        w.x=pocket.x()+.5; w.y=6; w.z=pocket.z()+.5;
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
        var copy=StageCCheck.reopen(w);
        settle(copy);
        check(copy.stage.land.habitat.refuges.contains(pocket),"reload");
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
            w.runoff.settled=true; w.runoff.rebuild=false;
            for(int i=0;i<33;i++) { w.meadow.ticks=i; h.tick(w,w,w); }
            check(h.otters.isEmpty(),"dry camp");
            for(int x=-192;x<=192 && h.otters.isEmpty();x+=32)
                for(int z=-192;z<=192 && h.otters.isEmpty();z+=32) {
                    w.x=x; w.z=z;
                    for(int i=0;i<33;i++) { w.meadow.ticks=i; h.tick(w,w,w); }
                }
            check(h.otters.size()==1,"one shared otter "+seed);
            var home=h.otters.get(0).home;
            check(h.feeding(home),"school missing");
            System.out.println(seed+" "+home);
            h.otters.clear();
            for(int i=0;i<33;i++) { w.meadow.ticks=i; h.tick(w,w,null); }
            check(h.otters.get(0).home.equals(home),"repeatable shore");
        }
    }
}
