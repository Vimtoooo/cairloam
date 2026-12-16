import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Pixmap;

/** Each argument describes one named ingredient. Unused columns must be blank. */
final class SupplyPreview {
    static void check(boolean... sufficient) {
        // Count text colors in the preview strip, excluding stencil and result.
        float scale=Math.min(Gdx.graphics.getWidth()/820f,Gdx.graphics.getHeight()/470f);
        int x=Math.round(Gdx.graphics.getWidth()/2f+(118-405)*scale);
        int y=Math.round(Gdx.graphics.getHeight()/2f+(282-177)*scale);
        var image=Pixmap.createFromFrameBuffer(x,y,Math.round(486*scale),Math.round(28*scale));
        for (int i=0;i<3;i++) {
            boolean enough=false,missing=false;
            for (int px=Math.round((162*i+112)*scale);px<Math.round((162*i+160)*scale);px++)
                for (int py=0;py<image.getHeight();py++) {
                    int color=image.getPixel(px,py);
                    int red=color>>>24, green=(color>>>16)&255;
                    enough |= green>205 && green-red>40;
                    missing |= red>230 && red-green>60;
                }
            TripReplay.check(enough==(i<sufficient.length && sufficient[i])
                    && missing==(i<sufficient.length && !sufficient[i]),
                "Unexpected supply color in column "+i);
        }
        image.dispose();
    }
}
