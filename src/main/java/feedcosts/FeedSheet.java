package feedcosts;

import java.io.File;
import java.io.FileOutputStream;
import java.util.List;

import com.lowagie.text.Document;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import javafx.fxml.FXML;
import javafx.scene.control.TableView;
import javafx.scene.control.TreeTableView;

public class FeedSheet {
   
    private TreeTableView<MyTreeNode> feedmixtable;

    @FXML
    private TableView<Ingredient> ingredientstable;

    public void write(File outFile, TableView<Ingredient> ingredientstable, TreeTableView<MyTreeNode> feedmixtable) throws Exception {
        // step 1: creation of a document-object
        Document document = new Document(PageSize.LETTER, 18, 18, 18, 18);
        PdfWriter.getInstance(document, new FileOutputStream(outFile));
        document.open();

        List<String> ingredientHeaders = ingredientstable.getColumns().stream().map(c -> c.getText()).toList();
        for (String line : ingredientHeaders) {
            Paragraph paragraph = new Paragraph(line);
            paragraph.setFont(FontFactory.getFont(FontFactory.TIMES_ROMAN, 12, Font.NORMAL));
            paragraph.setAlignment(Paragraph.ALIGN_CENTER);
            document.add(paragraph);
        }
       
        
        int cols = ingredientHeaders.size();
        float[] widths = new float[cols];
        widths[0] = 4.0f;
        for (int i = 1; i < widths.length; i++) {
            widths[i] = 1.0f;
        }
        PdfPTable table = new PdfPTable(widths);
        table.setWidthPercentage(100.0f);
        // table.setBorderWidth(1);
        // table.setBorderColor(new Color(0, 0, 255));
     
        List<Ingredient> ingredients = ingredientstable.getItems();
        int rows = ingredients.size();
        for (int i = 0; i < rows; i++) {
            Ingredient ingredientRow = ingredients.get(i);
            PdfPCell tableCell = new PdfPCell(new Phrase(ingredientRow.name(), FontFactory.getFont(FontFactory.TIMES_ROMAN, 11, Font.BOLD)));
            tableCell.setHorizontalAlignment(PdfPCell.ALIGN_LEFT);
            table.addCell(tableCell);
            
            PdfPCell tableCell1 = new PdfPCell(new Phrase(ingredientRow.description(), FontFactory.getFont(FontFactory.TIMES_ROMAN, 11, Font.NORMAL)));
            tableCell1.setHorizontalAlignment(PdfPCell.ALIGN_RIGHT);
            table.addCell(tableCell1);

            double cost = ingredientRow.pricePerTon();
            String costAsString = String.format("$%.2f", cost);
            PdfPCell tableCell3 = new PdfPCell(new Phrase(costAsString, FontFactory.getFont(FontFactory.TIMES_ROMAN, 11, Font.NORMAL)));
            tableCell3.setHorizontalAlignment(PdfPCell.ALIGN_RIGHT);
            table.addCell(tableCell3);

        }
        // step 3: we open the document
        document.add(table);

        document.add(new Paragraph(" "));
        document.close();
    }

}
