# CITY: AWAKENING v0.9.13 QA 보강 보고서

## 드래프트 선택 처리
수동 클릭과 시간 초과 자동 선택이 동일한 choose() 경로를 사용하도록 정리했습니다. 유효한 선택 시 능력을 확정하고 드래프트 인벤토리를 닫습니다. 연결이 끊긴 플레이어는 온라인 상태가 아니므로 오퍼만 정리하고 능력을 선택하지 않습니다.

프로토콜 클라이언트 2번은 드래프트 인벤토리 클릭을 보내지 않고 시간이 지나 자동 선택됩니다. CI는 Paper가 해당 봇에게 close_window를 보내는지 확인하여 자동 선택 후 GUI가 남지 않는지 검증합니다.

## 2명 SOLO → 16명 TEAM 네트워크 시나리오
- 첫 번째 프로토콜 클라이언트만 있을 때 시작 거부
- 두 번째 클라이언트 접속 후 2명 SOLO 경기
- 첫 번째 클라이언트의 3지선다 click packet
- 두 번째 클라이언트의 자동 선택 후 창 닫힘 패킷
- 첫 번째 클라이언트의 주 손 use_item 액티브 발동 및 system_chat 피드백
- SOLO 전적 경기 1 확인
- 경기 전 player-snapshots.yml 내 UUID 2개 확인
- SOLO 종료 후 player-snapshots.yml UUID 0개 확인
- 14개 봇 추가 접속으로 총 16명 구성
- 16명 TEAM 경기 및 경기 2 누적 확인
- TEAM 전 player-snapshots.yml UUID 16개 확인
- TEAM 종료 후 UUID 0개 확인
- 16개 봇 정상 로그아웃

## 기타 자동 QA
- Java 21 / Gradle 8.10.2 clean test build
- MatchPopulationPolicy 및 TeamBalancer 단위 테스트
- 50개 고유 능력/액티브/궁극기/패시브 코드 검사
- 표식/스캔 중첩 타이머 테스트
- 도시 17개 주요 건물 좌표/높이/캐노피 충돌
- Paper 1.21.1 플러그인 로드 및 도시 생성
- 50개 3D 모델 geometry / 텍스처 셀 / ZIP 무결성

## 남은 실제 QA
- 공식 Minecraft 앱의 GUI/렌더링/사운드와 2~16명 사람 플레이
- 50개 능력의 체감 밸런스
- 도시 실내/옥상/조명/대칭/충돌/동선 시각 검수
- 실제 서버 프로세스 강제 종료 후 재접속 복구
- 전용 커스텀 폰트/애니메이션 HUD
