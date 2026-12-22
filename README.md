# Eomcraft-Tweaks (NeoForge 1.21.1)

EOMCRAFT 모드팩용 게임플레이 조정 모드의 Minecraft 1.21.1 / NeoForge 판.
1.20.1 Forge 판(`main` 브랜치)의 기능을 하나씩 옮기는 중이다.

## 옮긴 기능

- **마법 근접 피해**: Iron's Spellbooks 학파가 정해진 무기(Simply Swords 유니크 등)를 들면
  `무기 공격력 x ratio(0.5) x 주문력`만큼 마법 피해를 준다. 주문력 = `spell_power x <학파>_spell_power` (Iron's 주문 피해와 같은 곱, 기본 100%).
  - Lodestone이 있으면 이 값이 무기를 드는 동안 플레이어의 **Lodestone 마법 피해 속성**(`lodestone:magic_damage`)이 된다.
    Lodestone이 근접 타격마다 그만큼 `minecraft:magic` 피해를 넣는다 (공격 충전량·마법 저항·마법 숙련도 적용, 장비의 마법 피해와 합쳐짐).
    Lodestone이 없거나 `useLodestone = false`면 같은 값을 따로 `minecraft:indirect_magic` 피해로 넣는다.
  - 무기 공격력은 툴팁의 공격 피해(플레이어 기본 공격력 + 무기 수치)다. 다른 장비·효과의 공격력은 넣지 않는다.
  - 예: 주문력 150%, 화염 주문력 120%, 공격력 10 brimstone_claymore → 마법 피해 10 x 0.5 x 1.8 = 9
  - 여러 학파 무기(`fire|holy`)는 플레이어의 학파 주문력이 가장 높은 쪽을 쓴다.
  - `weapons` 목록(기본 `simplyswords:*`)의 무기는 무기 자체에 `irons_spellbooks:<학파>_spell_power`가 붙어 있으면 그 학파로 친다.
  - 설정: `config/eomcraft_tweaks-common.toml`의 `[spell_melee]` (1.20.1 판과 같은 이름이라 그대로 옮길 수 있다).
  - Iron's Spellbooks / Simply Swords / Lodestone은 선택 의존성이다. 없으면 아무 일도 하지 않는다.

- **치명타 통합 (Apothic Attributes)**: 치명타는 Apothic Attributes 치명타 하나로 통일한다.
  - 점프 치명타(바닐라 낙하 공격 x1.5)는 꺼진다. 근접 치명타는 `apothic_attributes:crit_chance` / `crit_damage` 확률 굴림만 남는다.
  - Apothic 치명타 효과는 점프 치명타 효과로 바뀐다: Apothic 자체 치명타 파티클 대신 바닐라 치명타 소리와 별 파티클이 나오고,
    피해 숫자 모드(Shatterpoint 노란 숫자, Target Dummy `피해 (배율x)`)에 치명타로 표시된다.
    꺼진 점프 공격은 그 모드들에서도 치명타로 표시되지 않는다.
  - GTBCS Spell Lib 주문 치명타도 점프 치명타 효과(소리, 별 파티클)가 나오고 피해 숫자 모드에 치명타 숫자로 표시된다.
  - GTBCS Spell Lib 주문 치명타가 Apothic 치명타를 따라간다:
    `spell_crit_chance += crit_chance`, `spell_crit_damage += crit_damage - 1`.
    기본값은 근접과 같은 5% / x1.5이고, 장비의 주문 치명타 수치는 그 위에 더해진다. GTBCS 속성 값 자체가 오르므로 스탯 화면에도 보인다.
  - 주문과 마법 근접 추가 피해에는 Apothic이 치명타를 다시 굴리지 않는다 (치명타 두 번 방지).
  - Lodestone 마법 피해(`lodestone:magic_damage`, 마법 근접 피해 포함)에는 치명타가 적용되지 않는다 (`lodestoneMagicCanCrit`).
  - 설정: `[crit]`의 `disableJumpCrit`, `apothicCritEffect`, `spellCritEffect`, `spellCritFromApothic`.

## 빌드

Java 21이 필요하다.

```
./gradlew build
```

결과물: `build/libs/eomcraft_tweaks-<버전>.jar`
