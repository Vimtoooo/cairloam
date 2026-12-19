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
    static void returnTrip() {
        var w=world();
        craft(w,TripWorld.Recipe.DIAL);
        var compass=new HomeCompass();
        int seam=0;
        while (seam<380 && w.landscape.at(seam,48).region().equals(w.landscape.at(seam+1,48).region())) seam++;
        check(seam<380,"No regional crossing");
        for (int x=seam-6;x<=seam+6;x++) w.setTile(new TripWorld.Cell(x,39,48),TripWorld.STONE);
        var bed=new TripWorld.Cell(seam-5,40,48);
        w.bag.add(TripWorld.BED,1);
        check(w.place(bed,TripWorld.BED),"Bed placement");
        w.stage.bed(w,bed);
        w.equip(TripWorld.COMPASS);
        w.x=seam+5.5; w.z=48.5; w.y=40;
        for (int i=0;i<130 && compass.resolve(w).distance(w)>2;i++)
            w.playerStep(1,0,compass.resolve(w).angle(w,0),false,false,false);
        check(w.x<seam && compass.resolve(w).distance(w)<=2,"Cross-region return");
        w.mine(bed);
        check(compass.resolve(w)==null,"Removed binding");
    }
    static void craft(TripWorld w,TripWorld.Recipe recipe) {
        w.setTile(bench,TripWorld.BENCH);
        for (int k=1;k<recipe.cost.length;k++) if (recipe.cost[k]>0) w.bag.add(k,recipe.cost[k]);
        check(w.applyRecipe(bench,recipe),recipe.title);
    }
    public static void main(String[] args) throws Exception {
        var w=world();
        returnTrip();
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
