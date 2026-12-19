import java.io.*;
import java.nio.file.*;
import java.nio.channels.*;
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

    static WorldRules rules(Path save) throws IOException {
        if (Files.exists(save)) {
            try (var in=new java.io.DataInputStream(Files.newInputStream(save))) {
                int format=in.readInt();
                in.readInt(); in.readInt();
                if (format==19 || format==21 || format==0x434D3510 || format==0x434D3512 || format==22 || format==0x434D3513 || format==23 || format==0x434D3514) return WorldRules.read(in);
            }
        } else if (save.endsWith("world.save")) {
            String encoded=read(save.resolveSibling("world.properties")).getProperty("initialRules","");
            if (!encoded.isEmpty()) return WorldRules.read(new java.io.DataInputStream(
                new java.io.ByteArrayInputStream(java.util.Base64.getDecoder().decode(encoded))));
        }
        return WorldRules.defaults(2,0);
    }

    Entry create(String name,int seed,boolean shared) throws IOException {
        return create(name,seed,shared,WorldRules.defaults(2,0));
    }

    Entry create(String name,int seed,boolean shared,WorldRules rules) throws IOException {
        if (name.isBlank()) throw new IOException("Enter a world name.");
        Path group = root.resolve(shared ? "shared" : "solo");
        Files.createDirectories(group);
        Path folder = Files.createDirectory(group.resolve(UUID.randomUUID().toString()));
        var props = new Properties();
        props.setProperty("name",name.strip());
        props.setProperty("seed",Integer.toString(seed));
        var bytes=new java.io.ByteArrayOutputStream();
        rules.write(new java.io.DataOutputStream(bytes));
        props.setProperty("initialRules",java.util.Base64.getEncoder().encodeToString(bytes.toByteArray()));
        write(folder.resolve("world.properties"),props);
        return new Entry(folder.resolve("world.save"),name.strip(),seed,true,0);
    }

    private Path group(boolean shared) { return root.resolve(shared ? "shared" : "solo"); }

    private Path validate(Entry entry,Path parent) throws IOException {
        var dir=entry.save.getParent();
        if (dir==null || !parent.equals(dir.getParent()) || !entry.save.equals(dir.resolve("world.save"))
                || !dir.getFileName().toString().matches("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}"))
            throw new IOException("Only managed worlds can be edited.");
        for (Path p=dir; p!=null && p.startsWith(root); p=p.getParent())
            if (!Files.isDirectory(p,LinkOption.NOFOLLOW_LINKS) || Files.isSymbolicLink(p)
                    || !p.toRealPath().equals(p.toAbsolutePath().normalize()))
                throw new IOException("Linked folders are unavailable.");
        try (var files=Files.newDirectoryStream(dir)) {
            for (var file:files)
                if (!Files.isRegularFile(file,LinkOption.NOFOLLOW_LINKS) || Files.isSymbolicLink(file))
                    throw new IOException("Unexpected world file or link.");
        }
        var meta=dir.resolve("world.properties");
        var props=read(meta);
        if (!entry.name.equals(props.getProperty("name")) || !Integer.toString(entry.seed).equals(props.getProperty("seed")))
            throw new IOException("World details changed. Reopen the list.");
        return dir;
    }

    private interface LockedAction { void run(Path dir) throws IOException; }
    private static FileChannel acquire(Path file) throws IOException {
        var channel=FileChannel.open(file,StandardOpenOption.CREATE,StandardOpenOption.WRITE,LinkOption.NOFOLLOW_LINKS);
        try {
            if (channel.tryLock()!=null) return channel;
        } catch (OverlappingFileLockException busy) {
            // A second window in this process already owns the lock.
        } catch (IOException ex) { channel.close(); throw ex; }
        channel.close();
        throw new IOException("Close the active world first.");
    }

    // Hold the outside lock only while opening a session or changing a directory.
    // Windows cannot rename a directory with an open lock file inside it.
    static FileChannel openSession(Path save) throws IOException {
        var dir=save.toAbsolutePath().getParent();
        var group=dir.getParent();
        if (save.getFileName().toString().equals("world.save") && group!=null
                && ("solo".equals(String.valueOf(group.getFileName())) || "shared".equals(String.valueOf(group.getFileName())))) {
            try (var gate=acquire(group.getParent().resolve(".management.lock"))) {
                if (!Files.isRegularFile(dir.resolve("world.properties"),LinkOption.NOFOLLOW_LINKS))
                    throw new IOException("World moved. Reopen the list.");
                return acquire(dir.resolve("world.save.lock"));
            }
        }
        Files.createDirectories(dir);
        return acquire(save.resolveSibling(save.getFileName()+".lock"));
    }

    private void locked(Entry entry,Path parent,LockedAction action) throws IOException {
        try (var gate=acquire(root.resolve(".management.lock"))) {
            Path dir=validate(entry,parent);
            try (var check=acquire(dir.resolve("world.save.lock"))) { /* reject active sessions */ }
            action.run(dir);
        }
    }

    void rename(Entry entry,boolean shared,String name) throws IOException {
        if (name.isBlank()) throw new IOException("Enter a world name.");
        locked(entry,group(shared),dir->{
            var meta=dir.resolve("world.properties");
            var props=read(meta);
            props.setProperty("name",name.strip());
            write(meta,props);
        });
    }

    private Path trash(boolean hosted) { return root.resolve(hosted ? "shared-trash" : "solo-trash"); }

    private void checkGroup(Path path) throws IOException {
        if (!Files.isDirectory(path,LinkOption.NOFOLLOW_LINKS) || Files.isSymbolicLink(path)
                || !path.toRealPath().equals(path.toAbsolutePath().normalize()))
            throw new IOException("Unavailable or linked world group.");
    }

    Listing deleted(boolean hosted) throws IOException { return scan(hosted,true); }

    void relocate(Entry entry,boolean hosted,boolean restore) throws IOException {
        relocate(entry,hosted,restore,()->{});
    }

    interface BeforeMove { void run() throws IOException; }

    void relocate(Entry entry,boolean hosted,boolean restore,BeforeMove beforeMove) throws IOException {
        var from=restore ? trash(hosted) : group(hosted);
        var to=restore ? group(hosted) : trash(hosted);
        locked(entry,from,dir->{
            if (Files.notExists(to,LinkOption.NOFOLLOW_LINKS)) Files.createDirectory(to);
            checkGroup(to);
            var target=to.resolve(dir.getFileName());
            if (!Files.notExists(target,LinkOption.NOFOLLOW_LINKS))
                throw new IOException("Destination occupied. Both worlds are unchanged.");
            var shortcut=root.resolve("continue.properties");
            boolean clear=false;
            if (!hosted && !restore && Files.exists(shortcut,LinkOption.NOFOLLOW_LINKS)) {
                if (!Files.isRegularFile(shortcut,LinkOption.NOFOLLOW_LINKS)) throw new IOException("Invalid Continue file.");
                clear=last(List.of(entry))!=null;
                if (clear) write(shortcut,new Properties());
            }
            try {
                // Same-volume directory rename. Do not fall back to a partial copy.
                beforeMove.run();
                Files.move(dir,target,StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException ex) {
                if (clear && Files.isDirectory(dir)) remember(entry);
                throw ex;
            }
        });
    }

    record Listing(List<Entry> entries,int unavailable) {}

    Listing list(boolean shared) throws IOException { return scan(shared,false); }

    private Listing scan(boolean shared,boolean deleted) throws IOException {
        var result = new ArrayList<Entry>();
        int unavailable = 0;
        if (!deleted && !shared && Files.isDirectory(root)) try (var files = Files.newDirectoryStream(root,"*.save")) {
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
        Path group=deleted ? trash(shared) : group(shared);
        if (Files.exists(group,LinkOption.NOFOLLOW_LINKS)) checkGroup(group);
        if (Files.isDirectory(group)) try (var dirs = Files.newDirectoryStream(group)) {
            for (var dir : dirs) {
                if (!Files.isDirectory(dir,LinkOption.NOFOLLOW_LINKS) || Files.isSymbolicLink(dir)
                        || !dir.toRealPath().equals(dir.toAbsolutePath().normalize())) { unavailable++; continue; }
                Path metadata = dir.resolve("world.properties"), save = dir.resolve("world.save");
                if (Files.isSymbolicLink(metadata) || Files.isSymbolicLink(save)) { unavailable++; continue; }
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
