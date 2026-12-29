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

import javafx.scene.control.TableView;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeTableColumn;
import javafx.scene.control.TreeTableView;

public class FeedSheet {

    private static final Font TITLE_FONT = FontFactory.getFont(FontFactory.TIMES_ROMAN, 12, Font.BOLD);
    private static final Font HEADER_FONT = FontFactory.getFont(FontFactory.TIMES_ROMAN, 11, Font.BOLD);
    private static final Font BODY_FONT = FontFactory.getFont(FontFactory.TIMES_ROMAN, 11, Font.NORMAL);
    private static final Font DETAIL_HEADER_FONT = FontFactory.getFont(FontFactory.TIMES_ROMAN, 9, Font.BOLD);
    private static final String COL_FEED_MIX_NAME = "Feed Mix Name";
    private static final String COL_FEED_MIX_COST = "Feed Mix Cost";
    private static final String COL_INGREDIENT_AMOUNT = "Ingredient Amount";
    private static final String COL_INGREDIENT_COST = "Ingredient Cost";

    public void write(File outFile, TableView<Ingredient> ingredientstable, TreeTableView<MyTreeNode> feedmixtable) throws Exception {
        Document document = new Document(PageSize.LETTER, 18, 18, 18, 18);
        try (FileOutputStream output = new FileOutputStream(outFile)) {
            PdfWriter.getInstance(document, output);
            document.open();
            try {

                Paragraph mixTitle = new Paragraph("Feed Mixes", TITLE_FONT);
                mixTitle.setAlignment(Paragraph.ALIGN_CENTER);
                document.add(mixTitle);

                TreeTableColumn<MyTreeNode, ?> nameColumn = findColumnByText(feedmixtable, COL_FEED_MIX_NAME);
                TreeTableColumn<MyTreeNode, ?> costColumn = findColumnByText(feedmixtable, COL_FEED_MIX_COST);
                PdfPTable mixTable = new PdfPTable(new float[] { 4.0f, 1.5f });
                mixTable.setWidthPercentage(100.0f);
                for (String header : List.of(nameColumn.getText(), costColumn.getText())) {
                    mixTable.addCell(createCell(header, HEADER_FONT, PdfPCell.ALIGN_LEFT));
                }
                TreeItem<MyTreeNode> root = feedmixtable.getRoot();

                    mixTable.setHeaderRows(1);
                    for (TreeItem<MyTreeNode> mix : root.getChildren()) {
                        Object nameValue = nameColumn.getCellData(mix);
                        Object costValue = costColumn.getCellData(mix);
                        mixTable.addCell(createCell(nameValue.toString(), BODY_FONT, PdfPCell.ALIGN_LEFT));
                        mixTable.addCell(createCell(costValue.toString(), BODY_FONT, PdfPCell.ALIGN_RIGHT));
                    }
      
                document.add(mixTable);
                
                Paragraph title = new Paragraph("Ingredients", TITLE_FONT);
                title.setAlignment(Paragraph.ALIGN_CENTER);
                document.add(title);

                PdfPTable table = new PdfPTable(new float[] { 2.0f, 4.0f, 1.5f });
                table.setWidthPercentage(100.0f);
                List<String> headers = ingredientstable.getColumns().stream()
                        .map(column -> column.getText())
                        .filter(text -> !text.isBlank())                        
                        .toList();
                for (String header : headers) {
                    table.addCell(createCell(header, HEADER_FONT, PdfPCell.ALIGN_LEFT));
                }
                for (Ingredient ingredient : ingredientstable.getItems()) {
                    table.addCell(createCell(ingredient.name(), HEADER_FONT, PdfPCell.ALIGN_LEFT));
                    table.addCell(createCell(ingredient.description(), BODY_FONT, PdfPCell.ALIGN_LEFT));
                    table.addCell(createCell(String.format("$%.2f", ingredient.pricePerTon()), BODY_FONT, PdfPCell.ALIGN_RIGHT));
                }
                document.add(table);

                document.newPage();

                document.newPage();
                Paragraph detailTitle = new Paragraph("Feed Mix Details", TITLE_FONT);
                detailTitle.setAlignment(Paragraph.ALIGN_CENTER);
                document.add(detailTitle);

                List<TreeTableColumn<MyTreeNode, ?>> columns = feedmixtable.getColumns().stream()
                        .toList();
                float[] detailWidths = new float[columns.size()];
                for (int i = 0; i < columns.size(); i++) {
                    detailWidths[i] = switch (columns.get(i).getText()) {
                        case "Feed Mix Name", "Ingredient Name", "Ingredient Description" -> 2.5f;
                        default -> 1.2f;
                    };
                }
              
                    for (TreeItem<MyTreeNode> mix : root.getChildren()) {
                        PdfPTable detailTable = new PdfPTable(detailWidths);
                        detailTable.setWidthPercentage(100.0f);
                        detailTable.setSpacingBefore(20.0f);
                        detailTable.setKeepTogether(true);
                        for (TreeTableColumn<MyTreeNode, ?> column : columns) {
                            detailTable.addCell(createCell(column.getText(), DETAIL_HEADER_FONT, PdfPCell.ALIGN_LEFT));
                        }
                        detailTable.setHeaderRows(1);
                        addDetailRow(detailTable, columns, mix, true);
                        for (TreeItem<MyTreeNode> component : mix.getChildren()) {
                            addDetailRow(detailTable, columns, component, false);
                        }
                        document.add(detailTable);
                    }
           
            } finally {
                document.close();
            }
        }
    }

    private static void addDetailRow(PdfPTable table, List<TreeTableColumn<MyTreeNode, ?>> columns,
            TreeItem<MyTreeNode> item, boolean parent) {
        for (TreeTableColumn<MyTreeNode, ?> column : columns) {
            Object value = column.getCellData(item);
            Font rowFont = FontFactory.getFont(FontFactory.TIMES_ROMAN, 9, parent ? Font.BOLD : Font.NORMAL);
            int alignment = List.of(COL_FEED_MIX_COST, COL_INGREDIENT_AMOUNT, COL_INGREDIENT_COST).contains(column.getText())
                    ? PdfPCell.ALIGN_RIGHT
                    : PdfPCell.ALIGN_LEFT;
            table.addCell(createCell(value.toString(), rowFont, alignment));
        }
    }

    private static TreeTableColumn<MyTreeNode, ?> findColumnByText(TreeTableView<MyTreeNode> feedmixtable, String text) {
        return feedmixtable.getColumns().stream()
                .filter(column -> text.equals(column.getText()))
                .findFirst()
                .orElseThrow();
    }

    private static PdfPCell createCell(String text, Font font, int horizontalAlignment) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setHorizontalAlignment(horizontalAlignment);
        return cell;
    }

}
