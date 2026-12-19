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
        System.out.println("Expedition planning passed");
    }
}
