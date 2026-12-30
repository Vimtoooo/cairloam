import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.math.Vector3;

final class NightWatch {
    private final MobRig beetle=new MobRig(MobSkin.BEETLE), moth=new MobRig(MobSkin.MOTH);

    void draw(ModelBatch batch,TripWorld w,TripTerrain terrain) {
        draw(batch,w,terrain,TripWorld.Patrol.BEETLE,beetle);
        draw(batch,w,terrain,TripWorld.Patrol.MOTH,moth);
    }

    private void draw(ModelBatch batch,TripWorld w,TripTerrain terrain,TripWorld.Patrol patrol,MobRig rig) {
        if (!patrol.active(w) || !terrain.loaded.containsKey(terrain.column(TripWorld.floor(patrol.x(w)),2))) return;
        rig.pose(w.timeOfDay,1,0,false);
        var actor=rig.model;
        actor.transform.setToTranslation((float)patrol.x(w),(float)patrol.y(w),2.5f);
        if (w.timeOfDay%patrol.period>=patrol.period/2) actor.transform.rotate(Vector3.Y,180);
        rig.impact(w,Frontier.PATROL+patrol.ordinal(),patrol.x(w),patrol.y(w),2.5);
        batch.render(actor);
    }

    void dispose() { beetle.dispose(); moth.dispose(); }
}
