"""GitHub iş özetini yalnızca bu Maven çalıştırmasının XML verilerinden üret."""

import os
import sys
import xml.etree.ElementTree as ET
from collections import Counter
from pathlib import Path


def counts(path):
    suite = ET.parse(path).getroot()
    cases = suite.findall("testcase")
    if suite.tag != "testsuite" or len(cases) != int(suite.attrib["tests"]):
        raise ValueError("Test sayısı tutarsız")
    result = Counter(total=len(cases))
    for tag, attribute in (("failure", "failures"), ("error", "errors"), ("skipped", "skipped")):
        result[tag] = sum(case.find(tag) is not None for case in cases)
        if result[tag] != int(suite.attrib[attribute]):
            raise ValueError("Test durumu tutarsız")
    return result


def print_row(label, result):
    passed = result["total"] - result["failure"] - result["error"] - result["skipped"]
    print(f"| {label} | {result['total']} | {passed} | {result['failure']} | "
          f"{result['error']} | {result['skipped']} |")


def main():
    start = (Path(os.environ["RUNNER_TEMP"]) / "verify-start").stat().st_mtime_ns
    groups = {"Birim": 30, "Spring Context": 1, "Entegrasyon": 25, "Selenium": 14}
    results = {group: Counter() for group in groups}
    issues = []
    stale = False
    for folder, default, special, alternate in (
        ("surefire-reports", "Birim", "MenusafeApplicationTests", "Spring Context"),
        ("failsafe-reports", "Entegrasyon", "MenuSafeE2EIT", "Selenium"),
    ):
        for path in (Path("target") / folder).glob("TEST-*.xml"):
            group = alternate if path.stem.endswith("." + special) else default
            if path.stat().st_mtime_ns < start:
                stale = True
                issues.append(f"{group} için eski XML sayım dışı bırakıldı.")
                continue
            try:
                results[group].update(counts(path))
            except (OSError, ET.ParseError, ValueError, KeyError):
                issues.append(f"{group} için okunamayan veya tutarsız XML var.")
                continue
            if not path.with_name(path.stem.removeprefix("TEST-") + ".txt").is_file():
                issues.append(f"{group} metin raporu eksik.")

    print("## Doğrulanan test kayıtları\n")
    print("| Grup | Toplam | Geçti | Başarısız | Hata | Atlandı |")
    print("|---|---:|---:|---:|---:|---:|")
    total = Counter()
    for group, minimum in groups.items():
        result = results[group]
        if result["total"]:
            print_row(group, result)
            total.update(result)
        if result["total"] < minimum:
            issues.append(f"{group} raporları eksik. Beklenen en az {minimum} test.")
    if total["total"]:
        print_row("Toplam", total)
    if total["failure"] or total["error"] or total["skipped"]:
        issues.append("Başarısız, hatalı veya atlanan test var.")

    print("\n### JaCoCo\n")
    if os.environ["MAVEN_RESULT"] != "success":
        print("Maven doğrulaması tamamlanamadı. Mevcut kapsam yalnızca kısmi olabilir.")
    for name in ("index.html", "jacoco.xml", "jacoco.csv"):
        path = Path("target/site/jacoco") / name
        if not path.is_file() or not path.stat().st_size:
            issues.append(f"JaCoCo {name} eksik veya boş.")
        elif path.stat().st_mtime_ns < start:
            stale = True
            issues.append(f"JaCoCo {name} güncel değil.")
        elif name == "jacoco.xml":
            try:
                root = ET.parse(path).getroot()
                for kind, label in (("LINE", "Satır"), ("BRANCH", "Dal"), ("METHOD", "Metot")):
                    counter = root.find(f"counter[@type='{kind}']")
                    if counter is None:
                        raise ValueError("Sayaç eksik")
                    covered = int(counter.attrib["covered"])
                    size = covered + int(counter.attrib["missed"])
                    print(f"- {label} kapsamı %{100 * covered / size:.2f} ({covered}/{size})")
            except (OSError, ET.ParseError, ValueError, KeyError, ZeroDivisionError):
                issues.append("JaCoCo XML okunamadı veya sayaçları eksik.")

    available = total["total"] > 0 and not stale
    with open(os.environ["GITHUB_OUTPUT"], "a", encoding="utf-8") as output:
        print(f"available={str(available).lower()}", file=output)
    if issues:
        print("\n### Uyarılar\n")
        for issue in dict.fromkeys(issues):
            print(f"- {issue}")
        if not available:
            print("- Güncel ve okunabilir test verisi doğrulanamadığı için ajan çalıştırılmayacak.")
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
