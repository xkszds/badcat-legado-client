#!/usr/bin/env python3
"""Select a small, deterministic set of public Legado novel sources for Kotlin E2E tests.

The downloaded upstream collections are temporary CI inputs. This script does not
commit or publish their source JSON; it emits at most 16 static-rule source records.
"""
import ast
import json
import re
import sys
from pathlib import Path
from urllib.parse import urlsplit

MAX_SOURCES = 16
MAX_OUTPUT_BYTES = 4 * 1024 * 1024
DYNAMIC_MARKERS = ("<js>", "</js>", "@js:", "java.ajax", "webview")
ALLOWED_TEMPLATE = re.compile(r"\{\{(?:key|page)\}\}", re.I)


def as_rule(value):
    if isinstance(value, dict):
        return value
    if isinstance(value, str):
        try:
            parsed = json.loads(value)
            return parsed if isinstance(parsed, dict) else {}
        except Exception:
            return {}
    return {}


def has_valid_header(source):
    """Match SourceRequestFactory's JSON-object-of-string-values contract."""
    raw = source.get("header")
    if raw is None or raw == "":
        return True
    if not isinstance(raw, str):
        return False
    try:
        parsed = json.loads(raw)
    except (TypeError, ValueError):
        return False
    return isinstance(parsed, dict) and all(
        isinstance(key, str) and isinstance(value, str)
        for key, value in parsed.items()
    )


def is_static_source(source):
    if not has_valid_header(source):
        return False
    if source.get("enabled") is False or source.get("bookSourceType", 0) != 0:
        return False
    base = source.get("bookSourceUrl")
    search = source.get("searchUrl")
    if not isinstance(base, str) or not base.startswith(("http://", "https://")) or "#" in base:
        return False
    if not isinstance(search, str) or not search.strip():
        return False
    if any(marker in search.lower() for marker in DYNAMIC_MARKERS):
        return False
    # Only the ordinary key/page placeholders are allowed in this first batch.
    stripped = ALLOWED_TEMPLATE.sub("", search)
    if "{{" in stripped or "}}" in stripped:
        return False
    if source.get("mainJs") or source.get("jsLib") or source.get("loginUrl") or source.get("loginCheckJs"):
        return False
    if source.get("webView") is True:
        return False
    if "大厂正版" in str(source.get("bookSourceGroup", "")):
        return False
    rules = {
        "search": as_rule(source.get("ruleSearch")),
        "info": as_rule(source.get("ruleBookInfo")),
        "toc": as_rule(source.get("ruleToc")),
        "content": as_rule(source.get("ruleContent")),
    }
    required = (
        ("search", "bookList"), ("search", "name"), ("search", "bookUrl"),
        ("info", "name"), ("toc", "chapterList"), ("toc", "chapterName"),
        ("toc", "chapterUrl"), ("content", "content"),
    )
    if any(not rules[section].get(field) for section, field in required):
        return False
    # Avoid knowingly retired/test entries; never rewrite their URLs or rules.
    description = " ".join(str(source.get(k, "")) for k in ("bookSourceName", "bookSourceGroup", "bookSourceComment")).lower()
    if any(word in description for word in ("已失效", "搜索失效", "已下线", "测试源", "dead source", "成人", "色情", "情色", "porn")):
        return False
    # Keep this initial sweep focused on deterministic static rules; JS and
    # browser-dependent sources will be a separate compatibility batch.
    serialized_rules = json.dumps(rules, ensure_ascii=False).lower()
    if any(marker in serialized_rules for marker in DYNAMIC_MARKERS):
        return False
    host = urlsplit(base).hostname
    return bool(host)


def self_test():
    assert has_valid_header({"header": ""})
    assert has_valid_header({"header": "{\"User-Agent\": \"Mozilla/5.0\"}"})
    assert has_valid_header({"header": "{\"X-Test\": \"ok\"}"})
    assert not has_valid_header({"header": "not-json"})
    assert not has_valid_header({"header": "[]"})
    assert not has_valid_header({"header": "{\"X-Test\": 1}"})
    assert not has_valid_header({"header": {"X-Test": "ok"}})
    print("LIVE_CORPUS_SELECTOR_SELF_TEST_PASS")


def main():
    if len(sys.argv) == 2 and sys.argv[1] == "--self-test":
        self_test()
        return
    if len(sys.argv) < 3:
        raise SystemExit("usage: select-live-legado-corpus.py OUTPUT INPUT [INPUT ...]")
    output = Path(sys.argv[1])
    grouped = {}
    seen_hosts = set()
    for filename in sys.argv[2:]:
        raw = Path(filename).read_text(encoding="utf-8-sig")
        data = json.loads(raw)
        if isinstance(data, dict):
            data = [data]
        if not isinstance(data, list):
            print(f"CORPUS_SKIP {filename}: root is not an array")
            continue
        print(f"CORPUS_INPUT {filename}: {len(data)} records")
        for item in data:
            if not isinstance(item, dict) or not is_static_source(item):
                continue
            host = urlsplit(item["bookSourceUrl"]).hostname.lower()
            if host in seen_hosts:
                continue
            seen_hosts.add(host)
            group = str(item.get("bookSourceGroup") or "未分组")
            grouped.setdefault(group, []).append(item)

    # Round-robin source groups so the sample is not just the first 16 entries
    # from one mirror family/category in the upstream file.
    selected = []
    group_names = list(grouped)
    while len(selected) < MAX_SOURCES and any(grouped.values()):
        for group in group_names:
            if grouped[group] and len(selected) < MAX_SOURCES:
                selected.append(grouped[group].pop(0))

    if not selected:
        raise SystemExit("No static, complete novel sources were selected from the public corpora")
    encoded = json.dumps(selected, ensure_ascii=False, separators=(",", ":"))
    if len(encoded.encode("utf-8")) > MAX_OUTPUT_BYTES:
        raise SystemExit("Selected corpus exceeds the 4 MiB safety limit")
    output.parent.mkdir(parents=True, exist_ok=True)
    output.write_text(encoded, encoding="utf-8")
    print(f"CORPUS_SELECTED {len(selected)} unique hosts -> {output} ({len(encoded.encode('utf-8'))} bytes)")
    for index, item in enumerate(selected, 1):
        print(f"CORPUS_SOURCE {index:02d} [{item.get('bookSourceGroup') or '未分组'}] {item.get('bookSourceName')} | {item.get('bookSourceUrl')} | {item.get('searchUrl')}")
        # Keep source rules visible in CI so invalid source syntax is not misreported as an engine defect.
        rules = {
            "search": as_rule(item.get("ruleSearch")),
            "info": as_rule(item.get("ruleBookInfo")),
            "toc": as_rule(item.get("ruleToc")),
            "content": as_rule(item.get("ruleContent")),
        }
        print("CORPUS_SOURCE_RULES " + json.dumps({
            "name": item.get("bookSourceName"),
            "searchUrl": item.get("searchUrl"),
            **rules,
        }, ensure_ascii=False, separators=(",", ":")))


if __name__ == "__main__":
    main()
