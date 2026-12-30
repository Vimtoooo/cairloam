import java.util.*;

public class UnderCheck extends VarietyCheck {
    static void approach(TripWorld w,TripWorld.Cell fork,TripWorld.Cell chamber) {
        var queue=new ArrayDeque<TripWorld.Cell>();
        var seen=new HashSet<TripWorld.Cell>();
        queue.add(fork);
        while(!queue.isEmpty()) {
            var c=queue.remove();
            if(!seen.add(c) || Math.abs(c.x()-fork.x())>10 || Math.abs(c.z()-fork.z())>30 ||
                !StageE.clear(w,c) || w.lava(c.x(),c.y(),c.z())) continue;
            if(Math.hypot(c.x()-chamber.x(),c.z()-chamber.z())<=2) return;
            for(var d:Runoff.sides) queue.add(Runoff.side(c,d));
        }
        throw new AssertionError("No dry route from "+fork+" to "+chamber);
    }

    static void galleries(int seed) throws Exception {
        var w=start(seed,0);
        var s=w.caves.region(-12,70).site;
        System.out.println(seed+" supplies "+s.supplies+" crystal chamber "+s.mine+" ruin "+s.ruin+" pool "+s.pool);
        check(StageCCheck.world(25).caves.region(-12,70).site==null,"retroactive gallery");
        var path=w.caves.region(-12,70).path;
        approach(w,path.get(44),s.mine);
        approach(w,path.get(75),s.ruin);
        w.x=s.supplies.x()-.5; w.y=s.supplies.y(); w.z=s.supplies.z()+.5;
        w.advanceClock();
        check(w.meadow.freight.rails.size()==6,"mine rail");
        var rail=s.sleepers.get(0);
        w.crouched=true;
        w.bag.copyFrom(new FieldBag()); w.selectSlot(0);
        w.meadow.freight.use(w,rail,0);
        check(!w.meadow.freight.rails.containsKey(rail),"salvage rail");
        var before=new FieldBag();
        before.copyFrom(w.bag);
        w.bag.add(TripWorld.STONE,FieldBag.SIZE*FieldBag.LIMIT);
        w.mine(s.supplies);
        check(w.tile(s.supplies)==TripWorld.SUPPLIES && w.bag.count(TripWorld.TORCH)==0,"partial cache");
        w.bag.copyFrom(before);
        w.mine(s.supplies);
        check(w.bag.count(TripWorld.TORCH)==4,"cache");
        w=StageCCheck.reopen(w);
        w.advanceClock(); w.mine(s.supplies);
        check(w.bag.count(TripWorld.TORCH)==4 && w.meadow.freight.rails.size()==5,"repeated supplies");
        var crystal=Underground.at(s.mine,4,0,0);
        check(w.tile(crystal)==TripWorld.CRYSTAL,"cluster");
        var light=new BlockLight(w,crystal.x(),crystal.z(),8,8).interior(crystal.x(),crystal.z(),8);
        check(light.sample(crystal.x(),crystal.y(),crystal.z())%BlockLight.RADIX==BlockLight.RANGE,"crystal light");
        w.enableTools(); w.giveGear(FieldBag.PICK,64); w.equip(FieldBag.PICK);
        w.mine(crystal);
        check(w.tile(crystal)==0 && w.place(crystal,TripWorld.CRYSTAL),"reuse crystal");
        for(int k:new int[]{TripWorld.BASALT,TripWorld.FISSURE}) {
            int found=0;
            for(var c:s.blocks.keySet()) if(Math.abs(c.y()-s.pool.y())<=3 && w.tile(c)==k) found++;
            check(found>0,"basin material "+k);
        }
        w.mine(s.vault); check(w.tile(s.vault)==TripWorld.RELIQUARY,"locked");
        w.stage.land.rules=WorldRules.defaults(2,0);
        w.graceTicks=0;
        w.mine(s.seals[2]);
        check(w.health==5 && s.next(w)==0,"out of order trap");
        for(var seal:s.seals) w.mine(seal);
        check(s.next(w)==3,"sequence");
    }
    static Wildlife.Actor boss(TripWorld w) {
        return w.stage.land.wildlife.actors.stream().filter(m->m.kind==Wildlife.KILN).findFirst().orElse(null);
    }
    static void guardian() throws Exception {
        var w=start(7,0);
        var s=w.caves.region(-12,70).site;
        w.stage.land.rules=WorldRules.defaults(2,0);
        w.enableTools();
        w.x=s.ruin.x()+2.5; w.y=s.ruin.y(); w.z=s.ruin.z()+.5;
        w.meadow.ticks=1;
        for(var c:s.seals) w.mine(c);
        w.mine(s.vault);
        check(w.tile(s.vault)==TripWorld.RELIQUARY,"claimed before fight");
        w.advanceClock();
        check(boss(w)!=null && boss(w).charge==70,"wind-up");
        w.bag.add(TripWorld.STAR_BLADE,1); w.equip(TripWorld.STAR_BLADE);
        double pitch=Math.atan2(-.75,2);
        var aim=PlayActions.aim(w,Math.PI,pitch);
        check(aim.id()==s.guardianId() && !aim.attack(w),"bypassed armor");
        w.z+=2;
        for(int i=0;i<70;i++) w.advanceClock();
        check(w.health==6 && boss(w).charge<0,"dodge");
        w.z-=2;
        check(PlayActions.aim(w,Math.PI,pitch).attack(w),"counter");
        w=StageCCheck.reopen(w);
        check(w.meadow.combat.hp(s.guardianId(),Frontier.ENEMY)==23 && boss(w)!=null,"saved damage");
        for(int i=0;i<181;i++) w.advanceClock();
        check(w.health==5 && w.hit.source().equals("Kilnheart"),"blast");
        for(int i=0;i<4;i++) {
            for(int j=0;j<13;j++) w.advanceClock();
            check(PlayActions.aim(w,Math.PI,pitch).attack(w),"strike "+i);
        }
        check(boss(w)==null && w.meadow.combat.dead(s.guardianId()),"defeat");
        for(int i=0;i<70;i++) w.advanceClock();
        w=StageCCheck.reopen(w);
        w.advanceClock(); check(boss(w)==null,"resurrected");
        w.mine(s.vault); w.mine(s.vault);
        check(w.bag.count(TripWorld.CORE)==1,"core count");
        var bench=Underground.at(s.ruin,2,0,2);
        w.setTile(bench,TripWorld.BENCH);
        w.bag.add(TripWorld.STICK,1); w.bag.add(TripWorld.STAR_BAR,1);
        var recipe=TripWorld.Recipe.shared.stream().filter(r->r.output==TripWorld.CINDER_BLADE).findFirst().orElseThrow();
        check(w.applyRecipe(bench,recipe) && w.bag.count(TripWorld.CORE)==0,"forge");
        w.equip(TripWorld.CINDER_BLADE);
        check(Combat.damage(w)==9 && Frontier.reach(w)==3,"blade");
        var p=start(7,0);
        p.stage.land.rules=WorldRules.defaults(0,0);
        p.x=w.x; p.y=w.y; p.z=w.z;
        p.mine(s.seals[2]);
        for(var c:s.seals) p.mine(c);
        p.advanceClock(); p.mine(s.vault);
        check(p.health==6 && boss(p)==null && p.bag.count(TripWorld.CORE)==1,"peaceful solution");
    }

    static void equipment() throws Exception {
        var w=start(7,0);
        w.enableTools();
        var bench=new TripWorld.Cell(0,40,12);
        w.setTile(bench,TripWorld.BENCH);
        for(int tier=1;tier<=4;tier++) {
            for(int part=0;part<3;part++) {
                var r=TripWorld.Recipe.armor.get(tier*3+part);
                check(!r.supportedMaterials(StageCCheck.world(25)) && TripWorld.Recipe.shared.contains(r),"tier compatibility");
                for(int k=1;k<r.cost.length;k++) if(r.cost[k]>0) w.bag.add(k,r.cost[k]);
                check(w.takeResult(bench,r,false) && w.stage.tier[part]==tier && w.stage.armor[part]==8+4*tier,r.title);
            }
            w.stage.guard=0;
            check(!w.stage.absorb() && w.stage.absorb(),"guard");
            w=StageCCheck.reopen(w);
            check(w.stage.tier[1]==tier && w.stage.armor[1]==7+4*tier,"saved vest");
        }
        w.bag.add(TripWorld.CU_BAR,4);
        check(!w.applyRecipe(bench,TripWorld.Recipe.CAP) && w.bag.count(TripWorld.CU_BAR)==4,"downgrade");
        w.stage.armor[1]=0;
        check(w.applyRecipe(bench,TripWorld.Recipe.MEND) && w.stage.armor[1]==24,"mend");
        w.bag.add(TripWorld.CLAY,1); w.bag.add(TripWorld.SHALE,1);
        var chalk=TripWorld.Recipe.catalog.stream().filter(r->r.output==TripWorld.CHALK).findFirst().orElseThrow();
        check(w.applyRecipe(null,chalk),"chalk craft");
        var mark=new TripWorld.Cell(4,41,10);
        check(!w.place(mark,TripWorld.CHALK),"floating mark");
        for(int i=0;i<12;i++) {
            var base=TripWorld.torchBase(mark,i<4?0:1+i%4);
            w.setTile(base,TripWorld.STONE); w.crouched=i>=8;
            check(w.place(mark,TripWorld.CHALK,i*Math.PI/2,false,base),"chalk support");
            w=StageCCheck.reopen(w);
            check(w.pieces.at(mark)==i && !w.blocked(4.5,41,10.5),"direction "+i);
            w.mine(base); check(w.tile(base)==TripWorld.STONE,"orphan mark");
            w.mine(mark); check(w.bag.count(TripWorld.CHALK)==6,"lost chalk");
        }
    }
    static void reconnect() throws Exception {
        var w=start(7,0);
        var second=start(7,1);
        var site=w.caves.region(-12,70).site;
        w.stage.land.rules=WorldRules.defaults(2,0);
        w.x=site.ruin.x()+2.5; w.y=site.ruin.y(); w.z=site.ruin.z()+.5;
        w.stage.tier[1]=4; w.stage.armor[1]=19; w.stage.worn=2;
        var events=new ArrayList<SharedEdit>();
        for(var c:site.seals) {
            w.mine(c); events.add(new SharedEdit(c,0));
        }
        var mark=Underground.at(site.ruin,1,0,1);
        w.bag.add(TripWorld.CHALK,1);
        check(w.place(mark,TripWorld.CHALK,Math.PI,false),"shared chalk");
        events.add(new SharedEdit(mark,TripWorld.CHALK));
        w.advanceClock();
        w.meadow.combat.wounds.put(site.guardianId(),new Combat.Health(23,0));
        var dir=java.nio.file.Files.createTempDirectory("kiln-");
        var file=dir.resolve("hall.shared");
        try(var save=new SharedSave(file,n->{})) {
            save.commit(new TripWorld[]{w,second},new int[2],events);
        }
        var entry=new WorldLibrary.Entry(file,"Hall",7,true,0);
        for(int pass=0;pass<2;pass++) try(var host=new MenuHost(entry,0)) {
            var a=new SharedDesktop(host.port(),1);
            var b=new SharedDesktop(host.port(),2);
            try {
                a.prepare(); b.prepare();
                a.exchange(0,SharedDesktop.Interaction.LOOK);
                b.exchange(0,SharedDesktop.Interaction.LOOK);
                for(var p:List.of(a.world,b.world)) {
                    check(boss(p)!=null && p.meadow.combat.hp(site.guardianId(),Frontier.ENEMY)==23,"shared guardian");
                    check(site.next(p)==3 && p.tile(mark)==TripWorld.CHALK && p.pieces.at(mark)==2,"shared marks and seals");
                }
                check(a.world.stage.tier[1]==4 && a.world.stage.armor[1]==19 && b.world.stage.armor[1]==-1,"seat gear");
            } finally { a.closeSocket(); b.closeSocket(); }
        }
        java.nio.file.Files.deleteIfExists(file);
        java.nio.file.Files.deleteIfExists(dir.resolve("hall.shared.lock"));
        java.nio.file.Files.delete(dir);
    }

    static void contest() throws Exception {
        var w=start(7,0);
        var peer=start(7,1);
        var site=w.caves.region(-12,70).site;
        var events=new ArrayList<SharedEdit>();
        for(var seal:site.seals) {
            w.mine(seal);
            events.add(new SharedEdit(seal,0));
        }
        w.meadow.combat.wounds.put(site.guardianId(),new Combat.Health(0,Long.MAX_VALUE));
        contest(w,peer,events,site.vault,TripWorld.CORE);
    }
    static void contest(TripWorld w,TripWorld peer,List<SharedEdit> events,TripWorld.Cell cache,int reward) throws Exception {
        w.x=cache.x()+.5; peer.x=w.x+1;
        w.z=peer.z=cache.z()+2.5; w.y=peer.y=cache.y();
        var dir=java.nio.file.Files.createTempDirectory("relic-");
        var file=dir.resolve("loot.shared");
        try(var save=new SharedSave(file,n->{})) {
            save.commit(new TripWorld[]{w,peer},new int[2],events);
        }
        var entry=new WorldLibrary.Entry(file,"Relic",7,true,0);
        for(int pass=0;pass<2;pass++) try(var host=new MenuHost(entry,0)) {
            var a=new SharedDesktop(host.port(),1);
            var b=new SharedDesktop(host.port(),2);
            try {
                if(pass==0) { a.prepare(); b.prepare(); } else { b.prepare(); a.prepare(); }
                if(pass==0) for(int i=0;i<60 && a.world.tile(cache)!=0;i++) {
                    for(var seat:List.of(a,b)) {
                        var p=seat.world;
                        double dx=cache.x()+.5-p.x,dz=cache.z()+.5-p.z;
                        seat.yaw=Math.atan2(dz,dx);
                        seat.pitch=Math.atan2(cache.y()+.5-p.y-1.6,Math.hypot(dx,dz));
                        seat.exchange(0,SharedDesktop.Interaction.MINE);
                    }
                    Thread.sleep(30);
                }
                a.exchange(0,SharedDesktop.Interaction.LOOK);
                b.exchange(0,SharedDesktop.Interaction.LOOK);
                check(a.world.tile(cache)==0 && b.world.tile(cache)==0,"cache still present");
                check(a.world.bag.count(reward)+b.world.bag.count(reward)==1,"cache reward count");
            } finally { a.closeSocket(); b.closeSocket(); }
        }
        java.nio.file.Files.deleteIfExists(file);
        java.nio.file.Files.deleteIfExists(dir.resolve("loot.shared.lock"));
        java.nio.file.Files.delete(dir);
    }
    public static void main(String[] args) throws Exception {
        contest(); reconnect(); guardian(); equipment(); galleries(7); galleries(41027);
    }
}
