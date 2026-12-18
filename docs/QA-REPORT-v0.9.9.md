# CITY: AWAKENING v0.9.9 QA 보고서

## MockBukkit 시도 및 변경 사유
MockBukkit 3.133.2의 JAR 로더가 Paper 1.21.1 JavaPlugin 생성자에서 요구하는 유효 플러그인 클래스 로더 조건을 충족하지 못하는 것을 세 차례 CI에서 확인했습니다. 이 라이브러리 경로를 억지로 사용하거나 실패하는 테스트를 성공 처리하지 않고 제거했습니다.

## v0.9.9 변경
- 실제 MatchManager의 경기 시작 및 카운트다운 중 인원 재검사를 MatchPopulationPolicy로 통합했습니다.
- 정책은 설정 최소값을 최소 2명으로, 최대값은 최소값 이상으로 보정합니다.
- 0~1명 거부, 최소 2명 허용, 최대 16명 허용, 17명 이상 거부 테스트를 추가했습니다.
- 2~16명 각각에 대해 UUID 기반 가상 플레이어 집합을 만들고 실제 TeamBalancer를 호출해 팀 크기 차이가 1명 이하인지 검증합니다.
- MockBukkit 의존성/로드 테스트를 제거했습니다.

## 자동 검증 범위
- Java 21 / Gradle 8.10.2 clean test build
- MatchPopulationPolicy 경계 및 설정 보정 테스트
- PlayerPopulationSimulationTest 2~16명 UUID / RED-BLUE 균형 시뮬레이션
- TeamBalancer / MatchCombatPolicy / 능력 ID coverage / 도시 layout / snapshot persistence 단위 테스트
- Paper 1.21.1 서버 기동, 실제 플러그인 로드 및 50개 능력 등록
- 실제 Paper 서버에서 city_build 생성 및 world marker/region/level.dat 검사
- 50개 무기 모델/텍스처 검증과 서버/리소스팩 ZIP 무결성

## 테스트의 한계
UUID 집합 시뮬레이션은 운영 코드의 정책과 팀 배정 알고리즘을 검증하지만 실제 Bukkit Player 객체, 네트워크 연결, 인터랙션, 실시간 PvP를 흉내 내지는 않습니다. 실제 다인 클라이언트 테스트는 별도입니다.

## 실제 환경에서 남은 QA
- Minecraft 클라이언트 2~16개 동시 접속과 개인전/팀전 전체 경기
- 능력 50종 경쟁 밸런싱
- 50개 아이템의 실제 클라이언트 모델/텍스처 렌더링
- 도시 건물 실내/옥상/조명/대칭/충돌/이동 동선 시각 QA
- 실제 서버 프로세스 강제 종료 후 오프라인 플레이어 상태 복원
- 커스텀 폰트/애니메이션 HUD (현재 BossBar + Sidebar)

CI 통과는 실제 플레이어 클라이언트 테스트를 의미하지 않습니다.
