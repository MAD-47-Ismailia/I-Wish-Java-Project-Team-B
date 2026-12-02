#!/usr/bin/env bash
# Checks the review rules in review-gate.jq. Needs jq.
set -euo pipefail
cd "$(dirname "$0")"

check() { # expected-state reviews-json
  got=$(echo "$2" | jq -r --arg author me --arg head new -f review-gate.jq)
  [ "${got%% *}" = "$1" ] || { echo "FAIL: expected $1, got '$got' for $2"; exit 1; }
}
r() { echo "{\"user\":{\"login\":\"$1\"},\"state\":\"$2\",\"commit_id\":\"$3\"}"; }

check pending "[]"
check pending "[$(r me APPROVED new)]"
check pending "[$(r mate APPROVED old)]"
check pending "[$(r mate COMMENTED new)]"
check success "[$(r mate APPROVED new)]"
check success "[$(r mate APPROVED new),$(r mate COMMENTED new)]"
check success "[$(r mate CHANGES_REQUESTED old),$(r mate APPROVED new)]"
check failure "[$(r mate APPROVED new),$(r other CHANGES_REQUESTED new)]"
check pending "[$(r mate APPROVED new),$(r mate DISMISSED new)]"
echo "review gate rules OK"
