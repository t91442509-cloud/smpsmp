# SmpRules (Paper 26.3, Java 25)

## jar 만들기 (GitHub Actions)
1. GitHub에 새 저장소를 만들고 이 폴더 안의 내용을 모두 올립니다.
   `.github/workflows/build.yml`은 숨김 폴더라 빠지기 쉽습니다. 빠졌다면
   "Add file > Create new file"에서 그 경로를 입력하고 내용을 붙여넣으세요.
2. Actions 탭 > build 실행이 끝나면 아래 Artifacts에서 `SmpRules`를 받습니다.
3. 압축을 풀어 나온 jar를 서버의 `plugins` 폴더에 넣고 서버를 다시 켭니다.

월드보더는 4000x4000 (중심 0, 0)이고, 죽으면 본인에게 사망 좌표가 뜹니다.

## 명령어
- `/home` 목록, `/home 이름` 저장 또는 이동
- `/sethome 이름` 위치 덮어쓰기, `/delhome 이름` 삭제
- `/tpa 이름`, `/tpaccept`, `/tpdeny`
- `/totemreset 이름` (OP)

설정은 `plugins/SmpRules/config.yml`에서 바꾼 뒤 서버를 다시 켜면 적용됩니다.

## 테스트 목록
- [ ] /home 저장 후 이동, 이동 중 움직이거나 맞으면 취소
- [ ] /tpa 수락, 거절, 30초 만료, 쿨타임
- [ ] 때리면 컴뱃: 겉날개, 먼 진주, 엔더상자, 셜커상자 차단
- [ ] 토템 2번 발동 후 3번째는 사망
- [ ] 메이스, 창, 돌풍구, 크리스탈, TNT, 네더 침대, 리스폰 정박기 차단
