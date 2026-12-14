import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g3d.*;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import java.util.*;

final class MeadowView3D {
    private final Map<Integer,ModelInstance> shapes=new HashMap<>();

    private ModelInstance build(int kind) {
        var builder=new ModelBuilder();
        builder.begin();
        var part=builder.part("meadow",GL20.GL_TRIANGLES,PixelAtlas.ATTRIBUTES,new Material());
        if (kind==TripWorld.MUSHROOM) {
            for (int i=0;i<2;i++) {
                float x=i*.35f-.18f,h=.17f+i*.11f;
                part.setColor(.98f,.81f,.55f,1); part.box(x,h/2,0,.11f,h,.11f);
                part.setColor(.94f,.43f,.13f,1); part.box(x,h,0,.32f,.11f,.32f);
                part.setColor(1,.68f,.24f,1); part.box(x,h+.08f,0,.19f,.06f,.19f);
            }
        } else {
            part.setColor(.16f,.39f,.14f,1); part.box(0,.14f,0,.63f,.28f,.53f);
            part.setColor(.34f,.57f,.18f,1); part.box(.06f,.32f,0,.42f,.22f,.37f);
            for (int i=0;i<6;i++) {
                part.setColor(.96f,.12f+i*.035f,.27f,1);
                part.box((i%3-1)*.19f,i%3==1?.44f:.28f,i<3?.21f:-.21f,.13f,.13f,.13f);
            }
        }
        return new ModelInstance(builder.end());
    }

    void draw(ModelBatch batch,TripWorld w) {
        for (var entry:w.meadow.patches.entrySet()) {
            var c=entry.getKey();
            var p=entry.getValue();
            if (Math.abs(w.x-c.x())>32 || Math.abs(w.z-c.z())>32 || p.ready()>w.meadow.ticks || !Meadow.clear(w,c)) continue;
            var model=shapes.computeIfAbsent(p.kind(),this::build);
            model.transform.setToTranslation(c.x()+.5f,c.y()+1,c.z()+.5f);
            batch.render(model);
        }
    }

    void dispose() { for (var shape:shapes.values()) shape.model.dispose(); }
}
