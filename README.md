# Eomcraft-Tweaks (Forge 1.20.1)

EOMCRAFT 모드팩 전용 모드. 전투(패링·구르기), 레벨·스탯, 무기 제련, 보스러시, 파티, 칭호와
모드팩에 들어 있는 여러 모드(활·마법·보스 모드)의 호환 수정을 한 모드에 모아 둔 것.

설정 파일: `config/eomcraft_tweaks-common.toml` (대부분의 기능), `config/eomcraft_tweaks-levels.toml` (레벨·스탯).
아래 기능 대부분은 설정에서 켜고 끄거나 수치를 바꿀 수 있다.

---

## 기능

### 1. 패링 (기본 키: R)

- 키를 누르면 짧은 패링 판정 시간(기본 0.4초)이 열린다.
  - 바라보는 방향(기본 정면 180°)에서 오는 근접 공격은 패링 → 피해 없음, 공격자를 밀쳐내고 약화·구속을 건다.
  - 뒤에서 오는 공격은 그대로 맞는다.
- 패링에 성공하면 짧은 시간 동안 판정이 이어져 연속 패링이 가능하다(연속 패링 모션은 더 빠르게 재생).
- 투사체도 패링할 수 있다(튕겨 냄).
- 성공 시 효과음(4종 중 랜덤), 화면 번쩍임, 파티클, 1인칭/3인칭 애니메이션(PlayerAnimator).
- 실패/성공에 따라 다른 재사용 대기시간. HUD의 패링 게이지(위치 조절 가능)는 평소에는 숨어 있다가
  패링을 쓰면 나타나고, 다시 충전되면 1초 뒤부터 서서히 사라진다.
- Hit Indicator 연동: 빨간 강공격(돌진·내려찍기)은 패링 불가.

### 2. 구르기 (기본 키: 왼쪽 Alt)

- 이동 방향(없으면 앞)으로 구르며, 잠깐 무적이 된다. 뒤로 구를 때는 거리가 다르다.
- 구르기로 실제 공격을 피하면 재사용 대기시간이 크게 줄어든다.
- HUD에 구르기 아이콘 표시, 구르기 애니메이션.
- Hit Indicator 연동: 파란 필중 공격은 구르기로 피할 수 없음.

### 3. 레벨 · 스탯

- 플레이어 레벨: 적대 몹을 잡으면 경험치(몹 체력·몹 레벨 비례). 최대 레벨 설정 가능.
- 레벨에 따라 최대 체력이 자동으로 오른다(기본: 2레벨마다 +2, 80레벨까지).
- 레벨업마다 스탯 포인트 → 인벤토리의 레벨 배지를 눌러 스탯 화면에서 분배.
  - 체력 / 공격력 / 활 피해(Ranged Weapon API) / 주문력·최대 마나(Iron's Spellbooks).
- **스텟 초기화 스크롤**: 우클릭하면 쓴 스탯 포인트를 모두 돌려받는다.
- 레벨 게이트: 특정 레벨에서 지정한 몹(예: 워든)을 잡아야 다음 레벨로 올라갈 수 있다. 근처 플레이어도 처치 인정.
- 몹 레벨: 적대 몹이 접속 중인 플레이어 최고 레벨 근처의 레벨로 스폰되어 능력치가 오른다.
  원거리 공격에도 레벨 보너스 적용. 특정 몹은 고정 레벨 지정 가능. 머리 위에 `Lv. N` 표시.
- 명령어: `/eomlevel get | set | addxp | resetstats` (관리용).

### 4. 무기 제련 (모루의 "제련" 탭)

- 모루 화면에 탭이 추가되어, **제련의 돌**로 무기 등급을 올린다.
  - 하급 / 중급 / 상급 / 그림자 제련의 돌 — 돌마다 나오는 등급과 성공·실패 확률이 다르다.
- 등급에 따라 능력치가 바뀐다(`data/eomcraft_tweaks/refine_stats/`의 melee / ranged / staff 데이터).
  - 근접: 공격력·공격 속도 / 활·석궁: 원거리 피해·당김 속도·투사체 속도 / 지팡이: 주문력·쿨감·마나 소모.
- 상자에서 찾거나 제작한 무기에는 낡음 / 일반 / 희귀 등급이 무작위로 붙는다.
- 인벤토리 칸에서 등급 색의 빛줄기, 툴팁에 등급 표시.
- 제련 가능 대상은 설정의 `include` / `exclude` / `meleeOverride`로 조정.

### 5. 보스러시

- **재앙을 불러오는 돌**: 우클릭을 5초간 누르면 보스러시 전용 차원으로 이동.
- 정해진 순서(`data/eomcraft_tweaks/boss_rush/order.json`)대로 보스를 처치한다.
  - 제한 시간(보스와 싸우는 동안만 흐름), 보스 사이 휴식 시간, 전용 HUD·음악.
  - 보스는 아무것도 떨어뜨리지 않는다. 경기장 블록은 보호되고, 경기장 안에서는 발전과제가 오르지 않는다.
  - 명령어: `/bossrush leave | next | skip | start | time`.
- 보스 관련 조정:
  - 모든 보스(`eomcraft_tweaks:bosses` 태그)가 디버프(독·구속·약화 등)를 받는다.
  - 언더월드 나이트(Bosses' Rise): 면역 스택 방패로 공격을 막지 않음, 보스러시에서는 1페이즈에서 바로 사망.
  - 로어링 나이트 / 카이조 나이트의 한 방 피해 상한 제거.
  - 자에보라스(Travel Optics) 원소 보호막 체력 조정.
  - KubeJS/EntityJS로 정한 몹 최대 체력이 다른 모드 설정에 덮어써지지 않게 고정.

### 6. 파티 (기본 키: P) · 칭호 · 채팅

- 파티 화면: FTB Teams 기반 파티 생성·초대·참가·공개 설정. 파티원끼리 공격 불가.
- 칭호: FTB Quests 퀘스트를 깨면 퀘스트 이름이 칭호가 되어 이름 앞에 표시된다
  (퀘스트 태그 `title`, 퀘스트 id 목록, 또는 모든 퀘스트). 접속·퇴장 메시지에는 칭호 없이 이름만.
- 아이템 공유: 인벤토리에서 아이템 위에 마우스를 두고 Shift + T → 채팅에 아이템이 올라가고, 다른 사람이 툴팁을 볼 수 있다.

### 7. 무기 · 근접 전투

- **돌 / 에메랄드 무기**: Simply Swords의 무기 종류 15가지(롱소드, 쌍검, 레이피어, 카타나, 사이, 창, 글레이브,
  워글레이브, 커틀러스, 클레이모어, 그레이트액스, 그레이트해머, 차크람, 낫, 할버드)를 돌·에메랄드 재질로 추가.
  Better Combat 동작은 Simply Swords 철 무기와 같고, 전용 크리에이티브 탭이 있다.
  - Simply Swords 1.70 이상이 있으면 무기 종류별 **implicit**(카타나 치명타, 글레이브 출혈 등)이 붙는다.
- 무기 타격 효과: 설정으로 특정 무기의 근접 공격에 상태이상을 걸고, 중첩·폭발(최대/현재 체력 % 피해)까지 지정.
- 무기 투사체: 설정으로 지정한 무기를 휘두르면 Lethality 무기의 투사체(가엘의 해골, 악마의 낫·쇠스랑)가 나간다.
- 마법 근접 피해: Iron's Spellbooks 학파가 정해진 무기(Simply Swords 유니크 등)로 때리면 주문력에 비례한 추가 마법 피해.
- 지속 피해(예: Lethality 헥스 플레임)가 근접 타격의 무적 시간에 먹히지 않도록 피해 종류별 간격 조정.
- 치명타 속성 통합: Gametech 마법 라이브러리·Apothic Attributes의 치명타 확률/피해를 Brutality 치명타로 합쳐서 적용.

### 8. 활 · 석궁

- 활 피해 통일: 플레이어가 쏜 화살의 직격 피해 = 활의 `ranged_weapon:damage`(풀차지 기준).
- 활별 피해 데이터팩: `data/<네임스페이스>/bow_damage/*.json`으로 활마다 기본 피해 지정 (아래 "데이터팩" 참고).
- Terramity 총기 피해 통일: 탄환 피해 = 총의 `ranged_weapon:damage`. 툴팁에 표시되고 레벨 스탯·장신구 보너스도 반영된다.
  산탄총은 탄환 전부를 합친 값, 로켓·운석포는 폭발 피해 기준. 연사 총(자동·점사·레이저 소총)은 추가 피해를 1/3만 받는다. 총별 기본값도 `bow_damage` 데이터팩으로 바꾼다(없으면 `GunDamage`의 기본값).
  던지는 폭탄을 쏘는 `handcannon`은 제외.
- `ranged_weapon:pull_time`(당김 속도)이 Too Many Bows 등 자체 발사 코드를 쓰는 활에도 적용.
  Punchy 1인칭 당김 애니메이션도 그 속도에 맞춰 빨라진다.
- 새 속성:
  - `eomcraft_tweaks:infinity_arrow` — 화살을 소모하지 않을 확률. 1이면 화살이 없어도 발사(모든 모드의 활·석궁).
  - `eomcraft_tweaks:draw_movement` — 활을 당기는 동안의 이동 속도 감소를 줄인다. 1이면 감소 없음 + 달리기 유지.
- Apothic Attributes의 `arrow_damage` / `arrow_velocity`가 `ranged_weapon:damage` / `velocity`로 반영.
- Archers 모드의 **자동 발사 갈고리**를 모든 활·석궁에 모루로 장착 가능. 당김 속도에 맞춰 풀차지 후 발사.
- FDBosses의 **번개 코어**를 모든 활에 장착 가능. 코어 활로 쏜 화살이 몹에 맞으면 번개 스킬 발동.
- 플레이어의 화살·볼트·삼지창은 엔더맨처럼 투사체를 피하거나 막는 몹·보스에게도 맞는다(`piercing_shot` 피해로 다시 적용).

### 9. 다른 모드 호환 · 화면

- Spell Engine: 스킬 쿨타임 동안 무기의 우클릭 기능(활 쏘기 등)이 막히지 않도록 분리.
- Brutality의 Photon 이펙트 끄기(Let There Be Atmosphere와 같이 쓰면 화면이 검게 되는 문제), 지정한 모드의 이펙트도 끄기.
- Brutality / Lethality 아이템 툴팁의 희귀도 줄(Mythic 등) 숨기기.
- **상인 대화창**: 거래창이 열리는 모든 개체(주민·떠돌이 상인과, 바닐라 거래 시스템을 쓰는 모든 모드의 상인)를 우클릭하면
  거래창 대신 Saint's Dragons의 NPC 대화창(같은 텍스처·타자 효과·목소리)이 먼저 뜬다. "거래하자."를 고르면 거래창으로 넘어간다
  (숫자키 1·2로도 선택). 거래 조건은 각 모드의 원래 판정을 그대로 쓰므로 **실제로 거래가 가능할 때만** 대화창이 뜨고,
  아니면 원래 반응(고개 젓기, 이야기, 시간대 안내 등)이 나온다. 웅크리고 우클릭하면 바로 거래창.
  자체 대화가 있는 개체(Saint's Dragons, BielGG의 Mae·Shada·Game Master)는 제외.
  거래·대화 중인 상인은 제자리에 서서 플레이어를 쳐다본다.

---

## 데이터팩

- 활별 피해: `data/<네임스페이스>/bow_damage/*.json`
  ```json
  { "minecraft:bow": 6, "too_many_bows:dark_bow": 20, "#forge:tools/bows": 7, "terramity:basic_rifle": 7 }
  ```
  활 자체의 `ranged_weapon:damage` 기본값을 이 값으로 교체한다(툴팁·제련%·레벨 스탯 모두 반영). 아이템 id가 태그보다 우선.
  `/reload`로 바로 반영된다(들고 있는 활은 다시 들면 갱신). 예시: `examples/datapack/`
- 제련 능력치: `data/eomcraft_tweaks/refine_stats/{melee,ranged,staff}.json`
- 보스러시 순서: `data/eomcraft_tweaks/boss_rush/order.json`
- 보스 목록(디버프 적용 대상): 엔티티 태그 `eomcraft_tweaks:bosses`

---

## 개발

- Minecraft 1.20.1 / Forge 47.4.20 (EOMCRAFT 모드팩과 동일) / 공식(Mojang) 매핑 / Java 17
- Mixin: MixinGradle이 `eomcraft_tweaks.refmap.json` 생성
- `libs/` : 모드팩에서 복사한 의존성 jar (PlayerAnimator, FTB Teams/Quests/Library, Architectury,
  Better Combat, Spell Engine/Power, Lethality, Simply Swords 1.70.2, Photon, Gametech Spell Lib,
  FDLib/FDBosses, GeckoLib, Block Factory's Bosses, Hit Indicator). `fg.deobf`로 리매핑해서 사용.

### 자주 쓰는 명령

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 17)
./gradlew build        # build/libs/eomcraft_tweaks-1.0.0.jar (reobf 완료본)
./gradlew runClient    # 개발용 클라이언트 실행
```

IntelliJ IDEA: 폴더를 열면 Gradle 프로젝트로 인식됨. Gradle JVM은 17로 설정.

### 소스

`src/main/java` 대부분은 배포 jar를 리매핑 + 디컴파일해 복원한 것이라 주석이 없고 일부 지역변수명이 변형되어 있다
(`var10000`, `name_` 등). 복원 후 컴파일 오류(raw List 캐스트, mixin `(T)(Object)this` 캐스트, 제네릭 타입,
겹치는 변수명)를 수정했다.
