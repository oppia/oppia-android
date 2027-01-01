#!/bin/bash

# Download buildifier
BUILDIFIER="3.4.0"
echo Using Buildifier version $BUILDIFIER
if [[ "$OSTYPE" == "darwin"* ]];
then
    buildifier_file="buildifier.mac"
else
    buildifier_file="buildifier"
fi

temp_file="$buildifier_file.tmp"
if ! curl -fsSL -o "$temp_file" https://github.com/bazelbuild/buildtools/releases/download/$BUILDIFIER/$buildifier_file; then
    echo "Failed to download buildifier."
    rm -f "$temp_file"
    if [ -s buildifier ]; then
        echo "Using the existing buildifier binary."
    fi
    exit 1
fi

chmod a+x "$temp_file"
mv "$temp_file" buildifier

echo Buildifier file downloaded
