#!/usr/bin/env bash
# PreToolUse 훅: 스킬 디렉터리의 Python 스크립트를 단일 명령으로 실행하는 경우만 허용한다.
command=$(jq -r '.tool_input.command // empty')
pattern='^python3 \.claude/skills/[a-z0-9-]+/scripts/[a-z0-9_]+\.py( [^;&|$`<>()\\]*)?$'
if [[ "$command" == *$'\n'* || ! "$command" =~ $pattern ]]; then
  echo "Blocked: only 'python3 .claude/skills/<skill>/scripts/<file>.py <args>' without shell metacharacters is allowed." >&2
  exit 2
fi
exit 0
