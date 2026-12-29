import java.util.*;

public class DeepCheck extends VarietyCheck {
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
                check(Math.abs(c.y()-prev.y())<=1 && Math.abs(c.z()-prev.z())<=1,"ramp grade");
                check(r.open(c.x(),c.y(),c.z()) && r.open(c.x(),c.y()+2,c.z()),"clearance");
                int width=1;
                for(int s:new int[]{-1,1}) for(int j=1;j<=16 && r.open(c.x(),c.y(),c.z()+j*s);j++) width++;
                narrow=Math.min(narrow,width); wide=Math.max(wide,width);
                if(w.tile(Runoff.shift(c,0,-1,0))==0 || w.blocked(c.x()+.5,c.y(),c.z()+.5)) clear=false;
                prev=c;
            }
            if(clear) walkable++;
            check(narrow<=4 && wide>=12 && prev.y()<=-59,"varying cross-section");
            for(var mask:r.cuts) if(mask!=null) check(mask.nextSetBit(0)>=3*256,"cut protection");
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
            search: for(int y=-1;y>=-61;y--) for(int x=0;x<80;x++) {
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
        for(int x=-512;x<512;x+=128) for(int z=-512;z<512;z+=128)
            for(var s:w.caves.region(x,z).basins) if(s.y()>-48) {
                check(w.lava(s.x(),s.y(),s.z()) && !w.lava(s.x()+1,s.y(),s.z()),"single spring");
                return;
            }
        throw new AssertionError("no spring");
    }

    public static void main(String[] args) throws Exception {
        magma();
        minerals();
        torches();
        descent(41027);
        descent(7);
    }
}
