CITY: AWAKENING - 서버 시작 안내 (v0.7.0)

필요 환경:
- Minecraft Java 1.21.1
- Java 21
- 권장 메모리: 6GB 이상

처음 실행:
1. Java 21을 설치하세요.
2. Minecraft EULA(https://aka.ms/MinecraftEULA)를 읽으세요.
3. 동의하는 경우에만 eula.txt를 eula=false에서 eula=true로 변경하세요.
4. start.bat을 실행하세요.

포함된 구성:
- Paper 1.21.1
- CITY: AWAKENING 플러그인 0.7.0
- 50개 커스텀 무기 아이콘/아이템 모델 리소스팩
- 생성 완료된 city_build 도시 월드 (256 x 256 기반, Anvil region 데이터 포함)
- WorldEdit 7.3.8
- WorldGuard 7.0.12

리소스팩 설치:
- 서버 폴더의 resourcepacks/CITY-AWAKENING-ResourcePack.zip을 클라이언트의 .minecraft/resourcepacks 폴더에 복사하고 게임 내 리소스팩 설정에서 활성화하세요.
- 현재 서버 설정은 리소스팩을 자동으로 전송하지 않습니다.
- 현재 텍스처는 16x16 셀을 사용한 10x5 아틀라스이며, 전용 전투 UI와 3D 무기 모델은 후속 작업입니다.

도시 이용:
- /city visit 으로 city_build 도시 월드에 이동할 수 있습니다.
- /city visit 권한은 기본적으로 모든 플레이어에게 허용됩니다.
- /city build 는 관리자 전용이며, city_build 월드가 없으면 빈 void 월드에 생성합니다.
- 이미 생성된 도시 월드가 있으면 중복 건축을 거부합니다.
- /city buildcancel 은 진행 중인 건축을 취소하지만 이미 설치된 블록은 되돌리지 않습니다.

관리 명령어:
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

현재 구현:
- 개인전/팀전, RED/BLUE 균형 배정 및 아군 공격 차단
- 최소 2명, 최대 16명 인원 검사, 늦게 접속한 플레이어 관전자 처리
- 경기 전 인벤토리/방어구/경험치/효과 저장 및 종료 후 복구
- 50개 능력·무기 선택지, 3지선다 드래프트, 10개 전투 효과 유형과 무기별 수치 차이
- 50개 커스텀 아이템 아이콘/모델과 전용 리소스팩
- 액티브 능력, 별도 궁극기 아이템(90초 쿨다운), 패시브 효과
- 무기별 근접 추가 피해
- 경기 HUD 보스바: 생존 인원, 팀별 생존 인원, 자기장 크기
- 자기장 240블록에서 24블록까지 축소
- 팀전 다운 30초, 5초 구조·부활
- 60초 후 첫 보급품, 이후 120초 간격 투하
- 개인 경기 참가/승리/처치 전적 저장 및 /city stats 조회
- 경기 종료 시 로비 복귀 및 능력 아이템 정리
- 도시 월드 낮/날씨 고정, 자연 몹 생성 비활성화, 꽃/화분 미사용

아직 미완성:
- 능력별 완전히 고유한 액티브/궁극기 50종 및 충분한 밸런스 테스트 (현재 10개 효과 유형 기반)
- 팀 점수/어시스트 및 세부 경기 통계
- 64x64 고해상도 텍스처, 3D 무기 모델, 전투 전용 UI
- 실제 인게임 도시 내부/옥상/조명/대칭/동선 시각 검수
- 실제 2~16인 멀티플레이 전투 및 밸런스 테스트

주의:
- EULA에 동의하지 않았다면 eula=false를 유지하세요.
- 공개 서버 운영 전에는 권한과 WorldGuard 구역 설정을 확인하세요.
- 외부 접속에는 방화벽/공유기 TCP 25565 설정이 필요합니다.
