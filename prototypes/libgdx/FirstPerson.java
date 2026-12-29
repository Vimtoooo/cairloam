import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g3d.*;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.math.*;

/** A local camera keeps the hand independent of world scale and collision. */
final class FirstPerson {
    private final OrthographicCamera camera=new OrthographicCamera();
    private final ModelInstance[] held=new ModelInstance[TripWorld.BLOCK_NAMES.length+6];
    private final ModelInstance arm;
    private final SkinSheet sheet=new SkinSheet(SkinSheet.Style.MINER);
    private final Matrix4 pivot=new Matrix4();
    PlayerSettings prefs=new PlayerSettings();
    private float progress=1, lift;
    private double lastX=Double.NaN, lastZ, stride, phase;
    private boolean mining;

    FirstPerson(int seat) {
        var b=new ModelBuilder();
        b.begin();
        var p=b.part("sleeve",GL20.GL_TRIANGLES,
            PixelAtlas.ATTRIBUTES,sheet.material);
        sheet.use(p,8);
        p.setColor(new Color(seat==2 ? 0xb44932ff : 0x218b8aff));
        p.box(0,-.4f,0,.245f,.59f,.26f);
        p.setColor(new Color(seat==2 ? 0xffbd53ff : 0x62e4c3ff));
        p.box(0,-.17f,0,.255f,.06f,.27f);
        sheet.use(p,10);
        p.setColor(new Color(0x613d30ff));
        p.box(0,-.045f,0,.23f,.2f,.23f);
        p.setColor(new Color(0x99603dff));
        p.box(-.1f,0,.05f,.09f,.12f,.12f);
        arm=new ModelInstance(b.end());
    }

    private float bob(TripWorld w,float dt) {
        // A render frame may see zero, one or several simulation ticks. Smooth
        // distance over time, treating a full sprint as 7.5 blocks per second.
        double distance=Math.hypot(w.x-lastX,w.z-lastZ);
        lastX=w.x;
        lastZ=w.z;
        if (!prefs.bobbing()) {
            stride=0;
            lift=0;
            return 0;
        }
        double response=.12;
        stride*=Math.exp(-dt/response);
        if (distance>0 && distance<1 && w.blocked(w.x,w.y-.001,w.z))
            stride+=distance/(7.5*response);

        // Fade to a gentle idle motion in the air. Both models use one pivot.
        double pace=Math.min(1,stride);
        phase+=dt*(2+pace*9);
        double target=(.006+.012*pace)*Math.sin(phase);
        lift+=(float)((target-lift)*-Math.expm1(-dt/.045));
        return lift;
    }

    // A continuous hold starts the next stroke only after the last arc finishes.
    void holdStroke() { if (progress>=1) swing(true); }

    void swing(boolean mine) { progress=0; mining=mine; }

    void draw(TripWorld w,PixelAtlas atlas,ModelBatch batch) {
        draw(w,atlas,batch,Gdx.graphics.getDeltaTime());
    }

    void draw(TripWorld w,PixelAtlas atlas,ModelBatch batch,float elapsed) {
        float dt=Math.min(.08f,elapsed);
        float edge=(float)Gdx.graphics.getWidth()/Math.max(1,Gdx.graphics.getHeight());
        camera.viewportWidth=edge*2; camera.viewportHeight=2;
        camera.position.set(0,0,4);
        camera.update();
        float scale=Math.min(1,edge*.77f);
        float arc=(float)Math.sin(progress*Math.PI)*prefs.swingScale();
        float lift=bob(w,dt);
        pivot.setToTranslation(edge-.36f*scale-arc*.15f*scale,-.68f+lift-arc*.09f,0)
            .scale(scale,scale,scale).rotate(Vector3.Z,28+arc*42);
        arm.transform.set(pivot).rotate(Vector3.Y,-18);
        int kind=w.bag.kind[w.hand];
        if ((progress<1 && mining || kind==0) && ItemArt.tool(w)!=0) kind=ItemArt.tool(w);
        Gdx.gl.glClear(GL20.GL_DEPTH_BUFFER_BIT);
        batch.begin(camera);
        arm.userData=w;
        batch.render(arm);
        if (w.offhand!=0) {
            int left=w.offhand>>>8;
            if (held[left+6]==null) held[left+6]=ItemArt.model(left,atlas);
            var item=held[left+6];
            item.transform.setToTranslation(-edge+.38f*scale,w.guardTicks>0?-.12f:-.46f+lift,0)
                .rotate(Vector3.Y,25).scale(scale*.58f,scale*.58f,scale*.58f);
            batch.render(item);
        }
        if (kind!=0) {
            int slot=kind+6;
            if (held[slot]==null) held[slot]=ItemArt.model(kind,atlas);
            var item=held[slot];
            if (kind<0 || kind>=TripWorld.IRON_PICK && kind<=TripWorld.STAR_PICK) {
                item.transform.set(pivot).rotate(Vector3.Z,-10).rotate(Vector3.Y,155)
                    .scale(.94f,.94f,.94f).translate(.34f,.245f,-.04f);
            } else if (ItemArt.sprite(kind)) {
                item.transform.set(pivot).translate(0,.215f,.035f).rotate(Vector3.Z,-19)
                    .rotate(Vector3.Y,-25).scale(.56f,.56f,.56f);
            } else {
                item.transform.set(pivot).translate(0,.22f,0).rotate(Vector3.Z,-24)
                    .rotate(Vector3.X,22).rotate(Vector3.Y,-36).scale(.39f,.39f,.39f);
            }
            item.userData=w;
            batch.render(item);
        }
        batch.end();
        progress=Math.min(1,progress+dt*3.4f);
    }

    void dispose() {
        for (var item:held) if (item!=null) item.model.dispose();
        sheet.dispose();
        arm.model.dispose();
    }
}
