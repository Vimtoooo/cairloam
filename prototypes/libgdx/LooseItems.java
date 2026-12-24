import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.g3d.*;
import com.badlogic.gdx.math.Vector3;

final class LooseItems {
    private final ModelInstance[] shapes=new ModelInstance[TripWorld.BLOCK_NAMES.length];
    private float time;

    void draw(ModelBatch batch,TripWorld world,TripTerrain terrain) {
        time=(time+Math.min(Gdx.graphics.getDeltaTime(),.1f))%120;
        drawPiles(batch,terrain,world.piles);
        drawPiles(batch,terrain,world.meadow.combat.loot);
    }
    private void drawPiles(ModelBatch batch,TripTerrain terrain,java.util.Map<TripWorld.Cell,int[]> piles) {
        for (var entry:piles.entrySet()) {
            var cell=entry.getKey();
            if (!terrain.loaded.containsKey(terrain.column(cell.x(),cell.z()))) continue;
            int offset=0;
            for (int kind=1;kind<shapes.length;kind++) {
                if (entry.getValue()[kind]==0) continue;
                if (shapes[kind]==null) shapes[kind]=ItemArt.model(kind,terrain.atlas());
                var item=shapes[kind];
                float bob=.045f*(float)Math.sin(time*Math.PI+kind);
                item.transform.setToTranslation(cell.x()+.21f+(offset%3)*.29f,
                    cell.y()+.24f+bob+offset/9*.36f,cell.z()+.21f+offset/3%3*.29f)
                    .rotate(Vector3.Y,time*75+kind*47).scale(.27f,.27f,.27f);
                batch.render(item);
                offset++;
            }
        }
    }

    void dispose() {
        for (var shape:shapes) if (shape!=null) shape.model.dispose();
    }
}
