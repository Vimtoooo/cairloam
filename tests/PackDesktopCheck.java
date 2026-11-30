import com.badlogic.gdx.*;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.*;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;

/** Feed one input frame at a time through the packaged client's normal play and render methods. */
public class PackDesktopCheck extends ApplicationAdapter {
    private final Path folder;
    private TripDesktop game;
    private int frame, key, button, mouseX, mouseY, pausedPhase;
    private boolean captured;
    private final boolean firstTrip;

    PackDesktopCheck(Path folder, boolean firstTrip) { this.folder = folder; this.firstTrip = firstTrip; }

    public static void main(String[] args) throws Exception {
        Path folder = Files.createTempDirectory(Path.of(args[0]), "pack-check-");
        var config = new Lwjgl3ApplicationConfiguration();
        config.setWindowedMode(1280,720); config.disableAudio(true);
        new Lwjgl3Application(new PackDesktopCheck(folder,args.length > 1 && args[1].equals("first-trip")),config);
        System.out.println("Inventory input, crafting, pause and placement passed. Captures in " + folder);
    }

    public void create() {
        Input original = Gdx.input;
        Gdx.input = (Input)Proxy.newProxyInstance(Input.class.getClassLoader(),new Class[]{Input.class},
            (proxy, method, args) -> switch (method.getName()) {
                case "isKeyJustPressed", "isKeyPressed" -> args[0].equals(key);
                case "isButtonJustPressed" -> args[0].equals(button);
                case "justTouched" -> button >= 0;
                case "isCursorCatched" -> captured;
                case "setCursorCatched" -> { captured = (boolean)args[0]; yield null; }
                case "getDeltaX", "getDeltaY" -> 0;
                case "getX" -> mouseX;
                case "getY" -> mouseY;
                default -> method.invoke(original,args);
            });
        game = new TripDesktop(new String[0],folder.resolve("trip.save"));
        game.exploration = !firstTrip;
        game.create();
        game.pitch = -1;
        game.world.stacks[TripWorld.AMBER] = 2;
        game.world.stacks[TripWorld.SOIL] = firstTrip ? 3 : 4;
        game.world.stacks[TripWorld.FLINT] = 1;
        do { game.terrain.stream(); } while (!game.terrain.incoming.isEmpty());
    }

    public void resize(int width,int height) { game.resize(width,height); }

    private void click(float x, float y) {
        float scale = Math.min(Gdx.graphics.getWidth()/820f,Gdx.graphics.getHeight()/470f);
        mouseX = Math.round(Gdx.graphics.getWidth()/2f + (x-250)*scale);
        mouseY = Math.round(Gdx.graphics.getHeight()/2f - (y-158)*scale);
        button = Input.Buttons.LEFT;
    }
    private void capture(String name) {
        var p = Pixmap.createFromFrameBuffer(0,0,Gdx.graphics.getBackBufferWidth(),Gdx.graphics.getBackBufferHeight());
        PixmapIO.writePNG(new FileHandle(folder.resolve(name).toFile()),p,-1,true);
        p.dispose();
    }
    public void render() {
        var w = game.world;
        key = button = -1;
        if (firstTrip) {
            switch (frame) {
                case 0,2,4 -> key = Input.Keys.E;
                case 1,5 -> click(425,40);
                case 3 -> button = Input.Buttons.LEFT;
            }
            game.render();
            switch (frame++) {
                case 1 -> TripReplay.check(w.stacks[TripWorld.SOIL]==3 && w.stacks[TripWorld.BENCH]==0,"Three soil spent on bench");
                case 4 -> {
                    TripReplay.check(w.stacks[TripWorld.SOIL]==4 && game.pack.open,"Fourth mined soil missing");
                    capture("first-trip-four-soil.png");
                }
                case 5 -> {
                    TripReplay.check(w.stacks[TripWorld.SOIL]==0 && w.stacks[TripWorld.BENCH]==1,"Four soil failed to craft first-trip bench");
                    Gdx.app.exit();
                }
            }
            return;
        }
        switch (frame) {
            case 1 -> { key = Input.Keys.E; pausedPhase = w.grazerPhase; }
            case 2 -> click(50,40);
            case 3 -> click(350,40);
            case 4 -> click(70,190);
            case 5 -> key = Input.Keys.W;
            case 6 -> key = Input.Keys.ESCAPE;
            case 7 -> button = Input.Buttons.RIGHT;
            case 8 -> key = Input.Keys.NUM_3;
            case 9 -> button = Input.Buttons.MIDDLE;
            case 10 -> { w.stacks[TripWorld.SOIL] = 0; key = Input.Keys.NUM_3; }
            case 11 -> button = Input.Buttons.MIDDLE;
            case 12 -> button = Input.Buttons.LEFT;
            case 13 -> key = Input.Keys.E;
            case 14 -> click(210,40);
            case 15 -> key = Input.Keys.NUM_7;
            case 16 -> key = Input.Keys.ESCAPE;
            case 17,18 -> button = Input.Buttons.RIGHT;
            case 19 -> { click(60,240); button = Input.Buttons.RIGHT; }
            case 20 -> click(320,240);
            case 21 -> key = Input.Keys.E;
            case 22 -> key = Input.Keys.Q;
            case 23 -> key = Input.Keys.F;
            case 24 -> button = Input.Buttons.LEFT; // Recover the box so its spot can hold the bench.
            case 25 -> { w.stacks[TripWorld.SOIL] = 4; key = Input.Keys.E; }
            case 26 -> click(425,40);
            case 27 -> key = Input.Keys.NUM_8;
            case 28 -> key = Input.Keys.E;
            case 29,30 -> button = Input.Buttons.RIGHT;
            case 31 -> click(80,190); // Insufficient shale.
            case 32 -> { w.stacks[TripWorld.SHALE] = 3; click(80,190); }
            case 33 -> key = Input.Keys.E;
            case 34 -> {
                w.x = 104.5; w.z = 2.5; w.y = w.height(104,2)+1;
                game.pitch = -1.52;
                button = Input.Buttons.LEFT;
            }
            case 35 -> {
                w.x = -16.5; w.z = .5; w.y = 7; game.pitch = -1;
                button = Input.Buttons.RIGHT;
            }
            case 36 -> click(80,130);
        }
        game.render();
        switch (frame++) {
            case 0 -> capture("hotbar.png");
            case 1 -> TripReplay.check(game.pack.open && !captured,"E did not open pack");
            case 4 -> {
                TripReplay.check(w.stacks[TripWorld.AMBER]==0 && w.stacks[TripWorld.MASONRY]==1 && w.pick
                    && w.selected==TripWorld.SOIL,"Recipe or slot hit test failed");
                capture("inventory.png");
            }
            case 5 -> TripReplay.check(w.grazerPhase==pausedPhase && w.x==-16.5,"Pack did not pause simulation");
            case 6 -> TripReplay.check(!game.pack.open && captured,"Escape did not resume play");
            case 7 -> TripReplay.check(w.stacks[TripWorld.SOIL]==3,"Could not place selected soil");
            case 9 -> {
                TripReplay.check(w.selected==TripWorld.SOIL && w.stacks[TripWorld.SOIL]==3,"Pick block failed");
            }
            case 11 -> {
                TripReplay.check(w.selected==TripWorld.MASONRY && w.stacks[TripWorld.SOIL]==0,"Unowned pick changed stack");
            }
            case 18 -> TripReplay.check(game.pack.container != null && game.pack.open,"Storage box failed to open");
            case 19 -> {
                TripReplay.check(w.boxes.get(game.pack.container)[TripWorld.SOIL]==1 && w.stacks[TripWorld.SOIL]==0,
                    "Storage deposit failed");
                capture("storage.png");
            }
            case 20 -> TripReplay.check(w.stacks[TripWorld.SOIL]==1,"Storage withdrawal failed");
            case 22 -> TripReplay.check(w.stacks[TripWorld.SOIL]==0 && !w.piles.isEmpty(),"Drop control failed");
            case 23 -> {
                TripReplay.check(w.stacks[TripWorld.SOIL]==1 && w.piles.isEmpty(),"Pickup control failed");
            }
            case 31 -> {
                TripReplay.check(game.pack.open && w.tile(game.pack.container)==TripWorld.BENCH && w.chiselUses==-1,
                    "Bench did not open or rejected recipe spent stock");
                capture("workbench.png");
            }
            case 32 -> TripReplay.check(w.chiselEquipped && w.chiselUses==4 && w.stacks[TripWorld.SHALE]==1,"Chisel recipe input");
            case 34 -> TripReplay.check(w.chiselUses==3 && w.stacks[TripWorld.VEINSTONE]==1,"Camera harvest failed");
            case 36 -> {
                TripReplay.check(w.chiselUses==4 && w.stacks[TripWorld.SHALE]==0,"Bench repair input");
                Gdx.app.exit();
            }
        }
    }
    public void dispose() { game.dispose(); }
}
