# CITY: AWAKENING

Paper 1.21.1 / Java 21 기반 미래형 능력 배틀 서버 프로젝트입니다.

## 현재 버전: 0.7.0 — 커스텀 무기, 궁극기, 전적 및 경기 HUD

### 구현된 기능
- 개인전/팀전, RED/BLUE 팀 균형 배정 및 아군 공격 차단
- /city start, /city cancel, /city stop, /city mode solo|team
- /city build 및 /city visit: 좌표 기반 256×256 도시 월드 생성/방문
- 50개 능력·무기 선택지, 3지선다 드래프트
- 10개 전투 효과 유형을 기반으로 한 액티브/패시브/궁극기
- 무기별 근접 추가 피해와 개별 위력/범위/쿨다운 차이
- 50개 커스텀 아이템 모델과 전용 텍스처 아틀라스
- 90초 궁극기 재사용 대기시간
- 팀전 다운(30초) 및 5초 구조/부활
- 자기장 축소, 보급품 배럴 생성 및 위치 알림
- 경기 HUD 보스바: 생존자, 팀별 생존자, 자기장 크기
- 경기 전 인벤토리/방어구/경험치/효과 저장 및 종료 후 복구
- 경기 참가·승리·처치 전적 저장, /city stats 및 /city stats top
- Paper 1.21.1, WorldEdit 7.3.8, WorldGuard 7.0.12 패키징

### 리소스팩
서버 패키지의 resourcepacks/CITY-AWAKENING-ResourcePack.zip을 클라이언트의 .minecraft/resourcepacks에 복사한 뒤 활성화하세요. 현재 서버는 리소스팩 자동 전송을 설정하지 않습니다. 현재 아이콘은 16x16 셀의 10x5 아틀라스 기반이며, 64x64 텍스처, 3D 무기 모델, 전용 전투 UI는 아직 남아 있습니다.

## 빌드 및 검수
- Java 21 / Gradle 8.10.2
- gradle --no-daemon clean test build
- GitHub Actions에서 Paper 1.21.1 서버 기동 및 플러그인 로드 확인
- city_build 월드 생성, 생성 표시 파일, Anvil region 데이터, level.dat 저장 확인
- 리소스팩 JSON 50개, 50개 모델 override, PNG 헤더/해상도 검사
- 서버 ZIP 및 리소스팩 ZIP 무결성 검사

최신 서버 패키지는 GitHub Actions의 CITY-AWAKENING-Server-Pack-v0.7.0 artifact입니다. GitHub Actions artifact는 보존 기간이 지나면 만료될 수 있습니다.

## 아직 미완성
- 능력별 완전히 고유한 액티브/궁극기 50종 및 충분한 밸런스 테스트 (현재 10개 효과 유형 기반)
- 팀 점수, 어시스트 및 세부 경기 통계
- 64x64 텍스처, 3D 무기 모델, 전용 전투 UI
- 도시 내부·옥상·조명·대칭·동선의 인게임 시각 검수
- 실제 2~16인 멀티플레이 테스트

자동 빌드 성공은 실제 다인원 클라이언트 플레이 테스트를 대체하지 않습니다. 검증하지 않은 항목은 완료로 표시하지 않습니다.

## 소스 코드 라이선스
프로젝트 소스는 공개 저장소에 게시되어 있지만, CITY: AWAKENING 자체 코드의 재사용 라이선스는 아직 선택하지 않았습니다. 공개 저장소라는 사실만으로 재사용 권한이 생기는 것은 아닙니다.
