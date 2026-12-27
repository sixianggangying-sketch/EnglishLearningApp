#!/usr/bin/env python3
"""Validate the app's bundled course data without Android/Gradle dependencies."""
from __future__ import annotations
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
COURSES = ROOT / "app" / "src" / "main" / "assets" / "courses"
EXPECTED = {"beginner.json": 20, "daily_travel.json": 25}
all_ids: set[str] = set()
errors: list[str] = []
summary: list[tuple[str, int, int, int]] = []

for filename, expected_count in EXPECTED.items():
    path = COURSES / filename
    if not path.is_file():
        errors.append(f"Missing course file: {path}")
        continue
    try:
        data = json.loads(path.read_text(encoding="utf-8"))
    except Exception as exc:
        errors.append(f"Invalid JSON in {filename}: {exc}")
        continue
    lessons = data.get("lessons")
    if not isinstance(lessons, list):
        errors.append(f"{filename}: 'lessons' must be an array")
        continue
    if len(lessons) != expected_count:
        errors.append(f"{filename}: expected {expected_count} lessons, found {len(lessons)}")
    item_count = practice_count = 0
    for index, lesson in enumerate(lessons):
        label = f"{filename} lesson[{index}]"
        for field in ("id", "title", "goal"):
            if not str(lesson.get(field, "")).strip():
                errors.append(f"{label}: missing {field}")
        if not str(lesson.get("review") or lesson.get("notes") or "").strip():
            errors.append(f"{label}: missing review guidance/notes")
        lesson_id = str(lesson.get("id", ""))
        if lesson_id in all_ids:
            errors.append(f"Duplicate lesson id: {lesson_id}")
        all_ids.add(lesson_id)
        items = lesson.get("items", lesson.get("dialogues", []))
        if not isinstance(items, list) or not items:
            errors.append(f"{label}: no learning items/dialogues")
        else:
            item_count += len(items)
        for q_index, question in enumerate(lesson.get("practice", [])):
            practice_count += 1
            options = question.get("options", [])
            answer = question.get("answer")
            if not isinstance(options, list) or len(options) < 2:
                errors.append(f"{label} practice[{q_index}]: needs at least 2 options")
            elif answer not in options:
                errors.append(f"{label} practice[{q_index}]: answer is not one of the options")
            if not str(question.get("question", "")).strip():
                errors.append(f"{label} practice[{q_index}]: empty question")
            if not str(question.get("explanation", "")).strip():
                errors.append(f"{label} practice[{q_index}]: missing explanation")
    summary.append((filename, len(lessons), item_count, practice_count))

# The alphabet course must cover all 26 English letters.
beginner_path = COURSES / "beginner.json"
if beginner_path.exists():
    try:
        beginner = json.loads(beginner_path.read_text(encoding="utf-8"))
        symbols = {
            str(item.get("symbol", "")).strip()[:1].upper()
            for lesson in beginner.get("lessons", [])
            for item in lesson.get("items", [])
        }
        missing = sorted(set("ABCDEFGHIJKLMNOPQRSTUVWXYZ") - symbols)
        if missing:
            errors.append("Beginner alphabet coverage missing: " + ", ".join(missing))
    except Exception:
        pass

if errors:
    print("COURSE VALIDATION FAILED")
    for error in errors:
        print(" -", error)
    raise SystemExit(1)

print("COURSE VALIDATION PASSED")
for filename, lessons, items, practices in summary:
    print(f"{filename}: {lessons} lessons, {items} learning items, {practices} practice questions")
print(f"Unique lesson IDs: {len(all_ids)}")
