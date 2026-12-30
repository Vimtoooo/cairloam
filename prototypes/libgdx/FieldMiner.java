import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g2d.*;
import com.badlogic.gdx.graphics.g3d.*;
import com.badlogic.gdx.graphics.g3d.utils.*;
import com.badlogic.gdx.math.*;
import java.util.function.Consumer;

/** Local +Z is forward. Each part is built around its own joint. */
final class FieldMiner {
    private static final int INK=0x23303bff, LEATHER=0x613d30ff, BRASS=0xf7b85bff;
    private final ModelInstance torso, head, arm, leg;
    private final ModelInstance[] arms, legs;
    private final Matrix4 root = new Matrix4();
    private final Vector3 point = new Vector3();
    private final Texture pixel;
    private final Color accent;
    final String name;
    private double lastX, lastZ;
    private int lastGesture;
    private boolean tracked;
    private float stride, moving, clock, swing;
    boolean labelVisible;
    float labelX, labelY, stepAngle, swingAngle;

    private final SkinSheet sheet=new SkinSheet(SkinSheet.Style.MINER);
    private int panel;

    private ModelInstance part(Consumer<MeshPartBuilder> build) {
        var builder = new ModelBuilder();
        builder.begin();
        build.accept(builder.part("outfit", GL20.GL_TRIANGLES,
            PixelAtlas.ATTRIBUTES,sheet.material));
        return new ModelInstance(builder.end());
    }

    private void block(MeshPartBuilder p,int color,float x,float y,float z,float w,float h,float d) {
        int fabric=color==LEATHER ? 2 : color==INK || color==BRASS ? 1 : color==0xb9714fff || color==0xe7a16bff ? 3 : 0;
        sheet.use(p,panel+fabric);
        p.setColor(new Color(color));
        p.box(x,y,z,w,h,d);
    }

    FieldMiner(int seat) {
        boolean a = seat==1;
        name = a ? "Player A" : "Player B";
        int coat = a ? 0x218b8aff : 0xb44932ff;
        int trim = a ? 0x62e4c3ff : 0xffbd53ff;
        int skin = a ? 0xb9714fff : 0xe7a16bff;
        accent = new Color(trim);
        torso = part(p -> {
            block(p,coat,0,.31f,0,.45f,.60f,.32f);
            block(p,INK,0,.08f,0,.47f,.10f,.34f);
            block(p,BRASS,0,.08f,.18f,.11f,.075f,.03f);
            block(p,LEATHER,0,.32f,-.22f,.39f,.46f,.19f);
            block(p,0xac7043ff,0,.46f,-.25f,.41f,.15f,.16f);
            block(p,trim,0,.58f,0,.49f,.12f,.39f);
            for (int side : new int[]{-1,1}) {
                block(p,LEATHER,side*.15f,.35f,.165f,.052f,.4f,.025f);
                block(p,BRASS,side*.15f,.37f,.185f,.064f,.05f,.02f);
            }
        });
        panel=4;
        head = part(p -> {
            block(p,skin,0,.203f,0,.424f,.38f,.4f);
            block(p,LEATHER,0,.23f,-.13f,.44f,.31f,.18f);
            for (int side : new int[]{-1,1}) {
                block(p,INK,side*.095f,.195f,.205f,.052f,.075f,.02f);
                block(p,LEATHER,side*.1f,.257f,.205f,.092f,.023f,.022f);
                block(p,skin,side*.223f,.162f,0,.046f,.09f,.095f);
            }
            block(p,0x854636ff,0,.092f,.204f,.094f,.018f,.02f);
            block(p,INK,0,.32f,0,.474f,.085f,.46f);
            block(p,coat,0,.401f,0,.48f,.125f,.47f);
            block(p,trim,0,.33f,.045f,.54f,.048f,.56f);
            block(p,INK,0,.414f,.246f,.172f,.143f,.075f);
            block(p,0xffefacff,0,.414f,.29f,.112f,.094f,.035f);
        });
        panel=8;
        arm = part(p -> {
            block(p,coat,0,-.15f,0,.169f,.43f,.22f);
            block(p,trim,0,-.31f,0,.178f,.061f,.23f);
            block(p,LEATHER,0,-.434f,0,.165f,.157f,.20f);
        });
        panel=12;
        leg = part(p -> {
            block(p,INK,0,-.26f,0,.192f,.56f,.233f);
            block(p,LEATHER,0,-.57f,.024f,.201f,.22f,.322f);
            block(p,0x382d2aff,0,-.663f,.024f,.21f,.046f,.33f);
        });
        arms = new ModelInstance[]{arm,new ModelInstance(arm.model)};
        legs = new ModelInstance[]{leg,new ModelInstance(leg.model)};
        var pix = new Pixmap(1,1,Pixmap.Format.RGBA8888);
        pix.setColor(Color.WHITE); pix.fill();
        pixel = new Texture(pix);
        pix.dispose();
    }

    void hide() { tracked=false; labelVisible=false; moving=swing=0; }

    void draw(ModelBatch batch, SharedDesktop game, float dt) {
        dt = Math.min(dt,.08f);
        clock += dt;
        double distance = Math.hypot(game.peerX-lastX,game.peerZ-lastZ);
        if (tracked && distance<2 && distance>.0001) {
            stride += (float)distance*4;
            moving=1;
        } else moving=Math.max(0,moving-dt*6);
        if (tracked && game.peerGesture!=lastGesture) swing=1;
        tracked=true;
        lastGesture=game.peerGesture;
        lastX=game.peerX; lastZ=game.peerZ;
        swingAngle = 104 * (float)Math.sin(swing*Math.PI);
        swing=Math.max(0,swing-dt*3.4f);
        boolean low=game.peerCrouched, air=game.peerAirborne;
        stepAngle = air ? 22 : (float)Math.sin(stride)*moving*(low ? 17 : 34);
        float rise = low ? .28f : .68f;
        float breathe = .009f*(float)Math.sin(clock*3);
        root.setToTranslation((float)lastX,(float)game.peerY+rise,(float)lastZ)
            .rotate(Vector3.Y,90-(float)Math.toDegrees(game.peerYaw));
        torso.transform.set(root).translate(0,breathe,0).rotate(Vector3.X,low ? 36 : 0)
            .scale(1,low ? .60f : 1,1);
        head.transform.set(root).translate(0,(low ? .282f : .62f)+breathe,low ? .18f : 0)
            .rotate(Vector3.X,Math.clamp(-(float)Math.toDegrees(game.peerPitch),-30,30));
        for (int i=0; i<2; i++) {
            int side=i*2-1;
            legs[i].transform.set(root).translate(side*.11f,0,0)
                .rotate(Vector3.X,side*stepAngle+(low ? -39 : 0)).scale(1,low ? .48f : 1,1);
            arms[i].transform.set(root).translate(side*.32f,(low ? .24f : .54f)+breathe,low ? .13f : 0)
                .rotate(Vector3.X,-side*stepAngle-(air ? 38 : 0)-(i==1 ? swingAngle : 0)-(low ? 24 : 0));
            legs[i].userData=arms[i].userData=game.peerRed;
            batch.render(legs[i]); batch.render(arms[i]);
        }
        torso.userData=head.userData=game.peerRed;
        batch.render(torso); batch.render(head);
    }

    boolean covers(float top) {
        return labelVisible && labelY < top+2 && labelY+24 > top-18;
    }

    void label(PerspectiveCamera camera, SharedDesktop game, SpriteBatch batch, BitmapFont font) {
        labelVisible=false;
        if (game.pack.open) return;
        point.set((float)lastX,(float)game.peerY+(game.peerCrouched ? .77f : 1.54f),(float)lastZ);
        var eye=camera.position;
        float distance=point.dst(eye);
        if (distance<.55f || distance>32 || !camera.frustum.pointInFrustum(point)) return;
        if (game.world.trace(eye.x,eye.y,eye.z,(point.x-eye.x)/distance,(point.y-eye.y)/distance,
                (point.z-eye.z)/distance,distance) != null) return;
        point.y+=.35f;
        camera.project(point);
        if (point.x<42 || point.x>camera.viewportWidth-42 || point.y>camera.viewportHeight-26 || point.y<0) return;
        labelVisible=true;
        labelX=Math.round(point.x); labelY=Math.round(point.y);
        batch.setColor(.06f,.11f,.13f,.92f);
        batch.draw(pixel,labelX-40,labelY,80,24);
        batch.setColor(accent); batch.draw(pixel,labelX-40,labelY,80,3);
        batch.setColor(Color.WHITE);
        font.draw(batch,name,labelX-29,labelY+20);
    }

    void dispose() {
        sheet.dispose();
        torso.model.dispose(); head.model.dispose(); arm.model.dispose(); leg.model.dispose(); pixel.dispose();
    }
}
