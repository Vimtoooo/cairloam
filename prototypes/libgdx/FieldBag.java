import java.io.*;

/** Fixed, ordered material slots. A zero kind and zero quantity represent an empty slot. */
final class FieldBag {
    static final int QUICK = 9, LEGACY = 18, SIZE = 36, LIMIT = 32;
    final int[] kind = new int[SIZE], quantity = new int[SIZE];

    // A durable token stores one tool. Axe and spade tokens use three 64-use bands.
    // The first band is the original copper tool, so old saves need no conversion.
    static boolean edged(int k) { return k==AXE || k==SPADE; }
    static int edge(int k,int token) { return edged(k) && token>0 ? (token-1)/64 : 0; }
    static int remaining(int k,int token) { return token-64*edge(k,token); }
    static int tokenLimit(int k) { return edged(k)?192:limit(k); }
    static String toolLabel(int k,int token) {
        int tier=edge(k,token);
        if(tier==0) return TripWorld.BLOCK_NAMES[k];
        return (tier==1?"Iron ":"Cobalt ")+(k==AXE?"axe":"spade");
    }
    static final int PICK=73, COPPER=74, CHISEL=75, COBALT=76, AXE=77, SPADE=78, SHIELD=79, BRACED=80, SWIFT=81;
    static boolean gear(int k) { return k>=PICK && k<=SWIFT || k>=TripWorld.IRON_PICK && k<=TripWorld.STAR_PICK; }
    static int limit(int k) {
        return switch(k) {
            case PICK, AXE, SPADE -> 64;
            case COPPER, SWIFT, TripWorld.IRON_PICK -> 128;
            case COBALT, BRACED, TripWorld.RUBY_PICK, TripWorld.STAR_PICK -> 192;
            case CHISEL -> TripWorld.CHISEL_USES;
            case SHIELD -> 8;
            default -> LIMIT;
        };
    }
    long locks;

    boolean locked(int i) { return (locks & (1L<<i))!=0; }
    void readLocks(DataInput in) throws IOException {
        long mask=in.readLong();
        if ((mask>>>SIZE)!=0) throw new IOException("Invalid protected slots");
        locks=mask;
    }

    int held, amount, source=-1;
    static final int GRID=64;
    final int[] cells=new int[9];

    boolean staged() {
        for (int token:cells) if (token!=0) return true;
        return false;
    }

    int[] pattern(int edge) {
        int[] pattern=new int[edge*edge];
        for (int i=0;i<pattern.length;i++) pattern[i]=cells[i]>>>8;
        return pattern;
    }

    void returnCell(int i) {
        int k=cells[i]>>>8, count=cells[i]&255;
        if (count==0) return;
        int left=count-add(k,count);
        cells[i]=left==0 ? 0 : k*256+left;
    }

    void closeGrid() {
        recover();
        for (int i=0;i<cells.length;i++) returnCell(i);
    }

    void writeGrid(DataOutput out) throws IOException {
        for (int token:cells) out.writeShort(token);
    }

    void readGrid(DataInput in) throws IOException {
        for (int i=0;i<cells.length;i++) {
            int k=in.readUnsignedByte(), q=in.readUnsignedByte();
            if (k>=TripWorld.BLOCK_NAMES.length || q>tokenLimit(k) || (k==0)!=(q==0))
                throw new IOException("Invalid crafting stack");
            cells[i]=k*256+q;
        }
    }

    // A slot token contains its kind and count. Zero denotes an empty slot.
    int token(int i) { return kind[i]*256+quantity[i]; }
    int pointer() { return held*256+amount; }

    int exchange(int slot,int token,boolean right) {
        int k=token>>>8, q=token&255;
        if (gear(k) || gear(held)) {
            if (right && amount!=0 && q!=0) return token;
            int previous=pointer();
            held=k; amount=q; source=q==0?-1:slot;
            return previous;
        }
        if (amount==0) {
            if (q==0) return 0;
            source=slot; held=k; amount=right ? (q+1)/2 : q;
            q-=amount;
        } else if (k==0 || k==held) {
            int n=Math.min(right ? 1 : amount,LIMIT-q);
            k=held; q+=n; amount-=n;
            if (amount==0) { held=0; source=-1; }
        } else if (!right) {
            int displaced=pointer();
            held=k; amount=q; source=slot;
            return displaced;
        }
        return q==0 ? 0 : k*256+q;
    }

    void move(int i,boolean right) {
        int result=exchange(i,token(i),right);
        kind[i]=result>>>8; quantity[i]=result&255;
    }

    private static int group(int k) {
        return switch (k) {
            case TripWorld.MASONRY, TripWorld.DOOR, TripWorld.WINDOW, TripWorld.STAIRS,
                 TripWorld.FENCE, TripWorld.SLAB, TripWorld.PLANKS, TripWorld.GLASS -> 1;
            case TripWorld.BOX, TripWorld.BENCH, TripWorld.TRAIL_MARKER, TripWorld.TORCH,
                 TripWorld.LAMP, TripWorld.CAMPFIRE -> 2;
            case TripWorld.BERRIES, TripWorld.MUSHROOM, TripWorld.SEED, TripWorld.GRAIN,
                 TripWorld.STEW, TripWorld.RAW_MEAT, TripWorld.ROAST, TripWorld.POT, TripWorld.SQUASH, TripWorld.SQUASH_SEED, TripWorld.SQUASH_MEAL,
                 TripWorld.MAIZE, TripWorld.CLOVER, TripWorld.COMPOST, TripWorld.EGG, TripWorld.MILK, TripWorld.PIE -> 3;
            default -> 0;
        };
    }

    void collect(int from) {
        if (gear(held) || from<0 || from>=SIZE || locked(from) || source!=from || amount==0) return;
        for (int n=1;n<=LIMIT && amount<LIMIT;n++) {
            for (int i=0;i<SIZE && amount<LIMIT;i++) {
                if (locked(i) || kind[i]!=held || quantity[i]!=n) continue;
                int take=Math.min(n,LIMIT-amount);
                amount+=take;
                quantity[i]-=take;
                if (quantity[i]==0) kind[i]=0;
            }
        }
    }

    void sortReserve() {
        if (amount!=0) return;
        var counts=new java.util.TreeMap<Integer,Integer>(java.util.Comparator
            .comparingInt(FieldBag::group).thenComparing(k->TripWorld.BLOCK_NAMES[k]).thenComparingInt(k->k));
        for (int i=QUICK;i<SIZE;i++)
            if (!locked(i) && kind[i]!=0 && !gear(kind[i])) counts.merge(kind[i],quantity[i],Integer::sum);
        for (int i=QUICK;i<SIZE;i++) {
            if (locked(i) || gear(kind[i])) continue;
            if (counts.isEmpty()) { kind[i]=quantity[i]=0; continue; }
            int k=counts.firstKey(), n=counts.get(k);
            kind[i]=k;
            quantity[i]=Math.min(n,LIMIT);
            if (n<=LIMIT) counts.remove(k);
            else counts.put(k,n-LIMIT);
        }
    }

    void shift(int slot) {
        if (amount!=0 || kind[slot]==0) return;
        move(slot,false);
        int start=slot<QUICK ? QUICK : 0, end=slot<QUICK ? SIZE : QUICK;
        for (int pass=0;pass<2;pass++) for (int i=start;i<end && amount>0;i++)
            if ((!gear(held) || pass==1) && kind[i]==(pass==0 ? held : 0)) move(i,false);
        if (amount>0) move(slot,false);
    }

    void recover() {
        if (amount==0) return;
        if (source>=0 && source<SIZE && (kind[source]==0 || !gear(held) && kind[source]==held)) move(source,false);
        if (amount>0) amount-=add(held,amount);
        if (amount==0) { held=0; source=-1; }
    }

    void writePointer(DataOutput out) throws IOException {
        out.writeShort(pointer()); out.writeInt(source);
    }

    void readPointer(DataInput in) throws IOException {
        held=in.readUnsignedByte(); amount=in.readUnsignedByte(); source=in.readInt();
        if (held>=TripWorld.BLOCK_NAMES.length || amount>tokenLimit(held) || (held==0)!=(amount==0)
                || source < -1 || (amount==0 && source!=-1)) throw new IOException("Invalid held stack");
    }

    int count(int material) {
        int total = 0;
        for (int i=0;i<SIZE;i++) if (kind[i]==material) total += quantity[i];
        return total;
    }

    int first(int material) {
        for (int i=0;i<SIZE;i++) if (kind[i]==material) return i;
        return -1;
    }

    int add(int material, int amount) { return addFrom(material,amount,0); }

    int addFrom(int material,int amount,int start) {
        if (material <= 0 || material >= TripWorld.BLOCK_NAMES.length || amount < 0)
            throw new IllegalArgumentException("Invalid material stack");
        if (gear(material)) {
            if (amount<=0 || amount>tokenLimit(material)) return 0;
            for (int n=0;n<SIZE;n++) {
                int i=(start+n)%SIZE;
                if (kind[i]==0) { kind[i]=material; quantity[i]=amount; return amount; }
            }
            return 0;
        }
        int left = amount;
        for (int pass=0; pass<2; pass++) {
            for (int n=0; n<SIZE && left>0; n++) {
                int i=(start+n)%SIZE;
                if (kind[i] != (pass==0 ? material : 0)) continue;
                int moved = Math.min(left,LIMIT-quantity[i]);
                kind[i]=material; quantity[i]+=moved; left-=moved;
            }
        }
        return amount-left;
    }

    void take(int material, int amount, int preferred) {
        if (amount < 0 || count(material)<amount) throw new IllegalArgumentException("Missing ingredients");
        for (int n=0;n<SIZE && amount>0;n++) {
            int i=(preferred+n)%SIZE;
            if (kind[i]!=material) continue;
            int moved=Math.min(amount,quantity[i]);
            quantity[i]-=moved; amount-=moved;
            if (quantity[i]==0) kind[i]=0;
        }
    }

    void swap(int a, int b) {
        int k=kind[a], q=quantity[a];
        kind[a]=kind[b]; quantity[a]=quantity[b];
        kind[b]=k; quantity[b]=q;
    }

    void copyFrom(FieldBag other) {
        locks=other.locks;
        System.arraycopy(other.cells,0,cells,0,cells.length);
        held=other.held; amount=other.amount; source=other.source;
        System.arraycopy(other.kind,0,kind,0,SIZE);
        System.arraycopy(other.quantity,0,quantity,0,SIZE);
    }

    int[] totals() {
        int[] values=new int[TripWorld.BLOCK_NAMES.length];
        for (int i=0;i<SIZE;i++) values[kind[i]]+=quantity[i];
        return values;
    }

    void write(DataOutput out) throws IOException {
        for (int i=0;i<SIZE;i++) { out.writeByte(kind[i]); out.writeByte(quantity[i]); }
    }

    void read(DataInput in) throws IOException { read(in,SIZE); }

    void read(DataInput in,int slots) throws IOException {
        java.util.Arrays.fill(kind,0);
        java.util.Arrays.fill(quantity,0);
        for (int i=0;i<slots;i++) {
            int k=in.readUnsignedByte(), q=in.readUnsignedByte();
            if (k>=TripWorld.BLOCK_NAMES.length || q>tokenLimit(k) || (k==0)!=(q==0)) throw new IOException("Invalid pack slot");
            kind[i]=k; quantity[i]=q;
        }
    }
}
