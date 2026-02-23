#!/bin/bash

# PDF Template Previewer - Setup Script
# Copies required libraries from Emaku project

echo "Setting up PDF Template Previewer..."

EMAKU_PATH="/home/drus/workspace/emaku"
LIB_DIR="lib"

mkdir -p "$LIB_DIR"

echo "Copying libraries from Emaku..."

# Copy iText PDF library
echo "  - iText PDF..."
find "$EMAKU_PATH" -name "itextpdf-*.jar" -exec cp {} "$LIB_DIR/" \; 2>/dev/null

# Copy JDOM library
echo "  - JDOM..."
find "$EMAKU_PATH" -name "jdom*.jar" -not -name "*junit*" -exec cp {} "$LIB_DIR/" \; 2>/dev/null

# Check if we got the essential libraries
if [ ! -f "$LIB_DIR"/itextpdf-*.jar ]; then
    echo "WARNING: iText PDF library not found!"
    echo "Please manually copy itextpdf-*.jar to $LIB_DIR/"
fi

if [ ! -f "$LIB_DIR"/jdom*.jar ]; then
    echo "WARNING: JDOM library not found!"
    echo "Please manually copy jdom-*.jar to $LIB_DIR/"
fi

# Download PDFBox if not present (for PDF rendering)
if [ ! -f "$LIB_DIR"/pdfbox-*.jar ]; then
    echo "  - Downloading PDFBox..."
    wget -q https://repo1.maven.org/maven2/org/apache/pdfbox/pdfbox/2.0.27/pdfbox-2.0.27.jar -P "$LIB_DIR/"

    if [ $? -eq 0 ]; then
        echo "    PDFBox downloaded successfully"
    else
        echo "WARNING: Failed to download PDFBox. You'll need to download it manually."
        echo "Download from: https://pdfbox.apache.org/"
    fi
fi

# Download FontBox (required by PDFBox)
if [ ! -f "$LIB_DIR"/fontbox-*.jar ]; then
    echo "  - Downloading FontBox..."
    wget -q https://repo1.maven.org/maven2/org/apache/pdfbox/fontbox/2.0.27/fontbox-2.0.27.jar -P "$LIB_DIR/"
fi

# Download Commons Logging (required by PDFBox)
if [ ! -f "$LIB_DIR"/commons-logging-*.jar ]; then
    echo "  - Downloading Commons Logging..."
    wget -q https://repo1.maven.org/maven2/commons-logging/commons-logging/1.2/commons-logging-1.2.jar -P "$LIB_DIR/"
fi

echo ""
echo "Setup complete! Libraries in $LIB_DIR:"
ls -lh "$LIB_DIR"/*.jar 2>/dev/null || echo "No JAR files found in $LIB_DIR"

echo ""
echo "Next steps:"
echo "  1. Run: ./build.sh"
echo "  2. Run: ./run.sh"
