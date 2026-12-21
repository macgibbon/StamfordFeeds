package feedcosts;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

class ModelLoadErrorTest {

   @Test
   void testModelLoadErro() throws IOException {
       System.setProperty("user.home", "C:/Test/Stamford/Feedcosts/");
       try {
           Model model = Model.loadFromDisk();
       } catch (RuntimeException e) {
           assertTrue(e.getMessage().contains("Error reading model from file"));
       }
   }
   
   @Test
   void testModelBadSrc() throws IOException {  
       File testDir = new File("C:/Test/Stamford/srcdir");
       testDir.mkdirs();
       DefaultsLoader defaultsLoader = new DefaultsLoader(testDir);
       List<Path> badPaths = new ArrayList<>();
       Util.reflectiveSet(badPaths, defaultsLoader, "defaultPaths");
       defaultsLoader.loadDefaults();
   }
}
