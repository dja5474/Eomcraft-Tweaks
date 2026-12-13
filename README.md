# Eomcraft-Tweaks (Forge 1.20.1)

- Minecraft 1.20.1 / Forge 47.4.20 (EOMCRAFT 모드팩과 동일) / 공식(Mojang) 매핑 / Java 17
- Mixin: MixinGradle이 `eomcraft_tweaks.refmap.json` 생성
- `libs/` : 모드팩에서 복사한 의존성 jar (PlayerAnimator, FTB Teams/Quests/Library, Architectury,
  Better Combat, Spell Engine/Power, Lethality, Simply Swords, Photon). `fg.deobf`로 리매핑해서 사용.

## 자주 쓰는 명령

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 17)
./gradlew build        # build/libs/eomcraft_tweaks-1.0.0.jar (reobf 완료본)
./gradlew runClient    # 개발용 클라이언트 실행
```

IntelliJ IDEA: 폴더를 열면 Gradle 프로젝트로 인식됨. Gradle JVM은 17로 설정.

## 소스

`src/main/java` 는 배포 jar(1.0.0)를 리매핑 + Vineflower 디컴파일해 복원한 것 (주석 없음, 일부 지역변수명 변형).
복원 시 컴파일 오류 20개를 수정함 (raw List 캐스트, mixin `(T)(Object)this` 캐스트, 제네릭 타입 지정).
원본 jar는 `tools/original/` 에 보관. 리매핑만 다시 하려면 `./gradlew remapOriginal`.

## 추가 기능

- `server/BowDamage.java` : 플레이어가 쏜 모든 활 화살의 직격 데미지 = ranged_weapon:damage (풀차지 기준).
- `server/BowDamageData.java` : 활별 데미지 데이터팩 — `data/<네임스페이스>/bow_damage/*.json`
  ```json
  { "minecraft:bow": 6, "too_many_bows:dark_bow": 20, "#forge:tools/bows": 7 }
  ```
  활 자체의 ranged_weapon:damage 기본값을 이 값으로 교체 (툴팁·제련%·레벨 스탯 모두 반영). 아이템 id가 태그보다 우선.
  `/reload` 로 즉시 반영 (들고 있는 활은 다시 들면 갱신). 예시: `examples/datapack/`
