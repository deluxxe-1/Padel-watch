import os
import subprocess
import sys
import shutil

src_img = "/home/deluxxe/.gemini/antigravity/brain/dce8fda8-611c-48a5-ab5f-6fd5bfbc8bf1/padel_watch_logo_1774276040471.png"
res_dir = "/home/deluxxe/Documents/Padel-watch/app/src/main/res"

# Clean anydpi folders
for d in ["mipmap-anydpi-v26", "mipmap-anydpi-v33"]:
    dp = os.path.join(res_dir, d)
    if os.path.exists(dp):
        shutil.rmtree(dp)
        print(f"Removed {d}")

sizes = {
    "mipmap-mdpi": 48,
    "mipmap-hdpi": 72,
    "mipmap-xhdpi": 96,
    "mipmap-xxhdpi": 144,
    "mipmap-xxxhdpi": 192,
}

for folder, size in sizes.items():
    folder_path = os.path.join(res_dir, folder)
    os.makedirs(folder_path, exist_ok=True)
    
    out_path = os.path.join(folder_path, "ic_launcher.png")
    out_round_path = os.path.join(folder_path, "ic_launcher_round.png")
    
    # Check if PIL is available
    try:
        from PIL import Image
        with Image.open(src_img) as img:
            resized_img = img.resize((size, size), Image.Resampling.LANCZOS)
            resized_img.save(out_path)
            resized_img.save(out_round_path)
        print(f"Generated {folder} using PIL")
    except ImportError:
        # Fallback to ffmpeg
        subprocess.run(["ffmpeg", "-y", "-v", "quiet", "-i", src_img, "-vf", f"scale={size}:{size}", out_path])
        shutil.copy(out_path, out_round_path)
        print(f"Generated {folder} using ffmpeg")
