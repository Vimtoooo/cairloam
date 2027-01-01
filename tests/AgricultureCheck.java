import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

final class AgricultureCheck extends StageCCheck {
    static TripWorld.Cell plot(int x) { return new TripWorld.Cell(x,40,0); }
    static void advance(TripWorld w,int ticks) {
        for(int i=0;i<ticks;i++) w.meadow.tick(w,w,null);
    }
    static TripWorld field(int version) {
        var w=world(version);
        w.startExpedition(0);
        w.x=15.5; w.y=41; w.z=.5;
        for(int x=14;x<=18;x++) w.setTile(plot(x),TripWorld.SOIL);
        w.runoff.placed.add(plot(19));
        w.bag.copyFrom(new FieldBag());
        w.bag.add(TripWorld.SEED,2); w.selectSlot(0);
        for(var c:List.of(plot(14),plot(15))) check(w.meadow.gather(w,c),"AH1 plant");
        return w;
    }
    static void fields() throws Exception {
        var w=field(TripWorld.CURRENT);
        var wet=plot(15); var dry=plot(14);
        check(w.meadow.prompt(w,0,-1.52).startsWith("Irrigated"),"AH1 water across boundary");
        advance(w,3599);
        check(!w.meadow.gather(w,wet),"AH1 premature harvest");
        advance(w,1);
        check(w.meadow.stage(w.meadow.patches.get(wet))==TripWorld.GRAIN &&
            w.meadow.prompt(w,0,-1.52).endsWith("Ripe"),"AH1 ripe display");
        check(w.meadow.gather(w,wet) && w.bag.count(TripWorld.GRAIN)==1 &&
            w.bag.count(TripWorld.SEED)==1 && !w.meadow.gather(w,wet),"AH1 harvest once");
        check(!w.meadow.gather(w,dry),"AH1 water reached five steps");
        advance(w,1800);
        check(w.meadow.gather(w,dry),"AH1 dry harvest");

        w=field(TripWorld.CURRENT);
        advance(w,100);
        w.setTile(plot(16),TripWorld.STONE);
        check(w.meadow.prompt(w,0,-1.52).startsWith("Dry"),"AH1 blocked channel");
        advance(w,50);
        w=reopen(w);
        check(w.meadow.patches.get(wet).ready()==Meadow.GROW-50,"AH1 deadline reload");
        w.setTile(plot(16),TripWorld.SOIL);
        advance(w,2);
        check(w.meadow.patches.get(wet).ready()==Meadow.GROW-51,"AH1 irrigation restored");
        var old=field(TripWorld.WILDS);
        advance(old,20);
        check(old.meadow.patches.get(wet).ready()==Meadow.GROW,"AH1 legacy field changed");
    }
    static TripWorld pen(int version) {
        var w=world(version);
        w.startExpedition(0);
        w.bag.copyFrom(new FieldBag());
        w.bag.add(TripWorld.ROOT,4); w.bag.add(TripWorld.GRAIN,3); w.selectSlot(0);
        w.x=.5; w.y=41; w.z=-2.5;
        for(int i=0;i<2;i++) {
            var h=w.meadow.hares[i];
            h.x=i*2; h.y=41; h.z=0; h.steps=0;
            w.setTile(plot(h.x),TripWorld.SOIL);
        }
        return w;
    }
    static void herd() throws Exception {
        var lead=pen(TripWorld.CURRENT);
        var follower=lead.meadow.hares[0];
        follower.tame=true;
        lead.setTile(new TripWorld.Cell(0,40,-1),TripWorld.SOIL);
        double start=follower.pz();
        advance(lead,1);
        check(follower.pz()<start && lead.bag.count(TripWorld.ROOT)==4,"AH2 lead without spending a root");
        var w=pen(TripWorld.CURRENT);
        var a=w.meadow.hares[0]; var b=w.meadow.hares[1];
        var aim=PlayActions.aim(w,Math.PI/2,Math.atan2(-1.23,3));
        check(aim.hare()==a && !aim.use(w) && !a.tame,"AH2 root tamed wild hare");
        w.equip(TripWorld.GRAIN);
        check(aim.use(w) && b.interact(w),"AH2 tame pair");
        w.equip(TripWorld.ROOT);
        check(aim.prompt(w).contains("60s") && aim.use(w) && !aim.use(w) &&
            a.fedUntil==3600 && w.bag.count(TripWorld.ROOT)==3,"AH2 repeated root");
        w.meadow.ticks=2100;
        w=reopen(w);
        a=w.meadow.hares[0]; b=w.meadow.hares[1];
        check(a.action(w).contains("25s") && !b.interact(w) && w.bag.count(TripWorld.ROOT)==3,"AH2 blocked birth");
        w.setTile(plot(3),TripWorld.SOIL);
        w.equip(TripWorld.GRAIN);
        check(b.interact(w) && w.meadow.hares.length==5 && w.bag.count(TripWorld.GRAIN)==0,"AH2 mixed feed");
        w.equip(TripWorld.ROOT);
        check(!b.interact(w) && !w.meadow.hares[4].interact(w) && w.bag.count(TripWorld.ROOT)==3,"AH2 resting or young");
        w.meadow.ticks=b.coolUntil;
        check(b.interact(w),"AH2 cooldown ended");
        w.meadow.ticks=b.fedUntil;
        check(a.interact(w) && w.meadow.hares.length==5 && a.fedUntil>w.meadow.ticks,"AH2 expired pairing");
        var old=pen(TripWorld.WILDS);
        old.meadow.hares[0].tame=true;
        check(!old.meadow.hares[0].interact(old),"AH2 legacy root");
    }
    static void cooking() {
        var stew=TripWorld.Recipe.GRAIN_POT;
        for(var catalog:List.of(TripWorld.Recipe.catalog,TripWorld.Recipe.shared))
            check(catalog.contains(TripWorld.Recipe.GARDEN) && java.util.Collections.frequency(catalog,stew)==1,"AH3 catalogs");
        var w=pen(TripWorld.CURRENT);
        var fire=plot(6);
        w.setTile(fire,TripWorld.BENCH);
        check(!w.applyRecipe(fire,stew) && w.bag.count(TripWorld.GRAIN)==3,"AH3 wrong station");
        w.setTile(fire,TripWorld.CAMPFIRE);
        w.bag.add(TripWorld.STONE,FieldBag.SIZE*FieldBag.LIMIT);
        check(!w.applyRecipe(fire,stew) && w.bag.count(TripWorld.ROOT)==4 && w.bag.count(TripWorld.GRAIN)==3,"AH3 overflow");
        w.bag.take(TripWorld.STONE,FieldBag.LIMIT,0);
        check(w.applyRecipe(fire,stew) && w.bag.count(TripWorld.POT)==1 && w.bag.count(TripWorld.ROOT)==3 &&
            w.bag.count(TripWorld.GRAIN)==2,"AH3 recipe cost");
        w.equip(TripWorld.POT); w.food=0;
        check(w.eat() && w.food==4,"AH3 nutrition");
        w.bag.take(TripWorld.GRAIN,2,0);
        check(!w.applyRecipe(fire,stew) && w.bag.count(TripWorld.ROOT)==3,"AH3 missing grain");
        var old=pen(TripWorld.WILDS);
        old.setTile(fire,TripWorld.CAMPFIRE);
        check(!old.applyRecipe(fire,stew) && old.bag.count(TripWorld.ROOT)==4,"AH3 legacy cooking");
    }
    static void sharedHerd() throws Exception {
        var dir=Files.createTempDirectory("herd-rejoin");
        var path=dir.resolve("farm.shared");
        var entry=new WorldLibrary.Entry(path,"Farm",41027,true,0);
        var w=pen(TripWorld.CURRENT);
        var v=world(); v.startExpedition(1);
        w.z=v.z=-.75; v.x=2.5; v.y=41;
        v.bag.copyFrom(new FieldBag()); v.bag.add(TripWorld.GRAIN,2); v.selectSlot(0);
        for(int i=0;i<2;i++) w.meadow.hares[i].tame=true;
        var edits=new ArrayList<SharedEdit>();
        // A stone walkway keeps the other hare from following the first arrival off the aim line.
        for(int x:new int[]{0,2,3}) for(int z:new int[]{-1,0}) {
            var c=new TripWorld.Cell(x,40,z);
            int floor=z==0?TripWorld.SOIL:TripWorld.STONE;
            w.setTile(c,floor);
            edits.add(new SharedEdit(c,floor));
        }
        try(var save=new SharedSave(path,n->{})) {save.commit(new TripWorld[]{w,v},new int[2],edits);}
        // Feed a root, restart to pair with grain, then restart to inspect the young hare.
        for(int pass=0;pass<3;pass++) try(var host=new MenuHost(entry,0)) {
            var first=new SharedDesktop(host.port(),1);
            var second=new SharedDesktop(host.port(),2);
            try {
                if(pass==0) {first.prepare();second.prepare();} else {second.prepare();first.prepare();}
                for(var seat:List.of(first,second)) {seat.yaw=Math.PI/2;seat.pitch=Math.atan2(-1.23,1.25);}
                if(pass==0) {
                    first.exchange(0,SharedDesktop.Interaction.USE);
                    first.exchange(0,SharedDesktop.Interaction.USE);
                    second.exchange(0,SharedDesktop.Interaction.LOOK);
                    check(second.world.meadow.hares[0].fedUntil-second.world.meadow.ticks>1800,"root time");
                }
                if(pass==1) {
                    second.exchange(0,SharedDesktop.Interaction.USE);
                    second.exchange(0,SharedDesktop.Interaction.USE);
                    first.exchange(0,SharedDesktop.Interaction.LOOK);
                }
                for(var seat:List.of(first,second)) {
                    var herd=seat.world.meadow.hares;
                    check(herd.length==(pass==0?4:5),"AH2 shared herd size after restart "+pass);
                    if(pass>0) check(herd[4].tame && herd[4].adultAt>seat.world.meadow.ticks,"AH2 shared child");
                }
                check(first.world.bag.count(TripWorld.ROOT)==3 && second.world.bag.count(TripWorld.GRAIN)==(pass==0?2:1),"payment "+pass);
            } finally {first.closeSocket();second.closeSocket();}
        }
        Files.delete(path);
        Files.deleteIfExists(dir.resolve("farm.shared.lock"));
        Files.delete(dir);
    }
    static void mixedFields() throws Exception {
        for(var stock:List.of(TripWorld.Recipe.SUN,TripWorld.Recipe.RED)) {
            var w=field(TripWorld.CURRENT);
            w.bag.copyFrom(new FieldBag());
            for(int k:stock.rows[0]) w.bag.add(k,1);
            check(w.applyRecipe(null,stock) && w.bag.count(stock.output)==2,"AH4 propagation");
            check(!stock.supportedMaterials(world(TripWorld.WILDS)) &&
                Workshop.accepts(TripWorld.HARVEST_FILTER,stock.output),"AH4 filter and legacy");
            var c=plot(16);
            w.equip(stock.output);
            check(w.meadow.gather(w,c) && !w.meadow.gather(w,c),"AH4 planting");
            long start=Meadow.gardenTime(stock.output);
            check(w.meadow.stage(w.meadow.patches.get(c))==-1,"AH4 sprout");
            advance(w,2);
            check(w.meadow.patches.get(c).ready()==start-6,"AH4 irrigation");
            w.bag.add(TripWorld.LEAVES,2);
            check(w.applyRecipe(null,TripWorld.Recipe.MULCH),"AH5 compost recipe");
            w.equip(TripWorld.COMPOST);
            check(!w.meadow.gather(w,plot(17)) && w.meadow.gather(w,c) && w.bag.count(TripWorld.COMPOST)==0,"AH5 treatment");
            w=reopen(w);
            check(w.meadow.patches.get(c).ready()==start-1806,"AH5 saved growth");
            w.bag.add(TripWorld.COMPOST,10); w.equip(TripWorld.COMPOST);
            check(w.meadow.gather(w,plot(15)) && w.meadow.patches.get(plot(15)).ready()==Meadow.GROW-901,"AH5 grain");
            boolean growing=false;
            while(w.meadow.patches.get(c).ready()>0) {
                growing|=w.meadow.stage(w.meadow.patches.get(c))==-2;
                check(w.meadow.gather(w,c),"AH5 compost progress");
            }
            int left=w.bag.count(TripWorld.COMPOST);
            check(growing && !w.meadow.gather(w,c) && w.bag.count(TripWorld.COMPOST)==left,"AH5 ripe refusal");
            w.bag.copyFrom(new FieldBag()); w.bag.add(TripWorld.STONE,FieldBag.SIZE*FieldBag.LIMIT);
            check(!w.meadow.gather(w,c) && w.meadow.stage(w.meadow.patches.get(c))==stock.output,"AH4 full pack");
            w.bag.copyFrom(new FieldBag());
            check(w.meadow.gather(w,c) && w.bag.count(stock.output)==3 && !w.meadow.patches.containsKey(c),"AH4 harvest");
        }
    }
    static Frontier.Target animal(TripWorld w,int index) {
        return w.meadow.frontier.targets(w).stream().filter(t->t.id()==Livestock.FIRST+index).findFirst().orElseThrow();
    }
    static void farm() throws Exception {
        check(world(TripWorld.WILDS).meadow.frontier.pasture.stock.herd.isEmpty(),"AH6 legacy livestock");
        for(int index:new int[]{0,2}) {
            var w=world(); w.startExpedition(0);
            var f=w.meadow.frontier;
            var herd=f.pasture.stock.herd;
            check(herd.size()==4 && herd.get(0).hen() && !herd.get(2).hen(),"AH6 starter herd");
            var parent=herd.get(index);
            var a=animal(w,index); var b=animal(w,index+1);
            w.x=a.x(); w.y=a.y(); w.z=a.z()+2;
            w.bag.copyFrom(new FieldBag());
            w.bag.add(TripWorld.STONE,1); w.bag.add(parent.feed(),5); w.selectSlot(0);
            check(!f.use(w,a) && !w.meadow.combat.hit(w,a,null),"AH6 wrong feed or attack");
            w.equip(parent.feed());
            var aim=PlayActions.aim(w,-Math.PI/2,Math.atan2((parent.hen()?.35:.85)-1.6,2));
            check(aim.id()==a.id() && aim.use(w) && !aim.use(w) && w.bag.count(parent.feed())==4,"AH6 repeated feed");
            var base=Habitat.cell(herd.get(index+1).body);
            for(var d:Runoff.sides) w.setTile(Runoff.shift(base,d[0],0,d[1]),TripWorld.STONE);
            check(!f.use(w,b) && w.bag.count(parent.feed())==4,"AH7 blocked birth");
            // The grower's planted strip can occupy the south side of the pen.
            var site=Runoff.shift(base,0,0,-1);
            w.setTile(site,0); w.setTile(Runoff.shift(site,0,-1,0),TripWorld.SOIL);
            var peer=world(); peer.x=site.x()+.5; peer.y=site.y(); peer.z=site.z()+.5;
            check(!f.use(w,b,peer) && w.bag.count(parent.feed())==4,"AH7 occupied birth");
            check(f.use(w,b) && herd.size()==5 && !f.use(w,animal(w,4)) && w.bag.count(parent.feed())==3,"AH7 birth "+index+" "+w.stage.notice);
            w=reopen(w);
            f=w.meadow.frontier;
            herd=f.pasture.stock.herd;
            check(herd.size()==5 && herd.get(4).adultAt==7200 && herd.get(4).hen()==parent.hen(),"AH7 saved young");
            w.meadow.ticks=3599;
            check(!f.use(w,animal(w,index)),"AH6 early product");
            w.meadow.ticks++;
            w.bag.copyFrom(new FieldBag()); w.bag.add(TripWorld.STONE,FieldBag.SIZE*FieldBag.LIMIT);
            check(!f.use(w,animal(w,index)) && herd.get(index).productAt==3600,"AH6 overflow");
            w.bag.copyFrom(new FieldBag());
            check(f.use(w,animal(w,index)) && !f.use(w,animal(w,index)) && w.bag.count(parent.product())==1,"AH6 collect once");
            w.meadow.ticks=7200;
            w.bag.add(parent.feed(),1); w.equip(parent.feed());
            check(f.use(w,animal(w,4)),"AH7 mature");
        }
    }
    static void supper() {
        var w=world();
        var recipe=TripWorld.Recipe.SUPPER;
        w.bag.copyFrom(new FieldBag());
        for(int k:recipe.rows[0]) w.bag.add(k,2);
        check(!w.applyRecipe(null,recipe),"AH8 cold pie");
        var fire=plot(4);
        w.setTile(fire,TripWorld.CAMPFIRE);
        w.bag.add(TripWorld.STONE,FieldBag.SIZE*FieldBag.LIMIT);
        check(!w.applyRecipe(fire,recipe) && w.bag.count(TripWorld.MILK)==2,"AH8 full pack");
        w.bag.take(TripWorld.STONE,FieldBag.LIMIT,0);
        check(w.applyRecipe(fire,recipe) && w.bag.count(TripWorld.PIE)==1,"AH8 pie");
        w.equip(TripWorld.PIE); w.food=0;
        check(w.eat() && w.food==5,"AH8 nutrition");
    }
    static void herdLimits() throws Exception {
        var w=world();
        var f=w.meadow.frontier;
        var herd=f.pasture.stock.herd;
        var hen=herd.get(0);
        var cow=herd.get(2);
        var a=animal(w,0);
        w.x=a.x(); w.y=a.y(); w.z=a.z()+2;
        w.bag.add(TripWorld.MAIZE,4); w.equip(TripWorld.MAIZE);
        advance(w,1);
        check(hen.body.z>a.z() && !cow.walking && w.bag.count(TripWorld.MAIZE)==4,"AH6 maize lead");
        check(f.use(w,animal(w,0)),"AH7 first hen");
        cow.body.x=a.x()+1; cow.body.z=a.z(); cow.body.y=a.y();
        w.bag.add(TripWorld.CLOVER,2); w.equip(TripWorld.CLOVER);
        check(f.use(w,animal(w,2)) && herd.size()==4 && hen.pairUntil>0,"AH7 species isolation");
        w.meadow.ticks=hen.pairUntil;
        w.equip(TripWorld.MAIZE);
        check(f.use(w,animal(w,1)) && herd.size()==4,"AH7 expired pairing");
        for(int i=2;i<Livestock.LIMIT;i++)
            herd.add(new Livestock.Stock(Livestock.HEN,f.pasture.village.at(i,1,-3)));
        w.meadow.ticks=hen.productAt;
        check(f.use(w,animal(w,0)) && f.use(w,animal(w,0)) && hen.productAt>w.meadow.ticks &&
            hen.pairUntil==0 && herd.size()==Livestock.LIMIT+2,"AH7 productive at cap");
        check(reopen(w).meadow.frontier.pasture.stock.herd.size()==herd.size(),"AH7 cap reload");
    }
    static void sharedFarm() throws Exception {
        var dir=Files.createTempDirectory("farm-yield");
        var path=dir.resolve("yield.shared");
        var entry=new WorldLibrary.Entry(path,"Pasture",41027,true,0);
        var w=world(); var v=world();
        w.startExpedition(0); v.startExpedition(1);
        var stock=w.meadow.frontier.pasture.stock;
        var hen=stock.herd.get(0);
        w.x=hen.body.x; v.x=w.x+1;
        w.z=v.z=hen.body.z-1;
        w.y=v.y=hen.body.y;
        w.bag.copyFrom(new FieldBag()); v.bag.copyFrom(new FieldBag());
        w.bag.add(TripWorld.MAIZE,1); w.selectSlot(0);
        check(w.meadow.frontier.use(w,animal(w,0)),"AH6 feed for shared recovery");
        w.meadow.ticks=3600;
        try(var save=new SharedSave(path,n->{})) {
            save.commit(new TripWorld[]{w,v},new int[2],List.of());
        }
        for(int pass=0;pass<2;pass++) try(var host=new MenuHost(entry,0)) {
            var first=new SharedDesktop(host.port(),1);
            var second=new SharedDesktop(host.port(),2);
            try {
                if(pass==0) { first.prepare(); second.prepare(); }
                else { second.prepare(); first.prepare(); }
                for(var seat:List.of(first,second)) {
                    double dx=hen.body.x-seat.world.x,dz=hen.body.z-seat.world.z;
                    seat.yaw=Math.atan2(dz,dx);
                    seat.pitch=Math.atan2(-1.25,Math.hypot(dx,dz));
                    check(PlayActions.aim(seat.world,seat.yaw,seat.pitch).id()==Livestock.FIRST,"AH6 shared aim");
                    seat.exchange(0,SharedDesktop.Interaction.USE);
                    check(seat.world.meadow.frontier.pasture.stock.herd.get(0).productAt==0,"AH6 stale egg");
                }
                check(first.world.bag.count(TripWorld.EGG)==1 && second.world.bag.count(TripWorld.EGG)==0,
                    "AH6 duplicate shared egg "+pass);
            } finally { first.closeSocket(); second.closeSocket(); }
        }
        Files.delete(path);
        Files.deleteIfExists(dir.resolve("yield.shared.lock"));
        Files.delete(dir);
    }
    public static void main(String[] args) throws Exception {
        herdLimits();
        sharedFarm();
        farm();
        supper();
        mixedFields();
        fields();
        herd();
        cooking();
        sharedHerd();
        System.out.println("Agriculture checks passed");
    }
}
