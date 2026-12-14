# Chemical conduit GameTests

Работа выполнена в изолированном клоне EnderIO от `c1ef95c15a`, Java 25
(`/usr/lib/jvm/java-25-openjdk-amd64`), Mekanism 10.8.0 из
`port-libs/Mekanism-26.1.2-10.8.0.homebaked.jar`.
Продуктивный код и Gradle не изменены.

## Регистрация и достоверность запуска

В исходном каркасе отсутствовал `@Mod` bootstrap тестового модуля.
Первый запуск после добавления тестов дал только vanilla `always_pass`:
[chem-gametests-2.log](../BUILD-LOGS/chem-gametests-2.log).
Таким образом, исходный зелёный результат 1/1 не подтверждал chemical-механику.
Добавлен исключительно тестовый [ModdedConduitsTests.java](../enderio-modded-conduits/src/gametest/java/com/enderio/modded_conduits/gametests/ModdedConduitsTests.java),
инициализирующий штатный NeoForge test framework по образцу соседнего `EnderIOTests`.

Финальный chemical-прогон: **10/10 модовых**, включая исходный каркасный
`chemicalConduitBasicTransfer`; **11/11 required вместе с vanilla `always_pass`**,
`BUILD SUCCESSFUL`, exit 0:
[chem-gametests-6.log](../BUILD-LOGS/chem-gametests-6.log).
В логе есть `Found 10 tests`, отдельные статусы `PASSED` всех десяти и
`All 11 required tests passed`.
[JUnit chemical: tests=10, failures=0, skipped=0](../BUILD-LOGS/chemical-junit/testframework-enderio_modded_conduits_tests-tests-20261214171011.junit.xml).
Последующая правка только упорядочила imports; повторная компиляция успешна:
[chem-gametests-7.log](../BUILD-LOGS/chem-gametests-7.log).

## Девять новых тестов

Все находятся в [ChemicalConduitTests.java](../enderio-modded-conduits/src/gametest/java/com/enderio/modded_conduits/gametests/conduits/chemical/ChemicalConduitTests.java).
Все девять имеют итог **PASS** в [финальном chemical-логе](../BUILD-LOGS/chem-gametests-6.log).

| Имя | Проверяемый сценарий |
| --- | --- |
| `chemicalBundleInsertion` | Реальное размещение кондуита builder/helper-ом; наличие нужного кондуита в bundle, двух подключений к настоящим танкам, узла сети и нулевых остатков. |
| `chemicalTankExtraction` | Sided `ResourceHandler<ChemicalResource>` настоящего basic chemical tank: извлечение 400 из 1000 откатывается без commit; commit оставляет ровно 600. Возвращённое количество проверяется отдельно. |
| `chemicalTankInsertion` | Вставка 700 через sided capability: rollback оставляет 0, commit сохраняет 700 hydrogen; последующая вставка oxygen отвергается без изменения содержимого. |
| `chemicalMatchingBasicFilter` | Настоящий basic filter item с allow-list hydrogen в extraction-слоте; ticker переносит 1000, остатки 0/1000. |
| `chemicalMismatchingBasicFilter` | Allow-list oxygen в insertion-слоте блокирует hydrogen: 1000/0 спустя 30 тиков; замена на hydrogen разрешает штатный перенос до 0/1000. |
| `chemicalTickerTransfer` | `NEVER_ACTIVE` удерживает 1000/0; переключение на `ALWAYS_ACTIVE` запускает настоящий `ChemicalTicker`, итог 0/1000. |
| `chemicalPartialCapacityTransfer` | При свободном объёме назначения 137 из источника с 1000 переносится ровно 137; остатки 863/capacity повторно проверяются после ещё 20 тиков при полном танке. |
| `chemicalDisconnectStopsTransfer` | Сначала доказан перенос 1000; `ConnectionConfig.disconnected()` отключает источник, новая порция 1000 остаётся на месте, затем повторное включение даёт 0/2000. Лимит 160 тиков покрывает фазы 40+30+40. |
| `chemicalEnderDenyFilter` | Реальный `EnderChemicalFilter` через capability установленного предмета: deny-list hydrogen блокирует 1000/0; смена списка на oxygen разрешает hydrogen до 0/1000. |

## Механизм и ограничения покрытия

Два блока — настоящие `MekanismBlocks.BASIC_CHEMICAL_TANK`, не заглушки.
Их chemical sides настроены `INPUT_OUTPUT`, собственный eject отключён.
Начальные запасы задаются через `IChemicalTank.setContents` в транзакции только
для подготовки. Между танками переносит исключительно продуктивный ticker;
в тестах нет собственной реализации переноса и нет ручного вызова ticker.
Проверяются точные количества с обеих сторон, hydrogen identity и согласие
с sided capability, поэтому потеря/дублирование вещества не скроется за
одним лишь положительным результатом вставки.

Восстановленный `MekanismModule` регистрирует только `BASIC_CHEMICAL_FILTER`,
его capability возвращает компонент `EnderChemicalFilter`; у
`EnderChemicalFilterItem.Type` есть только `BASIC`. Отдельного ender filter
item/tier здесь нет. Поэтому девятый сценарий проверяет имеющуюся реализацию
`EnderChemicalFilter` в deny-list режиме через настоящий conduit extraction
slot. Allow-list проверен и на extract, и на insert. GUI/сетевые codecs фильтра,
несколько сетевых веток, приоритеты, смешанные tiers, throughput за один тик,
физическое разрушение кабеля, unload/reload и другие химикаты не покрыты.
Disconnect здесь означает штатное отключение IO через connection config.
Исходный десятый каркас оставлен smoke-тестом размещения/конфигурации с barrels;
проверки переноса обеспечивают новые тесты.

Context7 недоступен среди инструментов сессии. Использован локальный `javap`
для Mekanism `ChemicalResource`, `IResourceContainer`, `TileEntityChemicalTank`,
`RelativeSide`, `ConfigInfo`, chemical registry holders; сохранён
[вывод API](../BUILD-LOGS/chemical-local-api.txt).
Также проверены `ResourceHandler`/`Transaction` из используемого NeoForge
26.1.2.126 и аннотация framework `GameTest.timeoutTicks`.
Указанного `runtime/dumps/registry/mekanism/chemical.txt` внутри этого клона
не оказалось; использованы реальные registry holders `HYDROGEN`/`OXYGEN`,
подтверждённые javap и успешными серверными тестами.

## Последовательность проверок

Каждый Gradle запуск выполнен последовательно с `JAVA_HOME` Java 25.
Существовавшие логи не перезаписывались.

| Лог | Команда/результат |
| --- | --- |
| [chem-gametests-1.log](../BUILD-LOGS/chem-gametests-1.log) | `:enderio-modded-conduits:compileGametestJava --console=plain`: успешно. |
| [chem-gametests-2.log](../BUILD-LOGS/chem-gametests-2.log) | `:enderio-modded-conduits:runGameTestServer --console=plain`: успешно только vanilla 1/1, обнаружено отсутствие bootstrap. |
| [chem-gametests-3.log](../BUILD-LOGS/chem-gametests-3.log) | compile после bootstrap: успешно. |
| [chem-gametests-4.log](../BUILD-LOGS/chem-gametests-4.log) | Первый реальный запуск: 9/10 chemical PASS, 1 timeout disconnect; 10/11 всего. Сумма фаз 110 превышала стандартный timeout 100. |
| [chem-gametests-5.log](../BUILD-LOGS/chem-gametests-5.log) | compile после увеличения timeout только disconnect до 160: успешно. |
| [chem-gametests-6.log](../BUILD-LOGS/chem-gametests-6.log) | chemical run: **10/10 chemical, 11/11 всего**, успешно. |
| [chem-gametests-7.log](../BUILD-LOGS/chem-gametests-7.log) | compile после упорядочивания imports: успешно. |
| [chem-gametests-8.log](../BUILD-LOGS/chem-gametests-8.log) | Обязательный `./gradlew :enderio:runGameTestServer --console=plain`: результат ниже. |

## Регрессия EnderIO

Выполнена обязательная команда `./gradlew :enderio:runGameTestServer --console=plain`
с Java 25: **59/59 модовых тестов**, **60/60 required вместе с vanilla
`always_pass`**, `BUILD SUCCESSFUL`, exit 0.
[Полный regression log](../BUILD-LOGS/chem-gametests-8.log),
[JUnit: tests=59, failures=0, skipped=0](../BUILD-LOGS/enderio-regression.junit.xml).
Это отдельный запуск основного EnderIO, не подмена его chemical-набором.

После проверок `git diff --check` прошёл без замечаний. В локальный коммит
включены только два тестовых Java-файла и этот отчёт. Исходные console/JUnit/API
логи оставлены локальными артефактами в `BUILD-LOGS/`, не нормализованы и не
перезаписаны; они не включены в коммит. Изменений продуктивного кода нет.
