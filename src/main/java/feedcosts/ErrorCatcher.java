package feedcosts;

import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

import javafx.application.Platform;

public class ErrorCatcher {

    private final static Logger logger = Logger.getLogger(MainApp.class.getName());
    private FileHandler fh = null;

    private static File logDir = new File(System.getProperty("user.home"), ".feedcosts");

    static {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMdd");
        FileHandler fh;
        try {
            fh = new FileHandler(logDir.getAbsolutePath() + "/" + formatter.format(LocalDateTime.now()) + ".log",
                    1000000l, 1, true);
            fh.setFormatter(new SimpleFormatter());
            logger.addHandler(fh);
            logger.setUseParentHandlers(false); // TODO Auto-generated constructor stub
        } catch (IOException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }

    }

    public ErrorCatcher(File anAppDir) throws IOException {
        super();
        logDir = anAppDir;
    }

    public void showErrorDialog(Thread t, Throwable e) {
        logger.log(Level.SEVERE, "Exception in showErrorDialog", e);
        ErrorDisplay erroDisplay = new ErrorDisplay(t, e, logger);
        Platform.runLater(() -> erroDisplay.show());
    }

    public void close() {
        fh.close();
    }

}
