import com.badlogic.gdx.utils.JsonReader;
import java.nio.file.*;
import java.util.*;

public class TrailCheck {
    static void check(boolean ok,String message) {
        if (!ok) throw new AssertionError(message);
    }
    static TripWorld world() {
        return new TripWorld(new JsonReader().parse(TrailCheck.class.getResourceAsStream("/m1-trip.json")),41027,TripWorld.CURRENT);
    }
    static final TripWorld.Cell bench=new TripWorld.Cell(3,8,2);
    static void craft(TripWorld w,TripWorld.Recipe recipe) {
        w.setTile(bench,TripWorld.BENCH);
        for (int k=1;k<recipe.cost.length;k++) if (recipe.cost[k]>0) w.bag.add(k,recipe.cost[k]);
        check(w.applyRecipe(bench,recipe),recipe.title);
    }
    public static void main(String[] args) throws Exception {
        var w=world();
        var dial=new HomeCompass();
        var c=new TripWorld.Cell(5,8,0);
        w.stage.home=9;
        w.stage.land.beds.put(c,9L);
        check(dial.resolve(w)==null,"Free compass");
        craft(w,TripWorld.Recipe.DIAL);
        w.x=250; w.z=.5;
        check(dial.resolve(w).distance(w)==245,"Long return");
        w.stage.land.beds.remove(c);
        check(dial.resolve(w)==null,"Broken bed");
        w.survey.add(4,2,"Bridge",1);
        dial.pin(1);
        check(dial.resolve(w).label().equals("Bridge") && dial.resolve(world())==null,"Pin privacy");
        w.stage.graves.put(c,new int[TripWorld.BLOCK_NAMES.length]);
        dial.cache(c);
        check(dial.resolve(w)!=null,"Cache target");
        w.stage.graves.clear();
        check(dial.resolve(w)==null,"Stale cache");
        System.out.println("Trail checks passed");
    }
}
