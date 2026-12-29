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
    public static void main(String[] args) throws Exception {
        equipment(); galleries(7); galleries(41027);
    }
}
