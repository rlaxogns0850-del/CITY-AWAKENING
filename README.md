# CITY: AWAKENING

Paper 1.21.1 / Java 21 기반 미래형 능력 배틀 서버 프로젝트입니다.

## 현재 배포 버전: 0.8.1

### 구현된 기능
- 개인전/팀전, RED/BLUE 팀 균형 배정 및 아군 공격 방지
- /city start, /city cancel, /city stop, /city mode solo|team
- /city build 및 /city visit: 좌표 기반 256×256 도시 월드 생성/방문
- 50개 능력·무기 선택지, 3지선다 드래프트
- 10개 기본 효과 계열과 5개 시그니처 변형을 결합한 액티브/패시브/궁극기
- 무기별 근접 추가 피해, 위력/범위/쿨다운 수치
- 50개 무기 아트: 64×64 셀, 640×320 RGBA 아틀라스
- 50개 무기별 cuboid 요소 기반 입체 아이템 모델(JSON)
- 90초 궁극기 재사용 대기시간
- 팀전 다운(30초) 및 5초 구조/부활
- 자기장 축소, 보급품 배럴 생성 및 위치 알림
- BossBar + 플레이어별 Sidebar HUD: 생존자, 팀 킬, 자기장, 능력, 쿨다운
- 경기 전 인벤토리/방어구/경험치/효과 저장 및 종료 후 복구
- 경기 참가·승리·처치·어시스트·데스·구조·누적 피해량 저장
- /city stats 및 /city stats top
- Paper 1.21.1, WorldEdit 7.3.8, WorldGuard 7.0.12 패키징

### 리소스팩 설치
서버 패키지의 `resourcepacks/CITY-AWAKENING-ResourcePack.zip`을 클라이언트의 `.minecraft/resourcepacks`에 복사한 뒤 Minecraft 설정에서 활성화하세요. 현재 서버는 리소스팩을 자동 전송하지 않으므로 참가자별 설치가 필요합니다.

무기 모델은 Minecraft 아이템 모델 JSON의 cuboid 요소를 이용한 입체 형태입니다. 외부 3D 메시나 애니메이션 모델은 아닙니다.

## 빌드 및 검수
- Java 21 / Gradle 8.10.2: `gradle --no-daemon clean test build`
- Paper 1.21.1 서버 기동 및 CITY 플러그인 로드
- 50개 능력 등록 확인
- WorldEdit / WorldGuard 로드 확인
- 도시 생성 표시 파일, Anvil region 데이터, level.dat 확인
- 50개 모델 JSON, 모델 geometry, 50개 텍스처 셀의 개별 변형 및 PNG 무결성 검사
- 서버 ZIP 및 리소스팩 ZIP 무결성 검사

최신 패키지는 GitHub Actions의 `CITY-AWAKENING-Server-Pack-v0.8.1` artifact로 생성됩니다. Actions 아티팩트는 보존 기간이 지나면 만료될 수 있습니다.

## 남은 작업과 검증
- 능력별 완전히 독립된 액티브/궁극기 50종과 경쟁 밸런싱
- 실제 Minecraft 1.21.1 클라이언트에서 모든 모델/텍스처 렌더링 확인
- 도시 내부·옥상·조명·대칭·충돌·동선의 인게임 시각 검수
- 실제 2~16인 동시 접속, 전투, 부활, 보급품, 자기장, 경기 종료 및 재접속 테스트
- 커스텀 폰트/아이콘/애니메이션 기반 HUD 고도화 (현재 BossBar + Sidebar)

CI 성공은 실제 다인원 클라이언트 플레이 테스트를 대체하지 않습니다. 실행하지 않은 테스트는 완료로 표시하지 않습니다.

## 소스 코드 라이선스
프로젝트 소스는 공개 저장소에 게시되어 있지만, 프로젝트 자체 코드의 재사용 라이선스는 아직 선택하지 않았습니다. 공개 저장소라는 사실만으로 재사용 권한이 생기는 것은 아닙니다.
