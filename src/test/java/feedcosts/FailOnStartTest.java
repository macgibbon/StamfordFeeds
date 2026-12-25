
package feedcosts;

import java.io.File;
import java.io.IOException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;

import javafx.stage.Stage;

@ExtendWith(ApplicationExtension.class)
public class FailOnStartTest extends MainApp {

    Model model;
    File testFolder;

    @Start
    public void onStart(Stage primaryStage) throws Exception {
        super.start(primaryStage);
    }

    private void delay(int secs) {
        try {
            Thread.sleep(1000 * secs);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
    }

    @Test
    public void testfailOnstart() {
        delay(4);
    }

    @Override
    protected void loadDefaults(File appDir) throws IOException {
        throw new IOException("FailOnStartTest: loadDefaults() failed");
    }
}