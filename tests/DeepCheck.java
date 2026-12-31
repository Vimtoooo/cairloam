import java.util.*;

public class DeepCheck extends VarietyCheck {
    static void walk(int seed) {
        var w=start(seed,0);
        var path=w.caves.region(-12,70).path;
        var start=path.get(0);
        w.x=start.x()+.5; w.y=start.y(); w.z=start.z()+.5;
        w.stage.land.rules=WorldRules.defaults(0,0);
        for(int step=1;step<2*path.size()-1;step++) {
            var next=path.get(step<path.size()?step:2*path.size()-2-step);
            for(int tick=0;tick<100;tick++) {
                double dx=next.x()+.5-w.x,dz=next.z()+.5-w.z;
                if(Math.hypot(dx,dz)<.01 && Math.abs(w.y-next.y())<.01 && w.verticalSpeed==0) break;
                w.move(Math.clamp(dx,-.06,.06),Math.clamp(dz,-.06,.06),next.y()>w.y+.5);
            }
            check(Math.hypot(next.x()+.5-w.x,next.z()+.5-w.z)<.01 && Math.abs(w.y-next.y())<.01,
                "blocked on step "+step+" to "+next+" from "+w.x+" "+w.y+" "+w.z);
        }
    }

    static void descent(int seed) {
        var w=start(seed,0);
        check(w.minY==-64 && StageCCheck.world(24).minY==-16,"versioned floor");
        int routes=0,walkable=0;
        for(int x=-512;x<512;x+=128) for(int z=-512;z<512;z+=128) {
            var r=w.caves.region(x,z);
            if(r.path.isEmpty()) continue;
            routes++;
            var first=r.path.get(0);
            if(routes==1) System.out.println("Seed "+seed+" cave entrance "+first+" chamber "+r.basins.get(r.basins.size()-1));
            int narrow=100,wide=0;
            boolean clear=true;
            var prev=first;
            for(var c:r.path) {
                check(Math.abs(c.y()-prev.y())<=1 && Math.abs(c.z()-prev.z())<=1 && Math.abs(c.x()-prev.x())<=1,"ramp grade");
                check(r.open(c.x(),c.y(),c.z()) && r.open(c.x(),c.y()+2,c.z()),"clearance");
                int width=1;
                for(int s:new int[]{-1,1}) for(int j=1;j<=16 && r.open(c.x()+(r.transverse?j*s:0),c.y(),c.z()+(r.transverse?0:j*s));j++) width++;
                narrow=Math.min(narrow,width); wide=Math.max(wide,width);
                if(w.tile(Runoff.shift(c,0,-1,0))==0 || w.blocked(c.x()+.5,c.y(),c.z()+.5)) clear=false;
                prev=c;
            }
            if(clear) walkable++;
            check(narrow<=4 && wide>=12 && prev.y()<=-59,"varying cross-section");
            for(var mask:r.cuts) if(mask!=null) check(mask.nextSetBit(0)>=3*256,"cut protection");
        }
        var reverse=start(seed,0);
        for(int x=384;x>=-512;x-=128) for(int z=384;z>=-512;z-=128) {
            var a=w.caves.region(x,z);
            var b=reverse.caves.region(x,z);
            check(a.basins.equals(b.basins) && Arrays.equals(a.cuts,b.cuts) && Arrays.equals(a.floors,b.floors),"generation order");
        }
        check(walkable>=32,"obstructed ramps "+walkable);
        check(routes>=32,"scarce entrances "+routes);
        for(int x=-512;x<512;x+=7) for(int z=-512;z<512;z+=7) {
            check(w.tile(new TripWorld.Cell(x,-64,z))==TripWorld.FOUNDATION,"foundation");
            for(int y=-63;y<=-62;y++) check(w.tile(new TripWorld.Cell(x,y,z))==TripWorld.STONE,"buffer");
        }
    }
    static void torches() throws Exception {
        var w=start(7,0);
        var at=new TripWorld.Cell(-1,40,16);
        w.bag.add(TripWorld.TORCH,6);
        w.setTile(TripWorld.torchBase(at,0),TripWorld.STONE);
        for(int i=0;i<=4;i++) {
            var base=TripWorld.torchBase(at,i);
            w.setTile(base,TripWorld.STONE);
            check(w.place(at,TripWorld.TORCH,0,false,base) && w.pieces.at(at)==i,"mount "+i);
            check(!w.blocked(-.5,40,16.5) && StageE.clear(w,at),"pass through");
            w=StageCCheck.reopen(w);
            check(w.tile(at)==TripWorld.TORCH && w.pieces.at(at)==i,"reload torch");
            w.mine(base);
            check(w.tile(base)==TripWorld.STONE,"orphaned torch");
            w.mine(at);
            if(i>0) w.setTile(base,0);
        }
        check(w.place(at,TripWorld.TORCH),"floor torch");
        w.setTile(Runoff.shift(at,-1,-1,0),TripWorld.STONE);
        w.setTile(Runoff.shift(at,1,-1,0),TripWorld.STONE);
        w.x=-1.5; w.y=40; w.z=16.5;
        for(int i=0;i<40;i++) w.move(.05,0,false);
        check(w.x>.45 && w.y==40,"walk through floor flame");
        var light=new BlockLight(w,0,16,16,16).interior(0,16,16);
        check(light.sample(8,40,16)%BlockLight.RADIX==3,"cross-border light");
        check(light.sample(11,40,16)%BlockLight.RADIX==0,"light beyond range");
    }

    static void minerals() throws Exception {
        var w=start(7,0);
        var bench=new TripWorld.Cell(30,40,0);
        w.setTile(bench,TripWorld.BENCH);
        w.enableTools();
        for(int k=TripWorld.COAL;k<=TripWorld.STARSTEEL;k++) {
            TripWorld.Cell at=null;
            search: for(int y=-1;y>=-61;y--) for(int x=0;x<400;x++) {
                var c=new TripWorld.Cell(x,y,24);
                if(w.tile(c)==k) { at=c; break search; }
            }
            check(at!=null,"no "+k);
            int pick=switch(k) {
                case TripWorld.COAL -> FieldBag.PICK;
                case TripWorld.IRON -> FieldBag.COPPER;
                case TripWorld.GOLD -> TripWorld.IRON_PICK;
                case TripWorld.RUBY -> FieldBag.COBALT;
                default -> TripWorld.RUBY_PICK;
            };
            int before=w.bag.count(k),wear=w.pickWear;
            w.mine(at);
            check(w.tile(at)==k && w.pickWear==wear && w.bag.count(k)==before,"early harvest "+k);
            w.giveGear(pick,FieldBag.limit(pick)); w.equip(pick);
            w.mine(at);
            check(w.tile(at)==0 && w.bag.count(k)==before+1 && w.pickWear==1,"harvest "+k);
            w=StageCCheck.reopen(w);
        }
        for(var r:TripWorld.Recipe.catalog) if(r.output>=TripWorld.IRON_PICK && r.output<=TripWorld.LANTERN) {
            for(int i=1;i<r.cost.length;i++) if(r.cost[i]>0) w.bag.add(i,r.cost[i]);
            check(w.applyRecipe(bench,r),"craft "+r.title+" "+r.blockedReason(w));
            w.equip(r.output);
            var bag=w.bag;
            if(FieldBag.gear(r.output)) check(w.pick && java.util.stream.IntStream.range(0,FieldBag.SIZE).anyMatch(i->bag.kind[i]==r.output && bag.quantity[i]==r.units()),"broken pick");
            if(r.output==TripWorld.STAR_BLADE) check(Combat.damage(w)==7,"blade");
            w=StageCCheck.reopen(w);
        }
        var f=new StageE.Furnace();
        f.slots[0]=TripWorld.STARSTEEL*256+1;
        f.slots[1]=TripWorld.COAL*256+1;
        for(int i=0;i<600;i++) f.tick();
        check(f.heat==5 && f.slots[2]==TripWorld.STAR_BAR*256+1,"coal smelting");
    }

    static void magma() throws Exception {
        var w=start(7,0);
        check(w.health==6 && w.health==TripWorld.FULL,"six hearts");
        var basin=w.caves.region(-500,-500);
        var c=basin.basins.get(basin.basins.size()-1);
        var edge=Runoff.shift(c,1,0,0);
        check(w.lava(c.x(),c.y(),c.z()) && basin.flow.size()>40 && basin.flow.contains(edge),"deep pool");
        w.setTile(c,TripWorld.STONE);
        check(!w.lava(edge.x(),edge.y(),edge.z()),"blocked lava");
        w.setTile(c,0);
        check(!w.lava(edge.x(),edge.y(),edge.z()),"instant lava");
        w.meadow.ticks+=12;
        check(w.lava(edge.x(),edge.y(),edge.z()),"reopened");
        w.x=c.x()+.5; w.y=c.y(); w.z=c.z()+.5;
        w.playerStep(0,0,0,false,false,false);
        check(w.health==5 && w.hit.source().equals("Lava"),"contact");
        w=StageCCheck.reopen(w);
        check(w.health==5 && w.lava(c.x(),c.y(),c.z()),"hot reload");
        w.runoff.placed.add(Pieces.above(edge));
        w.caves.cool(w,null);
        check(w.tile(edge)==TripWorld.STONE,"cooling");
        w.health=1; w.damage();
        check(w.health==6,"respawn");
        int spreading=0;
        for(int x=-512;x<512;x+=128) for(int z=-512;z<512;z+=128)
            for(var spring:w.caves.region(x,z).basins) if(spring.y()>-48) {
                var neighbor=Runoff.shift(spring,1,0,0);
                if(w.tile(neighbor)!=0) continue;
                check(w.lava(neighbor.x(),neighbor.y(),neighbor.z()),"stationary upper spring");
                spreading++;
            }
        check(spreading>0,"no upper springs sampled");
        w=BiomeCheck.world(7,28);
        int small=0,isolated=0;
        for(int x=-512;x<512;x+=128) for(int z=-512;z<512;z+=128)
            for(var s:w.caves.region(x,z).basins) if(s.y()>-48) {
                check(w.lava(s.x(),s.y(),s.z()),"missing spring");
                if(w.lava(s.x()+1,s.y(),s.z())) small++; else isolated++;
            }
        check(small>0 && isolated>small,"upper lava distribution "+small+"/"+isolated);
    }

    static void creatures() throws Exception {
        var w=start(7,0);
        w.stage.land.rules=WorldRules.defaults(2,0);
        var life=w.stage.land.wildlife;
        life.caveSpawn(w,w,null,Wildlife.CRAB);
        check(life.actors.isEmpty(),"surface crab");
        var c=w.caves.region(-500,-500).path.get(62);
        w.x=c.x()+.5; w.y=c.y(); w.z=c.z()+.5;
        life.caveSpawn(w,w,null,Wildlife.CRAB);
        life.caveSpawn(w,w,null,Wildlife.CAVE_MOTH);
        check(life.actors.size()==2,"cave spawns");
        w=StageCCheck.reopen(w);
        life=w.stage.land.wildlife;
        var crab=life.actors.get(0);
        var moth=life.actors.get(1);
        w.x=crab.x+.7; w.y=crab.y; w.z=crab.z;
        w.meadow.ticks=1;
        life.tick(w,w,null);
        check(crab.charge>30 && w.health==6,"missing warning");
        w.x=crab.x+6;
        for(int i=0;i<72;i++) life.tick(w,w,null);
        check(w.health==6,"retreat");
        crab.charge=0;
        w.x=crab.x+.3; w.y=crab.y; w.z=crab.z;
        for(int i=0;i<43;i++) life.tick(w,w,null);
        check(w.health==5 && w.hit.source().equals("Rock crab"),"crab attack");
        w.bag.add(TripWorld.STAR_BLADE,1); w.equip(TripWorld.STAR_BLADE);
        var target=new Frontier.Target(Frontier.enemyId(crab),Frontier.ENEMY,crab.x,crab.y,crab.z,"Rock crab");
        w.meadow.combat.hit(w,target,null);
        w.meadow.ticks+=15;
        w.meadow.combat.hit(w,target,null);
        check(!life.actors.contains(crab),"defeat");
        w.stage.land.rules=WorldRules.defaults(0,0);
        w.x=moth.x; w.y=moth.y; w.z=moth.z; w.graceTicks=0;
        life.caveSpawn(w,w,null,Wildlife.CRAB);
        for(int i=0;i<100;i++) life.tick(w,w,null);
        check(life.actors.equals(List.of(moth)) && w.health==5 && moth.charge==0,"peaceful");
    }

    static void reconnect() throws Exception {
        var w=start(7,0);
        var guest=start(7,1);
        var region=w.caves.region(-500,-500);
        var home=region.path.get(62);
        var source=region.basins.get(region.basins.size()-1);
        var cool=Runoff.shift(source,1,0,0);
        w.x=home.x()+.5; w.y=home.y(); w.z=home.z()+.5;
        w.stage.land.rules=WorldRules.defaults(2,0);
        w.stage.land.wildlife.caveSpawn(w,w,null,Wildlife.CRAB);
        w.stage.land.wildlife.caveSpawn(w,w,null,Wildlife.CAVE_MOTH);
        w.enableTools(); w.giveGear(TripWorld.STAR_PICK,151); w.equip(TripWorld.STAR_PICK);
        w.health=4;
        w.runoff.placed.add(Pieces.above(cool));
        var torch=new TripWorld.Cell(-481,40,-472);
        var wall=TripWorld.torchBase(torch,1);
        w.setTile(wall,TripWorld.STONE); w.bag.add(TripWorld.TORCH,1);
        check(w.place(torch,TripWorld.TORCH,0,false,wall),"shared mount");
        var dir=java.nio.file.Files.createTempDirectory("deep-");
        var file=dir.resolve("cave.shared");
        try(var save=new SharedSave(file,n->{})) {
            save.commit(new TripWorld[]{w,guest},new int[2],List.of(
                new SharedEdit(wall,TripWorld.STONE),new SharedEdit(torch,TripWorld.TORCH)));
        }
        var entry=new WorldLibrary.Entry(file,"Cave",7,true,0);
        for(int pass=0;pass<2;pass++) try(var host=new MenuHost(entry,0)) {
            var a=new SharedDesktop(host.port(),1);
            var b=new SharedDesktop(host.port(),2);
            try {
                a.prepare(); b.prepare();
                for(int i=0;i<60 && b.world.tile(cool)!=TripWorld.STONE;i++) {
                    Thread.sleep(20); b.exchange(0,SharedDesktop.Interaction.LOOK);
                }
                a.exchange(0,SharedDesktop.Interaction.LOOK);
                check(a.world.health==4 && a.world.pickRemaining()==151,"shared loadout "+a.world.health+" "+a.world.selected+" "+a.world.pickRemaining());
                for(var p:List.of(a.world,b.world)) {
                    check(p.tile(torch)==TripWorld.TORCH && p.pieces.at(torch)==1,"shared wall torch");
                    check(p.tile(cool)==TripWorld.STONE,"shared cooling");
                    for(int kind:new int[]{Wildlife.CRAB,Wildlife.CAVE_MOTH})
                        check(p.stage.land.wildlife.actors.stream().anyMatch(m->m.kind==kind),"shared creature "+kind);
                }
            } finally { a.closeSocket(); b.closeSocket(); }
        }
        java.nio.file.Files.deleteIfExists(file);
        java.nio.file.Files.deleteIfExists(dir.resolve("cave.shared.lock"));
        java.nio.file.Files.delete(dir);
    }

    public static void main(String[] args) throws Exception {
        walk(41027); walk(7);
        reconnect();
        creatures();
        magma();
        minerals();
        torches();
        descent(41027);
        descent(7);
    }
}
