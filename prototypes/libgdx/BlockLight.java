/** A mesh samples one cell beyond its faces. Seven more steps cover every
 * source that can reach that cell, independent of which meshes are loaded. */
final class BlockLight {
    static final int RANGE = 8;
    static final int RADIX = RANGE+1, MAX_CODE = RADIX*RADIX-1;
    private final int startX, startZ, bottom, width, layer;
    private final byte[] sky, torch;

    BlockLight(TripWorld w, int x0, int z0, int edge) {
        startX = x0 - RANGE;
        startZ = z0 - RANGE;
        bottom = w.minY - 1;
        width = edge + 2 * RANGE;
        layer = width * width;
        int size = layer * (w.maxY - bottom + 2);
        sky = new byte[size];
        torch = new byte[size];
        int[] queue = new int[size];
        int count = 0;
        for (int x=startX; x<startX+width; x++) for (int z=startZ; z<startZ+width; z++) {
            boolean exposed = true;
            for (int y=w.maxY+1; y>=bottom; y--) {
                int i = index(x,y,z);
                int kind = w.tile(new TripWorld.Cell(x,y,z));
                if (kind == TripWorld.TORCH) {
                    torch[i] = RANGE;
                    queue[count++] = i;
                } else if (kind != 0 && kind != TripWorld.TRAIL_MARKER) {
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

    private void spread(byte[] levels,int[] queue,int end) {
        // All sources start equal. The first visit is the shortest open path.
        for (int head=0; head<end; head++) {
            int i=queue[head];
            if (levels[i]<=1) continue;
            int x=i%width, z=i%layer/width;
            for (int[] n : TripTerrain.NORMALS) {
                if (x+n[0]<0 || x+n[0]>=width || z+n[2]<0 || z+n[2]>=width) continue;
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
        return 1f - code(index(x,y,z))/(float)MAX_CODE;
    }

    // Keep only the interior for moving models. The border and queues are temporary.
    record Interior(int x0,int y0,int z0,int edge,byte[] values) {
        int sample(int x,int y,int z) {
            int i=((y-y0)*edge+z-z0)*edge+x-x0;
            return i<0 || i>=values.length ? 0 : values[i];
        }
    }

    Interior interior() {
        int edge=width-2*RANGE;
        int height=sky.length/layer-2;
        byte[] values=new byte[edge*edge*height];
        int cursor=0;
        for (int y=1;y<=height;y++) for (int z=RANGE;z<width-RANGE;z++)
            for (int x=RANGE;x<width-RANGE;x++) values[cursor++]=code(y*layer+z*width+x);
        return new Interior(startX+RANGE,bottom+1,startZ+RANGE,edge,values);
    }
}
