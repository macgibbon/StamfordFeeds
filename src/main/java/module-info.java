module stamford {
	exports app;
	opens app;

	requires transitive java.desktop;
	requires javafx.base;
	requires javafx.controls;
	requires javafx.fxml;
	requires transitive javafx.graphics;
	requires transitive java.logging;
	requires transitive java.prefs;
}
