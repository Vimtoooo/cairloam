import java.io.*;
import java.nio.file.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Pattern;

/** Menu metadata lives beside, and independently of, the versioned simulation save. */
final class WorldLibrary {
    record Entry(Path save, String name, int seed, boolean ridge, long played) {
        String detail() {
            var stamp = Instant.ofEpochMilli(played).atZone(ZoneId.systemDefault());
            return "Seed " + seed + "   /   " + stamp.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
        }
    }
    private static final Pattern RIDGE = Pattern.compile("ridge-(-?[0-9]+)\\.save");
    private final Path root;

    WorldLibrary(Path root) { this.root = root; }

    static Properties read(Path path) throws IOException {
        var props = new Properties();
        if (Files.exists(path)) try (var reader = Files.newBufferedReader(path)) { props.load(reader); }
        return props;
    }

    static void write(Path path, Properties props) throws IOException {
        Files.createDirectories(path.getParent());
        Path temp = Files.createTempFile(path.getParent(),".menu-",".tmp");
        try {
            try (var writer = Files.newBufferedWriter(temp)) { props.store(writer,null); }
            Files.move(temp,path,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
        } finally { Files.deleteIfExists(temp); }
    }

    Entry create(String name,int seed,boolean shared) throws IOException {
        if (name.isBlank()) throw new IOException("Enter a world name.");
        Path group = root.resolve(shared ? "shared" : "solo");
        Files.createDirectories(group);
        Path folder = Files.createDirectory(group.resolve(UUID.randomUUID().toString()));
        var props = new Properties();
        props.setProperty("name",name.strip());
        props.setProperty("seed",Integer.toString(seed));
        write(folder.resolve("world.properties"),props);
        return new Entry(folder.resolve("world.save"),name.strip(),seed,true,0);
    }

    record Listing(List<Entry> entries,int unavailable) {}

    Listing list(boolean shared) throws IOException {
        var result = new ArrayList<Entry>();
        int unavailable = 0;
        if (!shared && Files.isDirectory(root)) try (var files = Files.newDirectoryStream(root,"*.save")) {
            for (var file : files) {
                String name = file.getFileName().toString();
                var match = RIDGE.matcher(name);
                try {
                    if (name.equals("first-trip.save"))
                        result.add(new Entry(file,"First trip",41027,false,modified(file)));
                    else if (match.matches())
                        result.add(new Entry(file,"Ridge " + match.group(1),Integer.parseInt(match.group(1)),true,modified(file)));
                } catch (NumberFormatException ignored) { /* outside the supported seed range */ }
                catch (IOException ex) { unavailable++; }
            }
        }
        Path group = root.resolve(shared ? "shared" : "solo");
        if (Files.isDirectory(group)) try (var dirs = Files.newDirectoryStream(group)) {
            for (var dir : dirs) {
                Path metadata = dir.resolve("world.properties"), save = dir.resolve("world.save");
                if (Files.notExists(metadata) && Files.notExists(save)) continue;
                try {
                    var props = read(metadata);
                    int seed = Integer.parseInt(props.getProperty("seed"));
                    // New hosted worlds can have metadata before anyone chooses a seat.
                    result.add(new Entry(save,props.getProperty("name",dir.getFileName().toString()),
                        seed,true,modified(Files.notExists(save) ? metadata : save)));
                } catch (IOException | IllegalArgumentException ex) {
                    // Leave damaged metadata and saves untouched. Retry on the next visit.
                    unavailable++;
                }
            }
        }
        result.sort(Comparator.comparingLong(Entry::played).reversed().thenComparing(e -> e.save.toString()));
        return new Listing(List.copyOf(result),unavailable);
    }

    private static long modified(Path file) throws IOException { return Files.getLastModifiedTime(file).toMillis(); }

    Entry last(List<Entry> worlds) throws IOException {
        String key = read(root.resolve("continue.properties")).getProperty("world");
        return worlds.stream().filter(e -> root.relativize(e.save).toString().equals(key)).findFirst().orElse(null);
    }

    void remember(Entry entry) throws IOException {
        var props = new Properties();
        props.setProperty("world",root.relativize(entry.save).toString());
        write(root.resolve("continue.properties"),props);
    }
}
