CITY: AWAKENING v0.11.0
Paper 1.21.1 / Java 21

설치 및 실행
1. Java 21을 설치합니다.
2. eula.txt를 읽고 동의하는 경우에만 eula=false를 eula=true로 바꿉니다.
3. start.bat을 실행합니다.
4. 최초 실행 시 플러그인이 별도 city_lobby 공중 대기실 월드를 생성합니다.
5. 최소 2명이 접속하면 관리자가 /city start로 경기를 시작할 수 있습니다.

대기실 명령어
- /city lobby : 대기실 광장으로 이동
- /city parkour : 비밀 칭호가 있는 점프맵 시작
- /city titles : 획득한 칭호 UI 열기
- 이름표 형태의 칭호 보관함 아이템 우클릭 : 칭호 UI 열기

관리자 명령어
- /city status
- /city start
- /city cancel
- /city stop
- /city mode solo|team
- /city setlobby : 현재 대기실 월드 위치를 새 복귀 지점으로 지정
- /city build
- /city visit

주의사항
- city_lobby와 city_build는 서로 다른 월드입니다.
- 최초 생성된 city_lobby 월드는 마커가 존재하면 재생성하지 않습니다. 월드를 초기화하려는 경우 서버를 종료한 뒤 해당 월드 백업을 먼저 만드세요.
- 리소스팩은 배포된 ZIP을 각 클라이언트의 resourcepacks 폴더에 넣고 Minecraft 설정에서 활성화해야 합니다.
- eula.txt 동의 여부는 운영자가 직접 결정해야 합니다.
- 서버와 월드 데이터는 콘솔에서 stop 명령어로 정상 종료해 저장하세요.
