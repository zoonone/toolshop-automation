#!/usr/bin/env bash
# CI 안에서 Toolshop(정상 또는 버그 버전)을 띄우고, DB를 초기 데이터로 채운 뒤 화면·API가 응답할 때까지 기다린다.
set -euo pipefail
export SPRINT="$1"   # sprint5 | sprint5-with-bugs
COMPOSE="docker compose -f docker/toolshop-compose.yml"

$COMPOSE up -d --quiet-pull

echo "DB 초기화(migrate:fresh --seed)"
for attempt in $(seq 1 24); do
  if $COMPOSE exec -T laravel-api php artisan migrate:fresh --seed --force > /tmp/seed.log 2>&1; then
    echo "DB 초기화 완료 (${attempt}회차)"; break
  fi
  if (( attempt == 24 )); then cat /tmp/seed.log; exit 1; fi
  sleep 5
done

echo "화면(ng serve)과 API 응답 대기"
for attempt in $(seq 1 60); do
  if curl -fsS -m 5 http://localhost:8091/status > /dev/null && curl -fsS -m 5 http://localhost:4200 > /dev/null; then
    echo "Toolshop(${SPRINT}) 준비 완료"; exit 0
  fi
  sleep 5
done
$COMPOSE ps; $COMPOSE logs --tail 50 angular-ui web laravel-api
exit 1
