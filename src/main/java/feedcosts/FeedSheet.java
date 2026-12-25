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

    public void write(File outFile, TableView<Ingredient> ingredientstable, TreeTableView<MyTreeNode> feedmixtable) throws Exception {
        Document document = new Document(PageSize.LETTER, 18, 18, 18, 18);
        try (FileOutputStream output = new FileOutputStream(outFile)) {
            PdfWriter.getInstance(document, output);
            document.open();
            try {
                Paragraph title = new Paragraph("Ingredients", FontFactory.getFont(FontFactory.TIMES_ROMAN, 12, Font.BOLD));
                title.setAlignment(Paragraph.ALIGN_CENTER);
                document.add(title);

                PdfPTable table = new PdfPTable(new float[] { 2.0f, 4.0f, 1.5f });
                table.setWidthPercentage(100.0f);
                List<String> headers = ingredientstable.getColumns().stream()
                        .map(column -> column.getText()).filter(text -> !text.isBlank()).limit(3).toList();
                for (String header : headers) {
                    table.addCell(new PdfPCell(new Phrase(header, FontFactory.getFont(FontFactory.TIMES_ROMAN, 11, Font.BOLD))));
                }
                if (!ingredientstable.getItems().isEmpty()) {
                    table.setHeaderRows(1);
                }

                for (Ingredient ingredient : ingredientstable.getItems()) {
                    PdfPCell name = new PdfPCell(new Phrase(ingredient.name(), FontFactory.getFont(FontFactory.TIMES_ROMAN, 11, Font.BOLD)));
                    name.setHorizontalAlignment(PdfPCell.ALIGN_LEFT);
                    table.addCell(name);

                    PdfPCell description = new PdfPCell(new Phrase(ingredient.description(), FontFactory.getFont(FontFactory.TIMES_ROMAN, 11, Font.NORMAL)));
                    description.setHorizontalAlignment(PdfPCell.ALIGN_LEFT);
                    table.addCell(description);

                    PdfPCell cost = new PdfPCell(new Phrase(String.format("$%.2f", ingredient.pricePerTon()), FontFactory.getFont(FontFactory.TIMES_ROMAN, 11, Font.NORMAL)));
                    cost.setHorizontalAlignment(PdfPCell.ALIGN_RIGHT);
                    table.addCell(cost);
                }
                document.add(table);

                document.newPage();
                Paragraph mixTitle = new Paragraph("Feed Mixes", FontFactory.getFont(FontFactory.TIMES_ROMAN, 12, Font.BOLD));
                mixTitle.setAlignment(Paragraph.ALIGN_CENTER);
                document.add(mixTitle);

                TreeTableColumn<MyTreeNode, ?> nameColumn = feedmixtable.getColumns().stream()
                        .filter(column -> "Feed Mix Name".equals(column.getText())).findFirst().orElseThrow();
                TreeTableColumn<MyTreeNode, ?> costColumn = feedmixtable.getColumns().stream()
                        .filter(column -> "Feed Mix Cost".equals(column.getText())).findFirst().orElseThrow();
                PdfPTable mixTable = new PdfPTable(new float[] { 4.0f, 1.5f });
                mixTable.setWidthPercentage(100.0f);
                for (String header : List.of(nameColumn.getText(), costColumn.getText())) {
                    mixTable.addCell(new PdfPCell(new Phrase(header, FontFactory.getFont(FontFactory.TIMES_ROMAN, 11, Font.BOLD))));
                }
                TreeItem<MyTreeNode> root = feedmixtable.getRoot();
                if (root != null && !root.getChildren().isEmpty()) {
                    mixTable.setHeaderRows(1);
                    for (TreeItem<MyTreeNode> mix : root.getChildren()) {
                        Object nameValue = nameColumn.getCellData(mix);
                        Object costValue = costColumn.getCellData(mix);
                        mixTable.addCell(new PdfPCell(new Phrase(nameValue == null ? "" : nameValue.toString(),
                                FontFactory.getFont(FontFactory.TIMES_ROMAN, 11, Font.NORMAL))));
                        PdfPCell mixCost = new PdfPCell(new Phrase(costValue == null ? "" : costValue.toString(),
                                FontFactory.getFont(FontFactory.TIMES_ROMAN, 11, Font.NORMAL)));
                        mixCost.setHorizontalAlignment(PdfPCell.ALIGN_RIGHT);
                        mixTable.addCell(mixCost);
                    }
                }
                document.add(mixTable);

                document.newPage();
                Paragraph detailTitle = new Paragraph("Feed Mix Details", FontFactory.getFont(FontFactory.TIMES_ROMAN, 12, Font.BOLD));
                detailTitle.setAlignment(Paragraph.ALIGN_CENTER);
                document.add(detailTitle);

                List<TreeTableColumn<MyTreeNode, ?>> columns = feedmixtable.getColumns().stream()
                        .filter(column -> column.getText() != null && !column.getText().isBlank()).toList();
                float[] detailWidths = new float[columns.size()];
                for (int i = 0; i < columns.size(); i++) {
                    detailWidths[i] = switch (columns.get(i).getText()) {
                        case "Feed Mix Name", "Ingredient Name", "Ingredient Description" -> 2.5f;
                        default -> 1.2f;
                    };
                }
                if (root != null) {
                    for (TreeItem<MyTreeNode> mix : root.getChildren()) {
                        PdfPTable detailTable = new PdfPTable(detailWidths);
                        detailTable.setWidthPercentage(100.0f);
                        detailTable.setSpacingBefore(10.0f);
                        detailTable.setKeepTogether(true);
                        for (TreeTableColumn<MyTreeNode, ?> column : columns) {
                            detailTable.addCell(new PdfPCell(new Phrase(column.getText(),
                                    FontFactory.getFont(FontFactory.TIMES_ROMAN, 9, Font.BOLD))));
                        }
                        detailTable.setHeaderRows(1);
                        addDetailRow(detailTable, columns, mix, true);
                        for (TreeItem<MyTreeNode> component : mix.getChildren()) {
                            addDetailRow(detailTable, columns, component, false);
                        }
                        document.add(detailTable);
                    }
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
            PdfPCell cell = new PdfPCell(new Phrase(value == null ? "" : value.toString(),
                    FontFactory.getFont(FontFactory.TIMES_ROMAN, 9, parent ? Font.BOLD : Font.NORMAL)));
            if (List.of("Feed Mix Cost", "Ingredient Amount", "Ingredient Cost").contains(column.getText())) {
                cell.setHorizontalAlignment(PdfPCell.ALIGN_RIGHT);
            }
            table.addCell(cell);
        }
    }

}
