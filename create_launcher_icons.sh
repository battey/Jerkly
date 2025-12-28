#!/bin/bash
# Create minimal launcher icon PNG files
# These are simple 48x48 solid color placeholders

# Create directories
mkdir -p app/src/main/res/mipmap-mdpi
mkdir -p app/src/main/res/mipmap-hdpi
mkdir -p app/src/main/res/mipmap-xhdpi
mkdir -p app/src/main/res/mipmap-xxhdpi
mkdir -p app/src/main/res/mipmap-xxxhdpi

# Create minimal 1x1 transparent PNG (smallest valid PNG)
# This is a minimal valid PNG: 48x48 solid purple
# Using ImageMagick if available, otherwise create minimal PNG
if command -v convert &> /dev/null; then
    convert -size 48x48 xc:"#6200EE" app/src/main/res/mipmap-mdpi/ic_launcher.png
    convert -size 48x48 xc:"#6200EE" app/src/main/res/mipmap-mdpi/ic_launcher_round.png
    convert -size 72x72 xc:"#6200EE" app/src/main/res/mipmap-hdpi/ic_launcher.png
    convert -size 72x72 xc:"#6200EE" app/src/main/res/mipmap-hdpi/ic_launcher_round.png
    convert -size 96x96 xc:"#6200EE" app/src/main/res/mipmap-xhdpi/ic_launcher.png
    convert -size 96x96 xc:"#6200EE" app/src/main/res/mipmap-xhdpi/ic_launcher_round.png
    convert -size 144x144 xc:"#6200EE" app/src/main/res/mipmap-xxhdpi/ic_launcher.png
    convert -size 144x144 xc:"#6200EE" app/src/main/res/mipmap-xxhdpi/ic_launcher_round.png
    convert -size 192x192 xc:"#6200EE" app/src/main/res/mipmap-xxxhdpi/ic_launcher.png
    convert -size 192x192 xc:"#6200EE" app/src/main/res/mipmap-xxxhdpi/ic_launcher_round.png
    echo "Launcher icons created using ImageMagick"
else
    echo "ImageMagick not found. Creating minimal PNG files..."
    # Create minimal valid PNG files using Python if available
    python3 << 'EOF'
from PIL import Image
import os

sizes = {
    'mdpi': 48,
    'hdpi': 72,
    'xhdpi': 96,
    'xxhdpi': 144,
    'xxxhdpi': 192
}

color = (98, 0, 238)  # #6200EE

for density, size in sizes.items():
    dir_path = f'app/src/main/res/mipmap-{density}'
    os.makedirs(dir_path, exist_ok=True)
    
    img = Image.new('RGB', (size, size), color)
    img.save(f'{dir_path}/ic_launcher.png')
    img.save(f'{dir_path}/ic_launcher_round.png')
    
print("Launcher icons created using Python PIL")
EOF
    if [ $? -ne 0 ]; then
        echo "Python PIL not available. Please install ImageMagick or Pillow, or manually create icon files."
        echo "You can also use Android Studio's Image Asset Studio to generate proper icons."
    fi
fi

