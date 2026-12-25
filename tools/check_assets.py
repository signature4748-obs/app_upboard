"""Check the catalog paths used by LocalAssetsDataSource, without Firebase."""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1] / "app/src/main/assets"


def read(path, kind):
    data = json.loads(path.read_text(encoding="utf-8"))
    if not isinstance(data, kind) or not data:
        raise ValueError(f"{path.name} must be a nonempty {kind.__name__}")
    return data


def check(root):
    for name in ("syllabus", "model_papers", "seed_quizzes"):
        rows = read(root / f"{name}.json", list)
        print(name, len(rows))
    for name in ("chapter_bank", "ncert"):
        folder = root / name
        index = read(folder / "index.json", dict)
        files = {p.stem for p in folder.glob("*.json") if p.name != "index.json"}
        missing = sorted(index.keys() - files)
        extra = sorted(files - index.keys())
        if missing or extra:
            raise ValueError(f"{name}: missing={missing}, unindexed={extra}")
        print(name, len(files))


if __name__ == "__main__":
    check(ROOT)
