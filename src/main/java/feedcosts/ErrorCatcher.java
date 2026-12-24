package feedcosts;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.layout.VBox;

public class ErrorCatcher {

    private final static Logger logger = Logger.getLogger(MainApp.class.getName());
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
       
    static public void show(Thread t, Throwable e) {
        Throwable cause = getCause(e);
        logger.log(Level.SEVERE, "Exception in App", cause);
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


        // Blocks until the user closes the alert
        alert.showAndWait();
    }

    public static Throwable getCause(Throwable x) {
        Throwable t = x;
        while (t.getCause() != null) {
            t = t.getCause();
        }
        return t;
    }

 

}
