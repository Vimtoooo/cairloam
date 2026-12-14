import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.math.Vector3;

final class CrackCheck {
    static void check(ModelBatch batch) {
        var cam=new PerspectiveCamera(70,Gdx.graphics.getWidth(),Gdx.graphics.getHeight());
        cam.near=.05f;
        var dig=new Dig();
        dig.cell=new TripWorld.Cell(0,0,0);
        for (var face:new int[][]{{1,0,0},{-1,0,0},{0,1,0},{0,-1,0},{0,0,1},{0,0,-1}}) {
            int x=face[0],y=face[1],z=face[2];
            dig.face=new TripWorld.RayHit(dig.cell,new TripWorld.Cell(x,y,z));
            cam.position.set(.5f+x*3,.5f+y*3,.5f+z*3);
            cam.direction.set(-x,-y,-z);
            cam.up.set(y==0?Vector3.Y:Vector3.Z);
            cam.update();
            int previous=0;
            for (int i=0;i<=8;i++) {
                Gdx.gl.glClearColor(1,1,1,1);
                Gdx.gl.glDepthMask(true);
                Gdx.gl.glClearDepthf(i==8?0:1);
                Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT|GL20.GL_DEPTH_BUFFER_BIT);
                dig.progress=(i+.5f)/8;
                batch.begin(cam);
                dig.draw(batch);
                batch.end();
                var image=Pixmap.createFromFrameBuffer(Gdx.graphics.getBackBufferWidth()/2-120,Gdx.graphics.getBackBufferHeight()/2-120,240,240);
                int count=0;
                for (int u=0;u<240;u++) for (int v=0;v<240;v++)
                    if ((image.getPixel(u,v)>>>24)<160) count++;
                image.dispose();
                TripReplay.check(i==8?count==0:count>previous && count<11000,"Crack coverage "+i+" "+count);
                previous=count;
            }
        }
        Gdx.gl.glClearDepthf(1);
        dig.dispose();
        System.out.println("Six crack faces, eight stages and occlusion passed.");
    }
}
