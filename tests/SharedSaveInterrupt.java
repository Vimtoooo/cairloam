import java.nio.file.Path;

/** Crash after the replacement containing the first award is flushed, before its atomic move. */
public class SharedSaveInterrupt {
    public static void main(String[] args) throws Exception {
        try (var save = new SharedSave(Path.of(args[2]), edits -> {
            if (edits == 1) Runtime.getRuntime().halt(73);
        })) {
            new SharedMining(save).host(Integer.parseInt(args[1]));
        }
    }
}
