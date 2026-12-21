# Eomcraft-Tweaks (NeoForge 1.21.1)

EOMCRAFT 모드팩용 게임플레이 조정 모드의 Minecraft 1.21.1 / NeoForge 판.
1.20.1 Forge 판(`main` 브랜치)의 기능을 하나씩 옮기는 중이다.

## 옮긴 기능

- **마법 근접 피해**: Iron's Spellbooks 학파가 정해진 무기(Simply Swords 유니크 등)로 때리면
  `근접 피해 x ratio x (주문력 보너스 + 학파 주문력 보너스)`만큼 추가 마법 피해(`minecraft:indirect_magic`)를 준다.
  - 예: 주문력 +300%, 화염 주문력 +50%, 10 피해 brimstone_claymore 타격 → 근접 10 + 마법 10 x 0.5 x 3.5 = 17.5
  - 여러 학파 무기(`fire|holy`)는 플레이어의 학파 보너스가 가장 높은 쪽을 쓴다.
  - `weapons` 목록(기본 `simplyswords:*`)의 무기는 무기 자체에 `irons_spellbooks:<학파>_spell_power`가 붙어 있으면 그 학파로 친다.
  - 설정: `config/eomcraft_tweaks-common.toml`의 `[spell_melee]` (1.20.1 판과 같은 이름이라 그대로 옮길 수 있다).
  - Iron's Spellbooks / Simply Swords는 선택 의존성이다. 없으면 아무 일도 하지 않는다.

## 빌드

Java 21이 필요하다.

```
./gradlew build
```

결과물: `build/libs/eomcraft_tweaks-<버전>.jar`
