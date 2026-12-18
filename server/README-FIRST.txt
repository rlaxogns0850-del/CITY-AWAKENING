CITY: AWAKENING - 서버 시작 안내 (v0.4.0)

필요 환경:
- Minecraft Java 1.21.1
- Java 21
- 권장 메모리: 6GB 이상

처음 실행:
1. Java 21을 설치하세요.
2. Minecraft EULA(https://aka.ms/MinecraftEULA)를 읽으세요.
3. 동의하는 경우에만 eula.txt의 실제 설정을 eula=false에서 eula=true로 바꾸세요.
4. start.bat을 실행하세요.

포함된 구성:
- Paper 1.21.1
- CITY: AWAKENING 플러그인 0.4.0
- 생성 완료된 city_build 도시 월드 (256 x 256 기반, Anvil region 데이터 포함)
- WorldEdit 7.3.8: 도시/전장 건축 및 schematic 편집
- WorldGuard 7.0.12: 로비/전장 구역 보호
- 초기 리소스팩 틀 (전용 모델/텍스처는 미완성)

도시 이용:
- 서버 접속 후 /city visit 으로 도시 월드에 이동할 수 있습니다.
- /city visit 권한은 기본적으로 모든 플레이어에게 허용됩니다.
- /city build 는 관리자 전용이며, city_build 월드가 없는 경우 빈 void 월드에 도시를 생성합니다.
- 이미 생성된 도시 월드가 있으면 중복 건축을 거부합니다.
- /city buildcancel 은 진행 중인 건축을 취소하지만 이미 설치된 블록을 자동으로 되돌리지는 않습니다.

관리 명령어:
- /city status
- /city mode solo|team
- /city start
- /city cancel
- /city stop
- /city setlobby
- /city build
- /city buildcancel
- /city reload

현재 구현:
- RED/BLUE 팀 자동 균형 배정 및 팀 색상 표시
- 근접 공격과 투사체 아군 공격 차단
- 참가자 UUID 추적, 경기 중 늦게 접속한 플레이어 관전자 처리
- 최소/최대 인원 검사, 경기 월드가 없으면 시작 중단
- 경기 종료 시 참가자만 로비 복귀
- 256 x 256 x 52 빈 공간 검사 및 1,200 블록/틱 제한 배치
- 도로, 중앙 광장, 7개 주요 시설, 서비스 키오스크, 지붕, 기본 실내 가구/조명
- 낮/날씨 고정, 자연 몹 생성 비활성화
- 꽃·화분·장식용 식물 미사용

아직 미완성:
- 능력 드래프트 UI, 50종 능력/무기, 패시브/액티브/궁극기
- 자기장/보급품/승리 조건
- 다운/구조/부활, 팀 점수/전적
- 건물 내부·옥상·조명·동선 시각 검수 및 다인원 전투 테스트
- 완성된 전용 리소스팩 모델/텍스처

주의:
- EULA에 동의하지 않았다면 eula=false를 유지하세요.
- WorldEdit/WorldGuard는 오픈소스 건축·구역 관리 도구입니다.
- 공개 서버 운영 전에는 권한과 구역 설정을 확인하세요.
- 외부 접속에는 방화벽/공유기에서 TCP 25565 설정이 필요합니다.
