import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g3d.*;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;

final class LooseItems {
    private final ModelInstance[] shapes = new ModelInstance[TripWorld.BLOCK_NAMES.length];

    LooseItems() {
        for (int i=1; i<shapes.length; i++) {
            var builder = new ModelBuilder();
            builder.begin();
            var part = builder.part("loose",GL20.GL_TRIANGLES,
                VertexAttributes.Usage.Position | VertexAttributes.Usage.ColorUnpacked,new Material());
            var color = new Color(PlayerPack.MATERIAL[i]);
            part.setColor(color);
            part.box(0,.14f,0,.24f,.24f,.24f);
            part.setColor(color.mul(.7f,.7f,.7f,1));
            part.box(0,.055f,0,.25f,.06f,.25f);
            shapes[i] = new ModelInstance(builder.end());
        }
    }

    void draw(ModelBatch batch, TripWorld world, TripTerrain terrain) {
        for (var entry : world.piles.entrySet()) {
            var cell = entry.getKey();
            if (!terrain.loaded.containsKey(terrain.column(cell.x(),cell.z()))) continue;
            int offset = 0;
            for (int i=1; i<shapes.length; i++) {
                if (entry.getValue()[i] == 0) continue;
                shapes[i].transform.setToTranslation(cell.x()+.24f+(offset%3)*.26f,cell.y(),
                    cell.z()+.25f+(offset/3)*.26f);
                batch.render(shapes[i]);
                offset++;
            }
        }
    }

    void dispose() {
        for (int i=1; i<shapes.length; i++) shapes[i].model.dispose();
    }
}
