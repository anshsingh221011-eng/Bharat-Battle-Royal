"""
run_all_editor_setup.py — Master Unreal Engine 5.9 Automation Orchestrator
Executes the full setup sequence in dependency order, captures every step result,
writes Saved/Reports/BharatEditorSetupReport.json, and fails loudly on errors.

Usage inside Unreal Editor 5.9 (after compiling BharatBattleRoyaleEditor):
  Tools -> Execute Python Script -> Content/Python/run_all_editor_setup.py
"""
import datetime
import json
import os
import traceback

import bootstrap_project
import build_pbr_materials
import build_training_map
import build_open_world_map
import validate_project_assets
import validate_collisions


def _write_report(report):
    root = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
    report_dir = os.path.join(root, "Saved", "Reports")
    os.makedirs(report_dir, exist_ok=True)
    report_path = os.path.join(report_dir, "BharatEditorSetupReport.json")
    with open(report_path, "w", encoding="utf-8") as f:
        json.dump(report, f, indent=2)
    return report_path


def run_all():
    steps = [
        ("bootstrap_project", bootstrap_project.run),
        ("build_pbr_materials", build_pbr_materials.run),
        ("build_training_map", build_training_map.run),
        ("build_open_world_map", build_open_world_map.run),
    ]
    report = {
        "engineVersion": "5.9",
        "timestampUtc": datetime.datetime.now(datetime.timezone.utc).isoformat(),
        "steps": [],
        "validation": {},
        "totalErrors": 0,
    }

    for name, fn in steps:
        try:
            res = fn()
            report["steps"].append(res)
            report["totalErrors"] += len(res.get("errors", []))
        except Exception as exc:
            report["steps"].append({
                "step": name,
                "created": [],
                "skipped": [],
                "errors": [f"{exc}", traceback.format_exc()],
            })
            report["totalErrors"] += 1

    val = validate_project_assets.validate_data_catalogs()
    report["validation"] = val
    report["totalErrors"] += len(val.get("errors", []))

    col_val = validate_collisions.validate_collisions()
    report["collisionValidation"] = col_val
    report["totalErrors"] += len(col_val.get("errors", []))

    report_path = _write_report(report)
    print(f"[Bharat] Setup report written to: {report_path}")
    if report["totalErrors"] > 0:
        raise RuntimeError(f"Master setup completed with {report['totalErrors']} error(s). See {report_path}.")
    print("[Bharat] Master setup completed cleanly with 0 errors.")
    return report


if __name__ == "__main__":
    run_all()
