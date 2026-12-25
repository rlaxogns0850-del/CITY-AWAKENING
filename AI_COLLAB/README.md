# CITY: AWAKENING — 무료 AI 협업 작업대

이 디렉터리는 ChatGPT와 Claude Desktop이 같은 프로젝트 사실·작업·검수 결과를 읽고 쓰기 위한 공유 작업대입니다.

## 현재 단계: 무료 반자동 협업

- ChatGPT: GitHub 저장소를 통해 이 문서와 코드/PR을 읽고 변경 제안 및 구현을 수행합니다.
- Claude Desktop: 사용자의 PC에 복제한 저장소 폴더만 Filesystem MCP로 접근해 독립 검수와 수정 제안을 수행합니다.
- 사용자: 양쪽의 결과를 확인하고 작업 우선순위와 병합을 승인합니다.
- GitHub: 두 AI가 공유하는 단일 진실 공급원(SSOT)입니다.

**중요한 한계:** 무료 공유 작업대는 두 앱이 서로를 자동 호출하거나 실시간으로 대화하는 시스템이 아닙니다. 사용자가 Claude의 검수 결과를 `DEBATE_LOG.md`에 저장하거나 ChatGPT에게 전달하면, ChatGPT가 반박/수정하고 다시 Claude가 검수하는 방식입니다. 완전 자동 AI-to-AI 오케스트레이션은 별도 실행기와 모델 호출 권한이 필요하며, GPT/Claude API를 자동 호출하면 각 서비스의 API 요금이 발생할 수 있습니다.

## 작업 순서

1. `TASK_BOARD.md`에서 작업 하나를 `READY`로 선택합니다.
2. ChatGPT가 구현하거나 설계안을 `PROPOSED`로 기록합니다.
3. Claude는 독립적으로 코드·테스트·게임플레이 위험을 검토하고 `DEBATE_LOG.md`에 근거와 반론을 기록합니다.
4. ChatGPT는 각 지적을 `ACCEPTED / REJECTED_WITH_REASON / NEEDS_EVIDENCE`로 판정하고 수정합니다.
5. QA 담당은 실제 실행 가능한 테스트를 수행하고 `QA_REPORT.md`에 명령, 환경, 결과, 로그 근거를 남깁니다.
6. 합의된 결정만 `DECISIONS.md`에 기록합니다.
7. 변경은 별도 브랜치와 Draft PR로 제출합니다. 사용자가 승인하기 전에는 기본 브랜치에 병합하지 않습니다.

## 상태 용어

- `TODO`: 아직 시작하지 않음
- `READY`: 요구사항/완료 조건이 정해져 착수 가능
- `IN_PROGRESS`: 작업 중
- `PROPOSED`: 구현/설계안 제시, 검수 전
- `BLOCKED`: 필요한 정보·환경·재현 조건 부족
- `QA_PASS`: 명시된 테스트를 실행해 통과
- `DONE`: 완료 조건과 검수 증거가 모두 충족됨

문서 작성만으로 코드 기능이 구현된 것은 아닙니다. 정적 검사 통과만으로 Minecraft 클라이언트 렌더링이나 실제 다인 플레이가 검증된 것도 아닙니다.

## Claude Desktop 연결

Windows에서 이 저장소를 로컬로 복제한 뒤, 저장소 루트에서 다음 파일을 실행합니다.

```powershell
powershell -ExecutionPolicy Bypass -File .\AI_COLLAB\setup-claude-filesystem.ps1
```

스크립트는 Claude Desktop 설정에 이 저장소 폴더 하나만 허용하는 Filesystem MCP 항목을 추가합니다. 기존 MCP 설정은 덮어쓰지 않고 백업합니다. Node.js 24 이상(현재 공식 Filesystem MCP 안내 기준)이 필요합니다. 설정 후 Claude Desktop을 완전히 종료하고 다시 실행하세요.

Claude에서 `+` → Connectors를 열어 `city-awakening-workspace`의 파일 도구가 보이는지 확인합니다. 공식 연결 안내: https://support.claude.com/en/articles/10949351-getting-started-with-local-mcp-servers-on-claude-desktop

## PC에 저장소 복제하기

저장소를 복제할 위치를 정하고 PowerShell에서 실행합니다.

```powershell
cd "$HOME\Desktop"
git clone https://github.com/rlaxogns0850-del/CITY-AWAKENING.git CITY-AWAKENING-DEV
cd .\CITY-AWAKENING-DEV
git fetch origin
git checkout chore/free-ai-collaboration-workbench
```

현재 진행 중인 코드 변경을 Claude가 함께 검토해야 할 때는 사용자가 검토할 브랜치를 명시적으로 체크아웃합니다. 예: `git checkout fix/pve-nightvision-forward-dash-supplies-v0.13.3`. 작업 중인 브랜치를 바꾸기 전에는 변경 파일을 커밋하거나 별도 브랜치에 보관하세요.

## 무료/유료 경계

| 항목 | 무료 작업대 |
|---|---|
| ChatGPT와 Claude가 같은 문서 읽기 | 가능(각 앱에서 GitHub/로컬 폴더 접근이 설정된 경우) |
| 독립 검수와 반박 기록 | 가능 |
| GitHub 브랜치/PR 기반 변경 추적 | 가능 |
| 두 앱 사이 자동 메시지 전달 | 제공하지 않음 |
| GPT/Claude 모델의 API 자동 호출 | 포함하지 않음 |
| Ollama 로컬 모델 추가 | 다음 단계에서 가능, 모델 다운로드/저장공간 필요 |
| 실제 서버·클라이언트 QA | 사용자 PC/테스트 서버 실행 필요 |

ChatGPT 구독과 OpenAI API 결제는 별개이며, Claude 구독과 Claude API 결제도 별개입니다. API 키를 이 무료 작업대에 넣지 마세요.

## 보안

- Claude에는 프로젝트 복제 폴더만 허용합니다. Desktop 전체, Downloads 전체, 사용자 홈 전체를 허용하지 않습니다.
- 비밀번호, 토큰, API 키, 서버 접속 비밀값을 커밋하지 않습니다.
- Claude의 파일 수정 요청과 GitHub PR은 검토 후 승인합니다.
- 자동 병합/강제 푸시는 사용하지 않습니다.
