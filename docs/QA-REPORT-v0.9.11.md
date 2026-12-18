# CITY: AWAKENING v0.9.11 QA 보고서

## 신규 드래프트 클릭 시뮬레이션
CI의 첫 번째 프로토콜 봇은 16명 팀전 드래프트가 열리면 Paper의 open_window 및 window_items 패킷을 읽습니다. 슬롯 2에 3개 능력 중 하나가 들어 있음을 확인한 후 실제 1.21.1 window_click 패킷을 전송합니다.
- windowId: 서버가 제공한 컨테이너 ID
- stateId: 마지막 컨테이너 내용 패킷의 상태 ID
- slot=2, mouseButton=0, mode=0
- changedSlots: 클릭 후 선택 슬롯이 빈 상태가 됨
- cursorItem: 클릭한 능력 아이템

그 후 Paper의 close_window 응답을 기다립니다. 이는 AbilityManager.onDraftClick가 선택을 처리하고 인벤토리를 닫았는지 확인하기 위한 것입니다. 나머지 15개 봇은 자동 선택 타이머를 사용하므로 16명 경기도 계속 검증합니다.

## 자동 통합 검증
- Java 21 / Gradle 8.10.2 clean test build
- MatchPopulationPolicy 경계 테스트와 2~16명 TeamBalancer 시뮬레이션
- 표식/스캔 중첩 타이머 단위 테스트
- 50개 능력/액티브/궁극기/패시브 테스트
- 16개 1.21.1 프로토콜 로그인
- 1명 경기 시작 거부
- 팀전 카운트다운/드래프트/ACTIVE 진입
- 첫 봇 드래프트 클릭 패킷 전송 및 서버 창 닫기 확인
- 16명 통계 생성과 /city status
- /city stop 후 LOBBY 복귀 및 봇 연결 종료
- Paper 월드 생성, 50개 모델/텍스처, ZIP 무결성

## 한계
프로토콜 봇 테스트는 실제 Minecraft 앱 GUI/렌더러를 구동하지 않습니다. 슬롯 클릭 패킷과 서버 이벤트는 검증하지만, 플레이어가 화면에서 텍스트/아이콘을 보고 선택하는 UX는 공식 클라이언트로 별도 확인해야 합니다.
