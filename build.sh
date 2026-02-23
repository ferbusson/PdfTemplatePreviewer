#!/bin/bash

# PDF Template Previewer - Build Script

echo "Building PDF Template Previewer..."

# Create output directory
mkdir -p bin

# Find all JAR files in lib directory
CLASSPATH="."
for jar in lib/*.jar; do
    if [ -f "$jar" ]; then
        CLASSPATH="$CLASSPATH:$jar"
    fi
done

echo "Classpath: $CLASSPATH"

# Compile Java sources
echo "Compiling sources..."
javac -d bin -cp "$CLASSPATH" src/previewer/*.java

if [ $? -eq 0 ]; then
    echo "Build successful!"
    echo "Run with: ./run.sh"
else
    echo "Build failed!"
    exit 1
fi
