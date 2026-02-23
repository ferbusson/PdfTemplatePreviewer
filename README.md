# PDF Template Previewer - Emaku Dev Tools

A standalone tool for live preview of XML printing templates without needing to restart the Emaku client.

## Features

- **Live Preview**: See your XML templates rendered as PDF instantly
- **Auto-Reload**: Automatically refresh when template or data files change
- **Multi-Page Support**: Preview documents with multiple pages
- **Zoom & Scroll**: Navigate large documents easily
- **No Database Required**: Works with local XML files

## Requirements

- Java 8 or higher
- Libraries from Emaku Common module:
  - iText PDF library
  - JDOM library
  - PDFBox (for rendering preview)

## Setup

1. **Copy required libraries** from Emaku to the `lib` folder:
   ```bash
   cp /home/drus/workspace/emaku/Common/lib/itextpdf-*.jar lib/
   cp /home/drus/workspace/emaku/Common/lib/jdom-*.jar lib/
   # Download PDFBox if not available:
   # wget https://repo1.maven.org/maven2/org/apache/pdfbox/pdfbox/2.0.27/pdfbox-2.0.27.jar -P lib/
   ```

2. **Compile** the project:
   ```bash
   ./build.sh
   ```

3. **Run** the previewer:
   ```bash
   ./run.sh
   ```

## Usage

### Basic Workflow

1. Launch the application
2. Click "Browse..." next to "Template XML" and select your template file
3. Click "Browse..." next to "Data XML" and select your test data file
4. Click "Generate Preview" to see the PDF
5. (Optional) Enable "Auto-reload on file change" to see changes instantly as you edit

### XML Template Format

Templates use the same format as Emaku's printing system. Key elements:

```xml
<template name="My Template">
    <settings width="612" height="792"/>  <!-- US Letter: 8.5" x 11" -->

    <metadata>
        <!-- Static content: text, lines, rectangles, images -->
        <field row="100" col="50" fontSize="12">Hello World</field>
        <line row="120" col="50" row2="120" col2="500"/>
        <rectangle row="50" col="50" width="100" height="50"/>
    </metadata>

    <package>
        <subpackage rowInit="150" rowAcum="20">
            <!-- Dynamic repeating content -->
            <field col="50" type="STRING"/>
            <field col="200" type="NUMERIC" mask="#,##0.00"/>
        </subpackage>
    </package>

    <endofpage>
        <!-- Footer content -->
    </endofpage>
</template>
```

### XML Data Format

```xml
<data>
    <package>
        <subpackage>
            <col>Value 1</col>
            <col>123.45</col>
        </subpackage>
        <subpackage>
            <col>Value 2</col>
            <col>678.90</col>
        </subpackage>
    </package>
</data>
```

## Supported Elements

### Metadata Elements (Static Content)

| Element | Attributes | Description |
|---------|------------|-------------|
| `field` | row, col, fontSize, fontName, fontStyle | Static text field |
| `text` | row, col, fontSize, fontName | Text (alias for field) |
| `line` | row, col, row2, col2, color | Draw a line |
| `rectangle` | row, col, width, height, color, background | Draw a rectangle |
| `roundedRectangle` | row, col, width, height, color, background | Rounded rectangle |
| `image` | row, col, path | Display image |
| `date` | row, col, mask | Current date (e.g., mask="dd/MM/yyyy") |
| `time` | row, col | Current time |
| `pagenumber` | row, col | Page number (e.g., "Page 1 of 3") |

### Package Elements (Dynamic Content)

| Element | Attributes | Description |
|---------|------------|-------------|
| `subpackage` | rowInit, rowAcum, maxRowsAcum | Repeating rows |
| `field` | col, type, mask | Data field |

### Field Types

- `STRING` - Text value
- `NUMERIC` - Numeric value with optional mask (e.g., "#,##0.00")
- `DATE` - Date value with optional mask
- `TIME` - Time value

### Colors

Colors are specified as RGB values: `color="255,0,0"` (red)

Common colors:
- Black: `0,0,0`
- White: `255,255,255`
- Gray: `128,128,128`
- Red: `255,0,0`
- Green: `0,255,0`
- Blue: `0,0,255`

## Development Workflow

### Typical usage:

1. Edit your template XML file in your favorite editor
2. Save the file
3. Preview updates automatically (if auto-reload enabled)
4. Iterate until satisfied
5. Copy final template to Emaku database

### Tips:

- Keep the preview window open while editing
- Use auto-reload for instant feedback
- Start with simple templates and add complexity gradually
- Test with realistic data samples

## Troubleshooting

### "No PDF generated" error
- Check that template has `<settings>` element
- Verify template and data structure match (same number of packages/fields)
- Look for errors in the console output

### Images not loading
- Check image path is correct
- Images should be in `examples/` folder or use absolute paths
- Supported formats: PNG, JPG, GIF

### Font issues
- Default font is Arial
- Use standard Java font names: Arial, Courier, Times
- Font styles: 0=Plain, 1=Bold, 2=Italic, 3=Bold+Italic

## Examples

See the `examples/` folder for sample templates and data files:

- `simple_invoice_template.xml` - Basic invoice template
- `simple_invoice_data.xml` - Sample invoice data

## Integration with Emaku

Once your template is ready:

1. Copy the template XML content
2. Paste into the `transacciones.perfil` column in your database
3. Restart client or refresh cache
4. Your template is ready to use!

## License

Part of the E-Maku project. GPL v2 or later.

## Author

E-maku Development Tools
