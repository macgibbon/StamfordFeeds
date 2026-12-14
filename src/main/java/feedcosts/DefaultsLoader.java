package feedcosts;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

public class DefaultsLoader {
    
    private static void copyIfMissing(Path sourcePath, Path targetPath, Path source) {
        Path target = targetPath.resolve(sourcePath.relativize(source));
        if (!(target.toFile().exists())) {
            try {
                Files.copy(source, target);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
    }

    private static void deepCopy(Path sourcePath, Path targetPath) {
        try {
            try (Stream<Path> stream = Files.walk(sourcePath)) {
                stream.forEach(source -> copyIfMissing(sourcePath, targetPath, source));
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private File defaultsdir;

    public DefaultsLoader(File defaultsdir) {
        super();
        this.defaultsdir = defaultsdir;
    }

    public void loadDefaults() throws Exception {
        File javaDir = new File(System.getProperty("java.home"));
        defaultsdir.mkdirs();
        Path defaultPath = new File(javaDir, "defaults").toPath();
        List<Path> defaultPaths = List.of(Path.of("./defaults"), defaultPath);
        defaultPaths.stream().findFirst().ifPresent(path -> deepCopy(path, defaultsdir.toPath()));
    }
}
