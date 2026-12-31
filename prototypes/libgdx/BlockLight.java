/** A mesh samples one cell beyond its faces. Eleven more steps cover every
 * source that can reach that cell, independent of which meshes are loaded. */
final class BlockLight {
    static final int RANGE = 12;
    static final int RADIX = RANGE+1, MAX_CODE = RADIX*RADIX-1;
    private final int startX, startZ, bottom, width, depth, layer;
    private final byte[] sky, torch, kinds;

    BlockLight(TripWorld w, int x0, int z0, int spanX, int spanZ) {
        startX = x0 - RANGE;
        startZ = z0 - RANGE;
        bottom = w.minY - 1;
        width = spanX + 2 * RANGE;
        depth = spanZ + 2 * RANGE;
        layer = width * depth;
        int size = layer * (w.maxY - bottom + 2);
        kinds = new byte[size];
        sky = new byte[size];
        torch = new byte[size];
        int[] queue = new int[size];
        int count = 0;
        for (int x=startX; x<startX+width; x++) for (int z=startZ; z<startZ+depth; z++) {
            boolean exposed = true;
            for (int y=w.maxY+1; y>=bottom; y--) {
                int i = index(x,y,z);
                int kind = w.tile(new TripWorld.Cell(x,y,z));
                kinds[i] = (byte)kind;
                if (kind==TripWorld.STAIRS && w.pieces.builds.lit(new TripWorld.Cell(x,y,z)) || kind==TripWorld.CRYSTAL || kind==TripWorld.FISSURE || kind==0 && w.lava(x,y,z) || kind == TripWorld.TORCH || kind == TripWorld.LANTERN || kind == TripWorld.LAMP || kind == TripWorld.CAMPFIRE) {
                    if (kind!=0 && kind != TripWorld.TORCH) { exposed=false; sky[i]=-1; }
                    else if(exposed) sky[i]=RANGE;
                    torch[i] = RANGE;
                    queue[count++] = i;
                } else if (kind != 0 && kind!=TripWorld.CHALK && kind != TripWorld.TRAIL_MARKER && kind!=TripWorld.GLASS && kind!=TripWorld.WINDOW
                        && !(kind==TripWorld.STAIRS && w.pieces.builds.parts.containsKey(new TripWorld.Cell(x,y,z))
                            && w.pieces.builds.parts.get(new TripWorld.Cell(x,y,z)).form()!=Joinery.Form.BLOCK)
                        && !w.pieces.porous(kind,new TripWorld.Cell(x,y,z))) {
                    exposed = false;
                    sky[i] = torch[i] = -1;
                }
                if (exposed) sky[i] = RANGE;
            }
        }
        spread(torch,queue,count);
        count = 0;
        // Only edges of direct skylight can brighten a shaded cell.
        for (int i=0; i<size; i++) if (sky[i]==RANGE &&
                ((i%width>0 && sky[i-1]==0) || (i%width<width-1 && sky[i+1]==0)
                || (i%layer>=width && sky[i-width]==0) || (i%layer<layer-width && sky[i+width]==0)))
            queue[count++] = i;
        spread(sky,queue,count);
    }

    private int index(int x,int y,int z) {
        return (y-bottom)*layer + (z-startZ)*width + x-startX;
    }

    int tile(int x,int y,int z) {
        return Byte.toUnsignedInt(kinds[index(x,y,z)]);
    }

    private void spread(byte[] levels,int[] queue,int end) {
        // All sources start equal. The first visit is the shortest open path.
        for (int head=0; head<end; head++) {
            int i=queue[head];
            if (levels[i]<=1) continue;
            int x=i%width, z=i%layer/width;
            for (int[] n : TripTerrain.NORMALS) {
                if (x+n[0]<0 || x+n[0]>=width || z+n[2]<0 || z+n[2]>=depth) continue;
                int next=i+n[0]+n[2]*width+n[1]*layer;
                if (next<0 || next>=levels.length || levels[next]!=0) continue;
                levels[next]=(byte)(levels[i]-1);
                queue[end++]=next;
            }
        }
    }

    private byte code(int i) {
        return (byte)((RANGE-Math.max(0,sky[i]))*RADIX + Math.max(0,torch[i]));
    }

    // Opaque terrain can carry both levels in the unused vertex alpha channel.
    float encoded(int x,int y,int z) {
        return 1f - Byte.toUnsignedInt(code(index(x,y,z)))/(float)MAX_CODE;
    }

    // Keep only the interior for moving models. The border and queues are temporary.
    record Interior(int x0,int y0,int z0,int edge,byte[] values) {
        int sample(int x,int y,int z) {
            int i=((y-y0)*edge+z-z0)*edge+x-x0;
            return i<0 || i>=values.length ? 0 : Byte.toUnsignedInt(values[i]);
        }
    }

    Interior interior(int x0,int z0,int edge) {
        int height=sky.length/layer-2;
        byte[] values=new byte[edge*edge*height];
        int cursor=0;
        for (int y=bottom+1;y<=bottom+height;y++) for (int z=z0;z<z0+edge;z++) {
            int row=index(x0,y,z);
            for (int x=0;x<edge;x++) values[cursor++]=code(row+x);
        }
        return new Interior(x0,bottom+1,z0,edge,values);
    }
}
