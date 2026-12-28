import java.io.*;
import java.net.*;
import java.util.concurrent.*;

/** The owning window retains this listener when its graphical miner leaves. */
final class MenuHost implements AutoCloseable {
    final WorldLibrary.Entry world;
    final SharedMining session;
    private final ServerSocket listener;
    private final FutureTask<Void> finished;

    MenuHost(WorldLibrary.Entry world,int port) throws IOException {
        this.world = world;
        listener = new ServerSocket(port,2,InetAddress.getLoopbackAddress());
        try {
            var save = new SharedSave(world.save(),count -> {});
            try {
                session = new SharedMining(save,world.seed(),true);
                finished = new FutureTask<>(() -> {
                    try (save; listener) { session.host(listener); }
                    return null;
                });
            } catch (IOException | RuntimeException ex) { save.close(); throw ex; }
        } catch (IOException | RuntimeException ex) { listener.close(); throw ex; }
        Thread.startVirtualThread(finished);
    }

    int port() { return listener.getLocalPort(); }

    public void close() throws IOException {
        listener.close();
        try { finished.get(); }
        catch (InterruptedException ex) { Thread.currentThread().interrupt(); throw new IOException(ex); }
        catch (ExecutionException ex) { throw new IOException("Host stopped: " + ex.getCause().getMessage(),ex); }
    }
}
