#!/bin/bash

# PDF Template Previewer - Run Script

echo "Starting PDF Template Previewer..."

# Find all JAR files in lib directory
CLASSPATH="bin"
for jar in lib/*.jar; do
    if [ -f "$jar" ]; then
        CLASSPATH="$CLASSPATH:$jar"
    fi
done

# Run the application
java -cp "$CLASSPATH" previewer.PdfTemplatePreviewer
