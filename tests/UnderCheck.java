import java.util.*;

public class UnderCheck extends VarietyCheck {
    static void galleries(int seed) throws Exception {
        var w=start(seed,0);
        var s=w.caves.region(-12,70).site;
        System.out.println(seed+" supplies "+s.supplies+" crystal chamber "+s.mine+" ruin "+s.ruin+" pool "+s.pool);
        check(StageCCheck.world(25).caves.region(-12,70).site==null,"retroactive gallery");
        w.x=s.supplies.x()-.5; w.y=s.supplies.y(); w.z=s.supplies.z()+.5;
        w.advanceClock();
        check(w.meadow.freight.rails.size()==6,"mine rail");
        var rail=s.sleepers.get(0);
        w.crouched=true;
        w.bag.copyFrom(new FieldBag()); w.selectSlot(0);
        w.meadow.freight.use(w,rail,0);
        check(!w.meadow.freight.rails.containsKey(rail),"salvage rail");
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
        check(s.blocks.containsValue(TripWorld.BASALT) && s.blocks.containsValue(TripWorld.FISSURE),"basin");
        w.mine(s.vault); check(w.tile(s.vault)==TripWorld.RELIQUARY,"locked");
        w.stage.land.rules=WorldRules.defaults(2,0);
        w.graceTicks=0;
        w.mine(s.seals[2]);
        check(w.health==5 && s.next(w)==0,"out of order trap");
        for(var seal:s.seals) w.mine(seal);
        check(s.next(w)==3,"sequence");
    }
    public static void main(String[] args) throws Exception {
        galleries(7); galleries(41027);
    }
}
