import com.badlogic.gdx.utils.JsonReader;
import java.io.*;
import java.net.*;
import java.util.concurrent.Executors;

/** First shared-world slice: two miners at the amber seam on the meadow boundary. */
final class SharedMining {
    private static final int STATUS = 0, WEST = 1, EAST = 2;
    private final TripWorld world;
    private final int[][] packs = new int[2][TripWorld.BLOCK_NAMES.length];
    private final int[] lastIntent = new int[2];

    SharedMining() throws IOException {
        try (var source = SharedMining.class.getResourceAsStream("/m1-trip.json")) {
            if (source == null) throw new IOException("Missing world fixture");
            world = new TripWorld(new JsonReader().parse(source), 41027, 2);
        }
    }

    private synchronized int[] apply(int player, int action, int intent) throws IOException {
        if (action != STATUS && action != WEST && action != EAST) throw new IOException("Unknown action");
        if (action != STATUS && intent > lastIntent[player]) {
            lastIntent[player] = intent;
            world.mine(world.resources.get(action - 1), packs[player]);
        }
        return new int[]{world.tile(world.resources.get(0)), world.tile(world.resources.get(1)),
            packs[0][TripWorld.AMBER], packs[1][TripWorld.AMBER]};
    }

    private void serve(Socket socket, int player) {
        try (socket) {
            var in = new DataInputStream(socket.getInputStream());
            var out = new DataOutputStream(socket.getOutputStream());
            out.writeByte(player + 1);
            while (true) {
                int action = in.read();
                if (action < 0) return;
                int[] snapshot = apply(player, action, in.readInt());
                for (int value : snapshot) out.writeInt(value);
            }
        } catch (IOException ex) {
            System.err.println("Player " + (player + 1) + " disconnected: " + ex.getMessage());
        }
    }

    private void host(int port) throws IOException {
        try (var workers = Executors.newFixedThreadPool(2);
             var listener = new ServerSocket(port, 2, InetAddress.getLoopbackAddress())) {
            System.out.println("Hosting on port " + listener.getLocalPort());
            for (int i = 0; i < 2; i++) {
                int player = i;
                var socket = listener.accept();
                workers.submit(() -> serve(socket, player));
            }
        }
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
