#!/usr/bin/env python3
"""Exercise the exact SQL in the Room 1→2 migration against a populated v1 SQLite DB."""
from __future__ import annotations

import json
import re
import sqlite3
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "app/src/main/java/com/inshirah/app/data/local/InshirahDatabase.kt"


def fail(message: str) -> None:
    raise RuntimeError(message)


def migration_sql(source: str) -> list[str]:
    match = re.search(
        r"private val MIGRATION_1_2\s*=\s*object\s*:\s*Migration\(1,\s*2\)\s*\{(?P<body>.*?)\n\s*\}",
        source,
        re.S,
    )
    if not match:
        fail("Room MIGRATION_1_2 block was not found")

    body = match.group("body")
    statements: list[str] = []
    cursor = 0
    while True:
        call_start = body.find("database.execSQL(", cursor)
        if call_start < 0:
            break
        expression_start = call_start + len("database.execSQL(")
        depth = 1
        in_string = False
        escaped = False
        index = expression_start
        while index < len(body) and depth > 0:
            character = body[index]
            if in_string:
                if escaped:
                    escaped = False
                elif character == "\\":
                    escaped = True
                elif character == '"':
                    in_string = False
            else:
                if character == '"':
                    in_string = True
                elif character == "(":
                    depth += 1
                elif character == ")":
                    depth -= 1
            index += 1
        if depth != 0:
            fail("Unclosed database.execSQL call in Room migration")
        expression = body[expression_start:index - 1]
        literals = re.findall(r'"((?:\\.|[^"\\])*)"', expression)
        if not literals:
            fail("A migration execSQL call does not contain a Kotlin string literal")
        statements.append("".join(json.loads(f'"{literal}"') for literal in literals))
        cursor = index
    return statements


def main() -> int:
    source = SOURCE.read_text(encoding="utf-8")
    statements = migration_sql(source)
    expected_tables = {"adhkar_favorites", "tasbih_counters"}
    actual_tables = set()
    for statement in statements:
        table = re.search(r"CREATE TABLE IF NOT EXISTS `([^`]+)`", statement)
        if not table:
            fail(f"Unexpected Room migration statement: {statement}")
        actual_tables.add(table.group(1))
    if actual_tables != expected_tables:
        fail(f"Room migration tables mismatch: expected {expected_tables}, got {actual_tables}")

    connection = sqlite3.connect(":memory:")
    try:
        connection.executescript(
            """
            CREATE TABLE `personal_vault` (
                `id` INTEGER NOT NULL,
                `encryptedPayload` BLOB NOT NULL,
                PRIMARY KEY(`id`)
            );
            CREATE TABLE `adhkar_progress` (
                `dayKey` TEXT NOT NULL,
                `zikrId` INTEGER NOT NULL,
                `count` INTEGER NOT NULL,
                PRIMARY KEY(`dayKey`, `zikrId`)
            );
            CREATE TABLE `storage_migrations` (
                `key` TEXT NOT NULL,
                `completedAtEpochMillis` INTEGER NOT NULL,
                PRIMARY KEY(`key`)
            );
            INSERT INTO personal_vault(id, encryptedPayload) VALUES(1, X'010203');
            INSERT INTO adhkar_progress(dayKey, zikrId, count) VALUES('2026-12-20', 11, 17);
            INSERT INTO storage_migrations(`key`, completedAtEpochMillis)
                VALUES('legacy_shared_preferences_v1', 123456);
            """
        )

        for statement in statements:
            connection.execute(statement)

        if connection.execute("SELECT encryptedPayload FROM personal_vault WHERE id = 1").fetchone() != (b"\x01\x02\x03",):
            fail("The Room migration did not preserve the existing encrypted personal vault row")
        if connection.execute(
            "SELECT count FROM adhkar_progress WHERE dayKey = '2026-12-20' AND zikrId = 11"
        ).fetchone() != (17,):
            fail("The Room migration did not preserve historical adhkar progress")
        if connection.execute("SELECT COUNT(*) FROM storage_migrations").fetchone() != (1,):
            fail("The Room migration modified the legacy migration marker")

        connection.execute(
            "INSERT INTO adhkar_favorites(zikrId, createdAtEpochMillis) VALUES(11, 123456)"
        )
        connection.execute(
            "INSERT INTO tasbih_counters(id, title, targetCount, currentCount, createdAtEpochMillis, updatedAtEpochMillis, isBuiltIn) "
            "VALUES(1, 'سُبْحَانَ اللهِ', 33, 0, 123456, 123456, 1)"
        )
        connection.execute(
            "UPDATE tasbih_counters SET currentCount = currentCount + 1 WHERE id = 1"
        )
        if connection.execute("SELECT COUNT(*) FROM adhkar_favorites").fetchone() != (1,):
            fail("Favorites table cannot store a favorite row")
        if connection.execute("SELECT currentCount FROM tasbih_counters WHERE id = 1").fetchone() != (1,):
            fail("Tasbih table cannot persist a counter update")
    finally:
        connection.close()

    print("Room v1→v2 migration smoke test passed: existing vault/progress/migration rows preserved; favorites and Tasbih tables usable")
    return 0


if __name__ == "__main__":
    try:
        raise SystemExit(main())
    except (OSError, RuntimeError, sqlite3.Error) as error:
        print(f"ROOM MIGRATION CHECK FAILED: {error}", file=sys.stderr)
        raise SystemExit(1)
