final class ControlsCheck {
    static void check(boolean ok,String reason) { if (!ok) throw new AssertionError(reason); }
    public static void main(String[] args) throws Exception {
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
        check(!Combat.duel(w,other,0,0),"PvP default");
        w.stage.land.rules=w.rules().cycle(6);
        check(!Combat.duel(w,other,Math.PI,0) && Combat.duel(w,other,0,0) && !Combat.duel(w,other,0,0),"PvP validation");
        var keys=new KeyBindings();
        check(!keys.active(Bind.RESTORE) && !keys.active(Bind.HUNT) && !keys.active(Bind.TOOL) && keys.active(Bind.USES),"obsolete shortcuts");
        keys.leftHanded=true;
        keys.assign(Bind.HUNT,com.badlogic.gdx.Input.Keys.J);
        var props=new java.util.Properties(); keys.write(props);
        keys=new KeyBindings();
        check(keys.read(props) && keys.active(Bind.HUNT) && keys.primary()==1 && keys.use()==0 &&
            keys.code(Bind.JOURNAL)==Bind.HUNT.initial,"profile migration");
        tools();
        System.out.println("Controls, combat and equipment passed");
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
