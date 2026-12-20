#!/usr/bin/env python3
"""Generates a printable customer QR Code poster PNG pointing to the direct APK download URL."""
import sys
import qrcode
from PIL import Image, ImageDraw, ImageFont


def load_font(size: int):
    for path in (
        "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
        "/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf",
    ):
        try:
            return ImageFont.truetype(path, size)
        except Exception:
            continue
    return ImageFont.load_default()


def main():
    if len(sys.argv) < 2:
        sys.exit(1)
    url = sys.argv[1].strip()
    out_path = sys.argv[2] if len(sys.argv) > 2 else "KhushiBeautyParlour-Download-QR.png"

    qr = qrcode.QRCode(
        version=None,
        error_correction=qrcode.constants.ERROR_CORRECT_M,
        box_size=16,
        border=3,
    )
    qr.add_data(url)
    qr.make(fit=True)
    qr_img = qr.make_image(fill_color="#1E1A1D", back_color="white").convert("RGB")
    qr_size = 640
    qr_img = qr_img.resize((qr_size, qr_size), Image.NEAREST)

    w, h = 900, 1100
    poster = Image.new("RGB", (w, h), "#FFF7F9")
    draw = ImageDraw.Draw(poster)
    draw.rounded_rectangle([24, 24, w - 24, h - 24], radius=36, outline="#D81B60", width=8)
    draw.rounded_rectangle([70, 56, w - 70, 162], radius=24, fill="#D81B60")

    title_font = load_font(40)
    sub_font = load_font(28)
    hint_font = load_font(22)

    draw.text((w // 2, 109), "KHUSHI BEAUTY PARLOUR", fill="white", font=title_font, anchor="mm")
    draw.text((w // 2, 208), "Scan QR to Download & Install App", fill="#1E1A1D", font=sub_font, anchor="mm")

    qr_x = (w - qr_size) // 2
    qr_y = 250
    draw.rounded_rectangle(
        [qr_x - 20, qr_y - 20, qr_x + qr_size + 20, qr_y + qr_size + 20],
        radius=24,
        fill="white",
        outline="#E5B4C2",
        width=5,
    )
    poster.paste(qr_img, (qr_x, qr_y))

    draw.text((w // 2, 954), "1. Scan with Camera / Google Lens -> APK Downloads", fill="#4A3B40", font=hint_font, anchor="mm")
    draw.text((w // 2, 996), "2. Tap downloaded APK & press Install", fill="#4A3B40", font=hint_font, anchor="mm")
    draw.text((w // 2, 1036), "(If 'package conflict' appears, uninstall old app once)", fill="#8E6E78", font=load_font(18), anchor="mm")

    poster.save(out_path)
    print(f"Generated {out_path} for {url}")


if __name__ == "__main__":
    main()
