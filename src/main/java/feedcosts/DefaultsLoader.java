package feedcosts;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

public class DefaultsLoader {
    
    private void copyIfMissing(Path sourcePath, Path targetPath, Path source) throws IOException {
        Path target = targetPath.resolve(sourcePath.relativize(source));
        if (!(target.toFile().exists())) {
                Files.copy(source, target);
        }
    }

    private void deepCopy(Path sourcePath, Path targetPath) throws IOException {
        List<Path> paths = Files.walk(sourcePath).toList();
        for (Path source : paths) {
            copyIfMissing(sourcePath, targetPath, source);
        }
    }

    private File defaultsdir;
    private File javaDir = new File(System.getProperty("java.home"));
    private List<Path> defaultPaths = List.of(Path.of("./defaults"), new File(javaDir, "defaults").toPath());

    public DefaultsLoader(File defaultsdir) {
        super();
        this.defaultsdir = defaultsdir;
    }

    public void loadDefaults() throws IOException {           
        Optional<Path> srcPath = defaultPaths.stream().findFirst();
        if (srcPath.isPresent())
            deepCopy(srcPath.get(), defaultsdir.toPath());
    }
}
