import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g3d.*;
import com.badlogic.gdx.graphics.g3d.utils.*;
import com.badlogic.gdx.math.Vector3;
import java.util.*;

final class TripTerrain {
    record Column(int x, int z) {}
    static final int[][] NORMALS = {{0,1,0},{0,-1,0},{1,0,0},{-1,0,0},{0,0,1},{0,0,-1}};
    final TripWorld world;
    private PixelAtlas sheet;
    PixelAtlas atlas() {
        if (sheet==null) sheet=new PixelAtlas();
        return sheet;
    }
    final int radius;
    final int meshEdge;
    final Map<Column, ModelInstance> loaded = new HashMap<>();
    record Build(Column key, long revision, ModelInstance mesh) {}
    final Map<Column, Long> pending = new HashMap<>();
    long revision;
    Column center;
    private final Set<Column> waterUpdates=new LinkedHashSet<>();
    final Deque<Column> incoming = new ArrayDeque<>();

    TripTerrain(TripWorld world, int radius) {
        this(world, radius, world.edge);
    }

    TripTerrain(TripWorld world, int radius, int meshEdge) {
        if (meshEdge <= 0 || world.edge % meshEdge != 0)
            throw new IllegalArgumentException("Mesh edge must divide the world column");
        this.meshEdge = meshEdge;
        this.world = world;
        this.radius = radius;
    }

    Column column(int x, int z) {
        return new Column(Math.floorDiv(x, meshEdge), Math.floorDiv(z, meshEdge));
    }

    private long palette;
    void stream() {
        long phase=world.meadow.ticks/(Seasons.LENGTH/8);
        if(world.version>=TripWorld.WILDS && palette!=phase) {
            palette=phase;
            waterUpdates.addAll(loaded.keySet());
        }
        atlas().animate(world.timeOfDay);
        if(!world.pieces.dirty.isEmpty()) refreshAll(world.pieces.dirty);
        world.pieces.dirty.clear();
        if (!world.runoff.dirty.isEmpty()) {
            var touched=new HashSet<Column>();
            for (var c:world.runoff.dirty)
                for(int dx=-1;dx<=1;dx++) for(int dz=-1;dz<=1;dz++) touched.add(column(c.x()+dx,c.z()+dz));
            world.runoff.dirty.clear();
            touched.forEach(pending::remove);
            touched.retainAll(loaded.keySet());
            waterUpdates.addAll(touched);
        }
        // A flood can cross many sections at once. Coalesce repeated changes and
        // sample the latest simulation state when each visible section is rebuilt.
        for(int i=0;i<2 && !waterUpdates.isEmpty();i++) {
            var it=waterUpdates.iterator();
            var key=it.next();
            it.remove();
            if(loaded.containsKey(key)) publish(prepare(key));
        }
        var current = column(TripWorld.floor(world.x), TripWorld.floor(world.z));
        if (!current.equals(center)) plan(current);
        int budget = world.version == 1 ? incoming.size() : 1;
        for (int i = 0; i < budget && !incoming.isEmpty(); i++) publish(prepare(incoming.removeFirst()));
    }

    private void plan(Column current) {
        center = current;
        incoming.clear();
        int scale = world.edge / meshEdge;
        int minX = (Math.floorDiv(current.x, scale) - radius) * scale;
        int minZ = (Math.floorDiv(current.z, scale) - radius) * scale;
        int span = (2 * radius + 1) * scale;
        loaded.entrySet().removeIf(entry -> {
            var key = entry.getKey();
            if (key.x >= minX && key.x < minX + span && key.z >= minZ && key.z < minZ + span) return false;
            entry.getValue().model.dispose();
            pending.remove(key);
            return true;
        });
        List<Column> missing = new ArrayList<>();
        for (int x = minX; x < minX + span; x++)
            for (int z = minZ; z < minZ + span; z++)
                if (world.inside(new TripWorld.Cell(x * meshEdge, world.minY, z * meshEdge))) {
                    var key = new Column(x,z);
                    if (!loaded.containsKey(key)) missing.add(key);
                }
        missing.sort(Comparator.comparingInt(k -> (k.x-current.x)*(k.x-current.x) + (k.z-current.z)*(k.z-current.z)));
        incoming.addAll(missing);
    }

    boolean visible(Camera camera, Column key) {
        float half = meshEdge * .5f;
        float height = (world.maxY + 1 - world.minY) * .5f;
        return camera.frustum.boundsInFrustum(key.x * meshEdge + half, world.minY + height,
            key.z * meshEdge + half, half, height, half);
    }

    void refresh(TripWorld.Cell cell) {
        refreshAll(Set.of(cell));
    }

    private void refreshAll(Set<TripWorld.Cell> cells) {
        Set<Column> dirty = new HashSet<>();
        for(var cell:cells) if (world.version==1) {
            for (var n : NORMALS) dirty.add(column(cell.x()+n[0], cell.z()+n[2]));
        } else {
            int r=BlockLight.RANGE+(world.caves!=null && cell.y()<0?12:0);
            var low=column(cell.x()-r,cell.z()-r);
            var high=column(cell.x()+r,cell.z()+r);
            for (int x=low.x; x<=high.x; x++) for (int z=low.z; z<=high.z; z++)
                dirty.add(new Column(x,z));
        }
        dirty.forEach(pending::remove);
        dirty.retainAll(loaded.keySet());
        if (dirty.isEmpty()) return;

        // Rebuild overlapping light borders once, including sources outside loaded meshes.
        var light=lighting(dirty);
        for (var key : dirty) publish(prepare(key,light));
    }

    private BlockLight lighting(Set<Column> columns) {
        if (world.version==1) return null;
        var xs=columns.stream().mapToInt(Column::x).summaryStatistics();
        var zs=columns.stream().mapToInt(Column::z).summaryStatistics();
        return new BlockLight(world,xs.getMin()*meshEdge,zs.getMin()*meshEdge,
            (xs.getMax()-xs.getMin()+1)*meshEdge,(zs.getMax()-zs.getMin()+1)*meshEdge);
    }

    Build prepare(Column key) {
        return prepare(key,lighting(Set.of(key)));
    }

    private int tile(BlockLight light,int x,int y,int z) {
        return light==null ? world.tile(new TripWorld.Cell(x,y,z)) : light.tile(x,y,z);
    }

    private Build prepare(Column key, BlockLight light) {
        long requested = ++revision;
        pending.put(key, requested);
        var builder = new ModelBuilder();
        builder.begin();
        int attributes = PixelAtlas.ATTRIBUTES;
        var material = atlas().material;
        var part = builder.part("terrain", GL20.GL_TRIANGLES, attributes, material);
        var glass=new ArrayList<TripWorld.Cell>();
        var water=new ArrayList<TripWorld.Cell>();
        int faces = 0, partNumber = 0;
        for (int x = key.x * meshEdge; x < (key.x+1) * meshEdge; x++)
            for (int z = key.z * meshEdge; z < (key.z+1) * meshEdge; z++)
                for (int y = world.minY; y <= world.maxY; y++) {
                    int kind = tile(light,x,y,z);
                    if (kind == 0) {
                        if(!world.pieces.dynamics.snow.isEmpty()) {
                            int layers=world.pieces.dynamics.snow.getOrDefault(new TripWorld.Cell(x,y,z),0);
                            if(layers>0) {
                                if(faces+6>8192) {
                                    part=builder.part("snow-"+(++partNumber),GL20.GL_TRIANGLES,attributes,material);
                                    faces=0;
                                }
                                float depth=layers/32f;
                                atlas().use(part,PixelAtlas.Tile.WHITE);
                                paint(part,0xe5f3ffff,light.encoded(x,y,z));
                                part.box(x+.5f,y+depth/2,z+.5f,1,depth,1);
                                faces+=6;
                            }
                        }
                        if(world.lava(x,y,z)) {
                            if(faces+6>8192) {
                                part=builder.part("lava-"+(++partNumber),GL20.GL_TRIANGLES,attributes,material);
                                faces=0;
                            }
                            for(var n:NORMALS) if(!world.lava(x+n[0],y+n[1],z+n[2])) {
                                face(part,x,y,z,-1,n,light.encoded(x,y,z));
                                faces++;
                            }
                        } else if (world.water(x,y,z)) {
                            if (world.version>=TripWorld.EXPANSION) {
                                water.add(new TripWorld.Cell(x,y,z));
                                continue;
                            }
                            if (faces+6>8192) {
                                part=builder.part("water-"+(++partNumber),GL20.GL_TRIANGLES,attributes,material);
                                faces=0;
                            }
                            for (var n:NORMALS) {
                                int nx=x+n[0],ny=y+n[1],nz=z+n[2];
                                if (tile(light,nx,ny,nz)!=0 || world.water(nx,ny,nz)) continue;
                                face(part,x,y,z,0,n,light.encoded(nx,ny,nz));
                                faces++;
                            }
                        }
                        continue;
                    }
                    if (world.version>=TripWorld.DISTRICTS && y==world.height(x,z) && ((x*37+z*13+world.seed&7)==0 || world.landscape.flower(x,z))
                            && tile(light,x,y+1,z)==0 && faces<8150) {
                        String district=world.landscape.at(x,z).region();
                        int plant=world.plantAt(new TripWorld.Cell(x,y,z));
                        boolean reed=district.equals("Reedfen") || plant==TripWorld.RUSH;
                        if (plant==TripWorld.BLOSSOM) {
                            atlas().use(part,PixelAtlas.Tile.WHITE);
                            float level=light==null?1:light.encoded(x,y+1,z);
                            paint(part,0x467d38ff,level);
                            part.box(x+.5f,y+1.16f,z+.5f,.055f,.32f,.055f);
                            int petals=switch(PixelAtlas.fleck(x,z)%3) {
                                case 0 -> 0xffacbdff;
                                case 1 -> 0xffda57ff;
                                default -> 0xc5a2ffff;
                            };
                            paint(part,petals,level);
                            part.box(x+.5f,y+1.34f,z+.5f,.29f,.13f,.29f);
                            faces+=12;
                        }
                        if (reed || district.equals("Windscar")) {
                            atlas().use(part,PixelAtlas.Tile.WHITE);
                            float level=light==null?1:light.encoded(x,y+1,z);
                            for (int i=-1;i<=1;i++) {
                                float h=reed?.95f+i*.18f:.34f-i*i*.15f;
                                paint(part,reed?0x9ab852ff:0xca9655ff,level);
                                part.box(x+.5f+i*.21f,y+1+h/2,z+.5f+i*.1f,reed?.075f:.29f,h,reed?.08f:.33f);
                            }
                            faces+=18;
                        }
                    }
                    if (Pieces.shaped(kind) || kind==TripWorld.GLASS) {
                        var c=new TripWorld.Cell(x,y,z);
                        if (world.water(x,y,z)) water.add(c);
                        if (kind==TripWorld.GLASS || kind==TripWorld.WINDOW) glass.add(c);
                        if (kind==TripWorld.GLASS) continue;
                        if (faces+96>8192) {
                            part=builder.part("pieces-"+(++partNumber),GL20.GL_TRIANGLES,attributes,material);
                            faces=0;
                        }
                        atlas().use(part,PixelAtlas.face(kind==TripWorld.WINDOW?TripWorld.PLANKS:kind,0));
                        paint(part,kind==TripWorld.WINDOW?0xc38c58ff:0xffffffff,light.encoded(x,y+1,z));
                        var design=world.pieces.builds.parts.get(c);
                        if(design!=null && design.form()==Joinery.Form.PANE) { glass.add(c); continue; }
                        int index=0;
                        var boxes=world.pieces.boxes(world,c,kind);
                        for (var b:boxes) {
                            if(design!=null) {
                                var form=design.form();
                                int mat=design.material();
                                boolean cloth=form==Joinery.Form.BANNER || form==Joinery.Form.SIGN;
                                boolean glow=design.lit() && (form==Joinery.Form.CHANDELIER?index>=2:index==1);
                                boolean display=design.item()!=0 && index==boxes.size()-1;
                                boolean book=form==Joinery.Form.BOOKCASE && index>=6 && !display;
                                boolean knob=form==Joinery.Form.DOUBLE_DOOR && index>=2 ||
                                    form==Joinery.Form.WARDROBE && index>=5 && !display;
                                var surface=glow?PixelAtlas.Tile.WICK:
                                    book || knob || cloth && index>0?PixelAtlas.Tile.WHITE:
                                    mat==TripWorld.PINE || mat==TripWorld.WILLOW?PixelAtlas.Tile.PLANKS:
                                    PixelAtlas.face(display?design.item():mat,0);
                                atlas().use(part,surface);
                                int tint=glow || cloth && index==1?Joinery.colors[design.dye()]:
                                    cloth && index>1?0x322436ff:display || knob?0xffcf79ff:
                                    book?Joinery.colors[(index*5+2)%Joinery.colors.length]:
                                    form.light()?0x795135ff:
                                    mat==TripWorld.PINE?0x98653fff:mat==TripWorld.WILLOW?0xb8ad70ff:
                                    mat==TripWorld.SAND?0xffdd98ff:mat==TripWorld.CLAY || mat==TripWorld.SLATE ||
                                    mat==TripWorld.ROSE_PANEL || mat==TripWorld.RUSH_PANEL || mat==TripWorld.TILE?
                                    PlayerPack.MATERIAL[mat]:0xffffffff;
                                paint(part,tint,light.encoded(x,y+1,z));
                                index++;
                            }
                            if (kind==TripWorld.WINDOW) {
                                for (float y0:new float[]{.05f,.95f})
                                    part.box(x+.5f,y+y0,z+.5f,b.a()-b.x(),.1f,b.d()-b.z());
                                faces+=12;
                            } else {
                                part.box(x+(b.x()+b.a())/2,y+(b.y()+b.b())/2,z+(b.z()+b.d())/2,
                                    b.a()-b.x(),b.b()-b.y(),b.d()-b.z());
                                faces+=6;
                            }
                        }
                        continue;
                    }
                    if(kind==TripWorld.CRYSTAL && tile(light,x,y+1,z)==0) {
                        if(faces+30>8192) {
                            part=builder.part("spire-"+(++partNumber),GL20.GL_TRIANGLES,attributes,material);
                            faces=0;
                        }
                        atlas().use(part,PixelAtlas.Tile.CRYSTAL);
                        paint(part,0xffffffff,light.encoded(x,y,z));
                        part.box(x+.5f,y+.25f,z+.5f,1,.5f,1);
                        for(int h=0;h<4;h++) {
                            float span=.8f-.2f*h;
                            part.box(x+.5f,y+.5625f+.125f*h,z+.5f,span,.125f,span);
                        }
                        faces+=30;
                        continue;
                    }
                    if(kind==TripWorld.CHALK) {
                        if(faces+66>8192) {
                            part=builder.part("chalk-"+(++partNumber),GL20.GL_TRIANGLES,attributes,material);
                            faces=0;
                        }
                        atlas().use(part,PixelAtlas.Tile.WHITE);
                        paint(part,0xfff1caff,light.encoded(x,y,z));
                        int code=world.pieces.at(new TripWorld.Cell(x,y,z));
                        var axis=Freight.STEP[code%4];
                        for(int j=-3;j<=3;j++) {
                            float a=code<4?j*.105f:.484f;
                            float h=code<4?.016f:.5f+(code<8?1:-1)*j*.105f;
                            for(int side=-1;side<=1;side++) {
                                if(side!=0 && j!=1 && j!=2) continue;
                                float b=side*(3-j)*.105f;
                                part.box(x+.5f+axis[0]*a-axis[1]*b,y+h,z+.5f+axis[1]*a+axis[0]*b,
                                    code>=4 && axis[0]!=0?.025f:.106f,code<4?.025f:.106f,
                                    code>=4 && axis[1]!=0?.025f:.106f);
                            }
                        }
                        faces+=66;
                        continue;
                    }
                    if (kind == TripWorld.TRAIL_MARKER || kind == TripWorld.TORCH) {
                        if (faces + 48 > 8192) {
                            part = builder.part("terrain-" + (++partNumber), GL20.GL_TRIANGLES, attributes, material);
                            faces = 0;
                        }
                        atlas().use(part,PixelAtlas.face(kind,0));
                        float level=light==null ? 1 : light.encoded(x,y,z);
                        if (kind == TripWorld.TORCH) {
                            var cell=new TripWorld.Cell(x,y,z);
                            int mount=world.pieces.at(cell);
                            float tx=x+.5f,tz=z+.5f;
                            if(mount==0) {
                                paint(part,0x985032ff,level);
                                part.box(tx,y+.31f,tz,.14f,.62f,.14f);
                                faces+=6;
                            } else {
                                var wall=TripWorld.torchBase(cell,mount);
                                int dx=wall.x()-x,dz=wall.z()-z;
                                atlas().use(part,PixelAtlas.Tile.BRACKET);
                                paint(part,0x545162ff,level);
                                part.box(tx+.44f*dx,y+.29f,tz+.44f*dz,dx==0?.26f:.12f,.32f,dz==0?.26f:.12f);
                                paint(part,0xb87743ff,level);
                                for(int j=0;j<5;j++) {
                                    float offset=.37f-.065f*j;
                                    part.box(tx+offset*dx,y+.25f+.085f*j,tz+offset*dz,.14f,.13f,.14f);
                                }
                                tx+=.1f*dx; tz+=.1f*dz;
                                faces+=36;
                                atlas().use(part,PixelAtlas.Tile.WICK);
                            }
                            paint(part,0xff892aff,level); part.box(tx,y+.65f,tz,.28f,.2f,.28f);
                            paint(part,0xffed87ff,level); part.box(tx,y+.81f,tz,.16f,.18f,.16f);
                            faces+=12;
                            continue;
                        }
                        // Three offset courses fit inside the occupied cell.
                        paint(part,0x647b7dff,level); part.box(x+.5f,y+.16f,z+.5f,.94f,.32f,.88f);
                        paint(part,0x95a3a1ff,level); part.box(x+.47f,y+.47f,z+.51f,.72f,.30f,.68f);
                        paint(part,PlayerPack.MATERIAL[kind],level); part.box(x+.5f,y+.81f,z+.5f,.48f,.38f,.46f);
                        faces += 18;
                        continue;
                    }
                    for (var n : NORMALS) {
                        if (kind==TripWorld.FOUNDATION && n[1]!=1) continue;
                        int neighbor = tile(light,x+n[0],y+n[1],z+n[2]);
                        if (neighbor == 0 || Pieces.shaped(neighbor) || neighbor==TripWorld.GLASS || (neighbor==TripWorld.LEAVES && kind!=TripWorld.LEAVES) || neighbor == TripWorld.TRAIL_MARKER || neighbor == TripWorld.TORCH || neighbor==TripWorld.CHALK ||
                                neighbor==TripWorld.CRYSTAL && n[1]==0 && tile(light,x+n[0],y+1,z+n[2])==0) {
                            // Dense player-built columns can exceed a mesh's 16-bit vertex range.
                            int quads = 1;
                            if (faces + quads > 8192) {
                                part = builder.part("terrain-" + (++partNumber), GL20.GL_TRIANGLES, attributes, material);
                                faces = 0;
                            }
                            face(part, x, y, z, kind, n, light==null ? 1 : light.encoded(x+n[0],y+n[1],z+n[2]));
                            faces += quads;
                        }
                    }
                }
        if (!glass.isEmpty()) {
            var clear=material.copy();
            clear.set(new com.badlogic.gdx.graphics.g3d.attributes.BlendingAttribute(.32f),
                new com.badlogic.gdx.graphics.g3d.attributes.DepthTestAttribute(GL20.GL_LEQUAL,false));
            part=builder.part("glass",GL20.GL_TRIANGLES,attributes,clear);
            atlas().use(part,PixelAtlas.Tile.WHITE);
            for (var c:glass) {
                paint(part,0x9ddfefff,light.encoded(c.x(),c.y(),c.z()));
                for (var b:world.pieces.boxes(world,c,world.tile(c)))
                    part.box(c.x()+.5f,c.y()+.5f,c.z()+.5f,b.a()-b.x(),.99f,b.d()-b.z());
            }
        }
        if (!water.isEmpty()) {
            var liquid=material.copy();
            liquid.set(new com.badlogic.gdx.graphics.g3d.attributes.BlendingAttribute(.62f),
                new com.badlogic.gdx.graphics.g3d.attributes.DepthTestAttribute(GL20.GL_LEQUAL,false),
                com.badlogic.gdx.graphics.g3d.attributes.IntAttribute.createCullFace(GL20.GL_NONE));
            part=builder.part("stream",GL20.GL_TRIANGLES,attributes,liquid);
            for (var c:water) for (var n:NORMALS) {
                int nx=c.x()+n[0],ny=c.y()+n[1],nz=c.z()+n[2];
                if (tile(light,nx,ny,nz)==0 && !world.water(nx,ny,nz))
                    face(part,c.x(),c.y(),c.z(),0,n,light.encoded(nx,ny,nz));
            }
        }
        var mesh=new ModelInstance(builder.end());
        if (light!=null) mesh.userData=light.interior(key.x*meshEdge,key.z*meshEdge,meshEdge);
        return new Build(key, requested, mesh);
    }

    private final Vector3 modelPosition=new Vector3();

    int modelLight(Renderable model) {
        if (model.userData instanceof BlockLight.Interior) return 0; // Already encoded per face.
        // First-person meshes are camera-local. Sample the miner's eye cell instead.
        if (model.userData==world)
            modelPosition.set((float)world.x,(float)world.y+(world.crouched ? .78f : 1.6f),(float)world.z);
        else if(model.userData instanceof MobRig.LightCell cell)
            modelPosition.set(cell.x(),cell.y(),cell.z());
        else model.worldTransform.getTranslation(modelPosition);
        int x=TripWorld.floor(modelPosition.x), z=TripWorld.floor(modelPosition.z);
        var mesh=loaded.get(column(x,z));
        if (mesh==null || !(mesh.userData instanceof BlockLight.Interior light)) return 0;
        return light.sample(x,TripWorld.floor(modelPosition.y),z);
    }

    boolean publish(Build build) {
        if (!pending.remove(build.key(), build.revision())) {
            build.mesh().model.dispose();
            return false;
        }
        var old = loaded.put(build.key(), build.mesh());
        if (old != null) old.model.dispose();
        return true;
    }

    private static void paint(MeshPartBuilder part,int rgba,float level) {
        var c=new Color(rgba);
        part.setColor(c.r,c.g,c.b,level);
    }

    private void face(MeshPartBuilder part, int x, int y, int z, int kind, int[] n, float level) {
        var normal = new Vector3(n[0], n[1], n[2]);
        // Keep vertical faces upright on both axes.
        var u = n[1]!=0 ? new Vector3(Vector3.X) : new Vector3(n[2],0,-n[0]);
        var v = new Vector3(normal).crs(u);
        var a = new Vector3(x+.5f,y+.5f,z+.5f).mulAdd(normal,.5f).mulAdd(u,-.5f).mulAdd(v,-.5f);
        var b = new Vector3(a).add(u);
        var c = new Vector3(b).add(v);
        var d = new Vector3(a).add(v);
        float light = world.version >= 2 ? daylight(n) : n[1] == 1 ? 1f : n[0] != 0 ? .83f : .72f;
        if(kind<=0 && n[1]>=0) {
            for(var p:new Vector3[]{a,b,c,d}) if(p.y>y)
                p.y=y+(kind<0?lavaCorner(y,(int)p.x,(int)p.z):world.waterCorner(y,(int)p.x,(int)p.z));
        }
        if(kind<0) {
            atlas().use(part,PixelAtlas.Tile.LAVA);
            paint(part,0xffffffff,level);
            part.rect(a,b,c,d,normal);
            return;
        }
        boolean alt=PixelAtlas.fleck(x+z*7,y+z)<96;
        var tile=kind==0?WaterArt.tile(world,new TripWorld.Cell(x,y,z),n[1]):PixelAtlas.face(kind,n[1]);
        boolean snow=kind==TripWorld.SHALE && n[1]==1 && world.version>=TripWorld.WILDERNESS
            && y==world.height(x,z) && world.landscape.at(x,z).region().equals("Snowy Mountains");
        if(snow) tile=PixelAtlas.Tile.WHITE;
        if (tile==PixelAtlas.Tile.STONE && alt) tile=PixelAtlas.Tile.STONE_B;
        if (tile==PixelAtlas.Tile.GRASS && alt) tile=PixelAtlas.Tile.GRASS_B;
        if (kind==TripWorld.SOIL && n[1]==0 && y!=world.height(x,z)) tile=PixelAtlas.Tile.LOAM;
        if((tile==PixelAtlas.Tile.AMBER || tile==PixelAtlas.Tile.FLINT) && y>0)
            atlas().seam(part,tile,PixelAtlas.host(world.landscape==null?null:world.landscape.at(x,z),y,n[1],alt));
        else if(PixelAtlas.ore(tile) && y>0 && y>=world.height(x,z)-2)
            atlas().surfaceOre(part,tile,y==world.height(x,z)?PixelAtlas.face(TripWorld.SOIL,n[1]):PixelAtlas.Tile.LOAM);
        else atlas().use(part,tile);
        int color=switch (kind) {
            case TripWorld.SAND -> 0xffdd98ff;
            case 0 -> alt?0x95e8ffff:0xb7f3ffff;
            case TripWorld.SOIL -> n[1]!=1 ? 0xffffffff : world.landscape==null
                ? 0x75945cff : world.landscape.at(x,z).grass();
            case TripWorld.SHALE -> snow ? (alt?0xd9edffff:0xf4fbffff) : world.version>=TripWorld.REGIONS
                && world.landscape.at(x,z).region().equals("Sunstep Terraces")
                ? switch (Math.floorMod(y,4)) {
                    case 0 -> 0xa25b43ff;
                    case 1 -> 0xc47b52ff;
                    default -> 0xd79c66ff;
                } : 0xa5a1b6ff;
            case TripWorld.ROSE_PANEL,TripWorld.RUSH_PANEL,TripWorld.CLAY,TripWorld.SLATE,TripWorld.TILE -> PlayerPack.MATERIAL[kind];
            case TripWorld.STONE -> alt ? 0x88959aff : 0x828d94ff;
            default -> 0xffffffff;
        };
        var tint = new Color(color);
        if(world.version>=TripWorld.WILDS && (kind==TripWorld.LEAVES || kind==TripWorld.SOIL && n[1]==1)
                && !world.edits.containsKey(new TripWorld.Cell(x,y,z))) {
            tint.lerp(new Color(0xe58338ff),Seasons.strength(world,2)*.8f);
            tint.lerp(new Color(0xe1ecf6ff),Seasons.winter(world)*.82f);
        }
        part.setColor(tint.r*light, tint.g*light, tint.b*light, level);
        part.rect(a,b,c,d,normal);
    }

    private float lavaCorner(int y,int x,int z) {
        int filled=0;
        for(int i=x-1;i<=x;i++) for(int j=z-1;j<=z;j++) {
            if(world.lava(i,y+1,j)) return 1;
            if(world.lava(i,y,j)) filled++;
        }
        return .3f+.15f*filled;
    }

    static float daylight(int[] normal) {
        return .58f + .42f * Math.max(0, normal[0]*.48f + normal[1]*.8f - normal[2]*.36f);
    }

    void dispose() {
        for (var instance : loaded.values()) instance.model.dispose();
        if (sheet!=null) sheet.dispose();
        loaded.clear();
        pending.clear();
        waterUpdates.clear();
    }
}
