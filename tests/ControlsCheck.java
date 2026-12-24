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
        System.out.println("Controls and combat passed");
    }
}
