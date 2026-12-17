"""Surefire XML 리포트를 읽어 GitHub Actions 잡 요약(Markdown)을 만든다."""
import glob
import sys
import xml.etree.ElementTree as ET

title = sys.argv[1] if len(sys.argv) > 1 else "results"
rows, totals = [], {"passed": 0, "failed": 0, "skipped": 0}

for path in sorted(glob.glob("target/surefire-reports/TEST-*.xml")):
    for case in ET.parse(path).getroot().iter("testcase"):
        name = case.get("name", "")
        if case.find("failure") is not None or case.find("error") is not None:
            status = "failed"
        elif case.find("skipped") is not None:
            status = "skipped"
        else:
            status = "passed"
        totals[status] += 1
        rows.append((status, case.get("classname", "").split(".")[-1], name))

icon = {"passed": "✅", "failed": "❌", "skipped": "⏭️"}
print(f"### {title}")
print(f"통과 {totals['passed']} · 실패 {totals['failed']} · 건너뜀 {totals['skipped']}\n")
print("| 결과 | 클래스 | 테스트 |")
print("|---|---|---|")
for status, cls, name in rows:
    print(f"| {icon[status]} | {cls} | {name} |")
