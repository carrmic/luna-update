from PIL import Image, ImageDraw, ImageFont

BG = (12, 16, 28)
ORANGE = (255, 153, 0)
WHITE = (240, 244, 252)
MUTED = (170, 182, 205)

def mark(draw, cx, cy, r):
    draw.rounded_rectangle([cx - r, cy - r, cx + r, cy + r], radius=r // 4, outline=ORANGE, width=max(4, r // 8))
    w = max(4, r // 7)
    draw.rectangle([cx - w, cy - r // 2, cx + w, cy + r // 8], fill=ORANGE)
    draw.polygon([(cx - r // 2, cy), (cx + r // 2, cy), (cx, cy + r // 2)], fill=ORANGE)

icon = Image.new("RGB", (512, 512), BG)
d = ImageDraw.Draw(icon)
mark(d, 256, 250, 150)
icon.save(r"res\drawable\ic_launcher.png")

banner = Image.new("RGB", (320, 180), BG)
d = ImageDraw.Draw(banner)
mark(d, 58, 90, 36)
font = ImageFont.truetype(r"C:\Windows\Fonts\arialbd.ttf", 32)
font_small = ImageFont.truetype(r"C:\Windows\Fonts\arial.ttf", 16)
d.text((112, 62), "Luna Update", font=font, fill=WHITE)
d.text((113, 104), "Install the latest version", font=font_small, fill=MUTED)
print("subtitle width", d.textlength("Install the latest version", font=font_small))
banner.save(r"res\drawable\banner.png")
print("art written")
