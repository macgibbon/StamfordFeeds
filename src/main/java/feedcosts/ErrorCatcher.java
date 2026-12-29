package feedcosts;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Timer;
import java.util.TimerTask;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.layout.VBox;

public class ErrorCatcher {

    private static final Logger logger = Logger.getLogger(MainApp.class.getName());
    private static final File logDir = new File(System.getProperty("user.home"), ".feedcosts/logs");

    @FunctionalInterface
    interface FileHandlerFactory {
        FileHandler create(String pattern, int limit, int count, boolean append) throws IOException;
    }

    static {
        configureLogger(logger, logDir, LocalDateTime.now(), FileHandler::new);
    }

    static boolean configureLogger(Logger targetLogger, File directory, LocalDateTime now, FileHandlerFactory fileHandlerFactory) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMdd");
        try {
            directory.mkdirs();
            String logPath = directory.getAbsolutePath();
            String logFile = logPath + "/" + formatter.format(now) + ".log";
            FileHandler fileHandler = fileHandlerFactory.create(logFile, 1000000, 1, true);
            fileHandler.setFormatter(new SimpleFormatter());
            targetLogger.addHandler(fileHandler);
            targetLogger.setUseParentHandlers(false);
            return true;
        } catch (IOException e) {
            e.printStackTrace();
            return false;
        }
    }
    
    static public void handle(Thread t, Throwable e) {
		log(e);
		if (Platform.isFxApplicationThread()) {
			show(t, e);
		} else {
			Platform.runLater(() -> show(t, e));
		}
	}

    static public void show(Thread t, Throwable e) {       
        log(e);
        Throwable cause = getCause(e);
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Exception in App");
        alert.setHeaderText(cause.getClass().getSimpleName());
        alert.setContentText(cause.getMessage());

        // Create a TextArea to display the stack trace
        TextArea textArea = new TextArea();
        textArea.setEditable(false);
        textArea.setWrapText(true);

        // Get the stack trace as a string
        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        cause.printStackTrace(pw);
        String stackTrace = sw.toString();

        // Set the stack trace in the TextArea
        textArea.setText(stackTrace);

        VBox content = new VBox(new Label("Stack trace:"), textArea);
        alert.getDialogPane().setExpandableContent(content);
        Timer timer = new Timer(true); // daemon timer so it will not block JVM shutdown
        timer.schedule(new TimerTask() {
            @Override
            public void run() {
                Platform.runLater(alert::close);
            }
        }, 10000L);

        // Blocks until the user closes the alert
        alert.showAndWait();
    }

    public static void log(Throwable t) {
        Throwable cause = getCause(t);
        logger.log(Level.SEVERE, "Exception in App", cause);
    }

    public static Throwable getCause(Throwable x) {
        Throwable t = x;
        while (t.getCause() != null) {
            t = t.getCause();
        }
        return t;
    }

}