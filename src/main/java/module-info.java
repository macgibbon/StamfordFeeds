module stamford {
	exports feedcosts;
	opens feedcosts to javafx.fxml, com.google.gson;
	requires com.google.gson;
	requires transitive java.desktop;
	requires javafx.base;
	requires javafx.controls;
	requires javafx.fxml;
	requires transitive javafx.graphics;
	requires transitive java.logging;
	requires transitive java.prefs;
	requires com.github.librepdf.openpdf;
	requires transitive org.apache.pdfbox;
	requires transitive org.apache.pdfbox.io;

	requires jdk.unsupported;

}
