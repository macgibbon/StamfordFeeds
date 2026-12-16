package feedcosts;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.logging.Level;
import java.util.logging.Logger;

import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.layout.VBox;

public class ErrorDisplay {

    @SuppressWarnings("unused")
    private Thread t;
    private Throwable e;
    private Logger logger;

    public ErrorDisplay(Thread t, Throwable e,  Logger logger) {

        this.t = t;
        this.e = e;

        this.logger = logger;
    }

    public void show() {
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
