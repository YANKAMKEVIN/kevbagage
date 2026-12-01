#!/usr/bin/env python3
"""Icône, écran de démarrage et visuels de Coffre du taxi-brousse, dessinés en SVG puis rendus par Chromium.

    python3 outils/icone.py     # régénère les icônes Android et iOS (déterministe)

L'icône est le visage de Tonton Bouc, le bouc chauffeur mascotte, en très gros plan (le même dessin que
dans le jeu, voir ui/components/Mascot.kt) : pas de texte, lisible à 48 px, sur un fond soleil couchant.
La variante de saison (fin d'année) lui met un bonnet rouge à pompon.
"""
import json
import pathlib
import subprocess
import sys
import tempfile

from PIL import Image

ROOT = pathlib.Path(__file__).resolve().parent.parent
RES = ROOT / "androidApp/src/main/res"
IOS = ROOT / "iosApp/iosApp/Assets.xcassets"
VITRINE = ROOT / "vitrine"

INK = "#3B2314"
FUR = "#EFE2CC"
FUR_DARK = "#A9855E"
MUZZLE = "#FBF4E8"
HORN = "#D9C29A"
HORN_DARK = "#8C6E4C"
CAP = "#3B2A20"
STRIPE = "#2E8A57"
SUN = "#FFC23A"
SUN_DEEP = "#D98A0B"
SUN_LIGHT = "#FFE08A"
CREAM = "#FBF0DA"


def bouc(saison: bool = False) -> str:
    """Tonton Bouc dans un repère de 100 x 100 (mêmes cotes que Mascot.kt, humeur joyeuse), sans le volant."""
    horns = "".join(
        f'<path d="M{50 + d * 12} 26Q{50 + d * 30} 20 {50 + d * 33} 6" stroke="{HORN_DARK}" stroke-width="8.500" fill="none" stroke-linecap="round"/>'
        f'<path d="M{50 + d * 12} 26Q{50 + d * 30} 20 {50 + d * 33} 6" stroke="{HORN}" stroke-width="6" fill="none" stroke-linecap="round"/>'
        for d in (-1, 1)
    )
    ears = "".join(
        f'<g transform="rotate({d * 18} {50 + d * 28} 46)">'
        f'<ellipse cx="{50 + d * 28}" cy="46" rx="12" ry="6" fill="{FUR_DARK}"/>'
        f'<ellipse cx="{50 + d * 28}" cy="46" rx="9" ry="3.500" fill="#E9B9A0"/></g>'
        for d in (-1, 1)
    )
    eyes = "".join(
        f'<circle cx="{x}" cy="43" r="6.200" fill="#fff"/><circle cx="{x}" cy="43.500" r="3.400" fill="{INK}"/>'
        f'<circle cx="{x - 1.2}" cy="42" r="1.200" fill="#fff"/>'
        for x in (40, 60)
    )
    if saison:
        cap = (
            '<path d="M29 28Q31 6 54 8Q70 9 74 18L66 14Q60 20 71 28Z" fill="#C0392B"/>'
            f'<rect x="27" y="23" width="46" height="7" rx="3.500" fill="#fff"/>'
            '<circle cx="70" cy="15" r="4.500" fill="#fff"/>'
        )
    else:
        cap = (
            f'<rect x="29" y="13" width="42" height="15" rx="7" fill="{CAP}"/>'
            f'<rect x="29" y="23" width="42" height="4" rx="1.500" fill="{STRIPE}"/>'
            f'<rect x="27" y="27" width="46" height="4.500" rx="2.200" fill="{INK}"/>'
            f'<circle cx="50" cy="19" r="3.600" fill="{SUN_DEEP}"/><circle cx="50" cy="19" r="2.600" fill="{SUN}"/>'
        )
    return (
        horns
        + ears
        + f'<rect x="27" y="23" width="46" height="56" rx="23" fill="{FUR_DARK}"/>'
        f'<rect x="29" y="25" width="42" height="52" rx="21" fill="{FUR}"/>'
        f'<ellipse cx="50" cy="64" rx="16" ry="12" fill="{MUZZLE}"/>'
        f'<path d="M43 74Q50 96 57 74Z" fill="#F6EEDD" stroke="{FUR_DARK}" stroke-width="1.200"/>'
        f'<ellipse cx="46.250" cy="57.200" rx="1.750" ry="1.200" fill="{INK}"/>'
        f'<ellipse cx="53.750" cy="57.200" rx="1.750" ry="1.200" fill="{INK}"/>'
        '<ellipse cx="35" cy="58.500" rx="4" ry="2.500" fill="#F0782A" opacity=".33"/>'
        '<ellipse cx="65" cy="58.500" rx="4" ry="2.500" fill="#F0782A" opacity=".33"/>'
        + eyes
        + f'<path d="M43 63Q50 71 57 63" stroke="{INK}" stroke-width="2.400" fill="none" stroke-linecap="round"/>'
        + cap
    )


def fond(shape: str) -> str:
    """Fond soleil couchant en dégradé, avec un halo clair derrière Tonton Bouc."""
    return (
        '<defs><radialGradient id="g" cx="50%" cy="42%" r="70%">'
        f'<stop offset="0" stop-color="{SUN_LIGHT}"/><stop offset="1" stop-color="{SUN_DEEP}"/></radialGradient></defs>'
        + shape
    )


def svg(inner: str) -> str:
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100">{inner}</svg>'


def pose(scale: float, saison: bool = False, dy: float = 0.0) -> str:
    """Tonton Bouc centré, à l'échelle [scale] du canevas."""
    off = 50 * (1 - scale)
    return f'<g transform="translate({off} {off + dy}) scale({scale})">{bouc(saison)}</g>'


def icone(saison: bool = False) -> str:
    return svg(fond('<rect width="100" height="100" rx="22" fill="url(#g)"/>') + pose(0.86, saison, 1.5))


def premier_plan() -> str:
    """Icône adaptative : Tonton Bouc dans la zone sûre (66 % du canevas), fond fourni par le système."""
    return svg(pose(0.56, dy=0.8))


def arriere_plan() -> str:
    return svg(fond('<rect width="100" height="100" fill="url(#g)"/>'))


def demarrage() -> str:
    """Écran de démarrage du système : Tonton Bouc seul, dans le disque central du canevas."""
    return svg(pose(0.5, dy=0.8))


def plein(inner_scale: float = 0.78) -> str:
    """Icône iOS : carré plein (le système arrondit les coins)."""
    return svg(fond('<rect width="100" height="100" fill="url(#g)"/>') + pose(inner_scale, dy=1.5))


def rendre(jobs: list[tuple[str, int, pathlib.Path]]) -> None:
    with tempfile.TemporaryDirectory() as tmp:
        plan = []
        for i, (markup, size, out) in enumerate(jobs):
            plan.append({"svg": markup, "taille": size, "sortie": f"{tmp}/{i}.png"})
        spec = pathlib.Path(tmp) / "travaux.json"
        spec.write_text(json.dumps(plan))
        subprocess.run(["node", str(ROOT / "outils/rendre.js"), str(spec)], check=True)
        for i, (_, _, out) in enumerate(jobs):
            out.parent.mkdir(parents=True, exist_ok=True)
            image = Image.open(f"{tmp}/{i}.png").convert("RGBA")
            if out.suffix == ".webp":
                image.save(out, "WEBP", quality=92, method=6)
            elif out.name.startswith("AppIcon"):
                flat = Image.new("RGB", image.size, SUN_DEEP)
                flat.paste(image, mask=image.split()[3])
                flat.save(out, "PNG", optimize=True)
            else:
                image.save(out, "PNG", optimize=True)


DENSITIES = {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}

if __name__ == "__main__":
    jobs = []
    for name, k in DENSITIES.items():
        jobs.append((premier_plan(), round(108 * k), RES / f"mipmap-{name}/ic_launcher_foreground.webp"))
        jobs.append((demarrage(), round(288 * k), RES / f"drawable-{name}/splash_icon.webp"))
    jobs.append((plein(), 1024, IOS / "AppIcon.appiconset/AppIcon-512@2x.png"))
    for i, size in enumerate((200, 400, 600), start=1):
        jobs.append((svg(pose(0.9)), size, IOS / f"Splash.imageset/splash-{i}x.png"))
    jobs.append((icone(), 512, VITRINE / "icone-512.png"))
    jobs.append((icone(), 48, VITRINE / "icone-48.png"))
    jobs.append((icone(saison=True), 512, VITRINE / "icone-saison-512.png"))
    jobs.append((icone(saison=True), 48, VITRINE / "icone-saison-48.png"))
    rendre(jobs)
    print(f"{len(jobs)} images écrites")
