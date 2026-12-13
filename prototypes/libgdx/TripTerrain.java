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

    void stream() {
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
        Set<Column> dirty = new HashSet<>();
        if (world.version==1) {
            for (var n : NORMALS) dirty.add(column(cell.x()+n[0], cell.z()+n[2]));
        } else {
            int r=BlockLight.RANGE;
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
        int faces = 0, partNumber = 0;
        for (int x = key.x * meshEdge; x < (key.x+1) * meshEdge; x++)
            for (int z = key.z * meshEdge; z < (key.z+1) * meshEdge; z++)
                for (int y = world.minY; y <= world.maxY; y++) {
                    int kind = tile(light,x,y,z);
                    if (kind == 0) continue;
                    if (kind == TripWorld.TRAIL_MARKER || kind == TripWorld.TORCH) {
                        if (faces + 18 > 8192) {
                            part = builder.part("terrain-" + (++partNumber), GL20.GL_TRIANGLES, attributes, material);
                            faces = 0;
                        }
                        atlas().use(part,PixelAtlas.Tile.WHITE);
                        float level=light==null ? 1 : light.encoded(x,y,z);
                        if (kind == TripWorld.TORCH) {
                            paint(part,0x985032ff,level); part.box(x+.5f,y+.31f,z+.5f,.14f,.62f,.14f);
                            paint(part,0xff892aff,level); part.box(x+.5f,y+.65f,z+.5f,.28f,.2f,.28f);
                            paint(part,0xffed87ff,level); part.box(x+.5f,y+.81f,z+.5f,.16f,.18f,.16f);
                            faces += 18;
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
                        if (neighbor == 0 || neighbor == TripWorld.TRAIL_MARKER || neighbor == TripWorld.TORCH) {
                            // Dense player-built columns can exceed a mesh's 16-bit vertex range.
                            int quads = kind == TripWorld.FOUNDATION ? 16
                                : kind == TripWorld.BENCH && n[1] == 1 ? 5 : 1;
                            if (faces + quads > 8192) {
                                part = builder.part("terrain-" + (++partNumber), GL20.GL_TRIANGLES, attributes, material);
                                faces = 0;
                            }
                            face(part, x, y, z, kind, n, light==null ? 1 : light.encoded(x+n[0],y+n[1],z+n[2]));
                            faces += quads;
                        }
                    }
                }
        var mesh=new ModelInstance(builder.end());
        if (light!=null) mesh.userData=light.interior(key.x*meshEdge,key.z*meshEdge,meshEdge);
        return new Build(key, requested, mesh);
    }

    private final Vector3 modelPosition=new Vector3();

    int modelLight(Renderable model) {
        if (model.userData instanceof BlockLight.Interior) return 0; // Already encoded per face.
        model.worldTransform.getTranslation(modelPosition);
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
        atlas().use(part,PixelAtlas.Tile.WHITE);
        var normal = new Vector3(n[0], n[1], n[2]);
        // Keep vertical faces upright on both axes.
        var u = n[1]!=0 ? new Vector3(Vector3.X) : new Vector3(n[2],0,-n[0]);
        var v = new Vector3(normal).crs(u);
        var a = new Vector3(x+.5f,y+.5f,z+.5f).mulAdd(normal,.5f).mulAdd(u,-.5f).mulAdd(v,-.5f);
        if (kind == TripWorld.FOUNDATION) {
            // Dark interlocking mineral flecks on the only reachable face.
            int hash = x*73856093 ^ z*19349663 ^ world.seed;
            for (int i=0;i<16;i++) {
                int fleck = (hash >>> (2*i)) & 3;
                paint(part,switch (fleck) {
                    case 0 -> 0x171b29ff;
                    case 1 -> 0x282b3fff;
                    case 2 -> 0x404459ff;
                    default -> 0x535569ff;
                },level);
                var start = new Vector3(a).mulAdd(u,(i%4)*.25f).mulAdd(v,(i/4)*.25f);
                var end = new Vector3(start).mulAdd(u,.25f);
                part.rect(start,end,new Vector3(end).mulAdd(v,.25f),new Vector3(start).mulAdd(v,.25f),normal);
            }
            return;
        }
        if (kind == TripWorld.BENCH && n[1]==1) {
            // Two slate work surfaces set in a clay rim with an amber guide between them.
            float[] edges={0,.09f,.39f,.43f,.91f,1};
            int[] colors={0xac805eff,0x526c69ff,0xe4bb76ff,0x75908aff,0xac805eff};
            for (int i=0;i<colors.length;i++) {
                var near=new Vector3(a).mulAdd(u,edges[i]);
                var far=new Vector3(a).mulAdd(u,edges[i+1]);
                paint(part,colors[i],level);
                part.rect(near,far,new Vector3(far).add(v),new Vector3(near).add(v),normal);
            }
            return;
        }
        var b = new Vector3(a).add(u);
        var c = new Vector3(b).add(v);
        var d = new Vector3(a).add(v);
        float light = world.version >= 2 ? daylight(n) : n[1] == 1 ? 1f : n[0] != 0 ? .83f : .72f;
        var color = switch (kind) {
            case 2 -> 0xdc9644ff;
            case 3 -> 0x679eabff;
            case TripWorld.SHALE -> world.version>=TripWorld.REGIONS
                && world.landscape.at(x,z).region().equals("Sunstep Terraces")
                ? switch (Math.floorMod(y,4)) {
                    case 0 -> 0xa25b43ff;
                    case 1 -> 0xc47b52ff;
                    default -> 0xd79c66ff;
                } : 0xa5a1b6ff;
            case TripWorld.STONE -> switch (Math.floorMod(x*13+y*7+z*17,3)) {
                case 0 -> 0x717e83ff;
                case 1 -> PlayerPack.MATERIAL[kind];
                default -> 0x808b8fff;
            };
            case TripWorld.FLINT -> 0xf4dfb0ff;
            case TripWorld.RIDGEGLASS -> 0x39c8e6ff;
            case TripWorld.BOX -> PlayerPack.MATERIAL[TripWorld.BOX];
            case TripWorld.WOOD -> n[1]==0 ? 0x87502eff : 0xd8a76aff;
            case TripWorld.LEAVES -> Math.floorMod(x*5+y*7+z,3)==0 ? 0x669746ff : 0x42753eff;
            case TripWorld.PLANKS, TripWorld.LAMP, TripWorld.COPPER, TripWorld.COBALT, TripWorld.BENCH, TripWorld.VEINSTONE -> PlayerPack.MATERIAL[kind];
            default -> n[1] != 1 ? 0x926f53ff : world.landscape == null
                ? 0x75945cff : world.landscape.at(x,z).grass();
        };
        boolean alt=PixelAtlas.fleck(x+z*7,y+z)<96;
        PixelAtlas.Tile tile=switch(kind) {
            case TripWorld.SOIL -> n[1]>0 ? (alt ? PixelAtlas.Tile.GRASS_B : PixelAtlas.Tile.GRASS)
                : n[1]==0 && y==world.height(x,z) ? PixelAtlas.Tile.BANK : PixelAtlas.Tile.LOAM;
            case TripWorld.STONE -> alt ? PixelAtlas.Tile.STONE_B : PixelAtlas.Tile.STONE;
            case TripWorld.SHALE -> PixelAtlas.Tile.SHALE;
            default -> PixelAtlas.Tile.WHITE;
        };
        atlas().use(part,tile);
        if (kind==TripWorld.SOIL && n[1]<=0) color=0xffffffff;
        var tint = new Color(color);
        part.setColor(tint.r*light, tint.g*light, tint.b*light, level);
        part.rect(a,b,c,d,normal);
    }

    static float daylight(int[] normal) {
        return .58f + .42f * Math.max(0, normal[0]*.48f + normal[1]*.8f - normal[2]*.36f);
    }

    void dispose() {
        for (var instance : loaded.values()) instance.model.dispose();
        if (sheet!=null) sheet.dispose();
        loaded.clear();
        pending.clear();
    }
}
