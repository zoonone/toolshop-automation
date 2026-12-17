# Toolshop UI·API 하이브리드 테스트 자동화

처음 보는 외부 커머스 서비스([Practice Software Testing – Toolshop](https://practicesoftwaretesting.com))를 대상으로,
**화면 값과 API 값을 자동으로 대조**하고 그 테스트가 **실제로 결함을 잡는지 버그 버전으로 확인**한 프로젝트입니다.

- 기술: Java 21 · Playwright(UI·API) · JUnit 6 · AssertJ · Maven · GitHub Actions
- 설계서: [docs/test-design.md](docs/test-design.md) · 실행 결과: [docs/results.md](docs/results.md)

## 무엇을 검증하나

| 계층 | 케이스 | 예시 |
|---|---|---|
| UI (정상·버그 버전 공통) | 13 | 검색·정렬, 수량 경계, 장바구니 금액 계산, 결제 4단계 E2E |
| API (정상 버전) | 10 | 계정 잠금 상태 전이(401→423), 장바구니 수량 경계 0·1·99·100, 송장 총액 |
| 하이브리드 (정상 버전) | 4 | API로 만든 장바구니 ↔ 화면 금액, 화면 결제 ↔ 송장 API |

- **계층 간 대조**: 같은 금액을 화면·장바구니 API·송장 API 세 곳에서 확인합니다.
- **탐지력 평가**: 설계를 정상 버전 기준으로 고정한 뒤, 같은 UI 스위트를 일부러 버그를 심은 버전에 돌려 실패 원인을 분류했습니다.
- **크로스브라우저**: Chromium·Firefox·WebKit(Safari 엔진)을 CI 매트릭스로 실행합니다.
- **명세 확인 질문 6건**: 명세 문서와 구현이 다른 곳을 결함과 분리해 정리했습니다(설계서 8장).

## 결과 (2026.12.17, 같은 커밋 3회 반복)

| 대상 | 실행 | 결과 |
|---|---|---|
| 정상 버전 · Chromium/Firefox/WebKit | 30회 × 3브라우저 × 3회 = 270회 | 전부 통과, 거짓 실패 0 |
| 버그 버전 · UI 13개 | 13회 × 3브라우저 × 3회 = 117회 | 9개 케이스 실패 → 실제 결함 6 · 버전 차이 3 |

- 케이스가 직접 단언하는 동작에 심어진 알려진 결함 5개 중 4개 탐지 (정렬 반대, +/− 버튼, 합계 $0.00, 삭제 안 됨)
- 안정화 중 환경 문제 4건(공개 사이트 봇 차단 → CI 격리 환경 등)과 테스트 코드 결함 6건(WebKit에서만 재현된 입력 경합 등)을 찾아 고침
- 자세한 내용: [docs/results.md](docs/results.md)

## 실행

```bash
# Maven 설치 없이 동봉된 Maven Wrapper(./mvnw)로 실행합니다. (Java 21 필요)
# 최초 1회: 브라우저 설치
./mvnw test-compile exec:java -Dexec.args="install chromium firefox webkit"

# 정상 버전 전체 (기본: chromium, headless)
./mvnw test

# 브라우저 바꾸기 / 화면 보면서 실행
./mvnw test -Dbrowser=webkit
./mvnw test -Dheadless=false

# 계층별
./mvnw test -Dgroups=ui
./mvnw test -Dgroups="api | hybrid"

# 버그 버전 (UI 스위트만)
./mvnw test -Dtarget=with-bugs -Dgroups=ui

# Docker로 직접 띄운 환경 (CI와 동일, Docker 필요)
bash .github/scripts/start-toolshop.sh sprint5            # 정상 버전 기동 + 초기 데이터
./mvnw test -Dtarget=local
docker compose -f docker/toolshop-compose.yml down -v     # 정리 후 버그 버전으로 교체 가능
bash .github/scripts/start-toolshop.sh sprint5-with-bugs
./mvnw test -Dtarget=local-with-bugs -Dgroups=ui

# 명세 확인 질문으로 보관한 테스트
./mvnw test -Dgroups=spec-question -DexcludedGroups=
```

실패한 테스트는 `target/traces/<browser>/*.zip`에 trace가 남습니다. `npx playwright show-trace <파일>`로 화면·네트워크·콘솔을 다시 볼 수 있습니다.

## 구조

```
src/test/java/io/github/zoonone/toolshop
├── config/   Target            대상 버전 설정 (라우팅 방식, API 계약)
├── client/   *Api, 모델         API 클라이언트 (회원·상품·장바구니·송장)
├── pages/    *Page, Shopping   페이지 객체 (data-test 셀렉터만 사용)
├── base/     UiTestBase …      브라우저 수명 주기, 실패 시 trace·화면 진단 저장
├── support/  Money, Wait …     금액(BigDecimal) 비교, 재시도 단언
└── tests/    ui · api · hybrid
```

## 실행 환경

CI(GitHub Actions)는 공개 사이트 대신 **잡마다 공식 Docker 이미지로 Toolshop을 새로 띄워** 테스트합니다.
공개 사이트는 봇 차단(Cloudflare) 때문에 CI 러너에서 화면이 열리지 않고, 매시간 데이터가 초기화되기 때문입니다.
Toolshop은 [Testsmith](https://github.com/testsmith-io/practice-software-testing)의 저작물이며, 이 저장소에는 테스트 코드만 있고 앱 소스는 포함하지 않습니다.

## 설계 원칙 (요약)

- 공용 DB라 테스트마다 새 계정·새 장바구니를 만들고, 기대값(상품명·가격)은 실행 시점에 조회합니다.
- 버전별 차이(라우팅 `/checkout` ↔ `/#/checkout`, 필드명)는 `Target`과 페이지 객체 한 곳에서 흡수합니다.
- 준비 단계는 검증 대상과 다른 경로로 수행해(수량은 입력란, 담김은 배지로 확인) 결함 하나가 여러 케이스를 막지 않게 합니다.
- 잡 안에서는 순차 실행하고, 병렬은 브라우저별 CI 잡으로 나눕니다.
