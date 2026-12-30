import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.math.Vector3;

final class RidgeGrazer {
    private final MobRig rig=new MobRig(MobSkin.GRAZER);
    final ModelInstance model=rig.model;

    void dispose() { rig.dispose(); }
    void walk(double ticks) { rig.pose(ticks,1,0,false); }

    void position(TripWorld world) {
        walk(world.grazerPhase);
        float x = (float) world.grazerX();
        model.transform.setToTranslation(x, world.standingY(TripWorld.floor(x), TripWorld.floor(TripWorld.GRAZER_Z)),
            (float) TripWorld.GRAZER_Z);
        rig.impact(world,Frontier.GRAZER,x,world.standingY(TripWorld.floor(x),2),TripWorld.GRAZER_Z);
        if (world.grazerPhase >= 240) model.transform.rotate(Vector3.Y, 180);
    }
}
