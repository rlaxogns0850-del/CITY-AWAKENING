CITY: AWAKENING - 서버 시작 안내 (v0.9.11)

필요 환경
- Minecraft Java Edition 1.21.1
- Java 21
- 권장 메모리: 6GB 이상
- 서버 포트: TCP 25565

처음 실행
1. Java 21을 설치합니다.
2. Minecraft EULA(https://aka.ms/MinecraftEULA)를 읽습니다.
3. EULA에 동의한 경우에만 eula.txt를 eula=false에서 eula=true로 바꿉니다.
4. start.bat을 실행합니다.

포함된 구성
- Paper 1.21.1 build 133
- CITY: AWAKENING 플러그인 0.9.11
- 50개 무기 리소스팩: 64x64 셀, 640x320 아틀라스
- 50개 입체 cuboid 아이템 모델(JSON)
- 생성된 city_build 도시 월드(256 x 256 기반, 주요 건물 17개)
- WorldEdit 7.3.8, WorldGuard 7.0.12

리소스팩 설치
- resourcepacks/CITY-AWAKENING-ResourcePack.zip을 클라이언트의 .minecraft/resourcepacks 폴더에 복사합니다.
- Minecraft 리소스팩 설정에서 CITY: AWAKENING 팩을 활성화합니다.
- 서버가 리소스팩을 자동 전송하지 않으므로 참가자별로 설치해야 합니다.
- 모델은 Minecraft 아이템 모델의 cuboid 요소를 사용한 입체 형태입니다. 외부 3D 메시/애니메이션 모델은 아닙니다.

도시 방문
- /city visit 으로 city_build 월드로 이동합니다.
- /city visit 권한은 기본적으로 모든 플레이어에게 허용됩니다.
- /city build는 관리자 전용이며 이미 생성된 도시 월드를 덮어쓰지 않습니다.
- /city buildcancel은 진행 중인 건축을 취소하지만 설치된 블록을 롤백하지 않습니다.

관리 명령어
- /city stats [플레이어|top]
- /city status
- /city mode solo|team
- /city start
- /city cancel
- /city stop
- /city setlobby
- /city build
- /city buildcancel
- /city reload

현재 구현
- 개인전/팀전, RED/BLUE 균형 배정, 아군 공격 방지
- 2~16명 인원 검사, 진행 중 입장자는 관전자 처리
- 경기 전 인벤토리/방어구/경험치/효과를 player-snapshots.yml에 원자 저장(커서/선택 슬롯/비행 상태 포함)하고 정상 종료/재접속/서버 재시작 후 복구
- 50개 능력 선택지와 3지선다 드래프트
- 50개 능력별 독립 액티브/궁극기 동작 및 개별 조건형 패시브
- 50개 능력 ID별 고유 액티브/궁극기와 개별 패시브 효과
- 로비 PvP 비활성화 및 경기 참가자 간 적 팀 PvP만 허용
- 다운된 플레이어의 공격/능력/패시브 갱신 차단 및 관전자 대상 효과 방지
- 액티브, 별도 궁극기 아이템(90초 쿨다운), 패시브
- 50개 무기 아이콘/입체 cuboid 아이템 모델
- 개인별 사이드바 HUD: 경기 방식, 생존, 팀 킬, 자기장, 선택 능력, 쿨다운
- 보스바 경기 HUD 및 240m에서 24m까지 자기장 축소
- 팀전 다운 30초, 5초 구조/부활
- 60초 후 첫 보급품, 이후 120초 간격 보급품
- 승리/처치/어시스트/데스/구조/누적 피해량 통계와 /city stats

v0.9.11에서는 여러 표식의 발광 유지시간을 공통 추적기로 관리하고, 이전 경기의 늦은 타이머가 새 경기 상태를 바꾸지 못하게 했습니다.

v0.9.11에서는 CI 전용 Offline Mode Paper 서버에 16개의 1.21.1 프로토콜 봇을 연결해 팀전 시작/드래프트/종료를 테스트합니다. 배포 서버는 online-mode=true를 유지합니다.

완료 전 추가 검증이 필요한 항목
- 능력 50종의 실제 대전 밸런싱 및 수치 조정
- 50개 모델/아이콘의 실제 Minecraft 클라이언트 렌더링 확인
- 도시 17개 주요 건물 내부/옥상/조명/대칭/동선의 인게임 시각 검수(좌표 중첩은 자동 검사)
- 실제 2~16명 동시 접속, 재접속, 서버 재시작 중 오프라인 백업 복구, 전투/부활/보급품/자기장/경기 종료 테스트
- 커스텀 폰트/아이콘/애니메이션 기반 전용 HUD (현재 Paper BossBar + Sidebar)

주의
- EULA에 동의하지 않았다면 eula=false를 유지하세요.
- 공개 서버 운영 전에는 관리자 권한과 WorldGuard 구역 설정을 검토하세요.
- 외부 접속에는 방화벽/공유기 TCP 25565 설정이 필요합니다.
