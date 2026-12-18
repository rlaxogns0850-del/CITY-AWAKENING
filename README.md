# CITY: AWAKENING

Paper 1.21.1 / Java 21 기반 미래형 능력 배틀 서버 프로젝트입니다.

## 현재 버전: 0.3.0 — 팀전 기초 및 서버 도구 통합

### 구현된 기능
- `/city status`: 경기 상태, 모드, 접속 인원, 참가자 수 확인
- `/city mode solo|team`: 개인전/팀전 선택
- `/city start`, `/city cancel`, `/city stop`: 경기 카운트다운 및 운영
- `/city setlobby`: 대기실 스폰 지정
- `/city reload`: 설정 다시 불러오기
- RED/BLUE 팀 실제 등록 및 인원 균형 배정
- 팀 색상 표시 및 근접/투사체 아군 공격 차단
- 경기 참가자 UUID 추적, 늦게 접속한 플레이어 관전자 처리
- 경기 종료 시 참가자와 관전자를 대기실로 복귀
- 최소/최대 인원 검사, 경기 월드 미로드 시 시작 중단

### 포함된 오픈소스 서버 도구
- Paper 1.21.1
- WorldEdit 7.3.8 — 맵/도시 건축 및 schematic 작업
- WorldGuard 7.0.12 — 로비/전장 구역 보호

버전 및 라이선스 정보는 `server/OPEN-SOURCE-NOTICES.txt`와 `docs/OPEN-SOURCE-TOOLS.md`를 확인하세요.

## 빌드 및 검수
- Java 21
- Gradle 8.10.2
- `gradle clean test build`
- GitHub Actions에서 Paper 1.21.1 서버 기동 및 세 플러그인 로드 확인
- 최종 ZIP 무결성 및 리소스팩 JSON 검사

최신 서버 빌드는 GitHub Actions의 `CITY-AWAKENING-Server-Pack` artifact로 제공됩니다. artifact는 GitHub Actions 보존 기간이 지나면 만료될 수 있습니다.

## 아직 미완성
- 능력 드래프트 UI 및 50종 능력/무기
- 패시브/액티브/궁극기 발동 로직
- 도시 전장 맵, 자기장, 보급품, 승리 조건
- 다운/구조/부활, 팀 점수, 전적
- 완성된 전용 리소스팩 모델과 텍스처

현재 버전은 로비/경기 운영과 팀전 기반의 초기 서버이며, 완성된 능력 배틀 게임으로 오해하지 않도록 위 미완성 항목을 명시합니다.

## 소스 코드 라이선스
프로젝트 소스는 공개 저장소에 게시되어 있지만, CITY: AWAKENING 자체 코드의 재사용 라이선스는 아직 선택하지 않았습니다. 공개 저장소라는 사실만으로 재사용 권한이 생기는 것은 아닙니다.
