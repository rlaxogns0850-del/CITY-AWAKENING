# 설계 논쟁 / 독립 리뷰 기록

이 문서는 찬반 의견을 그대로 보존합니다. 의견 차이는 지우지 말고 증거가 생긴 뒤 결론을 기록합니다.

## 2026-12-26 — 무료 협업 방식 선택

### 안건
ChatGPT와 Claude Desktop이 CITY: AWAKENING을 함께 개발할 수 있는 무료 협업 구조.

### ChatGPT 제안
- GitHub를 공유 작업대/단일 진실 공급원으로 사용.
- ChatGPT는 GitHub 연결 도구, Claude Desktop은 로컬 저장소를 Filesystem MCP로 읽고 씁니다.
- 각자 독립 검수 후 결과를 `DEBATE_LOG.md`와 PR 리뷰에 기록합니다.
- Ollama 로컬 모델은 1단계가 안정화된 후 추가합니다.

### 반론 / 위험
- 이 방식은 앱끼리 자동으로 메시지를 주고받지 않습니다. 사용자가 리뷰 요청과 결과 전달을 중계해야 합니다.
- 로컬 폴더를 Claude에 연결하지 않으면 두 앱은 동일한 변경 내용을 보지 못할 수 있습니다.
- 동일 파일을 양쪽이 동시에 수정하면 충돌이 생길 수 있으므로 한 번에 한 명만 편집하고 PR/커밋으로 교환해야 합니다.

### 현재 판정
- `ACCEPTED`: 무료 반자동 공유 작업대를 먼저 구축.
- `ACCEPTED`: Claude에는 프로젝트 복제 폴더 하나만 허용.
- `DEFERRED`: Ollama는 VRAM과 여유 저장공간을 확인한 후 로컬 모델 선택.
- `REJECTED`: GPT/Claude API를 호출하는 완전 자동 중계기를 무료라고 표현하는 것.

### 필요한 증거
- Claude Desktop에서 Filesystem MCP 도구가 실제로 보이는지.
- Claude가 `AI_COLLAB/PROJECT_RULES.md`를 읽고 지정 파일에 리뷰를 기록할 수 있는지.
- ChatGPT가 해당 커밋을 GitHub에서 읽고 리뷰에 답할 수 있는지.
