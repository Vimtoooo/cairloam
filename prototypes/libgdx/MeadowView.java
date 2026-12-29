import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g3d.*;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.graphics.g3d.environment.DirectionalLight;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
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
    private final ModelInstance cedars;
    private final Environment light = new Environment();

    MeadowView() {
        var fixture = new JsonReader().parse(MeadowView.class.getResourceAsStream("/m1-trip.json"));
        world = new TripWorld(fixture,41027,2);
        world.x = 48; world.z = 0;
        terrain = new TripTerrain(world,4);
        camera.fieldOfView = 53;
        camera.near = .1f; camera.far = 155;
        camera.position.set(-7,11,5);
        camera.lookAt(17,8,-7);
        var builder = new ModelBuilder();
        builder.begin();
        var wood = builder.part("cedars",GL20.GL_TRIANGLES,VertexAttributes.Usage.Position |
            VertexAttributes.Usage.Normal | VertexAttributes.Usage.ColorUnpacked,new Material());
        var scatter = new java.util.Random(41027);
        for (int i = 0; i < 115; i++) {
            int x = 3 + scatter.nextInt(102);
            int z = scatter.nextBoolean() ? -8-scatter.nextInt(23) : 9+scatter.nextInt(18);
            float y = world.standingY(x,z), size = .65f + scatter.nextFloat()*.85f;
            wood.setColor(.32f,.23f,.16f,1);
            wood.box(x,y+size,z,.45f*size,2*size,.45f*size);
            for (int tier = 0; tier < 3; tier++) {
                float span = (2.6f-.78f*tier)*size;
                wood.setColor(.17f+tier*.045f,.32f+tier*.048f,.26f+tier*.023f,1);
                wood.box(x,y+(2+tier*1.03f)*size,z,span,1.35f*size,span);
            }
        }
        cedars = new ModelInstance(builder.end());
        light.set(new ColorAttribute(ColorAttribute.AmbientLight,.62f,.66f,.66f,1));
        light.add(new DirectionalLight().set(.75f,.64f,.42f,-.55f,-.8f,.35f));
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
        sky.setColor(.87f,.85f,.72f,1);
        sky.rect(.45f,.76f,.1f,.011f); sky.rect(.48f,.771f,.042f,.008f);
        sky.rect(.83f,.65f,.12f,.012f); sky.rect(.86f,.662f,.062f,.008f);
        sky.setColor(1,.89f,.62f,1);
        sky.rect(.76f,.70f,.042f * height / width,.042f);
        sky.end();
        terrain.stream();
        models.begin(camera);
        for (var entry : terrain.loaded.entrySet())
            if (terrain.visible(camera,entry.getKey())) models.render(entry.getValue());
        elapsed += Math.min(.1f,Gdx.graphics.getDeltaTime());
        models.render(cedars,light);
        float x = 3 + 2 * (float)Math.sin(elapsed * .16);
        grazer.walk(elapsed*60);
        grazer.model.transform.setToTranslation(x,world.standingY(TripWorld.floor(x),1),1.5f);
        if (Math.cos(elapsed * .16) < 0) grazer.model.transform.rotate(Vector3.Y,180);
        models.render(grazer.model);
        models.end();
    }

    void dispose() { terrain.dispose(); models.dispose(); grazer.dispose(); cedars.model.dispose(); sky.dispose(); }
}
