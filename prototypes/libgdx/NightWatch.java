import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.graphics.g3d.*;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.math.Vector3;

/** Patrol positions and warding lamps come from the simulation in both modes. */
final class NightWatch {
    private final SkinSheet shell=new SkinSheet(SkinSheet.Style.BEETLE);
    private final SkinSheet wings=new SkinSheet(SkinSheet.Style.MOTH);
    private final ModelInstance beetle=build(false,shell), moth=build(true,wings);

    private static ModelInstance build(boolean flying,SkinSheet sheet) {
        var builder=new ModelBuilder();
        builder.begin();
        var p=builder.part("patrol",GL20.GL_TRIANGLES,
            PixelAtlas.ATTRIBUTES,sheet.material);
        sheet.use(p,0);
        p.setColor(.18f,.11f,.23f,1);
        p.box(0,0,0,.72f,.26f,.32f);
        p.box(.36f,.03f,0,.25f,.28f,.37f);
        for (int side : new int[]{-1,1}) {
            sheet.use(p,side<0 ? 1 : 2);
            if (flying) {
                p.setColor(.47f,.32f,.86f,1);
                p.box(-.12f,.04f,side*.32f,.46f,.08f,.4f);
                p.setColor(.82f,.67f,1,1);
                p.box(.1f,.13f,side*.51f,.35f,.1f,.56f);
                p.setColor(.24f,.95f,.92f,1);
                p.box(.1f,.19f,side*.6f,.14f,.04f,.14f);
            } else {
                p.setColor(.21f,.12f,.13f,1);
                for (int leg=-1;leg<=1;leg++) p.box(leg*.26f,-.15f,side*.28f,.1f,.22f,.14f);
                p.setColor(.84f,.29f,.12f,1);
                p.box(-.08f,.07f,side*.145f,.69f,.33f,.265f);
                p.setColor(1,.61f,.18f,1);
                p.box(-.1f,.11f,side*.15f,.095f,.3f,.29f);
            }
            sheet.use(p,3);
            p.setColor(1,.91f,.45f,1);
            p.box(.48f,.08f,side*.12f,.06f,.09f,.07f);
        }
        return new ModelInstance(builder.end());
    }

    void draw(ModelBatch batch,TripWorld w,TripTerrain terrain) {
        draw(batch,w,terrain,TripWorld.Patrol.BEETLE,beetle);
        draw(batch,w,terrain,TripWorld.Patrol.MOTH,moth);
    }

    private void draw(ModelBatch batch,TripWorld w,TripTerrain terrain,TripWorld.Patrol patrol,ModelInstance actor) {
        if (!patrol.active(w) || !terrain.loaded.containsKey(terrain.column(TripWorld.floor(patrol.x(w)),2))) return;
        actor.transform.setToTranslation((float)patrol.x(w),(float)patrol.y(w),2.5f);
        if (w.timeOfDay%patrol.period>=patrol.period/2) actor.transform.rotate(Vector3.Y,180);
        batch.render(actor);
    }

    void dispose() { shell.dispose(); wings.dispose(); beetle.model.dispose(); moth.model.dispose(); }
}
