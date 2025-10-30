#!/bin/bash

# ----------------------------
# Configuration
# ----------------------------
# Path to JavaFX 17 lib folder
JAVA_FX_LIB="/Users/amamishr/Downloads/javafx-sdk-17/lib"

# Source and bin directories
SRC_DIR="opticalsim"
BIN_DIR="bin"

# ----------------------------
# Create bin directory if it doesn't exist
# ----------------------------
mkdir -p "$BIN_DIR"

# ----------------------------
# Compile all Java files
# ----------------------------
echo "Compiling Java files..."
javac -cp "$JAVA_FX_LIB/*" -d "$BIN_DIR" $SRC_DIR/*.java
if [ $? -ne 0 ]; then
    echo "Compilation failed. Check for errors."
    exit 1
fi
echo "Compilation successful!"

# ----------------------------
# Run the GUI
# ----------------------------
echo "Launching Optical Simulation GUI..."
java -cp "$BIN_DIR:$JAVA_FX_LIB/*" opticalsim.OpticalSimulationGUI
