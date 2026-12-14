import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g3d.*;
import com.badlogic.gdx.graphics.g3d.attributes.*;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.math.Vector3;

/** A cutout in world space. The terrain and its meshes stay untouched. */
final class BlockCracks {
    private final Texture sheet;
    private final ModelInstance[] stages=new ModelInstance[8];

    BlockCracks() {
        var pixels=new Pixmap(256,32,Pixmap.Format.RGBA8888);
        pixels.setColor(0x291e1aff);
        for (int stage=0;stage<8;stage++) {
            for (int arm=0;arm<6;arm++) {
                double angle=arm*Math.PI/3+.25;
                int x=stage*32+16,y=16;
                for (int i=1;i<=stage+1;i++) {
                    double bend=Math.sin(i*2.1+arm)*1.4;
                    int u=stage*32+16+(int)(1.8*i*Math.cos(angle)-bend*Math.sin(angle));
                    int v=16+(int)(1.8*i*Math.sin(angle)+bend*Math.cos(angle));
                    pixels.drawLine(x,y,u,v);
                    if (i==4 || i==6)
                        pixels.drawLine(u,v,u+(int)(4*Math.cos(angle+.9)),v+(int)(4*Math.sin(angle+.9)));
                    x=u; y=v;
                }
            }
        }
        sheet=new Texture(pixels);
        pixels.dispose();
        for (int i=0;i<8;i++) {
            var builder=new ModelBuilder();
            builder.begin();
            var part=builder.part("fracture",GL20.GL_TRIANGLES,PixelAtlas.ATTRIBUTES,
                new Material(TextureAttribute.createDiffuse(sheet),new BlendingAttribute(),
                    FloatAttribute.createAlphaTest(.5f)));
            part.setUVRange(i/8f,0,(i+1)/8f,1);
            part.setColor(Color.WHITE);
            part.rect(-.5f,-.5f,0,.5f,-.5f,0,.5f,.5f,0,-.5f,.5f,0,0,0,1);
            stages[i]=new ModelInstance(builder.end());
        }
    }

    void draw(ModelBatch batch,TripWorld.RayHit hit,float progress) {
        var c=hit.cell();
        var p=hit.previous();
        int x=p.x()-c.x(),y=p.y()-c.y(),z=p.z()-c.z();
        var shape=stages[Math.min(7,(int)(progress*8))];
        var transform=shape.transform.setToTranslation(c.x()+.5f+x*.501f,c.y()+.5f+y*.501f,c.z()+.5f+z*.501f);
        if (y!=0) transform.rotate(Vector3.X,-90*y);
        else if (x!=0) transform.rotate(Vector3.Y,90*x);
        else if (z<0) transform.rotate(Vector3.Y,180);
        batch.render(shape);
    }

    void dispose() {
        for (var stage:stages) stage.model.dispose();
        sheet.dispose();
    }
}
