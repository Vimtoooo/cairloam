final class ControlsCheck {
    static void check(boolean ok,String reason) { if (!ok) throw new AssertionError(reason); }
    public static void main(String[] args) throws Exception {
        if (args.length==3) {
            try (var save=new SharedSave(java.nio.file.Path.of(args[0]),n->{})) {
                var seats=new TripWorld[2];
                for (int i=0;i<2;i++) seats[i]=new TripWorld(new com.badlogic.gdx.utils.JsonReader().parse(
                    ControlsCheck.class.getResourceAsStream("/m1-trip.json")),Integer.parseInt(args[1]),TripWorld.CURRENT);
                for (int i=0;i<2;i++) {
                    seats[i].x=i==0?-1.5:.5; seats[i].z=-.5; seats[i].y=7;
                }
                seats[Integer.parseInt(args[2])].bag.add(TripWorld.PLANKS,args[0].endsWith("crafting.save")?8:4);
                save.commit(seats,new int[2],java.util.List.of());
            }
            return;
        }
        var input=new PlayActions();
        check(!input.mine(true,true,0,true) && !input.mine(false,true,0,false),"attack leaked into wall");
        check(input.mine(true,true,0,false) && !input.mine(false,true,1,false),"slot change");
        input.cancel();
        check(!input.mine(false,true,1,false),"menu resumed mining");
        var w=SettlementCheck.world();
        var h=w.meadow.hares[0];
        var aim=new PlayActions.Aim(null,h);
        check(aim.living() && !aim.use(w) && h.alive(),"right click killed hare");
        w.bag.copyFrom(new FieldBag());
        w.bag.add(TripWorld.SPEAR,1); w.selectSlot(0);
        w.x=h.px()-1; w.y=h.y; w.z=h.pz();
        check(aim.attack(w) && !aim.attack(w) && h.alive(),"cooldown");
        w=SettlementCheck.reopen(w);
        h=w.meadow.hares[0];
        check(w.meadow.combat.hp(h.id,-1)==1,"wounded after reload");
        w.meadow.ticks+=12;
        aim=new PlayActions.Aim(null,h);
        check(aim.attack(w) && !aim.attack(w) && !h.alive(),"duplicate death");
        w=SettlementCheck.reopen(w);
        w.bag.add(TripWorld.SOIL,2000);
        w.meadow.combat.collect(w);
        check(w.meadow.combat.loot.size()==1,"full pack destroyed loot");
        w.bag.take(TripWorld.SOIL,32,1);
        w.meadow.combat.collect(w);
        w.meadow.combat.collect(w);
        check(w.bag.count(TripWorld.RAW_MEAT)==1 && w.meadow.combat.loot.isEmpty(),"loot not unique");
        var ridge=SettlementCheck.world();
        ridge.x=ridge.grazerX()-2; ridge.z=TripWorld.GRAZER_Z;
        ridge.y=ridge.standingY(TripWorld.floor(ridge.grazerX()),2);
        ridge.bag.add(TripWorld.SWORD,1); ridge.equip(TripWorld.SWORD);
        var grazer=PlayActions.aim(ridge,0,Math.atan2(-1.05,2));
        check(grazer.id()==Frontier.GRAZER && grazer.attack(ridge),"grazer not targetable");
        ridge.meadow.ticks+=12;
        check(grazer.attack(ridge) && !grazer.attack(ridge) && ridge.meadow.combat.dead(Frontier.GRAZER),"grazer duplicate death");
        ridge.timeOfDay=19*TripWorld.HOUR;
        for (var patrol:TripWorld.Patrol.values()) {
            ridge.x=patrol.x(ridge)-2; ridge.y=ridge.standingY(TripWorld.floor(patrol.x(ridge)),2);
            var aimPatrol=PlayActions.aim(ridge,0,Math.atan2(patrol.y(ridge)-ridge.y-1.6,2));
            check(aimPatrol.id()==Frontier.PATROL+patrol.ordinal() && aimPatrol.attack(ridge),"patrol aim");
            ridge.meadow.ticks+=12;
            check(aimPatrol.attack(ridge) && !patrol.active(ridge) && !patrol.touches(ridge),"defeated patrol");
        }
        var other=SettlementCheck.world();
        w.x=0; w.z=0; other.x=2; other.z=0; w.y=other.y=24;
        check(!Combat.duel(w,other,0,0) && other.recoilTicks==0 && other.red()==0,"PvP default");
        w.stage.land.rules=w.rules().cycle(6);
        check(!Combat.duel(w,other,Math.PI,0) && Combat.duel(w,other,0,0) && !Combat.duel(w,other,0,0),"PvP validation");
        check(other.recoilTicks==10 && other.recoilX>0 && other.red()>0,"PvP response");
        var keys=new KeyBindings();
        check(!keys.active(Bind.RESTORE) && !keys.active(Bind.HUNT) && !keys.active(Bind.TOOL) && keys.active(Bind.USES),"obsolete shortcuts");
        keys.leftHanded=true;
        keys.assign(Bind.HUNT,com.badlogic.gdx.Input.Keys.J);
        var props=new java.util.Properties(); keys.write(props);
        keys=new KeyBindings();
        check(keys.read(props) && keys.active(Bind.HUNT) && keys.primary()==1 && keys.use()==0 &&
            keys.code(Bind.JOURNAL)==Bind.HUNT.initial,"profile migration");
        tools();
        crafting();
        expedition();
        sharedDuel();
        heldMining();
        sharedMining();
        System.out.println("Controls, combat and equipment passed");
    }
    static void heldMining() {
        var w=SettlementCheck.world();
        var input=new PlayActions();
        var dig=new Dig();
        var cell=SettlementCheck.TOP;
        w.setTile(cell,TripWorld.SOIL);
        var hit=new TripWorld.RayHit(cell,Pieces.above(cell));
        check(input.mine(true,true,0,false) && !dig.target(w,null,"T"),"press over air");
        check(input.mine(false,true,0,false) && dig.target(w,hit,"T"),"first contact");
        dig.hold(w,cell,TripWorld.SOIL,0);
        check(dig.hold(w,cell,TripWorld.SOIL,200_000_000)>.3,"partial dig");
        check(!dig.target(w,null,"T") && dig.progress==0 && dig.face==null,"lose contact");
        check(input.mine(false,true,0,false) && dig.target(w,hit,"T") &&
            dig.hold(w,cell,TripWorld.SOIL,250_000_000)<.01,"no progress across a brief miss");
        check(dig.hold(w,cell,TripWorld.SOIL,550_000_000)==.5f,"halfway through soil");
        check(dig.hold(w,cell,TripWorld.SOIL,850_000_000)==1,"finish after fresh hold");
        dig.cancel();
        check(input.mine(false,true,0,false) && !dig.target(w,null,"T"),"gap after break");
        check(!input.mine(false,false,0,false) && !input.mine(false,true,0,false),"release in air");
    }
    static void sharedMining() throws Exception {
        var dir=java.nio.file.Files.createTempDirectory("held-mining");
        var path=dir.resolve("mine.save");
        var entry=new WorldLibrary.Entry(path,"Mining",41027,true,0);
        try (var host=new MenuHost(entry,0)) {
            var client=new SharedDesktop(host.port(),1);
            try {
                client.prepare();
                int hand=client.world.hand;
                client.pitch=-Math.PI/2;
                check(client.actions.mine(true,true,hand,false),"initial press");
                client.exchange(0,SharedDesktop.Interaction.MINE);
                var target=client.dig.cell;
                check(target!=null && client.dig.progress>0,"ground contact");
                client.pitch=Math.PI/2;
                client.exchange(0,SharedDesktop.Interaction.MINE);
                check(client.dig.cell==null && client.dig.progress==0,"clear cracks in air");
                check(client.actions.mine(false,true,hand,false),"lost held input over air");
                client.pitch=-Math.PI/2;
                client.exchange(0,SharedDesktop.Interaction.MINE);
                check(target.equals(client.dig.cell) && client.dig.progress>0 && client.dig.progress<.01f,
                    "reacquire from zero");
                for (int i=0;i<50 && client.world.tile(target)!=0;i++) {
                    Thread.sleep(25);
                    check(client.actions.mine(false,true,hand,false),"released while looking at block");
                    client.exchange(0,SharedDesktop.Interaction.MINE);
                }
                check(client.world.tile(target)==0,"host did not finish mining");
                check(!client.actions.mine(false,false,hand,false),"release");
            } finally { client.closeSocket(); }
        } finally {
            java.nio.file.Files.deleteIfExists(path);
            java.nio.file.Files.deleteIfExists(dir.resolve("mine.save.lock"));
            java.nio.file.Files.deleteIfExists(dir);
        }
    }
    static void sharedDuel() throws Exception {
        var dir=java.nio.file.Files.createTempDirectory("duel");
        var path=dir.resolve("duel.save");
        var entry=new WorldLibrary.Entry(path,"Duel",41027,true,0);
        try {
            for (int pass=0;pass<2;pass++) try (var host=new MenuHost(entry,0)) {
                var first=new SharedDesktop(host.port(),1);
                var second=new SharedDesktop(host.port(),2);
                try {
                    second.prepare(); first.prepare();
                    first.yaw=0; first.pitch=0;
                    check(first.world.rules().pvp()==(pass==1),"PvP rule after restart");
                    if (pass==1) {
                        check(second.world.health==TripWorld.MAX_HEALTH-1,"PvP damage after restart");
                        continue;
                    }
                    first.exchange(0,SharedDesktop.Interaction.DUEL);
                    second.exchange(0,SharedDesktop.Interaction.LOOK);
                    check(second.world.health==TripWorld.MAX_HEALTH,"disabled PvP");
                    host.session.applyRules(first.world.rules().cycle(6));
                    first.exchange(0,SharedDesktop.Interaction.DUEL);
                    first.exchange(0,SharedDesktop.Interaction.DUEL);
                    second.exchange(0,SharedDesktop.Interaction.LOOK);
                    check(second.world.health==TripWorld.MAX_HEALTH-1,"PvP grace window");
                    check(first.peerRed>0 && second.world.red()>0,"peer hit feedback");
                } finally { first.closeSocket(); second.closeSocket(); }
            }
        } finally {
            java.nio.file.Files.deleteIfExists(path);
            java.nio.file.Files.deleteIfExists(dir.resolve("duel.save.lock"));
            java.nio.file.Files.deleteIfExists(dir);
        }
    }
    static void expedition() {
        var w=SettlementCheck.world();
        w.enableTools();
        w.bag.copyFrom(new FieldBag());
        var log=new TripWorld.Cell(1,8,0);
        for (int i=0;i<2;i++) { w.setTile(log,TripWorld.WOOD); w.mine(log); }
        var boards=TripWorld.Recipe.catalog.stream().filter(r->r.output==TripWorld.PLANKS).findFirst().orElseThrow();
        check(w.craftAll(null,boards,false) && w.applyRecipe(null,TripWorld.Recipe.TABLE),"wood to bench");
        w.equip(TripWorld.BENCH);
        check(w.place(log,TripWorld.BENCH),"bench placement");
        w.mine(w.flintCell);
        check(w.applyRecipe(null,TripWorld.Recipe.PICK),"flint pick");
        w.equip(FieldBag.PICK);
        var rock=new TripWorld.Cell(1,7,1);
        w.setTile(rock,TripWorld.STONE); w.mine(rock);
        check(w.pickRemaining()==63 && w.bag.count(TripWorld.STONE)==1,"stone harvest");
        var h=w.meadow.hares[0];
        w.x=h.px()-1; w.y=h.y; w.z=h.pz();
        for (int i=0;i<4;i++) {
            var aim=PlayActions.aim(w,0,Math.atan2(-1.23,1));
            check(aim.hare()==h && aim.attack(w),"aimed hit "+i);
            w.meadow.ticks+=12;
        }
        w.meadow.combat.collect(w);
        check(w.pickRemaining()==63,"attack wore pick");
        w.equip(TripWorld.RAW_MEAT); w.food=TripWorld.FULL-1;
        check(w.eat() && w.food==TripWorld.FULL && w.bag.count(TripWorld.RAW_MEAT)==0,"meal");
    }
    static void crafting() {
        var w=SettlementCheck.world(); w.enableTools();
        var b=w.bag; b.copyFrom(new FieldBag());
        b.add(TripWorld.SOIL,4);
        check(!w.applyRecipe(null,TripWorld.Recipe.LEGACY_TABLE) && !w.applyRecipe(null,TripWorld.Recipe.TABLE)
            && b.count(TripWorld.SOIL)==4,"soil crafted a bench");
        for (var r:TripWorld.Recipe.catalog) if (r.supportedMaterials(w)) check(r.cost[TripWorld.SOIL]==0,r.title);
        var boards=TripWorld.Recipe.shared.stream().filter(r->r.output==TripWorld.PLANKS).findFirst().orElseThrow();
        b.add(TripWorld.WOOD,2);
        check(w.craftAll(null,boards,false) && b.count(TripWorld.PLANKS)==4,"hand planks");
        check(w.applyRecipe(null,TripWorld.Recipe.TABLE) && b.count(TripWorld.BENCH)==1 &&
            b.count(TripWorld.PLANKS)==0 && !w.applyRecipe(null,TripWorld.Recipe.TABLE),"first bench");
        check(TripWorld.Recipe.shared.stream().filter(r->r.matches(new int[]{17,17,17,17},2)).count()==1,"ambiguous bench");
        b.add(TripWorld.AMBER,1); b.add(TripWorld.PLANKS,1);
        check(!w.applyRecipe(null,TripWorld.Recipe.LIGHT) && b.count(TripWorld.PLANKS)==1 &&
            b.count(TripWorld.AMBER)==1,"plank torch consumed ingredients");
        var sticks=TripWorld.Recipe.shared.stream().filter(r->r.output==TripWorld.STICK).findFirst().orElseThrow();
        b.add(TripWorld.PLANKS,1);
        for(var r:java.util.List.of(TripWorld.Recipe.DEEP,TripWorld.Recipe.AXE,TripWorld.Recipe.SPADE,
            TripWorld.Recipe.LADDER,TripWorld.Recipe.LIGHT))
            check(r.cost[TripWorld.STICK]>0 && r.cost[TripWorld.PLANKS]==0,r.title+" handle");
        check(sticks.supportedMaterials(StageCCheck.world(TripWorld.GROVES)) &&
            !sticks.supportedMaterials(StageCCheck.world(TripWorld.ORES)),"stick availability");
        check(w.applyRecipe(null,sticks) && b.count(TripWorld.STICK)==4 && b.count(TripWorld.PLANKS)==0,"hand sticks");
        check(w.applyRecipe(null,TripWorld.Recipe.LIGHT) && b.count(TripWorld.SOIL)==4 &&
            b.count(TripWorld.STICK)==3,"torch cost");
    }
    static void tools() throws Exception {
        var old=SettlementCheck.world();
        old.pick=true; old.pickWear=64; old.chiselUses=2;
        old.bag.add(TripWorld.SOIL,2000);
        var dir=java.nio.file.Files.createTempDirectory("tools-migration");
        var save=dir.resolve("world.save");
        var backup=dir.resolve("world.save.before-tools");
        try {
            old.save(save,()->{});
            byte[] before=java.nio.file.Files.readAllBytes(save);
            old.enableTools();
            old.save(save,()->{});
            check(java.util.Arrays.equals(before,java.nio.file.Files.readAllBytes(backup)),"backup");
            var loaded=SettlementCheck.world(); loaded.load(save); loaded.enableTools();
            loaded.bag.take(TripWorld.SOIL,64,0);
            loaded.stage.recover(loaded); loaded.stage.recover(loaded);
            check(loaded.bag.count(FieldBag.PICK)==1 && loaded.bag.count(FieldBag.CHISEL)==2,"overflow migration");
        } finally {
            java.nio.file.Files.deleteIfExists(backup);
            java.nio.file.Files.deleteIfExists(save);
            java.nio.file.Files.deleteIfExists(dir);
        }
        var w=SettlementCheck.world();
        var b=w.bag;
        b.copyFrom(new FieldBag());
        w.pick=true; w.pickWear=62; w.hand=4; w.enableTools(); w.enableTools();
        check(!w.pick && b.token(0)==FieldBag.PICK*256+2,"migration and empty hand");
        b.add(FieldBag.PICK,50);
        b.move(1,true);
        check(b.amount==50 && b.kind[1]==0,"right click split tool");
        b.move(2,true);
        w.selectSlot(0);
        var stone=new TripWorld.Cell(3,3,3);
        w.setTile(stone,TripWorld.STONE);
        w.act(1,"mine",stone);
        w.act(1,"mine",stone);
        check(b.quantity[0]==1 && b.quantity[2]==50,"wear or duplicate");
        b.add(TripWorld.TORCH,2);
        b.move(b.first(TripWorld.TORCH),false); w.offhandClick();
        check(w.useOffhand(0,stone) && (w.offhand&255)==1 && b.quantity[0]==1,"offhand torch");
        w=SettlementCheck.reopen(w);
        b=w.bag;
        check(w.pickRemaining()==1 && w.offhand==TripWorld.TORCH*256+1,"equipment reload");
        w.setTile(stone,TripWorld.STONE);
        w.mine(stone);
        check(!w.pick && b.kind[0]==0 && b.count(TripWorld.STONE)==2,"final use");
        w.offhandClick(); b.recover();
        b.add(FieldBag.SHIELD,8); b.move(b.first(FieldBag.SHIELD),false); w.offhandClick();
        check(w.useOffhand(0,null) && w.deflect("test",w.x+1,w.z) && (w.offhand&255)==7,"shield");
        w.offhandClick(); b.recover();
        b.add(TripWorld.ROAST,1); b.move(b.first(TripWorld.ROAST),false); w.offhandClick();
        w.food=TripWorld.FULL;
        check(!w.useOffhand(0,null) && w.offhand!=0,"full hunger spent food");
        w.food-=3;
        check(w.useOffhand(0,null) && w.food==TripWorld.FULL && w.offhand==0,"offhand food");
        var chest=new TripWorld.Chest(new int[TripWorld.BLOCK_NAMES.length]);
        chest.store(b,2);
        check(chest.get(0)==FieldBag.PICK*256+50,"cabinet split tool");
        chest.move(b,0,true); b.move(2,false); w.selectSlot(2);
        w.stage.drop(w); w.stage.recover(w);
        check(b.count(FieldBag.PICK)==50,"grave lost condition");
        w.equip(FieldBag.PICK);
        w.dropHeld(false);
        var receiver=SettlementCheck.world(); receiver.enableTools();
        receiver.x=w.x; receiver.y=w.y; receiver.z=w.z;
        receiver.meadow=w.meadow; receiver.meadow.ticks+=45;
        receiver.meadow.combat.collect(receiver);
        check(b.first(FieldBag.PICK)<0 && receiver.bag.count(FieldBag.PICK)==50,"player transfer");
        receiver.equip(FieldBag.PICK); receiver.bag.add(TripWorld.SHALE,2);
        var bench=new TripWorld.Cell(2,8,3);
        receiver.setTile(bench,TripWorld.BENCH);
        check(receiver.applyRecipe(bench,TripWorld.Recipe.SHARPEN) && receiver.pickRemaining()==64 &&
            !receiver.applyRecipe(bench,TripWorld.Recipe.SHARPEN),"repair");
    }
}
