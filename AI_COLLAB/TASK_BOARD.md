# 협업 작업 보드

| ID | 작업 | 상태 | 담당 | 완료 조건 |
|---|---|---|---|---|
| COLLAB-001 | GitHub 기반 공유 작업대 문서/PR 구축 | IN_PROGRESS | ChatGPT | 문서 6종 생성, 별도 브랜치/PR, 링크 확인 |
| COLLAB-002 | Claude Desktop Filesystem MCP 연결 | BLOCKED | 사용자 + Claude | 로컬 저장소 폴더만 허용, Claude에서 파일 읽기/쓰기 도구 확인 |
| COLLAB-003 | 양방향 검수 왕복 1회 | TODO | ChatGPT + Claude | 동일 작업에 대한 Claude 리뷰, ChatGPT 답변, 재검수 기록이 문서에 남음 |
| COLLAB-004 | Ollama 로컬 AI 환경 확인 | TODO | 사용자 + ChatGPT | GPU VRAM/드라이버/여유 디스크 확인 후 로컬 모델 1개 설치 |
| COLLAB-005 | 로컬 Debate Runner 설계 | TODO | ChatGPT | API 미사용, 로컬 모델만 사용, 반복 횟수 제한/로그/중단 기능 설계 |
| CITY-001 | PR #26 코드/CI/파쿠르 회귀 검수 | READY | ChatGPT + Claude | 최신 PR diff와 CI 재확인, Java 테스트 및 코스 통과성 확인 |
| CITY-002 | 무기/갑옷 리소스팩 인게임 시각 검수 | BLOCKED | 사용자 + QA | Paper 1.21.1 클라이언트에서 장비 슬롯/손/GUI 렌더링 스크린샷 증거 |

## 보드 갱신 규칙
- 작업 시작 시 `IN_PROGRESS`로 변경합니다.
- 구현만 끝났으면 `PROPOSED` 또는 `IN_PROGRESS`를 유지합니다.
- 완료 조건을 증거로 충족했을 때만 `DONE`으로 바꿉니다.
- 차단 사유와 다음에 필요한 입력을 함께 적습니다.

## 최근 조사 메모
- 2026-12-26: 저장소 `rlaxogns0850-del/CITY-AWAKENING` 접근과 쓰기 권한 확인.
- 2026-12-26: PR #26은 Draft/Open, base `feat/city-interior-human-scale-v0.13.1`, head `fix/pve-nightvision-forward-dash-supplies-v0.13.3`, head SHA `2deb877424444767155b67198a29488b3bc68428`.
- 2026-12-26: PR #26 변경 파일 15개 확인. Java 테스트 파일에 실제 소스상 `);\n        assertTrue(...)`처럼 보이는 문자 시퀀스가 있어 컴파일 위험을 우선 재확인해야 함. 아직 빌드 실행은 하지 않았으므로 실패 확정은 아님.
