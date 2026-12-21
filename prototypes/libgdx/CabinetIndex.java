import java.util.*;

/** Snapshots are captured only from a successfully opened cabinet. */
final class CabinetIndex {
    private record Seen(long identity,String label,int[] stock) {}
    record Result(TripWorld.Cell cell,long identity,String label,int kind,int count) {
        String coordinates() { return cell.x()+", "+cell.y()+", "+cell.z(); }
        String location() { return label+"   "+coordinates(); }
        String item() { return kind==0?"Empty":TripWorld.BLOCK_NAMES[kind]+"   x"+count; }
    }
    private final Map<TripWorld.Cell,Seen> visited=new LinkedHashMap<>();
    private Result selected;

    void observe(TripWorld.Cell cell,long identity,String label,int[] stock) {
        if (label==null || label.isBlank()) visited.remove(cell);
        else {
            var old=visited.get(cell);
            if (old==null || old.identity!=identity || !old.label.equals(label) || !Arrays.equals(old.stock,stock))
                visited.put(cell,new Seen(identity,label,stock.clone()));
        }
        if (selected==null || !selected.cell.equals(cell)) return;
        if (selected.identity!=identity || !visited.containsKey(cell) || stock[selected.kind]==0) clear();
        else if (!selected.label.equals(label) || selected.count!=stock[selected.kind])
            selected=new Result(cell,identity,label,selected.kind,stock[selected.kind]);
    }

    List<Result> search(String query) {
        String key=query.strip().toLowerCase(Locale.ROOT);
        var rows=new ArrayList<Result>();
        visited.forEach((cell,seen)->{
            boolean named=seen.label.toLowerCase(Locale.ROOT).contains(key);
            boolean empty=true;
            for (int i=1;i<seen.stock.length;i++) if (seen.stock[i]>0) {
                empty=false;
                if (named || TripWorld.BLOCK_NAMES[i].toLowerCase(Locale.ROOT).contains(key))
                    rows.add(new Result(cell,seen.identity,seen.label,i,seen.stock[i]));
            }
            if (empty && named) rows.add(new Result(cell,seen.identity,seen.label,0,0));
        });
        return rows;
    }

    void select(Result row) { selected=row; }
    void clear() { selected=null; }
    Result selected() { return selected; }
    int request(TripWorld.Cell cell) { return selected!=null && selected.cell.equals(cell)?-selected.kind:0; }
    long identity(TripWorld.Cell cell) { return request(cell)<0 ? selected.identity : 0; }
}
