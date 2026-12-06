import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.JsonReader;

/** In-memory title meadow. Its stream center also keeps the distant ridge visible. */
final class MeadowView {
    final TripWorld world;
    private final TripTerrain terrain;
    private final PerspectiveCamera camera = new PerspectiveCamera();
    private final ModelBatch models = new ModelBatch();
    private final RidgeGrazer grazer = new RidgeGrazer();
    private final ShapeRenderer sky = new ShapeRenderer();
    private final Matrix4 projection = new Matrix4().setToOrtho2D(0,0,1,1);
    private final Color horizon = Color.valueOf("f1cd94"), zenith = Color.valueOf("649aa5");
    private float elapsed;

    MeadowView() {
        var fixture = new JsonReader().parse(MeadowView.class.getResourceAsStream("/m1-trip.json"));
        world = new TripWorld(fixture,41027,2);
        world.x = 48; world.z = 0;
        terrain = new TripTerrain(world,4);
        camera.fieldOfView = 53;
        camera.near = .1f; camera.far = 155;
        camera.position.set(-7,11,5);
        camera.lookAt(18,8,-2);
    }

    void draw() {
        int width = Gdx.graphics.getWidth(), height = Gdx.graphics.getHeight();
        camera.viewportWidth = width; camera.viewportHeight = height;
        camera.update();
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);
        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
        sky.setProjectionMatrix(projection);
        sky.begin(ShapeRenderer.ShapeType.Filled);
        sky.rect(0,0,1,1,horizon,horizon,zenith,zenith);
        sky.setColor(1,.89f,.62f,1);
        sky.rect(.76f,.70f,.042f * height / width,.042f);
        sky.end();
        terrain.stream();
        models.begin(camera);
        for (var entry : terrain.loaded.entrySet())
            if (terrain.visible(camera,entry.getKey())) models.render(entry.getValue());
        elapsed += Math.min(.1f,Gdx.graphics.getDeltaTime());
        float x = 6 + 4 * (float)Math.sin(elapsed * .16);
        grazer.model.transform.setToTranslation(x,world.standingY(TripWorld.floor(x),3),3);
        if (Math.cos(elapsed * .16) < 0) grazer.model.transform.rotate(Vector3.Y,180);
        models.render(grazer.model);
        models.end();
    }

    void dispose() { terrain.dispose(); models.dispose(); grazer.model.model.dispose(); sky.dispose(); }
}
