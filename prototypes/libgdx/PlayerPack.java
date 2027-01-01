import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Matrix4;

/** The pack and quick slots share the world's material counts and active slot. */
final class PlayerPack {
    private static final int INK = 0x192320ff, PANEL = 0x26332fff, SLOT = 0x35443fff,
        CREAM = 0xf5e9caff, GOLD = 0xe9b75dff, MUTED = 0xb7c8bfff,
        ENOUGH = 0xa9e5bbff, SHORT = 0xffad8aff;
    static final int[] MATERIAL = {0, 0x829a60ff, 0xdb9546ff, 0x76aeb8ff,
        0xa5a1b6ff, 0xf4dfb0ff, 0x39c8e6ff, 0xb07348ff, 0xc49f78ff, 0xa767cfff, 0x46ddf6ff, 0x778489ff, 0xffad38ff, 0xd66c41ff, 0x4268d9ff, 0x995933ff, 0x52853eff, 0xd3a265ff, 0x9cffffff, 0xe74366ff, 0xffac51ff, 0x9ec75eff, 0xf3c758ff, 0xef8137ff, 0xe99343ff, 0xe16c65ff, 0xbd6539ff, 0xe6cf94ff, 0x97e2efff, 0xa96332ff, 0xa6e4efff, 0x889899ff, 0xbe834aff, 0x99a3a8ff, 0xb9514cff, 0x944b32ff, 0xdf835eff, 0x6388e9ff, 0xbf8664ff, 0x526075ff, 0x4bb8acff, 0x80af39ff, 0xb26654ff, 0x4cbb34ff, 0xdf5c41ff, 0xf1bd57ff, 0xcb9353ff, 0x976037ff, 0xa96f42ff, 0x86523dff,0xe7ae59ff,0xd5ad72ff,0x58c7eaff, 0xd6c178ff, 0x8bb94cff, 0xf4a740ff, 0xce754cff, 0x698fecff, 0x93d464ff, 0x81c5cdff, 0xa5a4baff, 0xe89a5cff, 0xa48251ff, 0x78b3ffff, 0xe3c076ff, 0xb6dbdfff, 0xf5eed1ff, 0xb47e45ff, 0xf57089ff, 0xf7bf31ff, 0x87cfffff, 0xffd581ff, 0x29968aff,
        0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,
        0x343442ff,0xd4a996ff,0xffc332ff,0xf4295aff,0x50f3c4ff,0xb6c8cfff,0xffc332ff,
        0xb6c8cfff,0xf4295aff,0x50f3c4ff,0xb6c8cfff,0xf4295aff,0x50f3c4ff,0xffda64ff,0x50f3c4ff,
        0x84efffff,0x48445bff,0xff7b24ff,0xc07a41ff,0xefad44ff,0xefad44ff,0xefad44ff,0xe65970ff,
        0xff7230ff,0xffb53aff,0xfff2d2ff,0xd9a360ff,0x99816aff,0xff9abfff,0xa4c15dff,0xff998aff,0x7fb999ff,
        0xffbd35ff,0xe84366ff,0x85553bff,0xffd6a2ff,0xfff6d6ff,0xe5953bff};
    final Texture pixel;
    private final Texture[] tools=new Texture[23];
    {
        for(int i=1;i<tools.length;i++) tools[i]=ItemArt.texture(-i);
    }
    private final Texture[] icons = new Texture[TripWorld.BLOCK_NAMES.length];
    private final Matrix4 projection = new Matrix4();
    private final Color tint = new Color();
    private float width, height, scale;
    boolean open;
    TripWorld.Cell container;

    private final boolean shared;
    PlayerSettings prefs=new PlayerSettings();
    SharedMining.Move move;
    private static final int RESULT=80;
    private int resultX(TripWorld w) { return bench(w) ? 382 : 348; }
    private int resultY(TripWorld w) { return bench(w) ? 166 : 185; }
    private int drag=-1;
    private long liftedAt;
    private int lifted=-1, liftedToken, liftedPage;
    private long liftedChest;

    private int quickAction(TripWorld w,int slot) {
        boolean toChest=Gdx.input.isKeyPressed(Input.Keys.CONTROL_LEFT) || Gdx.input.isKeyPressed(Input.Keys.CONTROL_RIGHT);
        return quickAction(w,slot,toChest);
    }

    private int quickAction(TripWorld w,int slot,boolean toChest) {
        return slot>=0 && slot<FieldBag.SIZE && boxOpen(w) && !toChest ? SharedMining.ROWS : -2;
    }

    void submit(TripWorld w,int i,boolean right) { submit(w,i,right,-1); }

    void submit(TripWorld w,int i,boolean right,int shortcut) {
        if (i==RESULT) { take(w,shortcut==-2); return; }
        if (i>=FieldBag.GRID) {
            selected=null;
            java.util.Arrays.fill(grid,0);
        }
        int observed=i<0 ? 0 : i<FieldBag.SIZE ? w.bag.token(i)
            : i>=FieldBag.GRID ? w.bag.cells[i-FieldBag.GRID] : contents[i-FieldBag.SIZE];
        var op=new SharedMining.Move(i,observed,w.bag.pointer(),right,shortcut);
        send(w,op);
    }

    private void send(TripWorld w,SharedMining.Move op) {
        if (furnace(w)!=null) {
            var f=furnace(w);
            if (op.shortcut()==SharedMining.DISTRIBUTE)
                op=new SharedMining.Move(f.id,0,op.pointer(),op.right(),SharedMining.POUR,op.targets());
            else if (op.slot()>=36)
                op=new SharedMining.Move(f.id,op.observed(),op.pointer(),op.right(),SharedMining.FURNACE,java.util.Map.of(op.slot(),op.observed()));
            if (shared) move=op;
            else if (op.shortcut()==SharedMining.FURNACE || op.shortcut()==SharedMining.POUR) op.furnace(w,container);
            else op.apply(w);
            return;
        }
        if (shared) move=op;
        else if (storage(w)) { new SharedMining.Page(chestPage,identity,op).apply(w,w.chest(container),container); refresh(w); }
        else op.apply(w);
    }

    void returnInputs(TripWorld w) {
        gesture=null; lifted=-1; drag=-1;
        if (w.bag.amount!=0 || w.bag.staged()) submit(w,-2,false);
    }

    void cancel(TripWorld w) {
        lifted=-1; drag=-1;
        if (gesture!=null) { gesture=null; return; }
        if (w.bag.amount>0) submit(w,-1,false);
    }

    private boolean shift() {
        return Gdx.input.isKeyPressed(Input.Keys.SHIFT_LEFT) || Gdx.input.isKeyPressed(Input.Keys.SHIFT_RIGHT);
    }

    void shortcuts(TripWorld w) {
        if (!open || typing || listOpen || gesture!=null) return;
        if (storage(w) && w.tile(container)==TripWorld.CABINET && prefs.keys.tap(Bind.RENAME)) {
            naming=typing=true; query=w.stage.land.labels.getOrDefault(container,""); return;
        }
        int slot=focus>=0 ? focus : at(w,Gdx.input.getX()/scale-left(),height-Gdx.input.getY()/scale-bottom());
        if (prefs.keys.tap(Bind.USES)) {
            float px=Gdx.input.getX()/scale, py=height-Gdx.input.getY()/scale;
            for (int i=0;i<targets.size();i++) {
                var t=targets.get(i);
                if (focus>=0 ? focus==i : inside(px,py,t.x,t.y,t.width,t.height)) {
                    uses(materials.getOrDefault(t,0));
                    break;
                }
            }
            return;
        }
        if (browsing(w)) return;
        if (focus>=FieldBag.SIZE && !storage(w)) {
            int count=bench(w) ? 9 : 4;
            if (focus==FieldBag.SIZE+count) slot=RESULT;
            else if (focus>FieldBag.SIZE+count) return;
            else slot=FieldBag.GRID+focus-FieldBag.SIZE;
        }
        if (slot<0 || storage(w) && slot>=FieldBag.SIZE+27) return;
        if (slot<FieldBag.SIZE && prefs.keys.tap(Bind.LOCK)) {
            submit(w,slot,false,SharedMining.LOCK); return;
        }
        if (slot<FieldBag.GRID && w.bag.amount==0) for (int i=0;i<9;i++) if (prefs.keys.tap(Bind.slot(i))) {
            submit(w,slot,false,i); return;
        }
        if (prefs.keys.tap(Bind.SPLIT)) submit(w,slot,true);
        else if (prefs.keys.tap(Bind.MOVE)) submit(w,slot,false,prefs.keys.pressed(Bind.QUICK) && w.bag.amount==0 ? quickAction(w,slot,prefs.keys.pressed(Bind.STORE)) : -1);
    }

    private SharedMining.Move gesture;
    private long gestureChest;
    private int gesturePage;
    private boolean crossed;

    private int observed(TripWorld w,int slot) {
        return slot<FieldBag.SIZE ? w.bag.token(slot)
            : slot>=FieldBag.GRID ? w.bag.cells[slot-FieldBag.GRID] : contents[slot-FieldBag.SIZE];
    }

    private void visit(TripWorld w,int i) {
        if (i<0 || i==RESULT) return;
        if (i!=gesture.slot()) crossed=true;
        if (furnace(w)!=null && i>=36 && !furnace(w).accepts(i-36,w.bag.held)) return;
        int token=observed(w,i);
        if (gesture.targets().size()<w.bag.amount && (token==0 || token>>>8==w.bag.held && (token&255)<FieldBag.LIMIT))
            gesture.targets().putIfAbsent(i,token);
    }

    private int previewToken(int i,int token) {
        if (gesture==null || !gesture.targets().containsKey(i)) return token;
        return (gesture.pointer()&~255)+(token&255)+gesture.portion(token);
    }

    void release(TripWorld w) {
        if (gesture!=null) {
            if (gestureChest!=identity || gesturePage!=chestPage || gesture.pointer()!=w.bag.pointer()) {
                gesture=null;
                return;
            }
            int i=at(w,Gdx.input.getX()/scale-left(),height-Gdx.input.getY()/scale-bottom());
            visit(w,i);
            int button=gesture.right() ? Input.Buttons.RIGHT : Input.Buttons.LEFT;
            if (Gdx.input.isButtonPressed(button)) return;
            var op=gesture;
            gesture=null;
            if (!crossed && i==op.slot()) {
                if (op.observed()==observed(w,i)) submit(w,i,op.right());
            } else if (crossed && !op.targets().isEmpty()) {
                if (op.targets().keySet().stream().anyMatch(k->k>=FieldBag.GRID)) {
                    selected=null; java.util.Arrays.fill(grid,0);
                }
                send(w,op);
            }
            return;
        }
        if (drag<0 || Gdx.input.isButtonPressed(com.badlogic.gdx.Input.Buttons.LEFT)) return;
        int from=drag; drag=-1;
        if (w.bag.amount==0 || Gdx.input.isButtonJustPressed(Input.Buttons.LEFT) || Gdx.input.isButtonJustPressed(Input.Buttons.RIGHT)) return;
        float x=Gdx.input.getX()/scale-left(), y=height-Gdx.input.getY()/scale-bottom();
        int i=at(w,x,y);
        if (i>=0 && i!=from) submit(w,i,false);
    }
    boolean bulk;
    TripWorld.Recipe pendingRecipe;

    PlayerPack() { this(false); }

    PlayerPack(boolean shared) {
        this.shared = shared;
        var dot = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        dot.setColor(Color.WHITE); dot.fill();
        pixel = new Texture(dot); dot.dispose();
        for (int i=1;i<icons.length;i++) icons[i]=ItemArt.texture(i);
    }

    void toggleInventory() {
        open = !open;
        Gdx.input.setCursorCatched(!open);
        if (open) Gdx.input.setCursorPosition(Gdx.graphics.getWidth()/2, Gdx.graphics.getHeight()/2);
    }

    void resize(int w, int h) {
        scale = Math.min(w / 820f, h / 470f);
        width = w / scale; height = h / scale;
        projection.setToOrtho2D(0,0,width,height);
    }

    private static final int W=810, H=354, STEP=39;
    private final int[] grid=new int[9];
    private int scroll, category=-1, related;
    boolean naming;
    boolean typing, craftable, favoritesOnly, usesOnly;
    String query="";
    private record History(String query,int category,boolean craftable,boolean favoritesOnly,int scroll,int related,boolean usesOnly,TripWorld.Recipe recipe,int[] grid) {}
    private final java.util.Deque<History> history=new java.util.ArrayDeque<>();
    private final java.util.Map<Target,Integer> ingredients=new java.util.LinkedHashMap<>();

    private void clearFilters() {
        scroll=0; related=0; usesOnly=false; query=""; category=-1; craftable=false; favoritesOnly=false; typing=false;
    }
    void inspect(int kind) {
        history.push(new History(query,category,craftable,favoritesOnly,scroll,related,usesOnly,selected,grid.clone()));
        clearFilters(); related=kind; focus=-1;
    }

    void uses(int kind) {
        if (kind<=0 || usesOnly && related==kind) return;
        drag=lifted=-1;
        inspect(kind);
        usesOnly=true;
        selected=null;
        java.util.Arrays.fill(grid,0);
    }
    void back() {
        if (history.isEmpty()) return;
        var h=history.pop();
        query=h.query; category=h.category; craftable=h.craftable; favoritesOnly=h.favoritesOnly; scroll=h.scroll;
        related=h.related; usesOnly=h.usesOnly; focus=-1; selected=h.recipe; System.arraycopy(h.grid,0,grid,0,grid.length);
    }
    boolean textInput(TripWorld w) {
        if (open && listOpen && Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            listOpen=false;
            return true;
        }
        if (!open || !typing) return false;
        if (naming) {
            boolean accept=Gdx.input.isKeyJustPressed(Input.Keys.ENTER);
            if (accept || Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
                if (accept) send(w,new SharedMining.Move(0,0,w.bag.pointer(),false,SharedMining.RENAME,java.util.Map.of(),query));
                naming=typing=false; query="";
            }
            return true;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE) || Gdx.input.isKeyJustPressed(Input.Keys.ENTER))
            typing=false;
        return !Gdx.input.isButtonJustPressed(Input.Buttons.LEFT);
    }
    private boolean accepts(TripWorld w,TripWorld.Recipe r) {
        if (favoritesOnly && !prefs.favorites.contains(r.id)) return false;
        if (category>=0 && category!=group(r)) return false;
        if (craftable && (!available(w,r) || !r.blockedReason(w).isEmpty() || w.bag.amount!=0)) return false;
        if (related!=0 && r.cost[related]==0 && (usesOnly || r.output!=related)) return false;
        String needle=query.toLowerCase(java.util.Locale.ROOT);
        if (r.title.toLowerCase(java.util.Locale.ROOT).contains(needle)) return true;
        for (int i=1;i<r.cost.length;i++)
            if ((r.cost[i]>0 || r.output==i) && TripWorld.BLOCK_NAMES[i].toLowerCase(java.util.Locale.ROOT).contains(needle)) return true;
        return false;
    }
    private TripWorld.Recipe selected;
    final com.badlogic.gdx.InputAdapter browserInput=new com.badlogic.gdx.InputAdapter() {
        public boolean keyTyped(char c) {
            if (!open || !typing) return false;
            if (c=='\b' && !query.isEmpty()) query=query.substring(0,query.length()-1);
            else if (c>=32 && c<127 && query.length()<(naming?StageE.CABINET_NAME_LIMIT:18)) query+=c;
            scroll=0;
            return true;
        }
        public boolean scrolled(float x,float y) {
            if (!open && y!=0) { wheel+=(int)Math.signum(y); return true; }
            if (!open || listOpen || y==0) return false;
            scroll=Math.max(0,scroll+(int)Math.signum(y));
            return true;
        }
    };
    int wheel;
    private String feedback="";
    private float left() { return (width-W)/2; }
    private float bottom() { return (height-H)/2; }

    void resetPattern() { listOpen=false; journalRecipe=false; naming=false; gearPanel=false; depositBefore=-1; depositUntil=0; gesture=null; lifted=-1; lockMode=false; clearFilters(); history.clear(); chestPage=0; pages=1; identity=0; drag=-1; selected=null; scroll=0; java.util.Arrays.fill(grid,0); feedback=""; }
    private boolean fire(TripWorld w) { return container!=null && w.tile(container)==TripWorld.CAMPFIRE; }
    private boolean bench(TripWorld w) { return fire(w) || container!=null && w.tile(container)==TripWorld.BENCH; }
    static int storedX(int i) { return 18+i%9*STEP; }
    static int storedY(int i) { return 273-i/9*STEP; }

    private StageE.Furnace furnace(TripWorld w) { return w.stage.land.furnaces.get(container); }
    private boolean boxOpen(TripWorld w) { return container!=null && TripWorld.storage(w.tile(container)); }
    private boolean storage(TripWorld w) { return (boxOpen(w) || furnace(w)!=null) && related==0; }
    private boolean browsing(TripWorld w) { return journalRecipe || usesOnly || boxOpen(w) && related!=0; }
    private static float sx(int i) { return 18+i%9*STEP; }
    private static float sy(int i) { return i<FieldBag.QUICK ? 18 : 205-(i-FieldBag.QUICK)/9*STEP; }
    private static boolean inside(float x,float y,float l,float b,float w,float h) {
        return x>=l && x<l+w && y>=b && y<b+h;
    }
    int[] pattern(TripWorld w) {
        int edge=bench(w) ? 3 : 2;
        return w.bag.staged() ? w.bag.pattern(edge) : java.util.Arrays.copyOf(grid,edge*edge);
    }

    final CabinetIndex cabinets=new CabinetIndex();

    void rememberCabinet(TripWorld w) {
        if (container==null || w.tile(container)!=TripWorld.CABINET) return;
        int[] totals=w.boxes.get(container);
        if (totals!=null) cabinets.observe(container,identity,w.stage.land.labels.get(container),totals);
    }

    int chestPage, pages=1;
    long identity;
    final int[] contents=new int[27];

    void refresh(TripWorld w) {
        if (furnace(w)!=null) {
            identity=furnace(w).id;
            System.arraycopy(furnace(w).slots,0,contents,0,3);
            return;
        }
        if (shared || !storage(w)) return;
        var chest=w.chest(container);
        if (identity==0 && cabinets.request(container)<0)
            chestPage=new SharedMining.Page(cabinets.request(container),cabinets.identity(container),null).displayIndex(chest);
        pages=chest.pages(); chestPage=Math.min(chestPage,pages-1);
        identity=chest.id;
        rememberCabinet(w);
        for (int i=0;i<27;i++) contents[i]=chest.get(27L*chestPage+i);
    }

    private int at(TripWorld w,float x,float y) {
        for (int i=0;i<FieldBag.SIZE;i++)
            if (inside(x,y,sx(i),sy(i)-(storage(w) && i>=9 ? 53 : 0),36,36)) return i;
        if (storage(w)) for (int i=0;i<(furnace(w)!=null?3:27);i++)
            if (inside(x,y,storedX(i),storedY(i),36,36)) return FieldBag.SIZE+i;
        if (!storage(w)) {
            int edge=bench(w) ? 3 : 2;
            for (int i=0;i<edge*edge;i++)
                if (inside(x,y,422+i%edge*STEP,205-i/edge*STEP,36,36)) return FieldBag.GRID+i;
            if (inside(x,y,188+resultX(w),resultY(w),36,36)) return RESULT;
        }
        return -1;
    }

    void craftReply(boolean accepted) {
        feedback = accepted ? crafted(pendingRecipe) : "Craft declined";
        pendingRecipe = null; bulk=false;
    }

    private boolean supported(TripWorld w,TripWorld.Recipe r) {
        if (!r.supportedMaterials(w)) return false;
        if (r.output==TripWorld.BUCKET || r.output==TripWorld.STICK || r.output==TripWorld.SKIFF) return true;
        if (r.output>=TripWorld.SPEAR && r.output>w.materialLimit()) return false;
        if (Workshop.machine(r.output) && w.version<TripWorld.SETTLEMENT) return false;
        if (r==TripWorld.Recipe.BOWL && w.version<TripWorld.GARDENS) return false;
        if (TripWorld.Recipe.gear.contains(r) && w.version<TripWorld.CAMP) return false;
        if (r.smelting() && w.version<TripWorld.CAMP) return false;
        if (r.output>=TripWorld.BED && w.version<TripWorld.CAMP) return false;
        if (r.output>=TripWorld.SAND && w.version<TripWorld.EXPANSION) return false;
        if ((r.cooking() || r==TripWorld.Recipe.FIRE) && w.version<TripWorld.HOMESTEAD) return false;
        if (r.woodcraft() && w.version<TripWorld.GROVES) return false;
        if (r==TripWorld.Recipe.SHARPEN && w.version<2) return false;
        if (r==TripWorld.Recipe.UPGRADE && w.version<TripWorld.ORES) return false;
        return w.version>=2 || (r!=TripWorld.Recipe.PICK && r!=TripWorld.Recipe.LEGACY_LIGHT);
    }
    private java.util.List<TripWorld.Recipe> patterns() {
        return shared ? TripWorld.Recipe.shared : TripWorld.Recipe.catalog;
    }

    private boolean available(TripWorld w,TripWorld.Recipe r) {
        return !r.smelting() && supported(w,r) && r.cooking()==fire(w) && (!r.bench || bench(w));
    }

    static int group(TripWorld.Recipe r) {
        if (r.output==0) return 2;
        if (r.cooking() && TripWorld.nutrition(r.output)>0) return 3;
        if (r.output==TripWorld.MASONRY || r.output==TripWorld.PLANKS || r.output==TripWorld.GLASS) return 1;
        return 0;
    }

    private static final String[] GROUPS={"Building","Materials","Tools","Food"};
    java.util.List<TripWorld.Recipe> recipes(TripWorld w) {
        var list=patterns().stream().filter(r->supported(w,r) && accepts(w,r))
            .sorted(java.util.Comparator.comparing((TripWorld.Recipe r)->!prefs.favorites.contains(r.id))
                .thenComparingInt(PlayerPack::group)).toList();
        scroll=Math.clamp(scroll,0,Math.max(0,(list.size()+3)/4-4));
        return list;
    }

    int reveal(TripWorld w,TripWorld.Recipe recipe) {
        var list=recipes(w);
        int i=list.indexOf(recipe);
        if (i<0) throw new IllegalArgumentException("Unavailable recipe");
        scroll=Math.max(0,i/4-3);
        return i-4*scroll;
    }

    TripWorld.Recipe output(int material) {
        return patterns().stream().filter(r->r.output==material).findFirst().orElseThrow();
    }

    void preview(TripWorld w,TripWorld.Recipe r) {
        if (!patterns().contains(r) || !supported(w,r)) return;
        if (!browsing(w) && w.bag.staged()) { feedback="Return grid items first"; return; }
        selected=r;
        java.util.Arrays.fill(grid,0);
        if (!browsing(w) && available(w,r)) stencil(r,bench(w) ? 3 : 2);
    }

    private static int art(TripWorld.Recipe r) {
        int part=TripWorld.Recipe.armor.indexOf(r);
        if(part>=0) return part<3?-7-part:-11-(part-3);
        if (r==TripWorld.Recipe.DEEP) return -4;
        if (r.edgeUpgrade()>0) return r==TripWorld.Recipe.IRON_EDGE?TripWorld.IRON_BAR:TripWorld.CO_BAR;
        if (r==TripWorld.Recipe.AXE || r==TripWorld.Recipe.MEND) return -5;
        if (r==TripWorld.Recipe.SHIELD) return -10;
        if (r==TripWorld.Recipe.SPADE) return -6;
        if (r.output!=0) return r.output;
        if (r==TripWorld.Recipe.CHISEL || r==TripWorld.Recipe.REPAIR) return ItemArt.CHISEL;
        return r==TripWorld.Recipe.UPGRADE ? ItemArt.COPPER_PICK : ItemArt.FLINT_PICK;
    }

    void requestPick() {
        pendingRecipe = TripWorld.Recipe.PICK;
        stencil(pendingRecipe,2);
    }

    private TripWorld.Recipe match(TripWorld w,int edge) {
        int[] layout=pattern(w);
        for (var r : patterns()) if (available(w,r) && r.matches(layout,edge)) return r;
        return null;
    }
    private void take(TripWorld w,boolean all) {
        if (browsing(w)) return;
        var r=match(w,bench(w) ? 3 : 2);
        if (r==null || !r.blockedReason(w,w.bag.staged()).isEmpty()) return;
        if (w.bag.amount!=0 && (w.bag.held!=r.output || w.bag.amount+r.amount>FieldBag.LIMIT)) return;
        if (shared) { pendingRecipe=r; bulk=all; }
        else if (all) feedback=w.craftAll(container,r,w.bag.staged())?crafted(r):"No room for a batch";
        else if (w.takeResult(container,r,w.bag.staged())) feedback=crafted(r);
    }

    private void stencil(TripWorld.Recipe r,int edge) {
        java.util.Arrays.fill(grid,0);
        for (int y=0;y<r.rows.length;y++) for (int x=0;x<r.rows[y].length;x++)
            grid[y*edge+x]=r.rows[y][x];
    }
    private void pin(TripWorld.Recipe r) {
        if (!prefs.favorites.add(r.id)) prefs.favorites.remove(r.id);
        scroll=0;
        if (prefs.settingsPath!=null) {
            try { WorldLibrary.write(prefs.settingsPath,prefs.properties()); }
            catch (java.io.IOException ex) { feedback="Favorites saved for this session only"; }
        }
    }

    private boolean gearPanel;
    private boolean lockMode;
    private int depositBefore=-1;
    private long depositUntil;

    private int reserveCount(FieldBag bag) {
        int sum=0;
        for (int i=FieldBag.QUICK;i<FieldBag.SIZE;i++) sum+=bag.quantity[i];
        return sum;
    }

    private boolean canDeposit(TripWorld w) {
        int[] totals=w.boxes.get(container);
        if (totals==null || w.bag.amount!=0) return false;
        for (int i=FieldBag.QUICK;i<FieldBag.SIZE;i++) {
            int count=totals[w.bag.kind[i]];
            if (!w.bag.locked(i) && count>0 && count<Integer.MAX_VALUE) return true;
        }
        return false;
    }

    void click(TripWorld w,int screenX,int screenY,boolean right) {
        if (!open) return;
        float x=screenX/scale-left(), y=height-screenY/scale-bottom();
        if (w.beltTools && container==null && !browsing(w) && !listOpen && inside(x,y,274,298,36,36)) {
            send(w,new SharedMining.Move(-3,w.offhand,w.bag.pointer(),false,SharedMining.OFFHAND));
            return;
        }
        if (listOpen) { if (!right) shoppingClick(x,y); return; }
        if (gesture!=null) return;
        if (w.version>=TripWorld.CAMP && !storage(w) && !browsing(w)) {
            if (inside(x,y,115,248,85,26)) { gearPanel=!gearPanel; return; }
            if (gearPanel) {
                for (int i=0;i<3;i++) if (inside(x,y,412,213-i*43,184,36)) {
                    send(w,new SharedMining.Move(i,w.stage.gearState(i),w.bag.pointer(),false,SharedMining.ARMOR));
                    return;
                }
                gearPanel=false; return;
            }
        }
        int previous=lifted;
        lifted=-1;
        feedback="";
        typing=false;
        if (!storage(w)) {
            if (inside(x,y,524,247,80,26) && selected!=null && selected.output!=0) { uses(selected.output); return; }
            if (inside(x,y,422,18,141,28)) { favoritesOnly=!favoritesOnly; scroll=0; return; }
            if (inside(x,y,392,89,25,25) && selected!=null && (browsing(w) || !w.bag.staged())) { pin(selected); return; }
            if (inside(x,y,627,282,131,26)) { typing=true; return; }
            if (inside(x,y,758,282,35,26)) {
                if (browsing(w)) { query=""; category=-1; favoritesOnly=craftable=false; scroll=0; }
                else { clearFilters(); history.clear(); }
                return;
            }
            if (inside(x,y,627,245,94,32)) { category=(category+2)%5-1; scroll=0; return; }
            if (inside(x,y,721,245,75,32)) { craftable=!craftable; scroll=0; return; }
            if (inside(x,y,627,12,165,33)) { back(); return; }
            for (var entry:ingredients.entrySet()) {
                var t=entry.getKey();
                if (inside(x+left(),y+bottom(),t.x,t.y,t.width,t.height)) { if (right || browsing(w)) uses(entry.getValue()); else inspect(entry.getValue()); return; }
            }
            if (!browsing(w) && inside(x,y,385,120,31,130) && selected!=null && selected.output>0) { inspect(selected.output); return; }
        }
        refresh(w);
        int target=at(w,x,y);
        if (browsing(w) && (target>=0 || x<627)) return;
        if (inside(x,y,storage(w)?390:207,storage(w)?184:247,104,26)) {
            lockMode=!lockMode;
            return;
        }
        if (inside(x,y,storage(w)?500:317,storage(w)?184:247,64,26)) {
            if (w.bag.amount==0) submit(w,-3,false,SharedMining.SORT);
            return;
        }
        if (furnace(w)!=null && inside(x,y,390,240,170,28)) { submit(w,39,false); return; }
        if (storage(w) && inside(x,y,575,184,168,26)) {
            if (canDeposit(w)) {
                depositBefore=reserveCount(w.bag);
                submit(w,-3,false,SharedMining.DEPOSIT);
            }
            return;
        }
        if (lockMode && target>=0 && target<FieldBag.SIZE) {
            submit(w,target,false,SharedMining.LOCK); return;
        }
        if (target>=0) {
            if (!right && w.bag.amount==0 && shift()) { drag=-1; submit(w,target,false,quickAction(w,target)); return; }
            long now=System.nanoTime();
            if (furnace(w)==null && !right && !shift() && target<FieldBag.GRID && (target>=FieldBag.SIZE || !w.bag.locked(target))) {
                if (target==previous && now-liftedAt<=300_000_000L && identity==liftedChest
                        && chestPage==liftedPage && w.bag.pointer()==liftedToken) {
                    drag=-1;
                    submit(w,target,false,SharedMining.COLLECT);
                    return;
                }
                int token=target<FieldBag.SIZE ? w.bag.token(target) : contents[target-FieldBag.SIZE];
                if (w.bag.amount==0 && token!=0) {
                    lifted=target; liftedToken=token; liftedAt=now; liftedChest=identity; liftedPage=chestPage;
                }
            }
            if (target!=RESULT && w.bag.amount>0) {
                drag=-1;
                crossed=false;
                if (!Gdx.input.isButtonPressed(right ? Input.Buttons.RIGHT : Input.Buttons.LEFT)) {
                    submit(w,target,right);
                    return;
                }
                gestureChest=identity; gesturePage=chestPage;
                gesture=new SharedMining.Move(target,observed(w,target),w.bag.pointer(),right,
                    SharedMining.DISTRIBUTE,new java.util.LinkedHashMap<>());
                visit(w,target);
                return;
            }
            drag=!right && w.bag.amount==0 ? target : -1;
            submit(w,target,right);
            return;
        }
        if (storage(w)) {
            if (inside(x,y,390,225,72,36) && chestPage>0) chestPage--;
            if (inside(x,y,535,225,72,36) && chestPage+1<pages) chestPage++;
            refresh(w);
            return;
        }
        x-=188;
        var list=recipes(w);
        for (int i=0;i<16 && i+4*scroll<list.size();i++) {
            if (inside(x,y,439+i%4*STEP,199-i/4*STEP,36,36)) {
                var option=list.get(i+4*scroll);
                if (right && option.output!=0 && w.bag.amount==0) {
                    if (shopping==null || shopping.recipe!=option) shopping=new ShoppingList(option);
                    listOpen=true;
                } else if (inside(x,y,439+i%4*STEP+22,199-i/4*STEP+22,14,14)) pin(option);
                else preview(w,option);
                return;
            }
        }
        if (inside(x,y,439,58,156,22)) {
            scroll+=x<517 ? -1 : 1; recipes(w); return;
        }
        if (inside(x,y,232,51,192,22) && w.bag.staged()) returnInputs(w);
    }

    private void box(SpriteBatch b, float x, float y, float w, float h, int color) {
        b.setColor(tint.set(color)); b.draw(pixel,x,y,w,h);
    }
    private void text(SpriteBatch b, BitmapFont f, String value, float x, float y, int color) {
        f.getColor().set(color); f.draw(b,value,x,y);
    }
    private void star(SpriteBatch b,float x,float y,TripWorld.Recipe r) {
        int color=prefs.favorites.contains(r.id) ? GOLD : MUTED;
        box(b,x,y,14,14,INK);
        for (int j=0;j<5;j++) {
            double angle=Math.PI/2+j*2*Math.PI/5;
            for (int d=0;d<=5;d++) {
                float side=d<3 ? 4 : d<5 ? 2 : 1;
                box(b,x+7+(float)Math.cos(angle)*d-side/2,y+7+(float)Math.sin(angle)*d-side/2,side,side,color);
            }
        }
    }

    private void icon(SpriteBatch b, int slot, float x, float y, float size) {
        b.setColor(Color.WHITE); b.draw(slot<0 ? tools[-slot] : icons[slot],x,y,size,size);
    }

    private void slot(SpriteBatch b,BitmapFont f,float x,float y,int kind,int quantity,boolean active) {
        box(b,x,y,36,36,active ? GOLD : SLOT);
        box(b,x+2,y+2,32,32,INK);
        if (kind==0) return;
        icon(b,kind,x+4,y+5,26);
        if (FieldBag.gear(kind)) {
            box(b,x+3,y+2,30,3,INK);
            box(b,x+3,y+2,30f*FieldBag.remaining(kind,quantity)/FieldBag.limit(kind),3,GOLD);
            int tier=FieldBag.edge(kind,quantity);
            if(tier>0) text(b,f,tier==1?"II":"III",x+3,y+33,CREAM);
        } else if (quantity>0) text(b,f,Integer.toString(quantity),x+(quantity>9 ? 16 : 24),y+15,CREAM);
    }

    private void supplies(SpriteBatch b,BitmapFont f,TripWorld.Recipe recipe,FieldBag bag,
                            float x,float y) {
        var items=recipe.ingredients(bag);
        if (!recipe.purpose.isEmpty()) text(b,f,recipe==TripWorld.Recipe.AXE ? "Select the axe in your hotbar." : recipe.purpose,x+178,y+327,MUTED);
        box(b,x+18,y+282,586,28,INK);
        text(b,f,"Have / need",x+26,y+302,GOLD);
        // A custom 3x3 pattern can require up to nine distinct materials.
        boolean compact=items.size()>3;
        // Reserve space for extra digits before dividing the row into icon slots.
        float remaining=486;
        if (compact) for (var item : items) remaining-=8*item.counts().length();
        float left=118;
        for (var item : items) {
            String name=TripWorld.BLOCK_NAMES[item.kind()];
            String counts=item.counts();
            float step=compact ? remaining/items.size()+8*counts.length() : 162;
            int color=item.enough() ? ENOUGH : SHORT;
            var ingredient=new Target(x+left,y+282,step,28,name+"  "+counts+(item.enough() ? "" : "  Missing "+(item.need()-item.have())));
            targets.add(ingredient); materials.put(ingredient,item.kind()); ingredients.put(ingredient,item.kind());
            icon(b,item.kind(),x+left,y+287,18);
            if (!compact) text(b,f,name,x+left+23,y+302,CREAM);
            text(b,f,counts,x+left+(compact ? 20 : 112),y+302,color);
            left+=step;
        }
    }

    private static String crafted(TripWorld.Recipe r) {
        return r==TripWorld.Recipe.SHARPEN ? "Pick sharpened" : "Made: "+r.title;
    }

    ShoppingList shopping;
    boolean listOpen;
    private static final int[] STEPS={-10,-1,1,10};

    private void shoppingClick(float x,float y) {
        if (inside(x,y,625,301,80,32)) listOpen=false;
        for (int i=0;i<STEPS.length;i++)
            if (inside(x,y,329+i*58,301,50,32)) shopping.adjust(STEPS[i]);
    }

    private void shoppingPanel(SpriteBatch b,BitmapFont f,TripWorld w,float x,float y) {
        box(b,0,0,width,height,0x101916df);
        box(b,x+96,y,618,H,PANEL);
        box(b,x+96,y+H-5,618,5,GOLD);
        text(b,f,shopping.recipe.title+"   x"+shopping.target,x+112,y+323,CREAM);
        for (int i=0;i<STEPS.length;i++) {
            float left=x+329+i*58;
            box(b,left,y+301,50,32,INK);
            text(b,f,(STEPS[i]>0?"+":"")+STEPS[i],left+12,y+323,GOLD);
        }
        box(b,x+625,y+301,80,32,INK);
        text(b,f,"Back",x+646,y+323,GOLD);
        text(b,f,shopping.station()+"     "+shopping.batches()+(shopping.batches()==1?" batch":" batches")+"     Output "+shopping.batches()*shopping.recipe.amount,x+112,y+289,CREAM);
        text(b,f,"Material",x+112,y+263,GOLD);
        String[] labels={"Need","Pack","Staged","Missing"};
        for (int i=0;i<4;i++) text(b,f,labels[i],x+344+i*90,y+263,GOLD);
        float line=y+241;
        for (int k=1;k<shopping.recipe.cost.length;k++) if (shopping.recipe.cost[k]>0) {
            var item=shopping.need(w.bag,k);
            icon(b,k,x+112,line-16,18);
            text(b,f,TripWorld.BLOCK_NAMES[k],x+138,line,CREAM);
            text(b,f,""+item.total(),x+344,line,CREAM);
            text(b,f,""+item.pack(),x+434,line,CREAM);
            text(b,f,""+item.staged(),x+524,line,CREAM);
            text(b,f,""+item.missing(),x+614,line,item.missing()>0?SHORT:ENOUGH);
            line-=21;
        }
        if (shopping.recipe.cost[TripWorld.GLASS]>0 && shopping.need(w.bag,TripWorld.GLASS).missing()>0) {
            var sand=shopping.sand(w.bag);
            text(b,f,"Sand for glass   "+sand.total()+" required     "+sand.missing()+" missing",x+112,y+48,CREAM);
        }
        text(b,f,shopping.route(w),x+112,y+26,GOLD);
    }

    final HomeCompass compass=new HomeCompass();

    private void drawCompass(SpriteBatch b,BitmapFont f,TripWorld w,double yaw) {
        if (w.bag.kind[w.hand]!=TripWorld.COMPASS) return;
        var target=compass.resolve(w);
        float x=Math.max(482,width/2),y=height-40;
        box(b,x-116,y-20,232,42,0x111e22ed);
        if (target==null) { text(b,f,"Pause > Compass   Pick a target",x-104,y+7,GOLD); return; }
        double a=target.angle(w,yaw);
        int distance=target.distance(w);
        for (int i=0;i<24;i++) {
            double t=i*Math.PI/12;
            box(b,x-95+(float)Math.sin(t)*15,y+(float)Math.cos(t)*15,2,2,MUTED);
        }
        for (int i=-9;i<=12;i++)
            box(b,x-96+(float)Math.sin(a)*i,y-1+(float)Math.cos(a)*i,3,3,i<0?MUTED:GOLD);
        text(b,f,target.label(),x-67,y+17,CREAM);
        text(b,f,distance<=1?"Here":ExpeditionGuide.bearing(a+yaw)+"   "+distance+" m",x-67,y,GOLD);
    }

    final TripPlan plan=new TripPlan();
    private boolean journalRecipe;

    void openRecipe(TripWorld w,int kind) {
        resetPattern();
        journalRecipe=true;
        var recipe=output(kind);
        reveal(w,recipe);
        preview(w,recipe);
        toggleInventory();
    }

    boolean details, journalOpen;
    void hudKeys(TripWorld w,boolean mapOpen) {
        if (open || mapOpen) { journalOpen=false; return; }
        if (prefs.keys.tap(Bind.DETAILS)) details=!details;
        if (w.version>=TripWorld.CAMP && prefs.keys.tap(Bind.JOURNAL)) journalOpen=!journalOpen;
    }

    private static final String[] HEART={
        ".###.###.","#+++##++#","#+**++++#","#+*+++++#",".#+++++#.",
        "..#+++#..","...#+#...","....#...."
    };
    private static final String[] FRUIT={
        "....#.##.","...#o#o#.","..##oo#..",".##+##+#.","#+**++++#",
        "#+*+++++#","#+++++++#",".#+++++#.","..#####.."
    };

    private void meter(SpriteBatch b,float left,int value,int total,boolean food) {
        float size=(float)prefs.value(PlayerSettings.Option.ICON_SIZE)/100;
        String[] art=food?FRUIT:HEART;
        for (int n=0;n<total;n++) {
            boolean filled=n<value;
            for (int j=0;j<art.length;j++) for (int i=0;i<art[j].length();i++) {
                char mark=art[j].charAt(i);
                if (mark=='.') continue;
                int rgba=mark=='#'?0x211e28ff:!filled?0x494452ff:mark=='*'?0xffefc7ff:
                    mark=='o'?0x99c964ff:food?(j<6?0xffbc45ff:0xe47b26ff):(j<4?0xff5462ff:0xc52d49ff);
                float x=left+size*(22*n+2*i),y=52+size*2*(art.length-1-j);
                box(b,x,y,2*size,2*size,rgba);
            }
        }
    }

    private void quickJournal(SpriteBatch b,BitmapFont f,TripWorld w) {
        var s=w.stage;
        float x=width-256,y=height-24;
        box(b,x-14,y-331,258,346,0x111e22f2);
        text(b,f,"FIELD JOURNAL        "+prefs.keys.name(Bind.JOURNAL)+"   Close",x,y,GOLD);
        for (int path=0;path<3;path++) {
            y-=27;
            int done=Integer.bitCount(s.journal&StageE.MASK[path]);
            text(b,f,StageE.PATHS[path]+"    "+done+" / "+Integer.bitCount(StageE.MASK[path]),x,y,GOLD);
            for (int i=path*4;i<Math.min(path*4+4,StageE.GOALS.length);i++) {
                y-=19;
                boolean earned=(s.journal&(1<<i))!=0;
                text(b,f,(earned?"[+]  ":plan.goal==i?"[>]  ":"[ ]  ")+StageE.GOALS[i],x,y,earned?ENOUGH:CREAM);
            }
        }
        if(w.version>=TripWorld.CAMP) {
            box(b,x-14,y-135,258,129,0x111e22f2);
            y-=24;
            text(b,f,"River   /   "+s.land.habitat.conditions(w),x,y,GOLD);
            for(int i=0;i<3;i++) {
                y-=18;
                boolean seen=(s.journal&(StageE.OTTER<<i))!=0;
                text(b,f,(seen?"[+]  ":"[ ]  ")+StageE.RIVER_NOTES[i],x,y,seen?ENOUGH:CREAM);
            }
        }
        String footer=w.version>=TripWorld.SETTLEMENT?"Settlement   /   "+w.meadow.workshop.tier():"Pause to track a goal";
        text(b,f,footer,x,y-24,MUTED);
        if (w.meadow.frontier.vaults.size()>=2) {
            box(b,x-14,y-61,258,38,0x111e22f2);
            text(b,f,w.meadow.frontier.directions(),x-6,y-41,GOLD);
        }
    }

    private void condition(SpriteBatch b,BitmapFont f,TripWorld w,float beltX) {
        int tool=ItemArt.tool(w);
        if (tool==0) return;
        int left=w.stage.tool!=0 ? w.stage.uses[w.stage.tool] : w.chiselEquipped ? w.chiselUses : w.pickRemaining();
        int max=w.stage.tool!=0 ? 64 : w.chiselEquipped ? TripWorld.CHISEL_USES : w.pickCapacity();
        float x=beltX-48;
        box(b,x,10,40,36,INK);
        b.setColor(Color.WHITE);
        b.draw(tool<0?tools[-tool]:icons[tool],x+8,20,24,24);
        if (left==0) box(b,x+3,13,34,6,SHORT);
        box(b,x+4,14,32,4,SLOT);
        if (left>0) box(b,x+4,14,Math.max(1,32f*left/max),4,left*5<=max ? GOLD : ENOUGH);
        String warning=w.conditionWarning();
        if (!warning.isEmpty()) {
            box(b,beltX-48,147,444,24,INK);
            text(b,f,warning,beltX-40,165,left==0 ? SHORT : GOLD);
        }
    }

    record Target(float x,float y,float width,float height,String name) {}
    private final java.util.List<Target> targets=new java.util.ArrayList<>();
    int focus=-1;
    String tooltip="";
    private int lastX,lastY;
    private final java.util.Map<Target,Integer> materials=new java.util.HashMap<>();
    private void target(float x,float y,int k) {
        var t=new Target(x,y,36,36,k==0 ? "" : TripWorld.BLOCK_NAMES[k]);
        targets.add(t); materials.put(t,k);
    }

    private void describe(SpriteBatch b,BitmapFont f) {
        int px=Gdx.input.getX(), py=Gdx.input.getY();
        if (px!=lastX || py!=lastY || focus>=targets.size()) focus=-1;
        lastX=px; lastY=py;
        if (!typing && prefs.keys.tap(Bind.FOCUS)) {
            int delta=prefs.keys.pressed(Bind.QUICK) ? -1 : 1;
            focus=Math.floorMod(focus+delta,targets.size());
        }
        float x=px/scale, y=height-py/scale;
        Target t=focus<0 ? null : targets.get(focus);
        if (t==null) for (var item:targets)
            if (inside(x,y,item.x,item.y,item.width,item.height)) { t=item; break; }
        if (t==null) return;
        if (focus>=0) {
            box(b,t.x,t.y-2,t.width,2,GOLD);
            x=t.x+t.width/2; y=t.y+t.height;
        }
        tooltip=t.name;
        if (tooltip.isEmpty()) return;
        float span=new com.badlogic.gdx.graphics.g2d.GlyphLayout(f,tooltip).width+18;
        float l=Math.clamp(x+12,4,width-span-4);
        float bottom=t.y+t.height+5;
        if (bottom+28>height) bottom=t.y-32;
        box(b,l,bottom,span,26,INK);
        box(b,l,bottom,3,26,GOLD);
        text(b,f,tooltip,l+9,bottom+19,CREAM);
    }

    private static final String[] SHIELD={"#######","#.....#","#.....#","#.....#",".#...#.","..#.#..","...#..."};
    private static final String[] BOLT={"...###.","..###..",".###...",".#####.","...##..","..##...",".#....."};
    private static final String[] EMPTY={"..###..",".#.....",".......","#.....#","#.....#",".#...#.","..###.."};
    private static final String[] STRIKE={"...#...","..###..",".#.#.#.","...#...","...#...","...#...","...#..."};

    private void feedback(SpriteBatch b,BitmapFont f,TripWorld w,double yaw,float x) {
        if (prefs.enabled(PlayerSettings.Option.HINTS)) {
            String meal=w.mealHint(prefs.enabled(PlayerSettings.Option.REMINDERS)?prefs.keys.useName()+" mouse":"");
            if (!meal.isEmpty()) {
                float y=w.conditionWarning().isEmpty()?143:175;
                box(b,x,y,300,24,0x111e22ed);
                text(b,f,meal,x+7,y+18,GOLD);
            }
        }
        if (w.hitUntil==0 || System.nanoTime()>=w.hitUntil) return;
        var hit=w.hit;
        String direction=hit.direction(yaw);
        String[] art=hit.blocked()?SHIELD:switch(hit.source()) {
            case "Hunger" -> EMPTY;
            case "Lightning" -> BOLT;
            default -> STRIKE;
        };
        float left=width/2f-118, bottom=height/2f+40;
        box(b,left,bottom,236,32,0x111e22ed);
        for (int j=0;j<7;j++) for (int i=0;i<7;i++) if (art[j].charAt(i)=='#') {
            int dx=i-3,dy=3-j;
            if (art==STRIKE) {
                int old=dx;
                switch(direction) {
                    case "Right" -> { dx=dy; dy=-old; }
                    case "Behind" -> dy=-dy;
                    case "Left" -> { dx=-dy; dy=old; }
                }
            }
            box(b,left+15+3*dx,bottom+15+3*dy,3,3,hit.blocked()?0x99e59aff:0xffbc45ff);
        }
        text(b,f,(hit.blocked()?"Blocked  ":"")+hit.source()+"  "+direction,left+34,bottom+22,CREAM);
    }

    void draw(SpriteBatch b,BitmapFont f,TripWorld w) { draw(b,f,w,0); }
    void draw(SpriteBatch b,BitmapFont f,TripWorld w,double yaw) {
        tooltip=""; targets.clear(); ingredients.clear(); materials.clear();
        if (!open) focus=-1;
        b.setProjectionMatrix(projection); b.begin();
        if (!open) {
            float x=(width-FieldBag.QUICK*STEP)/2;
            for (int i=0;i<FieldBag.QUICK;i++)
                slot(b,f,x+i*STEP,10,w.bag.kind[i],w.bag.quantity[i],i==w.hand);
            if (w.beltTools) slot(b,f,x-44,10,w.offhand>>>8,w.offhand&255,false);
            String held=w.bag.kind[w.hand]==0 ? "Empty hand" : TripWorld.BLOCK_NAMES[w.bag.kind[w.hand]];
            float size=(float)prefs.value(PlayerSettings.Option.ICON_SIZE)/100;
            float labelY=90+(size-1)*20;
            float half=FieldBag.QUICK*STEP/2f;
            float extra=Math.max(0,TripWorld.MAX_HEALTH*22*size+12-half);
            if (prefs.enabled(PlayerSettings.Option.HEALTH_NUMBER))
                text(b,f,w.health+"/"+TripWorld.MAX_HEALTH,x-extra-32,68,CREAM);
            meter(b,x-extra+2,w.health,TripWorld.MAX_HEALTH,false);
            if (w.recovering()) {
                box(b,x+half-5,59,10,4,0x99e59aff);
                box(b,x+half-5+3,56,4,10,0x99e59aff);
            }
            if (w.version>=TripWorld.WATERWAYS) {
                float end=x+FieldBag.QUICK*STEP+extra;
                meter(b,end-TripWorld.FULL*22*size,w.food,TripWorld.FULL,true);
                if (prefs.enabled(PlayerSettings.Option.FOOD_NUMBER))
                    text(b,f,w.food+"/"+TripWorld.FULL,end+4,68,CREAM);
            }
            text(b,f,held,x,labelY,CREAM);
            String hint=plan.hint(w);
            if (!hint.isEmpty() && !journalOpen) {
                float top=height-(details?145:14);
                box(b,12,top-46,346,46,0x111e22ed);
                text(b,f,plan.title(),20,top-6,GOLD);
                text(b,f,hint,20,top-25,CREAM);
            }
            var destination=cabinets.selected();
            if (destination!=null && !journalOpen) {
                float top=height-(details?145:14)-(hint.isEmpty()?0:51);
                box(b,12,top-46,346,46,0x111e22ed);
                f.getColor().set(GOLD);
                String coords=destination.coordinates();
                float coordX=350-new com.badlogic.gdx.graphics.g2d.GlyphLayout(f,coords).width;
                String name=destination.label();
                f.draw(b,name,20,top-6,0,name.length(),coordX-30,com.badlogic.gdx.utils.Align.left,false,"...");
                f.draw(b,coords,coordX,top-6);
                text(b,f,"Last seen   "+destination.item(),20,top-25,CREAM);
            }
            var ridge=w.stage.nearbyRidge(w);
            if (ridge!=null && !journalOpen && !w.stage.land.restored.contains(ridge)) {
                box(b,x,178,417,26,INK);
                text(b,f,prefs.keys.name(Bind.CROUCH)+" + "+prefs.keys.useName()+" with glazed tile   + cobalt bar + glass",x+6,198,GOLD);
            }
            if (journalOpen) quickJournal(b,f,w);
            if (!details && !journalOpen) drawCompass(b,f,w,yaw);
            feedback(b,f,w,yaw,x);
            if (prefs.enabled(PlayerSettings.Option.REMINDERS))
                text(b,f,prefs.keys.name(Bind.PACK)+" Pack"+(w.version>=TripWorld.EXPANSION?"   "+prefs.keys.name(Bind.MAP)+" Map":"")+(w.version>=TripWorld.CAMP?"   "+prefs.keys.name(Bind.JOURNAL)+" Journal":""),x+176,labelY,MUTED);
            condition(b,f,w,x);
            if (w.shield>0 || w.cooldown>0) {
                float left=x+404;
                box(b,left,10,108,40,INK);
                text(b,f,prefs.keys.useName()+"  "+(w.guardTicks>0?"Raised":w.shield==0?"Broken":"Guard "+w.shield),left+5,43,GOLD);
                box(b,left+5,15,98,5,SLOT);
                box(b,left+5,15,98*(72-w.cooldown)/72f,5,w.cooldown>0?GOLD:ENOUGH);
            }
            if (!w.stage.graves.isEmpty()) text(b,f,w.stage.marker(w,prefs.keys.name(Bind.COLLECT)),x,133,SHORT);
            if (w.stage.resting) text(b,f,"Resting "+w.stage.land.ready.size()+"/"+w.stage.land.online+"   Right-click bed to rise",x,labelY+18,GOLD);
            else if (!w.stage.notice.isEmpty() && (!w.stage.notice.startsWith("Journal") || prefs.enabled(PlayerSettings.Option.JOURNAL))) text(b,f,w.stage.notice,x,labelY+18,CREAM);
        } else {
            float x=left(), y=bottom();
            box(b,0,0,width,height,0x101916c9);
            box(b,x,y,W,H,PANEL);
            box(b,x,y+H-5,W,5,bench(w) ? 0xba885aff : GOLD);
            text(b,f,fire(w) ? "Campfire" : bench(w) ? (shared ? "Shared workbench" : "Ridge workbench") : furnace(w)!=null ? "Furnace" : storage(w) ? (w.tile(container)==TripWorld.CABINET ? (naming?query+"|":w.stage.land.labels.getOrDefault(container,"Cabinet")+"  ["+prefs.keys.name(Bind.RENAME)+"]") : "Storage box") : "Field pack",x+18,y+327,CREAM);
            if (w.beltTools && container==null && !browsing(w)) {
                text(b,f,"Offhand",x+205,y+323,GOLD);
                slot(b,f,x+274,y+298,w.offhand>>>8,w.offhand&255,false);
            }
            if (naming) {
                int limit=StageE.CABINET_NAME_LIMIT;
                text(b,f,query.length()+"/"+limit,x+516,y+327,query.length()==limit?GOLD:MUTED);
                text(b,f,"Enter  Save    Esc  Cancel",x+590,y+327,CREAM);
            } else text(b,f,prefs.keys.name(Bind.PACK)+" / Esc   Close",x+672,y+327,MUTED);
            if (!storage(w)) text(b,f,"Carry slots",x+18,y+271,GOLD);
            if (!storage(w)) text(b,f,"Quick belt",x+18,y+80,GOLD);
            if (browsing(w)) text(b,f,journalRecipe?"Journal recipe   /   Esc to close":"Recipe preview   /   Back to return",x+142,y+266,MUTED);
            else {
                float actionsX=x+(storage(w)?390:207), actionsY=y+(storage(w)?184:247);
                box(b,actionsX,actionsY,104,26,lockMode ? GOLD : INK);
                text(b,f,prefs.keys.name(Bind.LOCK)+(lockMode ? " Lock: on" : " Lock slots"),actionsX+5,actionsY+19,lockMode ? INK : GOLD);
                box(b,actionsX+110,actionsY,64,26,INK);
                text(b,f,"Sort",actionsX+126,actionsY+19,w.bag.amount==0 ? GOLD : MUTED);
            }
            String equipment=w.equipmentDetail();
            for (int i=0;i<FieldBag.SIZE;i++) {
                float row=sy(i)-(storage(w) && i>=9 ? 53 : 0);
                if (FieldBag.gear(w.bag.kind[i])) targets.add(new Target(x+sx(i),y+row,36,36,
                    FieldBag.toolLabel(w.bag.kind[i],w.bag.quantity[i])+"  "+
                    FieldBag.remaining(w.bag.kind[i],w.bag.quantity[i])+"/"+FieldBag.limit(w.bag.kind[i])));
                else target(x+sx(i),y+row,w.bag.kind[i]);
                int token=previewToken(i,w.bag.token(i));
                slot(b,f,x+sx(i),y+row,token>>>8,token&255,i==w.hand || token!=w.bag.token(i));
                if (w.bag.locked(i)) {
                    float lx=x+sx(i)+3, ly=y+row+23;
                    box(b,lx,ly,10,7,GOLD);
                    box(b,lx+2,ly+6,6,5,GOLD);
                    box(b,lx+3,ly+7,4,3,INK);
                }
            }
            x+=188;
            if (storage(w)) {
                refresh(w);
                if (furnace(w)!=null) {
                    var kiln=furnace(w);
                    for (int i=0;i<3;i++) {
                        int t=previewToken(36+i,contents[i]);
                        target(x-188+storedX(i),y+273,t>>>8);
                        slot(b,f,x-188+storedX(i),y+273,t>>>8,t&255,i==2);
                    }
                    text(b,f,"Input   Fuel    Out",x-170,y+263,GOLD);
                    text(b,f,w.caves==null?"Ore, clay or sand   /   Fuel with wood or planks":"Fuel with planks, logs or coal (6 batches)",x-170,y+225,CREAM);
                    box(b,x+202,y+275,240,8,INK);
                    box(b,x+202,y+275,kiln.ticks==0?0:240*(600-kiln.ticks)/600f,8,GOLD);
                    text(b,f,kiln.ticks==0?"Ready for a batch":TripWorld.BLOCK_NAMES[kiln.product]+"  "+(kiln.ticks+59)/60+" s",x+202,y+305,CREAM);
                    text(b,f,"Vent remaining heat ("+kiln.heat+")",x+202,y+260,kiln.empty()?GOLD:MUTED);
                } else {
                for (int i=0;i<27;i++) {
                    int token=previewToken(FieldBag.SIZE+i,contents[i]);
                    target(x-188+storedX(i),y+storedY(i),token>>>8);
                    boolean found=token>0 && (token>>>8)==-cabinets.request(container);
                    if (found) box(b,x-190+storedX(i),y+storedY(i)-2,40,40,GOLD);
                    slot(b,f,x-188+storedX(i),y+storedY(i),token>>>8,token&255,token!=contents[i]);
                }
                int wanted=-cabinets.request(container);
                text(b,f,wanted>0?"Find   "+TripWorld.BLOCK_NAMES[wanted]:"Click to lift or place",x+202,y+296,CREAM);
                text(b,f,"Ctrl + Shift-click to store",x+202,y+274,MUTED);
                box(b,x+387,y+184,168,26,INK);
                text(b,f,"Deposit Matching",x+400,y+203,canDeposit(w) ? GOLD : MUTED);
                if (depositBefore>=0 && move==null) {
                    int count=Math.max(0,depositBefore-reserveCount(w.bag));
                    feedback="Deposited "+count+(count==1 ? " item" : " items");
                    depositUntil=System.nanoTime()+2_500_000_000L;
                    depositBefore=-1;
                }
                if (System.nanoTime()<depositUntil) text(b,f,feedback,x+202,y+108,ENOUGH);
                if (pages>1) {
                    text(b,f,"< Prev",x+202,y+248,chestPage>0 ? GOLD : MUTED);
                    text(b,f,(chestPage+1)+" / "+pages,x+279,y+248,CREAM);
                    text(b,f,"Next >",x+347,y+248,chestPage+1<pages ? GOLD : MUTED);
                }
                }
                text(b,f,"Shift-click moves    belt keys swap",x+202,y+163,GOLD);
                text(b,f,prefs.keys.name(Bind.FOCUS)+" focus   "+prefs.keys.name(Bind.MOVE)+" move   "+prefs.keys.name(Bind.SPLIT)+" split   Esc return",x+202,y+140,MUTED);
                text(b,f,prefs.keys.name(Bind.USES)+"  Ingredient uses",x+202,y+78,MUTED);
                text(b,f,"Quick belt",x+202,y+43,GOLD);
            } else {
                boolean guide=browsing(w);
                int edge=(guide ? selected!=null && selected.bench : bench(w)) ? 3 : 2;
                text(b,f,guide ? "Pattern" : fire(w) ? "Ingredients" : bench(w) ? "Bench grid" : "Hand grid",x+234,y+271,GOLD);
                if (selected!=null && selected.output!=0) {
                    box(b,x+336,y+247,80,26,INK);
                    text(b,f,"Uses >",x+349,y+266,GOLD);
                }
                var list=recipes(w);
                box(b,x+439,y+282,162,26,INK);
                text(b,f,query.isEmpty() && !typing ? "Search" : query+(typing ? "|" : ""),x+444,y+302,typing ? GOLD : CREAM);
                text(b,f,"x",x+582,y+302,GOLD);
                text(b,f,category<0 ? "All groups" : GROUPS[category],x+439,y+268,GOLD);
                text(b,f,craftable ? "Ready" : "Show all",x+535,y+268,craftable ? ENOUGH : MUTED);
                if (list.isEmpty()) text(b,f,usesOnly && query.isEmpty() && !favoritesOnly && category<0 && !craftable ? "No further uses" : "No matches",x+439,y+220,MUTED);
                if (related>0) {
                    text(b,f,"< Back   "+TripWorld.BLOCK_NAMES[related],x+439,y+32,GOLD);
                    text(b,f,usesOnly ? "Direct uses" : related==TripWorld.SAND ? "Gather river sand" : "Sources and uses",x+439,y+50,MUTED);
                }
                for (int i=0;i<edge*edge;i++) {
                    int gx=234+i%edge*STEP, gy=205-i/edge*STEP;
                    int token=guide ? 0 : previewToken(FieldBag.GRID+i,w.bag.cells[i]);
                    int k=token!=0 || w.bag.staged() ? token>>>8 : grid[i];
                    if (guide) {
                        int row=i/edge, col=i%edge;
                        k=selected!=null && row<selected.rows.length && col<selected.rows[row].length
                            ? selected.rows[row][col] : 0;
                    }
                    target(x+gx,y+gy,k);
                    slot(b,f,x+gx,y+gy,k,token&255,!guide && token!=w.bag.cells[i]);
                    if (token==0 && k!=0) box(b,x+gx+2,y+gy+2,32,32,0x19232077);
                }
                var r=browsing(w) ? selected : w.bag.staged() || selected==null ? match(w,edge) : selected;
                float rx=x+(edge==3 ? 382 : 348), ry=y+(edge==3 ? 166 : 185);
                for (int i=0;i<16 && i+4*scroll<list.size();i++) {
                    var option=list.get(i+4*scroll);
                    int gx=439+i%4*STEP, gy=199-i/4*STEP;
                    var entry=new Target(x+gx,y+gy,36,36,option.title+"  x"+option.amount);
                    targets.add(entry); materials.put(entry,option.output);
                    slot(b,f,x+gx,y+gy,art(option),option.output==0 ? 0 : option.amount,option==r);
                    star(b,x+gx+22,y+gy+22,option);
                    if (option==TripWorld.Recipe.SHARPEN || option==TripWorld.Recipe.REPAIR)
                        text(b,f,"+",x+gx+23,y+gy+16,GOLD);
                    if (related!=0 && !usesOnly) text(b,f,option.output==related ? "+" : "-",x+gx+3,y+gy+34,GOLD);
                }
                if (related==0) text(b,f,"Right-click to plan",x+439,y+50,GOLD);
                if (list.size()>16) text(b,f,"<  Up         Down  >",x+439,y+75,MUTED);
                boolean manual=w.bag.staged() && !browsing(w);
                String why=r==null ? "" : !available(w,r) ? (r.cooking() ? "Needs campfire" : r.bench ? "Needs bench" : "Use hand grid")
                    : r.blockedReason(w,manual);
                boolean ready=r!=null && !browsing(w) && why.isEmpty();
                if (browsing(w) && r!=null) why=r.smelting() ? "Furnace" : r.cooking() ? "Campfire" : r.bench ? "Workbench" : "Hand grid";
                text(b,f,">",rx-21,ry+24,MUTED);
                boolean shown=ready || browsing(w) && r!=null;
                slot(b,f,rx,ry,shown ? art(r) : 0,shown && r.output!=0 ? r.amount : 0,ready);
                var result=new Target(rx,ry,36,36,shown ? r.title : "");
                targets.add(FieldBag.SIZE+edge*edge,result);
                if (shown) materials.put(result,r.output);
                if (r!=null) supplies(b,f,r,w.bag,x-188,y);
                if (selected!=null && !manual && r!=null && r.output!=0 && !guide) text(b,f,"?",x+202,y+151,GOLD);
                text(b,f,r==null ? "Crafting" : r.title,x+234,y+108,CREAM);
                if (!why.isEmpty()) text(b,f,why,x+234,y+88,MUTED);
                if (selected!=null && !manual) star(b,x+209,y+94,selected);
                box(b,x+234,y+18,141,28,favoritesOnly ? GOLD : INK);
                text(b,f,favoritesOnly ? "Favorites only" : "Show favorites",x+244,y+39,favoritesOnly ? INK : GOLD);
                if (manual) text(b,f,"Return ingredients",x+234,y+69,GOLD);
                else if (ready) text(b,f,"Shift-click to craft all",x+234,y+88,GOLD);
                String hint=guide ? prefs.keys.name(Bind.USES)+"  Follow an ingredient or product"
                    : !feedback.isEmpty() ? feedback : w.bag.amount==0 ? "Shift-click moves   belt keys swap   "+prefs.keys.name(Bind.USES)+" uses"
                    : gesture==null ? "Drag to split   Right-drag for singles" : "Esc cancels distribution";
                text(b,f,hint,x-170,y+102,MUTED);
            }
            if (w.version>=TripWorld.CAMP && !storage(w) && !browsing(w)) {
                box(b,x-73,y+248,85,26,gearPanel?GOLD:INK);
                text(b,f,"Armor",x-55,y+267,gearPanel?INK:GOLD);
                if (gearPanel) {
                    box(b,x+208,y+55,218,232,PANEL);
                    text(b,f,"Guard   "+w.stage.guard+" / 4",x+229,y+276,GOLD);
                    for (int i=0;i<3;i++) {
                        float line=y+213-i*43;
                        int n=w.stage.armor[i];
                        box(b,x+224,line,184,36,INK);
                        int tier=w.stage.tier[i];
                        String name=n<0?StageE.PART[i]+" missing":StageE.METAL[tier]+" "+StageE.PART[i];
                        text(b,f,name,x+232,line+32,n<0?MUTED:CREAM);
                        if(n>=0) text(b,f,n+"/"+StageE.capacity(tier)+"   "+((w.stage.worn&(1<<i))!=0?"On":"Off"),x+232,line+16,GOLD);
                    }
                    text(b,f,"Click to equip or remove",x+222,y+101,MUTED);
                    text(b,f,"Equip tools in hotbar",x+224,y+79,GOLD);
                }
            }
            int tool=ItemArt.tool(w);
            if (tool!=0 && related==0) {
                b.setColor(Color.WHITE);
                targets.add(new Target(x+388,y+22,28,28,equipment));
                b.draw(tool<0?tools[-tool]:icons[tool],x+388,y+22,28,28);
            }
            if (related==0) text(b,f,equipment,x+(tool!=0 ? 420 : 390),y+41,CREAM);
        }
        if (open && listOpen) shoppingPanel(b,f,w,left(),bottom());
        else if (open) describe(b,f);
        if (open && w.bag.amount>0) {
            int left=w.bag.amount;
            if (gesture!=null) for (int t:gesture.targets().values()) left-=gesture.portion(t);
            if (left>0) slot(b,f,Gdx.input.getX()/scale+6,height-Gdx.input.getY()/scale-38,w.bag.held,left,true);
        }
        b.setColor(Color.WHITE); f.setColor(Color.WHITE); b.end();
    }

    void dispose() {
        pixel.dispose();
        for (var tool:tools) if (tool!=null) tool.dispose();
        for (int i=1; i<icons.length; i++) icons[i].dispose();
    }
}
