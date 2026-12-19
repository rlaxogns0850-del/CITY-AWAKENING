CITY: AWAKENING — SERVER PACK v0.9.16
======================================

환경
- Minecraft Java Edition 1.21.1
- Paper 1.21.1 build 133
- Java 21
- 권장 메모리: 6GB 이상
- 기본 서버 포트: TCP 25565

처음 실행
1. ZIP 전체를 새 폴더에 압축 해제합니다.
2. Java 21 설치 여부를 확인합니다.
3. https://aka.ms/MinecraftEULA 에서 Minecraft EULA를 읽습니다.
4. start.bat을 실행합니다. 아직 eula=false라면 EULA에 동의하는지 묻습니다.
5. EULA를 읽고 동의한 경우에만 Y를 누릅니다. N을 누르면 서버는 실행되지 않습니다.
6. Paper 첫 실행에는 Mojang의 공식 Minecraft 1.21.1 서버 파일을 받기 위한 인터넷 연결이 필요합니다.
7. 콘솔에 Done이 표시되면 같은 PC에서 localhost로 접속합니다.

포함된 구성
- Paper 1.21.1
- CITY-AWAKENING 플러그인 0.9.16
- WorldEdit 7.3.8
- WorldGuard 7.0.12
- 384 x 384 기반 도시 월드 city_build (29개 주요 건물)
- CITY 리소스팩: 무기별 개별 텍스처 50장, 3D-backed item model 50개, 640 x 320 미리보기 아틀라스

무기 모델 / 리소스팩
- 리소스팩은 resourcepacks/CITY-AWAKENING-ResourcePack.zip에 포함되어 있습니다.
- Minecraft 클라이언트의 .minecraft/resourcepacks 폴더에 복사한 뒤 설정에서 활성화하세요.
- 서버는 공개 HTTPS 리소스팩 URL을 설정하지 않았으므로 플레이어별 수동 설치가 필요합니다.
- 각 무기 모델은 개별 64x64 PNG를 사용하며, 아틀라스는 미리보기용입니다. 아이템 모델의 넓은 앞/뒷면에만 무기 그림을 표시하고 측면은 별도 금속 테두리 텍스처를 사용합니다.

도시 월드
- /city visit으로 city_build 월드에 이동합니다.
- 새 도시 마커: CITY: AWAKENING city map v0.7.0 - 384x384 interior-revamp
- 기존 256x256 또는 이전 384x384 월드를 사용 중이라면 서버를 종료하고 기존 city_build 폴더를 백업한 뒤 새 패키지의 city_build 폴더로 통째로 교체해야 합니다.
- 기존 월드 위에 파일을 덮어쓰기만 하면 이전 청크가 남을 수 있습니다.
- /city build는 관리자용 도시 생성기이며 이미 생성된 월드를 덮어쓰지 않습니다.
- /city buildcancel은 진행 중인 작업을 취소하지만 이미 설치한 블록을 롤백하지 않습니다.

실내 개선 v0.9.16
- 층별 천장을 밝은 연속 마감재로 만들고 2x2 매립 조명 패널을 배치했습니다.
- 천장 아래에 매달리던 개별 랜턴을 제거했습니다.
- 중앙의 큰 철제 코어와 계단을 제거하고 건물 뒤쪽 왼편의 서비스 계단 통로로 옮겼습니다.
- 계단 방향을 BlockData로 명시해 블록이 수직 기둥처럼 쌓여 보이는 문제를 줄였습니다.
- 중앙 교통/명령 허브는 단일 안내 데스크, 터미널 화면, 대기 좌석, 개방된 진입 동선으로 다시 구성했습니다.

게임 명령어
일반 플레이어:
- /city visit
- /city stats
- /city stats <플레이어>
- /city stats top

관리자:
- /city status
- /city mode solo|team
- /city start
- /city cancel
- /city stop
- /city setlobby
- /city build
- /city buildcancel
- /city reload
- /city weapons all — 로비에서 무기 50종을 한 번에 테스트 소환. 인벤토리 초과분은 플레이어 주변에 드롭하며 재실행 시 이전 테스트용 무기 묶음을 정리합니다.

주요 게임 시스템
- 개인전 / 팀전, RED / BLUE 팀 균형 배정, 아군 공격 방지
- 최소 2명, 최대 16명
- 50개 능력, 3지선다 드래프트
- 무기 50종 아이템 모델
- 자기장, 보급품, 다운 / 구조 / 부활, 전적 및 랭킹
- 인벤토리와 플레이어 상태의 경기 전 백업 및 경기 후 복구

검수 범위와 남은 항목
- CI: Gradle 컴파일/단위 테스트, Paper 1.21.1 기동, 384x384 도시 생성, 2명 SOLO 및 16명 TEAM 프로토콜 경기 흐름, 리소스팩 JSON/PNG/ZIP 검사를 수행합니다.
- CI의 프로토콜 클라이언트 테스트는 실제 게임 클라이언트의 손 조작이나 리소스팩 렌더링 검수와 동일하지 않습니다.
- 50개 무기 모델의 실제 Minecraft 클라이언트 렌더링, 전체 건물 실내/옥상/조명/동선의 시각 검수, 실제 플레이어 2~16명 동시 접속 밸런스 테스트는 별도로 남아 있습니다.
- 공개 서버 운영 전에는 online-mode=true, 관리자 권한, WorldGuard 구역, 방화벽 및 공유기 TCP 25565 설정을 확인하세요.

버전
- v0.9.14: 384x384 도시 확장 및 외벽 파사드 틈 보수
- v0.9.15: /city weapons all 무기 일괄 테스트 소환
- v0.9.16: 무기별 개별 텍스처, 실내 천장/조명, 로비 인테리어 및 측면 계단 개선
