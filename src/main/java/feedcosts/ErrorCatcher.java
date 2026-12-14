package feedcosts;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.PrintStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;


import javafx.application.Platform;
import javafx.stage.Stage;

public class ErrorCatcher {
    
    private final Logger logger = Logger.getLogger(MainApp.class.getName());
    private FileHandler fh = null;
    private Stage currentStage;   
    
    public ErrorCatcher(File appDir, Stage currentStage) throws IOException {
        super();           
        this.currentStage = currentStage;
        Thread.setDefaultUncaughtExceptionHandler((Thread t, Throwable e) -> showError(t, e)); 
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMdd");
        fh = new FileHandler(appDir.getAbsolutePath() + "/" + formatter.format(LocalDateTime.now()) + ".log", 1000000l, 1, true);
        fh.setFormatter(new SimpleFormatter());
        logger.addHandler(fh);
        logger.setUseParentHandlers(false); // TODO Auto-generated constructor stub
    }    
    
    protected void showError(Thread t, Throwable e) {
        Platform.runLater(() -> {
            showErrorDialog(t, e, currentStage);
        });
    }

    public void showErrorDialog(Thread t, Throwable e, Stage currentStage) {
        try {
            ErrorDisplay erroDisplay = new ErrorDisplay(t, e, currentStage, logger);
            erroDisplay.show();
        } catch (Throwable x) {
            logger.log(Level.SEVERE, "Exception in showErrorDialog", ErrorDisplay.getCause(x));
        }
    }

    public void close() {
        fh.close();        
    }

    public static void printCrashLog(File appDir, Throwable t) {
        File file = new File(appDir, "StartupCrash.log");
        try (PrintStream fos = new PrintStream(file)) {
            t.printStackTrace(fos);
        } catch (FileNotFoundException e) {
            // last resort, print to console
            t.printStackTrace();
        };
        
    }    

}
