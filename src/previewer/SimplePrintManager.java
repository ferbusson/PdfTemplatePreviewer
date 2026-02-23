package previewer;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.text.*;
import java.util.*;

import javax.imageio.ImageIO;

import org.jdom.*;

import com.itextpdf.awt.PdfGraphics2D;
import com.itextpdf.text.Document;
import com.itextpdf.text.Rectangle;
import com.itextpdf.text.pdf.*;

/**
 * Simplified Print Manager for PDF Template Previewer
 *
 * Reuses core logic from GraphicsPrintManager but simplified for preview purposes.
 * Does not require database connection or full Emaku context.
 */
public class SimplePrintManager {

    private Document document;
    private PdfContentByte cb;
    private Graphics2D g2d;
    private PdfTemplate template;
    private ByteArrayOutputStream outPut;
    private float width;
    private float height;
    private int currentRow = 0; // Track current row for row="last" positioning
    private java.util.Map<String, String> externalValues; // Mock data for importValue

    // Constants for preview
    private static final float MAX_PREVIEW_HEIGHT = 2000f; // Cap height for thermal receipts

    public SimplePrintManager() {
        outPut = new ByteArrayOutputStream();
        initializeMockExternalValues();
    }

    /**
     * Initialize mock external values for importValue simulation
     */
    private void initializeMockExternalValues() {
        externalValues = new java.util.HashMap<>();
        // Mock company data
        externalValues.put("terceroal", "EJEMPLO EMPRESA S.A.S");
        externalValues.put("nitalterno", "NIT: 900.123.456-7");
        externalValues.put("direccion", "Calle 123 #45-67");
        externalValues.put("telefono", "Tel: (601) 234-5678");
        externalValues.put("piepaginados", "Página 1 de 1");
        externalValues.put("ciudad", "Bogotá D.C. - Colombia");
        externalValues.put("horarioatencion", "Lun-Vie 8:00am - 6:00pm");
        externalValues.put("piepaginauno", "¡Gracias por su preferencia!");
    }

    /**
     * Generates PDF from template and data
     * @param templateRoot Root element of template XML
     * @param dataRoot Root element of data XML (can be null - will use default minimal data)
     * @return ByteArrayOutputStream containing PDF
     */
    public ByteArrayOutputStream generatePDF(Element templateRoot, Element dataRoot) {
        try {
            // Get page settings
            Element settings = templateRoot.getChild("settings");
            if (settings == null) {
                throw new Exception("Template missing <settings> element");
            }

            width = settings.getAttribute("width").getFloatValue();
            float originalHeight = settings.getAttribute("height").getFloatValue();

            // Cap height for preview purposes
            if (originalHeight > MAX_PREVIEW_HEIGHT) {
                height = MAX_PREVIEW_HEIGHT;
                System.out.println("Original PDF Size: " + width + " x " + originalHeight +
                                 " (capped to " + width + " x " + height + " for preview)");
            } else {
                height = originalHeight;
                System.out.println("PDF Size: " + width + " x " + height);
            }

            // Create PDF document
            document = new Document(new Rectangle(width, height));
            PdfWriter pdfWriter = PdfWriter.getInstance(document, outPut);

            document.open();
            cb = pdfWriter.getDirectContent();
            document.newPage();

            // Create graphics template
            template = cb.createTemplate(width, height);
            g2d = new PdfGraphics2D(template, width, height);
            cb.addTemplate(template, 0, 0);

            // Draw coordinate grid as background layer
            drawCoordinateGrid();

            // Process metadata (static content)
            Element metadata = templateRoot.getChild("metadata");
            if (metadata != null) {
                processMetadata(metadata);
            }

            // Process packages (dynamic content)
            java.util.List templatePackages = templateRoot.getChildren("package");

            // If no data provided, generate minimal default data
            if (dataRoot == null) {
                System.out.println("No data provided - using default minimal data (2 rows for tables)");
                for (Object pkgObj : templatePackages) {
                    Element templatePkg = (Element) pkgObj;
                    Element defaultDataPkg = generateDefaultPackageData(templatePkg);
                    processPackage(templatePkg, defaultDataPkg);
                }
            } else {
                java.util.List dataPackages = dataRoot.getChildren("package");

                if (templatePackages.size() != dataPackages.size()) {
                    System.err.println("WARNING: Template has " + templatePackages.size() +
                                     " packages but data has " + dataPackages.size());
                }

                int maxPackages = Math.min(templatePackages.size(), dataPackages.size());
                for (int i = 0; i < maxPackages; i++) {
                    Element templatePkg = (Element) templatePackages.get(i);
                    Element dataPkg = (Element) dataPackages.get(i);
                    processPackage(templatePkg, dataPkg);
                }
            }

            // Cleanup
            g2d.dispose();
            document.close();
            outPut.close();

            System.out.println("PDF generated successfully");
            return outPut;

        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Draws a coordinate grid with rulers every 50 units
     * so the user can visually map row/col coordinates.
     */
    private void drawCoordinateGrid() {
        // Save current state
        Font savedFont = g2d.getFont();
        Color savedColor = g2d.getColor();
        Stroke savedStroke = g2d.getStroke();

        int step = 20;
        Color gridColor = new Color(210, 210, 210); // Pale grey for grid lines
        Color labelColor = new Color(150, 150, 150); // Slightly darker for labels
        Font labelFont = new Font("Arial", Font.PLAIN, 7);

        g2d.setStroke(new BasicStroke(0.3f));
        g2d.setFont(labelFont);

        int w = (int) width;
        int h = (int) height;

        FontMetrics fm = g2d.getFontMetrics(labelFont);

        // Draw vertical grid lines with top and bottom ruler labels
        for (int x = 0; x <= w; x += step) {
            // Grid line
            g2d.setColor(gridColor);
            g2d.drawLine(x, 0, x, h);

            g2d.setColor(labelColor);
            // Label at top
            g2d.drawString(String.valueOf(x), x + 2, 8);
            // Label at bottom (skip x=0 to avoid overlap)
            if (x > 0) {
                g2d.drawString(String.valueOf(x), x + 2, h - 2);
            }
        }

        // Draw horizontal grid lines with left and right ruler labels
        for (int y = 0; y <= h; y += step) {
            // Grid line
            g2d.setColor(gridColor);
            g2d.drawLine(0, y, w, y);

            g2d.setColor(labelColor);
            // Label on left side
            g2d.drawString(String.valueOf(y), 2, y - 2);
            // Label on right side (skip y=0 to avoid overlap)
            if (y > 0) {
                String label = String.valueOf(y);
                int labelWidth = fm.stringWidth(label);
                g2d.drawString(label, w - labelWidth - 2, y - 2);
            }
        }

        // Restore state
        g2d.setFont(savedFont);
        g2d.setColor(savedColor);
        g2d.setStroke(savedStroke);
    }

    private void processMetadata(Element metadata) throws DataConversionException {
        java.util.Iterator it = metadata.getChildren().iterator();

        while (it.hasNext()) {
            Element elem = (Element) it.next();
            String name = elem.getName();

            // Get common attributes
            int row = parseRowAttribute(elem, "row", 0);
            int col = getIntAttribute(elem, "col", 0);
            int rowAcum = getIntAttribute(elem, "rowAcum", 0);

            // Set font if specified
            String fontName = getStringAttribute(elem, "fontName", "Arial");
            int fontSize = getIntAttribute(elem, "fontSize", 10);
            int fontStyle = getIntAttribute(elem, "fontStyle", Font.PLAIN);
            Font font = new Font(fontName, fontStyle, fontSize);
            g2d.setFont(font);

            // Set color
            Color color = getColorAttribute(elem, "color");
            if (color != null) {
                g2d.setColor(color);
            } else {
                g2d.setColor(Color.BLACK);
            }

            // Process by element type
            if ("line".equals(name)) {
                int row2 = parseRowAttribute(elem, "row2", row);
                int col2 = getIntAttribute(elem, "col2", col);
                g2d.setStroke(new BasicStroke(0.3f));
                g2d.drawLine(col, row, col2, row2);

                // Update currentRow
                if (rowAcum > 0) {
                    currentRow = Math.max(row, row2) + rowAcum;
                } else {
                    currentRow = Math.max(currentRow, Math.max(row, row2));
                }

            } else if ("rectangle".equals(name)) {
                int w = getIntAttribute(elem, "width", 100);
                int h = getIntAttribute(elem, "height", 50);
                Color bg = getColorAttribute(elem, "background");
                if (bg != null) {
                    g2d.setColor(bg);
                    g2d.fillRect(col, row, w, h);
                    g2d.setColor(Color.BLACK);
                }
                g2d.drawRect(col, row, w, h);

            } else if ("roundedRectangle".equals(name)) {
                int w = getIntAttribute(elem, "width", 100);
                int h = getIntAttribute(elem, "height", 50);
                Color bg = getColorAttribute(elem, "background");
                if (bg != null) {
                    g2d.setColor(bg);
                    g2d.fill(new RoundRectangle2D.Double(col, row, w, h, 10, 10));
                    g2d.setColor(Color.BLACK);
                }
                g2d.draw(new RoundRectangle2D.Double(col, row, w, h, 10, 10));

            } else if ("field".equals(name)) {
                String value = elem.getTextTrim();

                // Handle importValue
                boolean importValue = getBooleanAttribute(elem, "importValue", false);
                if (importValue && externalValues.containsKey(value)) {
                    value = externalValues.get(value);
                }

                if (value == null || value.isEmpty()) {
                    value = " ";
                }

                // Handle centering
                int centerWidth = getIntAttribute(elem, "center", -1);
                if (centerWidth > 0) {
                    FontMetrics fm = g2d.getFontMetrics();
                    int centerPage = centerWidth / 2;
                    int textWidth = fm.stringWidth(value);
                    col = centerPage - textWidth / 2;
                }

                g2d.drawString(value, col, row);

                // Update currentRow
                if (rowAcum > 0) {
                    currentRow = row + rowAcum;
                } else if (row > currentRow) {
                    currentRow = row;
                }

            } else if ("text".equals(name)) {
                String value = elem.getTextTrim();
                if (value == null || value.isEmpty()) {
                    value = " ";
                }

                // Handle centering
                int centerWidth = getIntAttribute(elem, "center", -1);
                if (centerWidth > 0) {
                    FontMetrics fm = g2d.getFontMetrics();
                    int centerPage = centerWidth / 2;
                    int textWidth = fm.stringWidth(value);
                    col = centerPage - textWidth / 2;
                }

                g2d.drawString(value, col, row);

                // Update currentRow
                if (rowAcum > 0) {
                    currentRow = row + rowAcum;
                } else if (row > currentRow) {
                    currentRow = row;
                }

            } else if ("image".equals(name)) {
                try {
                    String imagePath = elem.getTextTrim();
                    // Try to load from classpath or file system
                    BufferedImage image = loadImage(imagePath);
                    if (image != null) {
                        g2d.drawImage(image, col, row, image.getWidth(), image.getHeight(), null);
                    } else {
                        System.err.println("Could not load image: " + imagePath);
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }

            } else if ("qr".equals(name)) {
                // QR code placeholder - draw a rectangle with label
                int w = getIntAttribute(elem, "width", 100);
                int h = getIntAttribute(elem, "height", 100);

                g2d.setColor(Color.LIGHT_GRAY);
                g2d.fillRect(col, row, w, h);
                g2d.setColor(Color.BLACK);
                g2d.drawRect(col, row, w, h);

                // Draw "QR" text in center
                Font oldFont = g2d.getFont();
                g2d.setFont(new Font("Arial", Font.BOLD, 20));
                FontMetrics fm = g2d.getFontMetrics();
                String qrText = "QR";
                int textWidth = fm.stringWidth(qrText);
                int textHeight = fm.getAscent();
                g2d.drawString(qrText, col + (w - textWidth) / 2, row + (h + textHeight) / 2);
                g2d.setFont(oldFont);

            } else if ("pagenumber".equals(name)) {
                String pageNum = "Page 1 of 1"; // Simplified for now

                // Handle centering
                int centerWidth = getIntAttribute(elem, "center", -1);
                if (centerWidth > 0) {
                    FontMetrics fm = g2d.getFontMetrics();
                    int centerPage = centerWidth / 2;
                    int textWidth = fm.stringWidth(pageNum);
                    col = centerPage - textWidth / 2;
                }

                g2d.drawString(pageNum, col, row);

            } else if ("date".equals(name)) {
                String mask = getStringAttribute(elem, "mask", "dd/MM/yyyy");
                SimpleDateFormat sdf = new SimpleDateFormat(mask);
                String dateStr = sdf.format(new Date());
                g2d.drawString(dateStr, col, row);

            } else if ("time".equals(name)) {
                SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss");
                String timeStr = sdf.format(new Date());
                g2d.drawString(timeStr, col, row);

            } else if ("ndocument".equals(name)) {
                // Document number - for preview, use a sample number
                String format = getStringAttribute(elem, "format", "");
                String value = "12345";

                if ("Integer".equals(format)) {
                    value = "12345";
                }

                // Handle centering
                int centerWidth = getIntAttribute(elem, "center", -1);
                if (centerWidth > 0) {
                    FontMetrics fm = g2d.getFontMetrics();
                    int centerPage = centerWidth / 2;
                    int textWidth = fm.stringWidth(value);
                    col = centerPage - textWidth / 2;
                }

                g2d.drawString(value, col, row);
            }
        }
    }

    private void processPackage(Element templatePkg, Element dataPkg) throws DataConversionException {
        java.util.Iterator templateIt = templatePkg.getChildren().iterator();
        java.util.List dataFields = dataPkg.getChildren();

        int packageRow = 100; // Starting row for package data
        int rowAcum = 15; // Default row increment

        if (!templateIt.hasNext()) {
            return; // Empty package
        }

        Element firstTemplate = (Element) templateIt.next();

        // Handle non-subpackage elements (line, field, text, etc.)
        if (!"subpackage".equals(firstTemplate.getName())) {
            processPackageElement(firstTemplate, dataFields.isEmpty() ? null : (Element) dataFields.get(0));
            return;
        }

        // Handle subpackage
        if ("subpackage".equals(firstTemplate.getName())) {
            // Handle subpackage (repeating rows)
            String rowInitStr = getStringAttribute(firstTemplate, "rowInit", "100");
            int rowInit = "last".equals(rowInitStr) ? currentRow : Integer.parseInt(rowInitStr);
            rowAcum = getIntAttribute(firstTemplate, "rowAcum", 15);
            int colCounter = getIntAttribute(firstTemplate, "colCounter", -1);

            java.util.List fields = firstTemplate.getChildren("field");
            if (fields.isEmpty()) {
                return;
            }

            int counter = 0;

            // Process each data row
            for (Object dataRowObj : dataFields) {
                Element dataRow = (Element) dataRowObj;
                java.util.List dataCols = dataRow.getChildren();

                // Print line counter if colCounter is specified
                if (colCounter > 0) {
                    Font oldFont = g2d.getFont();
                    g2d.setFont(new Font("Arial", Font.PLAIN, 10));
                    g2d.drawString(String.valueOf(++counter), colCounter, rowInit);
                    g2d.setFont(oldFont);
                }

                int colIndex = 0;
                for (Object fieldObj : fields) {
                    Element fieldTemplate = (Element) fieldObj;

                    if (colIndex < dataCols.size()) {
                        Element dataCol = (Element) dataCols.get(colIndex);
                        String value = dataCol.getValue();

                        // Get field attributes
                        int col = getIntAttribute(fieldTemplate, "col", 0);
                        String type = getStringAttribute(fieldTemplate, "type", "STRING");
                        boolean incrementRow = getBooleanAttribute(fieldTemplate, "incrementRow", false);

                        // Skip hidden fields (negative col)
                        if (col < 0) {
                            colIndex++;
                            continue;
                        }

                        // Set font
                        String fontName = getStringAttribute(fieldTemplate, "fontName", "Arial");
                        int fontSize = getIntAttribute(fieldTemplate, "fontSize", 10);
                        int fontStyle = getIntAttribute(fieldTemplate, "fontStyle", Font.PLAIN);
                        g2d.setFont(new Font(fontName, fontStyle, fontSize));

                        // Handle centering
                        int centerWidth = getIntAttribute(fieldTemplate, "center", -1);
                        if (centerWidth > 0) {
                            FontMetrics fm = g2d.getFontMetrics();
                            int centerPage = centerWidth / 2;
                            int textWidth = fm.stringWidth(value);
                            col = centerPage - textWidth / 2;
                        }

                        // Render value
                        if ("NUMERIC".equals(type) && value != null && !value.isEmpty()) {
                            String mask = getStringAttribute(fieldTemplate, "mask", "#,##0.00");
                            try {
                                DecimalFormat formatter = new DecimalFormat(mask);
                                double numVal = Double.parseDouble(value);
                                value = formatter.format(numVal);
                                // Right-align numeric values (unless centering is specified)
                                if (centerWidth <= 0) {
                                    FontMetrics fm = g2d.getFontMetrics();
                                    int textWidth = fm.stringWidth(value);
                                    g2d.drawString(value, col - textWidth, rowInit);
                                } else {
                                    g2d.drawString(value, col, rowInit);
                                }
                            } catch (NumberFormatException e) {
                                g2d.drawString(value, col, rowInit);
                            }
                        } else {
                            g2d.drawString(value != null ? value : "", col, rowInit);
                        }

                        // Handle incrementRow
                        if (incrementRow) {
                            rowInit += rowAcum;
                        }

                        colIndex++;
                    }
                }

                // Move to next row (if no incrementRow handled it)
                rowInit += rowAcum;
                currentRow = rowInit;
            }
        }
    }

    /**
     * Process a single package element (field, line, text, etc.)
     */
    private void processPackageElement(Element elem, Element dataElem) throws DataConversionException {
        String name = elem.getName();

        if ("line".equals(name)) {
            int row = parseRowAttribute(elem, "row", currentRow);
            int col = getIntAttribute(elem, "col", 0);
            int row2 = parseRowAttribute(elem, "row2", row);
            int col2 = getIntAttribute(elem, "col2", col);
            int rowAcum = getIntAttribute(elem, "rowAcum", 0);

            g2d.setStroke(new BasicStroke(0.3f));
            g2d.drawLine(col, row, col2, row2);

            if (rowAcum > 0) {
                currentRow = Math.max(row, row2) + rowAcum;
            } else {
                currentRow = Math.max(currentRow, Math.max(row, row2));
            }

        } else if ("field".equals(name) || "text".equals(name)) {
            String value = "";
            if (dataElem != null) {
                value = dataElem.getValue();
            } else {
                value = elem.getTextTrim();
            }

            if (value == null) value = "";

            // Get attributes
            int row = parseRowAttribute(elem, "row", currentRow);
            int col = getIntAttribute(elem, "col", 0);
            int rowAcum = getIntAttribute(elem, "rowAcum", 0);
            String type = getStringAttribute(elem, "type", "STRING");
            String textLine = getStringAttribute(elem, "textLine", null);
            Integer textCol = elem.getAttribute("textCol") != null ? getIntAttribute(elem, "textCol", 0) : null;
            boolean validZero = getBooleanAttribute(elem, "validZero", false);
            int centerWidth = getIntAttribute(elem, "center", -1);

            // Set font
            String fontName = getStringAttribute(elem, "fontName", "Arial");
            int fontSize = getIntAttribute(elem, "fontSize", 10);
            int fontStyle = getIntAttribute(elem, "fontStyle", Font.PLAIN);
            g2d.setFont(new Font(fontName, fontStyle, fontSize));

            // Check validZero
            boolean printZero = true;
            if (validZero && "NUMERIC".equals(type)) {
                try {
                    double val = Double.parseDouble(value);
                    if (val == 0) {
                        printZero = false;
                    }
                } catch (NumberFormatException e) {
                    // Not a number, print anyway
                }
            }

            if (!printZero) {
                return; // Skip this field
            }

            // Draw textLine label if present
            if (textLine != null && textCol != null) {
                g2d.drawString(textLine, textCol, row);
            }

            // Handle TEXT type with word wrapping
            if ("TEXT".equals(type)) {
                int width = getIntAttribute(elem, "width", 10);
                int height = getIntAttribute(elem, "height", 1);
                String[] lines = wrapText(value, width);

                for (int i = 0; i < Math.min(lines.length, height); i++) {
                    g2d.drawString(lines[i], col, row);
                    row += rowAcum > 0 ? rowAcum : 10;
                }

                currentRow = row;

            } else if ("NUMERIC".equals(type)) {
                // Format numeric value
                String mask = getStringAttribute(elem, "mask", "#,##0.00");
                try {
                    DecimalFormat formatter = new DecimalFormat(mask);
                    double numVal = Double.parseDouble(value);
                    value = formatter.format(numVal);

                    // Right-align unless centering
                    if (centerWidth <= 0) {
                        FontMetrics fm = g2d.getFontMetrics();
                        int textWidth = fm.stringWidth(value);
                        g2d.drawString(value, col - textWidth, row);
                    } else {
                        FontMetrics fm = g2d.getFontMetrics();
                        int centerPage = centerWidth / 2;
                        int textWidth = fm.stringWidth(value);
                        col = centerPage - textWidth / 2;
                        g2d.drawString(value, col, row);
                    }
                } catch (NumberFormatException e) {
                    g2d.drawString(value, col, row);
                }

                if (rowAcum > 0) {
                    currentRow = row + rowAcum;
                } else if (row > currentRow) {
                    currentRow = row;
                }

            } else {
                // STRING type
                if (centerWidth > 0) {
                    FontMetrics fm = g2d.getFontMetrics();
                    int centerPage = centerWidth / 2;
                    int textWidth = fm.stringWidth(value);
                    col = centerPage - textWidth / 2;
                }

                g2d.drawString(value, col, row);

                if (rowAcum > 0) {
                    currentRow = row + rowAcum;
                } else if (row > currentRow) {
                    currentRow = row;
                }
            }
        }
    }

    /**
     * Simple word wrapping for TEXT type fields
     * Wraps text to approximately 'charWidth' characters per line
     */
    private String[] wrapText(String text, int charWidth) {
        if (text == null || text.isEmpty()) {
            return new String[] { "" };
        }

        java.util.List<String> lines = new java.util.ArrayList<>();
        String[] words = text.split(" ");
        StringBuilder currentLine = new StringBuilder();

        for (String word : words) {
            if (currentLine.length() + word.length() + 1 <= charWidth) {
                if (currentLine.length() > 0) {
                    currentLine.append(" ");
                }
                currentLine.append(word);
            } else {
                if (currentLine.length() > 0) {
                    lines.add(currentLine.toString());
                    currentLine = new StringBuilder(word);
                } else {
                    // Word is longer than charWidth, split it
                    lines.add(word.substring(0, Math.min(word.length(), charWidth)));
                    currentLine = new StringBuilder(word.substring(Math.min(word.length(), charWidth)));
                }
            }
        }

        if (currentLine.length() > 0) {
            lines.add(currentLine.toString());
        }

        return lines.toArray(new String[0]);
    }

    private BufferedImage loadImage(String path) {
        try {
            // Try classpath first
            InputStream is = getClass().getResourceAsStream(path);
            if (is != null) {
                return ImageIO.read(is);
            }

            // Try file system
            File file = new File(path);
            if (file.exists()) {
                return ImageIO.read(file);
            }

            // Try relative to examples directory
            File examplesFile = new File("/home/drus/workspace/PdfTemplatePreviewer/examples/" + path);
            if (examplesFile.exists()) {
                return ImageIO.read(examplesFile);
            }

        } catch (IOException e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * Parse row attribute, supporting row="last" for dynamic positioning
     */
    private int parseRowAttribute(Element elem, String name, int defaultValue) {
        try {
            Attribute attr = elem.getAttribute(name);
            if (attr == null) {
                return defaultValue;
            }
            String value = attr.getValue();
            if ("last".equals(value)) {
                return currentRow;
            }
            return attr.getIntValue();
        } catch (DataConversionException e) {
            return defaultValue;
        }
    }

    private int getIntAttribute(Element elem, String name, int defaultValue) {
        try {
            Attribute attr = elem.getAttribute(name);
            return attr != null ? attr.getIntValue() : defaultValue;
        } catch (DataConversionException e) {
            return defaultValue;
        }
    }

    private String getStringAttribute(Element elem, String name, String defaultValue) {
        Attribute attr = elem.getAttribute(name);
        return attr != null ? attr.getValue() : defaultValue;
    }

    private boolean getBooleanAttribute(Element elem, String name, boolean defaultValue) {
        try {
            Attribute attr = elem.getAttribute(name);
            return attr != null ? attr.getBooleanValue() : defaultValue;
        } catch (DataConversionException e) {
            return defaultValue;
        }
    }

    private Color getColorAttribute(Element elem, String name) {
        Attribute attr = elem.getAttribute(name);
        if (attr == null) {
            return null;
        }

        try {
            String[] rgb = attr.getValue().split(",");
            int r = Integer.parseInt(rgb[0].trim());
            int g = Integer.parseInt(rgb[1].trim());
            int b = Integer.parseInt(rgb[2].trim());
            return new Color(r, g, b);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Generate default/minimal data for a package
     * For subpackages, generate 2 sample rows
     * For regular packages, generate empty element
     */
    private Element generateDefaultPackageData(Element templatePkg) {
        Element dataPkg = new Element("package");

        // Check if this is a subpackage
        Element subpackage = templatePkg.getChild("subpackage");
        if (subpackage != null) {
            // Generate 2 sample rows for tables
            java.util.List fields = subpackage.getChildren("field");
            int fieldCount = fields.size();

            for (int rowNum = 1; rowNum <= 2; rowNum++) {
                Element row = new Element("row");

                for (int colNum = 0; colNum < fieldCount; colNum++) {
                    Element fieldTemplate = (Element) fields.get(colNum);
                    String type = getStringAttribute(fieldTemplate, "type", "STRING");

                    Element col = new Element("col");

                    if ("NUMERIC".equals(type)) {
                        String mask = getStringAttribute(fieldTemplate, "mask", "");
                        if (mask.contains(".")) {
                            col.setText("000.00");
                        } else {
                            col.setText("000");
                        }
                    } else {
                        // Generate sample string data
                        col.setText("[_]");
                    }

                    row.addContent(col);
                }

                dataPkg.addContent(row);
            }
        } else {
            // Check if package has field/text/line elements
            Element field = templatePkg.getChild("field");
            Element text = templatePkg.getChild("text");
            Element line = templatePkg.getChild("line");

            if (field != null) {
                // Create a field with sample data
                Element dataField = new Element("field");
                String type = getStringAttribute(field, "type", "STRING");

                if ("NUMERIC".equals(type)) {
                    String mask = getStringAttribute(field, "mask", "");
                    dataField.setText(mask.contains(".") ? "000.00" : "000");
                } else {
                    dataField.setText("[_]");
                }

                dataPkg.addContent(dataField);
            } else if (text != null) {
                // Text elements usually use their own content
                Element dataText = new Element("text");
                dataText.setText("");
                dataPkg.addContent(dataText);
            }
            // Lines and other elements don't need data
        }

        return dataPkg;
    }
}
