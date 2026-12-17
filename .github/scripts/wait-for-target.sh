#!/usr/bin/env bash
# 공용 서버 상태를 확인하고, 정각 데이터 초기화 구간을 피해서 테스트를 시작한다.
# - Toolshop은 매시간 모든 사용자 데이터를 지운다(개인정보 처리방침). 초기화 중에는 API가 500을 돌려준다.
# - 그래서 매시 58분~07분에는 시작하지 않고, API가 연속 3번 정상 응답할 때까지 기다린다.
set -euo pipefail
API_URL="$1"

minute=$((10#$(date -u +%M)))
if (( minute >= 58 || minute < 8 )); then
  wait_min=$(( (68 - minute) % 60 ))
  echo "정각 데이터 초기화 구간(매시 58~07분) → ${wait_min}분 대기"
  sleep $(( wait_min * 60 ))
fi

ok=0
for attempt in $(seq 1 30); do
  if curl -fsS -m 10 "$API_URL/status" > /dev/null && curl -fsS -m 10 "$API_URL/products?page=1" > /dev/null; then
    ok=$((ok + 1))
    echo "상태 확인 ${attempt}: 정상 (${ok}/3)"
    if (( ok >= 3 )); then exit 0; fi
  else
    ok=0
    echo "상태 확인 ${attempt}: 비정상 → 10초 후 재확인"
  fi
  sleep 10
done
echo "대상 서버가 5분 동안 안정되지 않음 → 테스트를 시작하지 않음"
exit 1
