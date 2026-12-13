"""Index Compose calls in a Mochy checkout. Usage: python3 tools/mochy_motion.py /path/to/Mochy-Music"""
import csv
import re
import sys
from pathlib import Path

root = Path(sys.argv[1]) / "app/src/main"
calls = re.compile(
    r"\b(animate\w*|Animatable|Animated\w*|Crossfade|updateTransition|remember\w*Transition|"
    r"spring|tween|keyframes\w*|snap|infiniteRepeatable|repeatable|fadeIn|fadeOut|scaleIn|scaleOut|"
    r"expand\w*|shrink\w*|slide\w*|withFrame\w+|graphicsLayer|[pP]rogressiveBlur\w*|PageWipe|"
    r"press3D|ValueAnimator|ObjectAnimator|Lottie\w*|startAnimation|flingBehavior|blur|renderEffect|"
    r"CubicBezierEasing|smoothFrames|rememberSplineBasedDecay|exponentialDecay|drawWithContent|"
    r"drawWithCache|LaunchedEffectMotion|rememberAnimated\w+|remember\w+Motion|springSpec)"
    r"\b(?=\s*(?:<[^>\n]+>)?\s*[({]|(?<=renderEffect)\s*=)"
)
areas = {
    "Lyrics": "Lời bài hát", "Queue": "Hàng đợi", "NavPill": "Điều hướng",
    "AppNavigation": "Điều hướng", "HeroCarousel": "Trang chủ", "Morphing": "MiniPlayer và trình phát",
    "PageWipe": "Trang chủ và trình phát", "player/": "Trình phát", "home/": "Trang chủ",
    "search/": "Tìm kiếm", "library/": "Thư viện", "settings/": "Cài đặt",
    "widget": "Widget", "component/": "Thành phần dùng chung",
}
rows = []
for path in sorted(root.rglob("*.kt")):
    relative = path.relative_to(root).as_posix()
    area = next((v for k, v in areas.items() if k.lower() in relative.lower()), path.parent.name)
    function = "—"
    lines = path.read_text().splitlines()
    for i, raw in enumerate(lines, 1):
        line = raw.strip().split("//")[0]
        if line.startswith(("*", "import ", "/*")):
            continue
        name = re.search(r"\bfun\s+(?:<[^>]+>\s+)?(?:[\w.<>?]+\.)?(\w+)\s*\(", line)
        if name:
            function = name[1]
        for hit in calls.finditer(line):
            expr = line[hit.start():]
            for extra in lines[i:i+8]:
                if expr.count("(") <= expr.count(")"):
                    break
                expr += " " + extra.strip()
            rows.append([area, path.stem, function, relative, i, hit[1], expr[:360]])
for path in sorted((root / "res/anim").glob("*.xml")):
    lines = path.read_text().splitlines()
    for i, line in enumerate(lines, 1):
        if line.strip().startswith(("<alpha", "<translate", "<scale", "<rotate")):
            rows.append(["Widget", path.stem, "—", path.relative_to(root).as_posix(), i,
                         line.strip()[1:], " ".join(x.strip() for x in lines[i-1:i+4])])
with Path("docs/mochy-motion.csv").open("w", newline="") as output:
    writer = csv.writer(output, lineterminator="\n")
    writer.writerow(["Khu vực", "Thành phần", "Hàm gần nhất", "Tệp trong app/src/main", "Dòng", "API", "Biểu thức"])
    writer.writerows(rows)
print(len(rows), len(set(r[3] for r in rows)))
