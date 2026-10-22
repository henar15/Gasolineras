"""PreToolUse guard for the gasolineras-worker subagent.

Blocks what AGENTS.md forbids without an explicit user order (git mutations, PRs, workflow runs) and Gradle runs that
do not take the shared lock. Exit code 2 blocks the call and sends the message on stderr back to the agent.
"""
import json
import re
import sys

GIT_FORBIDDEN = re.compile(
    r"\bgit\s+(?:-C\s+\S+\s+)?(?:push|merge|pull|rebase|reset|stash|cherry-pick|clean|branch\s+-[dD]|worktree\s+remove)\b"
)
GH_FORBIDDEN = re.compile(r"\bgh\s+(?:pr\s+(?:create|merge|edit|close)|workflow\s+run|release\s+create)\b")
GRADLE = re.compile(r"(?:\./|\b)gradlew\b")
LOCK_NAME = "gasolineras-gradle.lock"


def check(command: str) -> str | None:
    if GIT_FORBIDDEN.search(command):
        return (
            "Bloqueado: AGENTS.md §9 prohíbe push, merge, pull, rebase, reset, stash y similares sin orden expresa "
            "del usuario. Solo `git add` de ficheros concretos y commits locales; cuéntalo en el informe."
        )
    if GH_FORBIDDEN.search(command):
        return "Bloqueado: abrir o mergear PRs y lanzar workflows exige orden expresa del usuario; déjalo para el informe."
    if GRADLE.search(command) and LOCK_NAME not in command:
        return (
            "Bloqueado: Gradle va siempre con el candado de este PC. Usa: "
            'L="$(cygpath -u "$TEMP")/gasolineras-gradle.lock"; until mkdir "$L" 2>/dev/null; do sleep 20; done; '
            "./gradlew <tareas> --console=plain -q 2>&1 | tail -30; rmdir \"$L\""
        )
    return None


def main() -> int:
    try:
        payload = json.load(sys.stdin)
    except json.JSONDecodeError:
        return 0
    command = (payload.get("tool_input") or {}).get("command") or ""
    message = check(command)
    if message is None:
        return 0
    print(message, file=sys.stderr)
    return 2


if __name__ == "__main__":
    sys.exit(main())
