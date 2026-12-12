import com.badlogic.gdx.utils.JsonReader;
import java.nio.file.Files;

/** Check the outer border and seed contract without traversing the whole map in real time. */
public class SharedExplorationCheck {
    public static void main(String[] args) throws Exception {
        try (var input = SharedExplorationCheck.class.getResourceAsStream("/m1-trip.json")) {
            var fixture = new JsonReader().parse(input);
            var old = new TripWorld(fixture,41027,2);
            var world = new TripWorld(fixture,41027,TripWorld.EXPEDITION);
            var path = Files.createTempDirectory("shared-map-").resolve("legacy.save");
            try (var save = new SharedSave(path, ignored -> {})) {
                save.commit(new TripWorld[]{world,world},new int[2],java.util.List.of());
                TripReplay.check(save.settings(null).generator()==TripWorld.EXPEDITION,"Legacy shared terrain upgraded");
                new SharedMining(save);
            } finally {
                Files.deleteIfExists(path);
                Files.deleteIfExists(path.resolveSibling("legacy.save.lock"));
                Files.deleteIfExists(path.getParent());
            }
            var other = new TripWorld(fixture,-3,TripWorld.EXPEDITION);
            var copy = new TripWorld(fixture,41027,TripWorld.EXPEDITION);
            TripReplay.check(old.minX==-128 && old.maxX==143 && old.tile(world.secondFlint)==TripWorld.SOIL,
                "Previous meadow changed");
            TripReplay.check(world.minX==-512 && world.maxX==511 && world.minZ==-512 && world.maxZ==511,
                "Wrong expedition bounds");
            boolean varied = false;
            for (int x=-500; x<=500; x+=17) {
                TripReplay.check(world.height(x,37)==copy.height(x,37),"Same seed drifted");
                varied |= world.height(x,37)!=other.height(x,37);
            }
            TripReplay.check(varied,"Seed did not affect terrain");
            for (int face=0; face<4; face++) {
                world.x = face==0 ? 511.5 : face==2 ? -511.5 : .5;
                world.z = face==1 ? 511.5 : face==3 ? -511.5 : .5;
                world.y = world.standingY(TripWorld.floor(world.x),TripWorld.floor(world.z));
                world.verticalSpeed = 0;
                for (int tick=0; tick<90; tick++) {
                    world.playerStep(1,0,face*Math.PI/2,true,false,tick>=15);
                    TripReplay.check(Math.abs(world.x)<=511.7 && Math.abs(world.z)<=511.7,
                        "Escaped the expedition border");
                }
            }
            world.mine(world.secondFlint);
            world.craft(1,null,TripWorld.Recipe.PICK);
            TripReplay.check(world.pick && !copy.pick,"Second seam did not yield a personal pick");
            System.out.println("Seed variation, legacy meadow, four borders and second flint passed.");
        }
    }
}
