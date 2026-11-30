import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.graphics.g3d.Material;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.math.Vector3;

final class RidgeGrazer {
    final ModelInstance model;

    RidgeGrazer() {
        var builder = new ModelBuilder();
        builder.begin();
        var part = builder.part("grazer", GL20.GL_TRIANGLES,
            VertexAttributes.Usage.Position | VertexAttributes.Usage.ColorUnpacked, new Material());
        part.setColor(.28f, .18f, .14f, 1);
        for (float x : new float[]{-.36f, .36f})
            for (float z : new float[]{-.2f, .2f}) part.box(x, .18f, z, .16f, .36f, .16f);
        part.setColor(.69f, .32f, .18f, 1);
        part.box(0, .52f, 0, 1.1f, .53f, .62f);
        part.setColor(.87f, .64f, .38f, 1);
        part.box(.52f, .75f, 0, .48f, .38f, .42f);
        for (float z : new float[]{-.13f, .13f}) part.box(.44f, .98f, z, .1f, .19f, .09f);
        model = new ModelInstance(builder.end());
    }

    void position(TripWorld world) {
        float x = (float) world.grazerX();
        model.transform.setToTranslation(x, world.standingY(TripWorld.floor(x), TripWorld.floor(TripWorld.GRAZER_Z)),
            (float) TripWorld.GRAZER_Z);
        if (world.grazerPhase >= 240) model.transform.rotate(Vector3.Y, 180);
    }
}
