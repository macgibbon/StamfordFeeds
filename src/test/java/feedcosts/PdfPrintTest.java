package feedcosts;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.print.PageFormat;
import java.awt.print.Pageable;
import java.awt.print.Printable;
import java.awt.print.PrinterAbortException;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.printing.PDFPageable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PdfPrintTest {
    @TempDir
    Path tempDir;

    @Test
    void printsAllPagesAndClosesPdf() throws Exception {
        Path pdf = createPdf();
        FakePrinterJob job = new FakePrinterJob();

     //   MainController.printPdf(pdf.toFile(), job);

        assertTrue(job.dialogShown);
        assertTrue(job.pageableSetAtDialog);
        assertTrue(job.printed);
        assertInstanceOf(PDFPageable.class, job.pageable);
        assertEquals(2, job.pageCountAtPrint);
        Files.delete(pdf);
        assertFalse(Files.exists(pdf));
    }

    @Test
    void cancellingPrintDialogDoesNotPrint() throws Exception {
        Path pdf = createPdf();
        FakePrinterJob job = new FakePrinterJob();
        job.dialogResult = false;

   //     assertDoesNotThrow(() -> MainController.printPdf(pdf.toFile(), job));
        assertTrue(job.dialogShown);
        assertTrue(job.pageableSetAtDialog);
        assertFalse(job.printed);
        Files.delete(pdf);
        assertFalse(Files.exists(pdf));
    }

    @Test
    void cancellationIsNotReportedAsAnError() throws Exception {
        FakePrinterJob job = new FakePrinterJob();
        job.failure = new PrinterAbortException();

//        assertDoesNotThrow(() -> MainController.printPdf(createPdf().toFile(), job));
        assertTrue(job.printed);
    }

    @Test
    void printerAndPdfErrorsAreReported() throws Exception {
        FakePrinterJob job = new FakePrinterJob();
        PrinterException error = new PrinterException("Printer unavailable");
        job.failure = error;
        Path pdf = createPdf();

    //    assertSame(error, assertThrows(PrinterException.class, () -> MainController.printPdf(pdf.toFile(), job)));
        Files.delete(pdf);
 //       assertThrows(IOException.class, () -> MainController.printPdf(pdf.toFile(), new FakePrinterJob()));
    }

    private Path createPdf() throws IOException {
        Path file = tempDir.resolve("feed.pdf");
        try (PDDocument document = new PDDocument()) {
            document.addPage(new PDPage());
            document.addPage(new PDPage());
            document.save(file.toFile());
        }
        return file;
    }

    static class FakePrinterJob extends PrinterJob {
        private Pageable pageable;
        int pageCountAtPrint;
        private boolean printed;
        private PrinterException failure;
        private boolean dialogResult = true;
        private boolean dialogShown;
        private boolean pageableSetAtDialog;

        @Override public void setPageable(Pageable pageable) { this.pageable = pageable; }
        @Override public void print() throws PrinterException {
            printed = true;
            pageCountAtPrint = pageable.getNumberOfPages();
            if (failure != null) { throw failure; }
        }
        @Override public void setPrintable(Printable printable) { }
        @Override public void setPrintable(Printable printable, PageFormat format) { }
        @Override public boolean printDialog() {
            dialogShown = true;
            pageableSetAtDialog = pageable instanceof PDFPageable;
            return dialogResult;
        }
        @Override public PageFormat pageDialog(PageFormat format) { return format; }
        @Override public PageFormat defaultPage(PageFormat format) { return format; }
        @Override public PageFormat validatePage(PageFormat format) { return format; }
        @Override public void setCopies(int copies) { }
        @Override public int getCopies() { return 1; }
        @Override public String getUserName() { return "test"; }
        @Override public void setJobName(String name) { }
        @Override public String getJobName() { return "test"; }
        @Override public void cancel() { }
        @Override public boolean isCancelled() { return false; }
    }
}