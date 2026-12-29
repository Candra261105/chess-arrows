"""Build unpacked MV3 extensions and installable development archives."""
from pathlib import Path
from zipfile import ZipFile, ZIP_DEFLATED
import json
import shutil

root = Path(__file__).resolve().parents[1]
for name in ("chromium", "firefox"):
    out = root / "target" / name
    out.mkdir(parents=True, exist_ok=True)
    manifest = json.loads((root / "extension/manifest.json").read_text())
    if name == "firefox":
        manifest["background"] = {"scripts": ["engine.js"]}
        manifest["browser_specific_settings"] = {"gecko": {
            "id": "chess-arrows@candra261105.github.io",
            "data_collection_permissions": {"required": ["none"]},
        }}
    (out / "manifest.json").write_text(json.dumps(manifest, indent=2))
    files = ["extension/board.js", "extension/engine.js", "docs/chess.wasm", "LICENSE"]
    with ZipFile(out.parent / f"Chess-Arrows-{name}.zip", "w", ZIP_DEFLATED) as package:
        package.write(out / "manifest.json", "manifest.json")
        for src in files:
            copy = shutil.copy(root / src, out)
            package.write(copy, Path(copy).name)
