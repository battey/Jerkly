#!/usr/bin/env python3
"""
Create minimal launcher icon PNG files for Android app.
These are simple solid color placeholders - replace with proper icons later.
"""

from PIL import Image
import os

# Icon sizes for different densities
sizes = {
    'mdpi': 48,
    'hdpi': 72,
    'xhdpi': 96,
    'xxhdpi': 144,
    'xxxhdpi': 192
}

# Purple color matching the app theme (#6200EE)
color = (98, 0, 238)

print("Creating launcher icons...")

for density, size in sizes.items():
    dir_path = f'app/src/main/res/mipmap-{density}'
    os.makedirs(dir_path, exist_ok=True)
    
    # Create solid color icon
    img = Image.new('RGB', (size, size), color)
    
    # Save both regular and round icons (same image for now)
    img.save(f'{dir_path}/ic_launcher.png')
    img.save(f'{dir_path}/ic_launcher_round.png')
    
    print(f"  Created {density} icons ({size}x{size})")

print("Done! Launcher icons created successfully.")
print("Note: These are placeholder icons. Replace with proper designs using Android Studio's Image Asset Studio.")

