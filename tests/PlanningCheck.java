import com.badlogic.gdx.utils.JsonReader;
public class PlanningCheck {
    static void check(boolean ok,String reason) {
        if (!ok) throw new AssertionError(reason);
    }
    static TripWorld world() {
        return new TripWorld(new JsonReader().parse(PlanningCheck.class.getResourceAsStream("/m1-trip.json")),41027,TripWorld.CURRENT);
    }
    public static void main(String[] args) throws Exception {
        var a=world();
        var b=world();
        var first=new TripPlan();
        var second=new TripPlan();
        first.track(a,1);
        second.track(b,1);
        check(first.recipe()==TripWorld.FURNACE && first.hint(a).contains("furnace"),"First smelt");
        var kiln=new StageE.Furnace();
        var station=new TripWorld.Cell(1,7,1);
        a.stage.land.furnaces.put(station,kiln);
        kiln.slots[0]=TripWorld.SAND*256+1;
        kiln.slots[1]=TripWorld.PLANKS*256+1;
        for (int i=0;i<600;i++) kiln.tick();
        check(kiln.slots[2]==TripWorld.GLASS*256+1 && !first.hint(a).isEmpty(),"Credit before collection");
        new SharedMining.Move(kiln.id,kiln.slots[2],0,false,SharedMining.FURNACE,
            java.util.Map.of(38,kiln.slots[2])).furnace(a,station);
        check(a.bag.held==TripWorld.GLASS && a.bag.amount==1,"Missing smelt");
        new SharedMining.Move(FieldBag.GRID,0,a.bag.pointer(),false,-1).apply(a);
        check(first.hint(a).isEmpty() && !second.hint(b).isEmpty(),"Seat privacy");
        first.track(a,1);
        check(first.goal==-1,"Completed goal");
        second.track(b,6);
        check(second.recipe()==0 && !second.hint(b).contains("X "),"Private site");
        second.clear();
        check(second.hint(b).isEmpty(),"Dismissal");
        var window=TripWorld.Recipe.catalog.stream().filter(r->r.output==TripWorld.WINDOW).findFirst().orElseThrow();
        check(a.bag.cells[0]==TripWorld.GLASS*256+1,"Stage product");
        a.bag.add(TripWorld.PLANKS,3);
        a.bag.add(TripWorld.SAND,1);
        var list=new ShoppingList(window);
        list.adjust(2);
        var glass=list.need(a.bag,TripWorld.GLASS);
        check(glass.staged()==1 && glass.pack()==0 && glass.missing()==2,"Glass counted twice");
        check(list.need(a.bag,TripWorld.PLANKS).missing()==3 && list.sand(a.bag).missing()==1,"Window costs");
        check(a.bag.cells[0]==TripWorld.GLASS*256+1 && a.bag.count(TripWorld.SAND)==1,"Planning spent supplies");
        var slabs=new ShoppingList(TripWorld.Recipe.building.stream().filter(r->r.output==TripWorld.SLAB).findFirst().orElseThrow());
        slabs.adjust(4);
        check(slabs.batches()==2 && slabs.need(a.bag,TripWorld.STONE).missing()==4,"Whole yield rounding");
        var index=new CabinetIndex();
        var cell=new TripWorld.Cell(5,7,3);
        var stock=new int[TripWorld.BLOCK_NAMES.length];
        stock[TripWorld.SOIL]=864;
        stock[TripWorld.CLAY]=3;
        var chest=new TripWorld.Chest(stock);
        check(index.search("clay").isEmpty(),"Unvisited stock");
        index.observe(cell,chest.id,"",stock);
        check(index.search("").isEmpty(),"Unnamed stock");
        index.observe(cell,chest.id,"Kiln",stock);
        var result=index.search("CLAY").getFirst();
        index.select(result);
        check(index.search("kiln").size()==2 && index.request(cell)==-TripWorld.CLAY,"Cabinet lookup");
        var request=new SharedMining.Page(index.request(cell),chest.id,null);
        check(request.displayIndex(chest)==1,"Clay on page two");
        var replacement=new TripWorld.Chest(stock.clone());
        check(request.displayIndex(replacement)==0,"Replacement inherited search");
        var take=new SharedMining.Move(36,TripWorld.CLAY*256+3,0,false,-1);
        new SharedMining.Page(-TripWorld.CLAY,chest.id,take).apply(b,chest,cell);
        check(b.bag.amount==0 && stock[TripWorld.CLAY]==3,"Lookup moved items");
        new SharedMining.Page(1,chest.id,take).apply(b,chest,cell);
        check(b.bag.amount==3 && index.search("clay").getFirst().count()==3,"Last seen changed remotely");
        index.observe(cell,chest.id,"Kiln",stock);
        check(index.search("clay").isEmpty() && a.bag.amount==0,"Stale stock awarded");
        check(new CabinetIndex().search("kiln").isEmpty(),"Other seat can see cabinet");
        System.out.println("Expedition planning passed");
    }
}
