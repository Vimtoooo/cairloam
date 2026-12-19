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
        a.stage.credit(1);
        check(first.hint(a).isEmpty() && !second.hint(b).isEmpty(),"Seat privacy");
        first.track(a,1);
        check(first.goal==-1,"Completed goal");
        second.track(b,6);
        check(second.recipe()==0 && !second.hint(b).contains("X "),"Private site");
        second.clear();
        check(second.hint(b).isEmpty(),"Dismissal");
        var window=TripWorld.Recipe.catalog.stream().filter(r->r.output==TripWorld.WINDOW).findFirst().orElseThrow();
        a.bag.cells[0]=TripWorld.GLASS*256+1;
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
        System.out.println("Expedition planning passed");
    }
}
