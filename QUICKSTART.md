# Quick Start Guide - PDF Template Previewer

## Installation (One-time setup)

```bash
cd /home/drus/workspace/PdfTemplatePreviewer

# Step 1: Setup libraries (downloads PDFBox, copies from Emaku)
./setup.sh

# Step 2: Build the project
./build.sh
```

## Running the Tool

```bash
./run.sh
```

## First Time Usage

1. The application window will open
2. Click "Browse..." next to "Template XML"
3. Navigate to `examples/` folder and select a template
   - `simple_invoice_template.xml` - Standard invoice
   - `TNFacturaElectronicaTirillaJBE.xml` - POS thermal receipt (220px wide)
4. *(Optional)* Click "Browse..." next to "Data XML (optional)"
   - If you skip this, the tool will generate minimal default data (2 rows for tables)
   - Select matching data file (e.g., `TNFacturaElectronicaTirillaJBE_data.xml`)
5. Click "Generate Preview"
6. Use the **Zoom controls** (+ / - buttons) to adjust the preview size
   - Especially useful for narrow thermal receipts!
7. You should see the PDF rendered in the preview panel!

## Working with Your Templates

### Option 1: Quick preview without data

1. Load just the template XML
2. Click "Generate Preview"
3. The tool will automatically generate minimal sample data
   - 2 rows for tables/subpackages
   - Sample values for fields

### Option 2: Use the examples folder

1. Copy your template XML to `/home/drus/workspace/PdfTemplatePreviewer/examples/`
2. Copy your test data XML to the same folder
3. Use the Browse buttons to select your files
4. Click "Generate Preview"

### Option 3: Browse from anywhere

Just use the Browse buttons to select files from any location on your system.

## Live Development Workflow

1. Open your template XML in your favorite editor
2. Load the template in the Previewer
3. Enable "Auto-reload on file change" checkbox
4. Edit and save your template - preview updates automatically!
5. Iterate until perfect
6. Copy final template to Emaku database

## Tips

- **Auto-reload**: Enable it and keep the preview window visible while editing
- **Multiple monitors**: Put editor on one screen, preview on another
- **Zoom controls**: Use + and - buttons to zoom in/out
  - Thermal receipts (220px) start at 200% zoom by default
  - Regular invoices (612px) may need less zoom
- **Data is optional**: Don't have test data? No problem! The tool generates defaults
- **Test data**: Create several test data files with edge cases
- **Positioning**: Use a grid on paper to plan row/col coordinates
- **Colors**: Test background colors to see layout structure

## Common Coordinates

For **Thermal Receipt** (220 x 10000):
- Left margin: col=10
- Right margin: col=210
- Content width: ~200px
- Height is virtual (printer cuts when done)
- Use `row="last"` for dynamic positioning after tables

For **US Letter** (612 x 792):
- Left margin: col=50
- Right margin: col=562
- Top margin: row=50
- Bottom margin: row=742

For **A4** (595 x 842):
- Left margin: col=50
- Right margin: col=545
- Top margin: row=50
- Bottom margin: row=792

## Troubleshooting

**"Build failed"**:
- Run `./setup.sh` again
- Check that JAR files are in `lib/` folder
- Make sure you have Java 8+ installed: `java -version`

**"No PDF generated"**:
- Check console output for errors
- Verify template has `<settings>` with width and height
- Verify template and data match (same number of packages/fields)

**Preview is blank**:
- Try generating without data file first (use default data)
- Verify row/col coordinates are within page bounds
- Check console for error messages
- For narrow receipts, use zoom controls to see better

## Need Help?

Check the full README.md for:
- Complete element reference
- Attribute documentation
- Advanced features
- More examples
