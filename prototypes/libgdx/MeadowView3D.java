import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g3d.*;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import java.util.*;

final class MeadowView3D {
    private final Map<Integer,ModelInstance> shapes=new HashMap<>();

    private SkinSheet sheet;

    private ModelInstance build(int kind) {
        if (sheet==null) sheet=new SkinSheet(SkinSheet.Style.MEADOW);
        var builder=new ModelBuilder();
        builder.begin();
        var part=builder.part("meadow",GL20.GL_TRIANGLES,PixelAtlas.ATTRIBUTES,sheet.material);
        sheet.use(part,kind==-3?0:kind==TripWorld.BERRIES?1:2);
        if (kind==-4) {
            part.setColor(.8f,.25f,.21f,1); part.box(0,.12f,0,.36f,.19f,.25f);
            part.setColor(1,.75f,.58f,1); part.box(.06f,.205f,0,.17f,.04f,.2f);
        } else if (kind==-3) {
            part.setColor(.66f,.34f,.16f,1);
            part.box(0,.26f,0,.57f,.38f,.36f);
            part.box(.23f,.46f,0,.32f,.29f,.32f);
            part.setColor(.98f,.82f,.55f,1);
            part.box(-.31f,.29f,0,.16f,.16f,.16f);
            part.box(.36f,.405f,0,.13f,.12f,.18f);
            sheet.use(part,3);
            part.setColor(.31f,.12f,.09f,1); part.box(.43f,.43f,0,.032f,.045f,.067f);
            for (int side:new int[]{-1,1}) {
                part.setColor(.71f,.42f,.24f,1);
                part.box(.16f,.71f,side*.09f,.105f,.32f,.076f);
                part.box(-.14f,.115f,side*.155f,.24f,.21f,.1f);
                part.setColor(.98f,.82f,.55f,1);
                part.box(.18f,.055f,side*.11f,.18f,.105f,.09f);
                part.setColor(.16f,.085f,.06f,1);
                part.box(.31f,.49f,side*.16f,.063f,.065f,.03f);
                part.box(.39f,.496f,side*.104f,.028f,.069f,.053f);
                part.setColor(.95f,.55f,.41f,1);
                part.box(.216f,.72f,side*.09f,.012f,.21f,.044f);
                part.setColor(.16f,.085f,.06f,1);
                part.box(.16f,.88f,side*.09f,.105f,.055f,.076f);
            }
        } else if (kind==TripWorld.SEED || kind==TripWorld.GRAIN || kind<0) {
            float h=kind==-1?.15f:kind==-2?.38f:kind==TripWorld.SEED?.48f:.7f;
            for (int i=-1;i<=1;i++) {
                float x=i*.18f,z=i==0?.14f:-.08f;
                part.setColor(.46f,.64f,.17f,1); part.box(x,h/2,z,.06f,h,.06f);
                part.box(x+.075f,h*.63f,z,.17f,.07f,.08f);
                if (kind>0) {
                    part.setColor(1,kind==TripWorld.GRAIN?.72f:.93f,kind==TripWorld.GRAIN?.13f:.62f,1);
                    part.box(x,h,z,.12f,.2f,.12f);
                }
            }
        } else if (kind==TripWorld.MUSHROOM) {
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
        for (var h:w.meadow.hares) {
            if (h==null || Math.abs(w.x-h.x)>32 || Math.abs(w.z-h.z)>32) continue;
            if (!h.alive() && !h.dropped) continue;
            var model=shapes.computeIfAbsent(h.dropped?-4:-3,this::build);
            model.transform.setToTranslation((float)h.px(),h.y+(h.dropped?0:h.hop()),(float)h.pz())
                .rotate(com.badlogic.gdx.math.Vector3.Y,-90*h.heading);
            batch.render(model);
        }
        for (var entry:w.meadow.patches.entrySet()) {
            var c=entry.getKey();
            var p=entry.getValue();
            if (Math.abs(w.x-c.x())>32 || Math.abs(w.z-c.z())>32 || w.meadow.stage(p)==0 || !Meadow.clear(w,c)) continue;
            var model=shapes.computeIfAbsent(w.meadow.stage(p),this::build);
            model.transform.setToTranslation(c.x()+.5f,c.y()+1,c.z()+.5f);
            batch.render(model);
        }
    }

    void dispose() {
        for (var shape:shapes.values()) shape.model.dispose();
        if (sheet!=null) sheet.dispose();
    }
}
