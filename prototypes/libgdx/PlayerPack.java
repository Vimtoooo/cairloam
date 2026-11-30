import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Matrix4;

/** The pack and quick slots share the world's material counts and active slot. */
final class PlayerPack {
    private static final int INK = 0x192320ff, PANEL = 0x26332fff, SLOT = 0x35443fff,
        CREAM = 0xf5e9caff, GOLD = 0xe9b75dff, MUTED = 0xb7c8bfff;
    static final int[] MATERIAL = {0, 0x829a60ff, 0xdb9546ff, 0x76aeb8ff,
        0xa5a1b6ff, 0xf4dfb0ff, 0x39c8e6ff, 0xb07348ff, 0xc49f78ff, 0xa767cfff};
    private final Texture pixel;
    private final Texture[] icons = new Texture[MATERIAL.length];
    private final Matrix4 projection = new Matrix4();
    private final Color tint = new Color();
    private float width, height, scale;
    boolean open;
    TripWorld.Cell container;

    PlayerPack() {
        var dot = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        dot.setColor(Color.WHITE); dot.fill();
        pixel = new Texture(dot); dot.dispose();
        for (int i = 1; i < icons.length; i++) {
            var p = new Pixmap(32, 32, Pixmap.Format.RGBA8888);
            Color tint = new Color(MATERIAL[i]);
            p.setColor(tint);
            p.fillTriangle(2,9,16,2,30,9); p.fillTriangle(2,9,30,9,16,16);
            p.setColor(tint.mul(.8f,.8f,.8f,1));
            p.fillTriangle(2,9,16,16,16,30); p.fillTriangle(2,9,16,30,2,23);
            p.setColor(tint.mul(.74f,.74f,.74f,1));
            p.fillTriangle(16,16,30,9,30,23); p.fillTriangle(16,16,30,23,16,30);
            icons[i] = new Texture(p); p.dispose();
        }
    }

    void resize(int w, int h) {
        scale = Math.min(w / 820f, h / 470f);
        width = w / scale; height = h / scale;
        projection.setToOrtho2D(0,0,width,height);
    }

    private float left() { return (width - 500) / 2; }
    private float bottom() { return (height - 316) / 2; }

    void click(TripWorld world, int screenX, int screenY, boolean half) {
        if (!open) return;
        float x = screenX / scale - left(), y = height - screenY / scale - bottom();
        if (container != null && world.tile(container) == TripWorld.BENCH) {
            for (var recipe : TripWorld.BenchRecipe.values()) {
                float row = 166 - recipe.ordinal()*64;
                if (!half && x >= 18 && x < 482 && y >= row && y < row+54)
                    world.benchCraft(world.lastIntent+1,container,recipe);
            }
            return;
        }
        if (container != null) {
            for (int slot=1; slot<world.stacks.length; slot++) {
                int row = 227 - (slot-1)*25;
                if (y < row || y >= row+24) continue;
                boolean deposit = x >= 18 && x < 246;
                if (!deposit && (x < 254 || x >= 482)) return;
                world.selected = slot;
                String action = deposit ? "deposit" : "withdraw";
                world.act(world.lastIntent+1, half ? action+"Half" : action, container);
            }
            return;
        }
        if (half) return;
        for (int slot = 1; slot < world.stacks.length; slot++) {
            int sx = 18 + (slot-1)%3 * 156, sy = 171 - (slot-1)/3 * 50;
            if (x >= sx && x < sx+150 && y >= sy && y < sy+44) world.selected = slot;
        }
        if (y >= 20 && y < 61) {
            if (x >= 18 && x < 131) world.act(world.lastIntent+1, "craft", null);
            if (x >= 135 && x < 248) world.act(world.lastIntent+1, "craftBox", null);
            if (x >= 252 && x < 365 && world.version == 2) world.act(world.lastIntent+1, "upgrade", null);
            if (x >= 369 && x < 482) world.act(world.lastIntent+1, "craftBench", null);
        }
    }

    private void box(SpriteBatch b, float x, float y, float w, float h, int color) {
        b.setColor(tint.set(color)); b.draw(pixel,x,y,w,h);
    }
    private void text(SpriteBatch b, BitmapFont f, String value, float x, float y, int color) {
        f.getColor().set(color); f.draw(b,value,x,y);
    }
    private void icon(SpriteBatch b, int slot, float x, float y, float size) {
        b.setColor(Color.WHITE); b.draw(icons[slot],x,y,size,size);
    }

    void draw(SpriteBatch b, BitmapFont f, TripWorld w) {
        b.setProjectionMatrix(projection);
        b.begin();
        if (open && container != null && w.tile(container) == TripWorld.BENCH) {
            box(b,0,0,width,height,0x101916bf);
            float x = left(), y = bottom();
            box(b,x,y,500,316,PANEL); box(b,x,y+312,500,4,GOLD);
            text(b,f,"Workbench",x+18,y+294,CREAM);
            text(b,f,"E / Esc   Close",x+368,y+293,MUTED);
            text(b,f,"Equipped   /   " + w.toolName(),x+18,y+254,MUTED);
            for (var recipe : TripWorld.BenchRecipe.values()) {
                float row = y+166-recipe.ordinal()*64;
                String reason = recipe.blockedReason(w);
                box(b,x+18,row,464,54,reason.isEmpty() ? SLOT : INK);
                text(b,f,recipe.title+"   /   "+recipe.shale+" shale",x+30,row+41,CREAM);
                text(b,f,reason.isEmpty() ? "Click to craft" : reason,x+30,row+20,reason.isEmpty() ? GOLD : MUTED);
            }
            text(b,f,"Flint pick: shale and ridgeglass. Chisel: purple veinstone.",x+18,y+55,MUTED);
            text(b,f,w.version == 2 ? "Look along the ridge at x = 104-107, z = 2."
                : "Shale and veinstone occur in seeded ridge worlds.",x+18,y+30,MUTED);
        } else if (open && container != null) {
            box(b,0,0,width,height,0x101916bf);
            float x = left(), y = bottom();
            box(b,x,y,500,316,PANEL);
            box(b,x,y+312,500,4,GOLD);
            text(b,f,"Pack",x+18,y+288,CREAM);
            text(b,f,"Storage box",x+254,y+288,CREAM);
            int[] stored = w.boxes.get(container);
            for (int i=1; i<w.stacks.length; i++) {
                float sy = y+227-(i-1)*25;
                for (int side=0; side<2; side++) {
                    float sx = x+18+236*side;
                    box(b,sx,sy,228,24,INK);
                    icon(b,i,sx+4,sy+1,22);
                    text(b,f,TripWorld.BLOCK_NAMES[i],sx+34,sy+22,CREAM);
                    text(b,f,Integer.toString(side==0 ? w.stacks[i] : stored[i]),sx+155,sy+22,MUTED);
                }
            }
            text(b,f,"Click: move all     Right-click: half     E / Esc: close",x+18,y+24,MUTED);
        } else if (open) {
            box(b,0,0,width,height,0x101916bf);
            float x = left(), y = bottom();
            box(b,x,y,500,316,PANEL);
            box(b,x,y+312,500,4,GOLD);
            text(b,f,"Inventory",x+18,y+294,CREAM);
            text(b,f,"E / Esc   Close",x+368,y+293,MUTED);
            text(b,f,"Equipped   /   " + w.toolName(),x+18,y+258,MUTED);
            for (int i = 1; i < w.stacks.length; i++) {
                float sx = x+18+(i-1)%3*156, sy = y+171-(i-1)/3*50;
                box(b,sx,sy,150,44,i == w.selected ? GOLD : SLOT);
                box(b,sx+2,sy+2,146,40,INK);
                icon(b,i,sx+5,sy+6,32);
                text(b,f,TripWorld.BLOCK_NAMES[i],sx+42,sy+34,CREAM);
                text(b,f,""+w.stacks[i],sx+42,sy+18,MUTED);
            }
            recipeButton(b,f,x+18,y+20,"Masonry","2 amber",w.stacks[TripWorld.AMBER]>=2);
            recipeButton(b,f,x+135,y+20,"Box","1 masonry",w.stacks[TripWorld.MASONRY]>0);
            if (w.version == 2) {
                recipeButton(b,f,x+252,y+20,"Flint pick",w.pick ? "Crafted" : "1 flint",!w.pick && w.stacks[TripWorld.FLINT]>0);
            }
            recipeButton(b,f,x+369,y+20,"Workbench","4 soil",w.stacks[TripWorld.SOIL]>=4);
        } else {
            float x = (width-52*(w.stacks.length-1))/2;
            for (int i = 1; i < w.stacks.length; i++) {
                float sx = x+(i-1)*52;
                box(b,sx,9,50,44,i == w.selected ? GOLD : PANEL);
                box(b,sx+2,11,46,40,INK);
                icon(b,i,sx+12,17,26);
                text(b,f,""+i,sx+4,48,MUTED);
                String count = Integer.toString(w.stacks[i]);
                text(b,f,count,sx+46-count.length()*8,26,CREAM);
            }
            text(b,f,TripWorld.BLOCK_NAMES[w.selected],x,73,CREAM);
            text(b,f,"E   Inventory",x+218,73,CREAM);
        }
        b.setColor(Color.WHITE); f.setColor(Color.WHITE); b.end();
    }

    private void recipeButton(SpriteBatch b, BitmapFont f, float x, float y, String label, String cost, boolean ready) {
        box(b,x,y,113,41,ready ? SLOT : INK);
        text(b,f,label,x+6,y+35,CREAM); text(b,f,cost,x+6,y+17,MUTED);
    }

    void dispose() {
        pixel.dispose();
        for (int i=1; i<icons.length; i++) icons[i].dispose();
    }
}
