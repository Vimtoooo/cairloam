import com.badlogic.gdx.utils.JsonReader;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;

/** First shared-world slice: two miners at the amber seam on the meadow boundary. */
final class SharedMining {
    private static final int STATUS = 0, WEST = 1, EAST = 2;
    static final int FRAME = 3, SLOT_FRAME = 4;
    private final TripWorld[] players = new TripWorld[2];
    private final boolean[] present = new boolean[2];
    private final int[] movement = new int[2], lastIntent = new int[2];
    private final double[] heading = new double[2];
    private final long[] lastInput = new long[2];
    private final List<TripWorld.Cell> changes = new ArrayList<>();

    SharedMining() throws IOException {
        try (var source = SharedMining.class.getResourceAsStream("/m1-trip.json")) {
            if (source == null) throw new IOException("Missing world fixture");
            var fixture = new JsonReader().parse(source);
            var edits = new HashMap<TripWorld.Cell,Integer>();
            for (int i = 0; i < players.length; i++) {
                var w = new TripWorld(fixture, 41027, 2, edits);
                w.x = i == 0 ? -1.5 : .5;
                w.z = -.5;
                w.y = w.standingY(TripWorld.floor(w.x), TripWorld.floor(w.z));
                players[i] = w;
            }
        }
    }

    private synchronized void tick() {
        for (int i = 0; i < players.length; i++) {
            int keys = System.nanoTime() - lastInput[i] < 300_000_000L ? movement[i] : 0;
            int forward = (keys & 1) - ((keys >> 1) & 1);
            int right = ((keys >> 2) & 1) - ((keys >> 3) & 1);
            players[i].playerStep(forward, right, heading[i], (keys & 16) != 0,
                (keys & 32) != 0, (keys & 64) != 0);
        }
    }

    private void mine(int player, int intent, TripWorld.Cell cell) {
        if (intent <= lastIntent[player]) return;
        lastIntent[player] = intent;
        if (cell == null) return;
        var w = players[player];
        int before = w.tile(cell);
        w.mine(cell);
        if (w.tile(cell) != before) changes.add(cell);
    }

    private synchronized int[] apply(int player, int action, int intent) throws IOException {
        var w = players[player];
        if (action != STATUS && action != WEST && action != EAST) throw new IOException("Unknown action");
        if (action != STATUS) mine(player, intent, w.resources.get(action - 1));
        return new int[]{w.tile(w.resources.get(0)), w.tile(w.resources.get(1)),
            players[0].bag.count(TripWorld.AMBER), players[1].bag.count(TripWorld.AMBER)};
    }

    private synchronized void frame(DataOutputStream snapshot, int player, int intent,
            int keys, double yaw, double pitch, int since, TripWorld.Cell expected, boolean slots) throws IOException {
        if (!Double.isFinite(yaw) || !Double.isFinite(pitch) || since < 0 || since > changes.size())
            throw new IOException("Invalid frame");
        var w = players[player];
        movement[player] = keys;
        heading[player] = yaw;
        lastInput[player] = System.nanoTime();
        if (intent > lastIntent[player]) {
            var ray = w.trace((float)w.x, (float)w.y + (w.crouched ? .78f : 1.6f), (float)w.z,
                (float)(Math.cos(yaw)*Math.cos(pitch)), (float)Math.sin(pitch),
                (float)(Math.sin(yaw)*Math.cos(pitch)));
            mine(player, intent, ray != null && ray.cell().equals(expected) ? expected : null);
        }
        for (int i = 0; i < players.length; i++) {
            var actor = players[i];
            snapshot.writeBoolean(present[i]);
            snapshot.writeDouble(actor.x); snapshot.writeDouble(actor.y); snapshot.writeDouble(actor.z);
            snapshot.writeBoolean(actor.crouched);
            snapshot.writeInt(actor.bag.count(TripWorld.AMBER));
        }
        snapshot.writeInt(w.health);
        snapshot.writeInt(w.grazerPhase);
        if (slots) w.bag.write(snapshot);
        else for (int count : w.bag.totals()) snapshot.writeInt(count);
        snapshot.writeInt(changes.size() - since);
        for (int i = since; i < changes.size(); i++) {
            var c = changes.get(i);
            snapshot.writeInt(c.x()); snapshot.writeInt(c.y()); snapshot.writeInt(c.z());
        }
    }

    private void serve(Socket socket, int player) {
        try (socket) {
            var in = new DataInputStream(socket.getInputStream());
            socket.setTcpNoDelay(true);
            var out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
            synchronized (this) { present[player] = true; }
            out.writeByte(player + 1);
            out.flush();
            var bytes = new ByteArrayOutputStream();
            var snapshotStream = new DataOutputStream(bytes);
            Boolean graphical = null;
            while (true) {
                int action = in.read();
                if (action < 0) return;
                int intent = in.readInt();
                boolean frameRequest=action==FRAME || action==SLOT_FRAME;
                if (graphical == null) graphical = frameRequest;
                if (graphical != frameRequest) throw new IOException("Client mode changed");
                if (graphical) {
                    bytes.reset();
                    int keys = in.readUnsignedByte();
                    double yaw = in.readDouble(), pitch = in.readDouble();
                    int since = in.readInt();
                    var expected = intent > 0 ? new TripWorld.Cell(in.readInt(), in.readInt(), in.readInt()) : null;
                    frame(snapshotStream, player, intent, keys, yaw, pitch, since, expected, action==SLOT_FRAME);
                    bytes.writeTo(out);
                } else {
                    for (int value : apply(player, action, intent)) out.writeInt(value);
                }
                out.flush();
            }
        } catch (IOException ex) {
            System.err.println("Player " + (player + 1) + " disconnected: " + ex.getMessage());
        } finally {
            synchronized (this) { present[player] = false; movement[player] = 0; }
        }
    }

    private void host(int port) throws IOException {
        var clock = Executors.newSingleThreadScheduledExecutor();
        clock.scheduleAtFixedRate(this::tick, 0, 1_000_000_000L / 60, TimeUnit.NANOSECONDS);
        try (var workers = Executors.newFixedThreadPool(2);
             var listener = new ServerSocket(port, 2, InetAddress.getLoopbackAddress())) {
            System.out.println("Hosting on port " + listener.getLocalPort());
            for (int i = 0; i < 2; i++) {
                int player = i;
                var socket = listener.accept();
                workers.submit(() -> serve(socket, player));
            }
        } finally { clock.shutdownNow(); }
    }

    private static void join(int port) throws IOException {
        try (var socket = new Socket(InetAddress.getLoopbackAddress(), port)) {
            var in = new DataInputStream(socket.getInputStream());
            var out = new DataOutputStream(socket.getOutputStream());
            var keyboard = new BufferedReader(new InputStreamReader(System.in));
            System.out.println("Player " + in.readUnsignedByte() + ". Commands: west, east, look, quit");
            int intent = 0;
            String command = "look";
            while (command != null && !command.equals("quit")) {
                int action = switch (command) {
                    case "look" -> STATUS;
                    case "west" -> WEST;
                    case "east" -> EAST;
                    default -> -1;
                };
                if (action < 0) System.out.println("Use west, east, look or quit.");
                else {
                    out.writeByte(action);
                    out.writeInt(action == STATUS ? 0 : ++intent);
                    System.out.printf("West %s | East %s | Amber P1 %d P2 %d%n",
                        TripWorld.BLOCK_NAMES[in.readInt()], TripWorld.BLOCK_NAMES[in.readInt()],
                        in.readInt(), in.readInt());
                }
                command = keyboard.readLine();
            }
        }
    }

    public static void main(String[] args) {
        if (args.length > 2) throw new IllegalArgumentException("Expected --host [port] or --join [port]");
        int port = args.length == 2 ? Integer.parseInt(args[1]) : 41027;
        try {
            if (args[0].equals("--host")) new SharedMining().host(port);
            else join(port);
        } catch (IOException ex) { throw new UncheckedIOException(ex); }
    }
}
