# CPPT_Maistruk_BM_KI-302_1

Лабораторні роботи з курсу «Кросплатформні засоби програмування».
Автор: Майструк Б. М., група КІ-302, підгрупа 1. Варіант 15 — «Доставлення посилок».

[![CI](https://github.com/BodiBeY/CPPT_Maistruk_BM_KI-302_1/actions/workflows/ci.yml/badge.svg)](https://github.com/BodiBeY/CPPT_Maistruk_BM_KI-302_1/actions/workflows/ci.yml)
[![Python checks](https://github.com/BodiBeY/CPPT_Maistruk_BM_KI-302_1/actions/workflows/python.yml/badge.svg)](https://github.com/BodiBeY/CPPT_Maistruk_BM_KI-302_1/actions/workflows/python.yml)

## Лабораторна робота № 7 — Об'єктно-орієнтована обробка даних у Python

Пакет у теці [`python/`](python/) перейменовано на `kzp_lab07` (версія `2.0.0`, тег `py-v2.0.0`).
Словникові записи замінено об'єктами; формат CSV і перші 18 рядків звіту не змінилися,
у кінець звіту додано розділ про вартість доставлення.

| Клас | Роль |
|------|------|
| `Parcel` | базова посилка: `tracking`, `city` (лише читання); `weight`, `days`, `status` — `@property` із setter-перевіркою; `__str__`, `__repr__`, `__eq__` |
| `RegularParcel` | `delivery_cost() = 40 + 8·вага + 5·дні` |
| `ExpressParcel` | термін ≤ 2 дн.; `delivery_cost() = 90 + 15·вага + 25·(2 − дні)` |
| `CostedParcel` | `Protocol`: `tracking`, `city`, `delivery_cost()` — те, що потрібно аналізу вартості |
| `WeightTotals`, `ReportSummary` | `@dataclass(frozen=True)` — незмінні підсумки |
| `make_parcel` | фабрика: `days ≤ 2` → `ExpressParcel`, інакше `RegularParcel` (CSV-поля не змінились) |

```text
python/src/kzp_lab07/
├── models.py      класи, Protocol, dataclass, фабрика
├── loader.py      CSV → об'єкти, DataError з номером рядка
├── analysis.py    обчислення через спільні методи, без перевірок підтипу
├── reporting.py   звіт: частина лаби № 6 + вартість доставлення
├── errors.py      DataError
└── cli.py         kzp-lab07 <csv> <звіт>, коди 0/1/2/3
```

Нова частина звіту для `data/parcels.csv`:

```text
Вартість доставлення, грн (delivery_cost):
  за видом: експрес: 3; звичайна: 4
  загальна: 873.83
  найдорожча: UA-3004 — 218.00 (експрес)
Середня вартість за містом, грн:
  Дніпро: 83.80
  Київ, Оболонь: 126.25
  Львів: 172.75
  Одеса: 131.60
  Харків: 55.08
```

```powershell
cd python
.venv\Scripts\python -m pip install -e ".[dev]"
.venv\Scripts\python -m pytest            # 82 passed
.venv\Scripts\ruff check .
.venv\Scripts\ruff format --check .
.venv\Scripts\python -m kzp_lab07.cli data\parcels.csv reports\summary.txt
```

`tests/test_compat.py` перевіряє, що перші 18 рядків звіту побайтово збігаються зі звітом
версії `py-v1.0.0` (`tests/data/lab06-report.txt`).

Звіти попередніх робіт: [`docs/lab01`](docs/lab01/REPORT.md) … [`docs/lab06`](docs/lab06/REPORT.md).

## Лабораторна робота № 6 — Обробка даних засобами Python

> Команди цього розділу стосуються тега `py-v1.0.0` (пакет `kzp_lab06`); з лаби № 7 пакет називається `kzp_lab07`.

Окремий Python-пакет у теці [`python/`](python/): читає CSV варіанта 15 через `csv.DictReader`,
перетворює значення на типи, рахує показники та записує детермінований звіт у UTF-8.
Java-частина не змінювалась.

```text
python/
├── pyproject.toml            пакет kzp-lab06 1.0.0, dev-залежності, CLI, pytest, ruff
├── src/kzp_lab06/
│   ├── errors.py             DataError
│   ├── loader.py             читання CSV, перевірка заголовка, перетворення типів
│   ├── analysis.py           відбір, агрегування, множина, summarize(*metrics, **labels)
│   ├── reporting.py          текст звіту і запис через with + Path.open
│   └── cli.py                аргументи, коди завершення, межа помилок
├── tests/                    pytest: 52 тести
├── data/parcels.csv          контрольний набір (7 записів)
└── data/parcels-broken.csv   пошкоджений набір для сценарію помилки
```

**Формат CSV** (UTF-8, заголовок обов'язковий):

| Поле | Тип після читання | Правило |
|------|-------------------|---------|
| `tracking` | `str` | непорожній, верхній регістр, унікальний |
| `weight` | `float` | > 0 |
| `city` | `str` | непорожнє, зайві пробіли стиснуто; може містити кому (у лапках) |
| `status` | `str` | `created`, `in_transit` або `delivered` (регістр нормалізується) |
| `days` | `int` | ≥ 0 |

**Запуск (Windows, PowerShell):**

```powershell
cd python
python -m venv .venv
.venv\Scripts\python -m pip install -e ".[dev]"
.venv\Scripts\python -m pytest
.venv\Scripts\ruff check .
.venv\Scripts\ruff format --check .
.venv\Scripts\python -m kzp_lab06.cli data\parcels.csv reports\summary.txt
```

У macOS та Ubuntu замість `.venv\Scripts\` — `.venv/bin/`. Після активації середовища
доступна й команда `kzp-lab06 data/parcels.csv reports/summary.txt`.

Коди завершення: `0` — звіт записано; `1` — помилка даних (`DataError`, повідомлення з номером
рядка в stderr); `2` — неправильні аргументи; `3` — звіт неможливо записати.

**Звіт для `data/parcels.csv`:**

```text
Звіт: доставлення посилок (варіант 15)
Вхідний файл: parcels.csv
Записів: 7
Середня вага, кг: 3.57
Найдовша доставка: UA-3005 — 7 дн. (Дніпро)
У дорозі (status = in_transit): 4
  UA-3001 — Львів, 2.50 кг, 2 дн.
  UA-3003 — Одеса, 12.40 кг, 5 дн.
  UA-3005 — Дніпро, 1.10 кг, 7 дн.
  UA-3007 — Харків, 0.01 кг, 3 дн.
Кількість за містом:
  Дніпро: 1
  Київ, Оболонь: 1
  Львів: 2
  Одеса: 2
  Харків: 1
Міста (5): Дніпро; Київ, Оболонь; Львів; Одеса; Харків
Посилки від 1.00 кг: 5; сумарна вага, кг: 24.20; сумарні дні: 21
```

CI: workflow `Python checks` (`.github/workflows/python.yml`) на Ubuntu, Windows і macOS запускає
pytest, `ruff check`, `ruff format --check`, збирає wheel, ставить його в чисте середовище, перевіряє
успішний і помилковий сценарії CLI та публікує артефакт `wheel-<ОС>-<номер запуску>`.
Версія Python-пакета — `1.0.0`, Git-тег — `py-v1.0.0`.

## Лабораторна робота № 5 — Параметризоване сховище, винятки й CSV-експорт

Коректні посилки тепер зберігаються в `Repository<Parcel>`. Прапорець `--export <файл>`
записує їх у CSV (UTF-8), читає файл назад і порівнює списки (round-trip). Звіт без
`--export` **не змінився** (`Lab01CompatibilityTest` проходить).

**Новий необов'язковий сьомий стовпець вхідного файла — габарити** `ДxШxВ` у см
(`30x20x10`, кожен вимір 1–9999). Рядки з 5 або 6 полями читаються як раніше, габарити порожні.

```text
id;weightKg;city;deliveryDays;express[;status[;dimensions]]
UA-3001;2.50;Львів;2;false;IN_TRANSIT;30x20x10
```

| Клас | Роль |
|------|------|
| `Repository<T>` | `add`, `all()` (незмінний знімок), `find(Predicate<? super T>)`, `size()` |
| `@CsvColumn` | `@Retention(RUNTIME)`, `@Target(FIELD)`, `String value()` — текст заголовка |
| `CsvExporter` | рефлексія: анотовані поля класу й суперкласів, сортування за Java-іменем, екранування, UTF-8 |
| `CsvParser` | машина станів над усім документом: кома й перенесення всередині лапок — дані |
| `ParcelRecord` | запис варіанта: `trackingNumber`, `weightKg`, `dimensions`, `city`, `status`; `fromFields` |
| `ParcelCsvStore` | перевірка заголовка, імпорт із номером запису в помилці, `exportAndVerify` |
| `DataStorageException` | checked-виняток; першопричина в `getCause()` |

```text
java -jar target/cppt-labs-2.2.0.jar --input data/parcels-lab05.csv --export out/parcels-lab05.csv
...
CSV-експорт (лаба № 5): out/parcels-lab05.csv
--------------------------------------------
Заголовок: місто,габарити,статус,номер,вага
Записів у сховищі: 6
Фізичних рядків у файлі: 7
CSV-записів із заголовком: 7
Відновлених об'єктів: 6
Round-trip: так, списки рівні
--------------------------------------------
```

Створений `out/parcels-lab05.csv`:

```text
місто,габарити,статус,номер,вага
Львів,30x20x10,IN_TRANSIT,UA-3001,2.5
"Київ, Оболонь",20x15x5,DELIVERED,UA-3002,0.75
Одеса,60x40x40,CREATED,UA-3003,12.4
"Харків ""Центр""",,IN_TRANSIT,UA-3004,5.2
Дніпро,25x20x10,IN_TRANSIT,UA-3005,1.1
Львів,40x30x20,DELIVERED,UA-3006,3.0
```

Порядок стовпців — сортування Java-імен полів (`city`, `dimensions`, `status`, `trackingNumber`,
`weightKg`); назви — з `@CsvColumn`. Записи розділяються `System.lineSeparator()`: `\r\n` у Windows,
`\n` в Ubuntu і macOS. Парсер читає обидва варіанти.

## Лабораторна робота № 4 — Stream API і функціональна обробка колекцій

Обробка колекції посилок переведена з циклів на конвеєри Stream API. Основний звіт
**не змінився** (`Lab01CompatibilityTest` проходить); п'ять запитів виводяться з
прапорцем `--queries`, пошук за номером — з `--find <номер>`.

**Новий необов'язковий шостий стовпець CSV — статус** (`CREATED`, `IN_TRANSIT`, `DELIVERED`).
Рядки з п'ятьма полями, як у `data/input.csv`, і далі коректні: статус за замовчуванням `CREATED`.

```text
id;weightKg;city;deliveryDays;express[;status]
UA-2001;2.50;Львів;2;false;IN_TRANSIT
```

Запити — у класі `ParcelQueries` (без форматування консолі, вхідний список не змінюється):

| № | Метод | Конвеєр | Результат |
|---|-------|---------|-----------|
| 1 | `inTransit` | `filter(status == IN_TRANSIT)` → `toList()` | `List<Parcel>` |
| 2 | `cities` | `map(getCity)` → `distinct()` → `toList()` | `List<String>` |
| 3 | `countByCity` | `collect(groupingBy(getCity, LinkedHashMap::new, counting()))` | `Map<String, Long>` |
| 4 | `weightStatistics` | `collect(summarizingDouble(getWeightKg))` | `DoubleSummaryStatistics` |
| 5 | `topByWeight` | `sorted(вага ↓, потім номер ↑)` → `limit(5)` → `toList()` | `List<Parcel>` |
| — | `findById` | `filter(id)` → `findFirst()` | `Optional<Parcel>` |

Компаратор top-5: `comparingDouble(getWeightKg).reversed().thenComparing(getId)` —
`reversed()` стоїть до `thenComparing`, тому номери за однакової ваги йдуть за зростанням.

Цикли `ParcelStatistics.summary()` і `ReportFormatter.formatDetails` теж замінено потоками;
`LoopStreamEquivalenceTest` порівнює їх з копіями старих циклів.

```text
java -jar target/cppt-labs-2.2.0.jar --input data/parcels-lab04.csv --queries --find UA-2003
...
Запити Stream API (лаба № 4)
--------------------------------------------
1. У дорозі (filter): UA-2001, UA-2003, UA-2005, UA-2006
2. Міста (map, distinct): Львів, Київ, Одеса, Харків, Дніпро
3. Кількість за містом (groupingBy): Львів=2, Київ=2, Одеса=2, Харків=1, Дніпро=1
4. Вага, кг (summarizingDouble): кількість=8, сума=35.65, мін=0.50, макс=12.40, середня=4.46
5. Топ-5 за вагою (спадання, потім номер): UA-2003 (12.40), UA-2007 (8.00), UA-2004 (5.20), UA-2005 (5.20), UA-2001 (2.50)
--------------------------------------------
Пошук UA-2003 (Optional): знайдено — UA-2003: 12.40 кг, Одеса, 5 дн., звичайна, у дорозі
```

Порожні результати виводяться як «—», порожня статистика — `кількість=0 (немає даних)`,
відсутній номер — `не знайдено`.

## Лабораторна робота № 3 — Спадкування, інтерфейси й поліморфізм

Посилка тепер — ієрархія типів. Формат входу й основний звіт **не змінилися**
(`Lab01CompatibilityTest` проходить без змін); новий поліморфний розділ вмикається
прапорцем `--details`.

```text
                 Parcel  (abstract sealed)
      id, weightKg, city, deliveryDays, kind — спільні поля й інваріанти
      deliveryCost(), guaranteedDays()      — абстрактні методи
      equals/hashCode (final, getClass + усі поля)
                 /                      \
     RegularParcel (final)          ExpressParcel (final)
     вага ≤ 100 кг                  вага ≤ 30 кг
     40 + 8·кг грн                  90 + 15·кг грн
     термін + 2 дн. запасу          термін без запасу

     DeliveryKind (enum): REGULAR("звичайна","false"), EXPRESS("експрес","true")
```

| Що | Де |
|----|----|
| спільні поля й інваріанти | `Parcel` (перевірка в аргументах `this(...)`, до створення об'єкта) |
| поліморфні методи | `deliveryCost()`, `guaranteedDays()` — `@Override` у підтипах |
| вибір підтипу з даних | `Parcel.create(DeliveryKind, …)` — вичерпний `switch` за enum |
| поліморфна обробка | `ReportFormatter.formatDetails` — цикл по `List<Parcel>` без `instanceof` |
| `sealed` + `switch` зі зразком | `ReportFormatter.tariffNote` — підпис тарифу, без `default` |
| рівність | однаковий підтип і всі поля; перевірено в `HashSet` і `HashMap` |

```text
java -jar target/cppt-labs-2.2.0.jar --details
...
Вартість і гарантований термін (тарифи 2.0.0)
--------------------------------------------
Посилка    Вид             Грн    Дн.  Примітка
--------------------------------------------
UA-1001    звичайна      60.00      4  тариф звичайний, +2 дн. запасу
UA-1002    експрес      101.25      1  тариф експрес, 1 дн. гарантовано
UA-1003    звичайна     139.20      7  тариф звичайний, +2 дн. запасу
UA-1004    звичайна      81.60      9  тариф звичайний, +2 дн. запасу
UA-1005    експрес      106.50      1  тариф експрес, 1 дн. гарантовано
--------------------------------------------
Загальна вартість, грн                488.55
Макс. гарантований термін, дн.             9
```

Створення посилки: `Parcel.of(id, вага, місто, дні, express)`, `Parcel.fromCsv(рядок)`,
`Parcel.builder()…build()` або напряму `new RegularParcel(…)` / `new ExpressParcel(…)`.
`new Parcel(…)` більше неможливий — клас абстрактний.

## Лабораторна робота № 2 — Класи, record та інкапсуляція

Предметну частину перебудовано: рядок CSV тепер перетворюється на незмінний об'єкт
`Parcel`, а показники звіту — на record `WeightDelivery`. Формат входу, звіт і аргументи
командного рядка **не змінилися**: тест `Lab01CompatibilityTest` порівнює звіт із
збереженим виводом версії 1.0.0 рядок за рядком.

```text
CSV-рядок → Parcel.fromCsv → new Parcel(...) → List<Parcel> → WeightDelivery → звіт
```

### Клас `Parcel`

| Поле           | Тип     | Інваріант (перевіряє конструктор)          |
|----------------|---------|--------------------------------------------|
| `id`           | String  | не `null`, не порожній                     |
| `weightKg`     | double  | скінченне число, більше за 0               |
| `city`         | String  | не `null`, не порожнє                      |
| `deliveryDays` | int     | не менше 0                                  |
| `express`      | boolean | —                                          |

- усі поля `private final`, сеттерів немає — об'єкт повністю незмінний;
- `Parcel.fromCsv(line)` перевіряє структуру рядка (порожній рядок, 5 полів) і типи
  (число, ціле число, `true`/`false`), а інваріанти залишає конструктору;
- `Parcel.builder()…build()` створює об'єкт через той самий конструктор, тому не обходить перевірок;
- `toString()` → `UA-1001: 2.50 кг, Львів, 2 дн., звичайна` (`Locale.ROOT`);
- `equals`/`hashCode` порівнюють усі поля.

Вага > 0, а не ≥ 0: посилка з нульовою вагою не має предметного сенсу, і це правило
перенесено з лабораторної роботи № 1 без змін.

### Record `WeightDelivery`

`WeightDelivery(validCount, averageWeightKg, maxDeliveryDays, maxDeliveryId, expressCount)` —
незмінний підсумок, який обчислює `ParcelStatistics.summary()` і використовує `ReportFormatter`.
Компактний конструктор відхиляє від'ємні та нескінченні значення, `null` замість id і
кількість експрес-доставлень, більшу за кількість записів.

### Що змінилося порівняно з лабораторною роботою № 1

| Було (1.0.0)                                         | Стало (1.1.0)                                      |
|------------------------------------------------------|----------------------------------------------------|
| запис — `String[]`, поля за індексами                | об'єкт `Parcel` з методами читання                  |
| правила перевірки в `ParcelFields.validate`          | інваріанти в конструкторі, структура й типи в `fromCsv` |
| сума, максимум, лічильники — окремі поля статистики  | `List<Parcel>` + record `WeightDelivery`           |
| `ParcelFields.validate` — власні перевірки            | делегує `Parcel.fromCsv`, правила не дублюються    |


## Лабораторна робота № 1 — Розгортання Java-проєкту та базова обробка даних

### Призначення

Консольна програма читає записи про посилки з CSV-файла, перевіряє кожен рядок,
обчислює показники лише за коректними записами та формує звіт. Той самий звіт
виводиться в консоль і записується у файл. Хибні рядки не зупиняють програму:
у звіті вказано номер рядка та причину пропуску.

Показники (варіант 15):

| № | Показник                          |
|---|-----------------------------------|
| 1 | кількість коректних записів       |
| 2 | середня вага посилки, кг          |
| 3 | найбільший термін доставлення, дн. |
| 4 | кількість експрес-доставлень      |

### Формат входу

Файл у кодуванні UTF-8, один запис у рядку, поля розділено крапкою з комою `;`,
десятковий роздільник — крапка.

```text
id;weightKg;city;deliveryDays;express
```

| Поле           | Тип     | Обмеження                                      |
|----------------|---------|------------------------------------------------|
| `id`           | String  | непорожній                                     |
| `weightKg`     | double  | скінченне число, більше за 0 (`2.50`, не `2,50`) |
| `city`         | String  | непорожній                                     |
| `deliveryDays` | int     | ціле, не менше 0                               |
| `express`      | boolean | рівно `true` або `false`                       |
| `status`       | enum    | необов'язкове (з лаби № 4): `CREATED`, `IN_TRANSIT` або `DELIVERED`; без нього — `CREATED` |
| `dimensions`   | String  | необов'язкове (з лаби № 5): `ДxШxВ` у см, напр. `30x20x10`; без нього — порожньо |

Приклад рядка: `UA-1001;2.50;Львів;2;false`. Рядка-заголовка у файлі немає.
Повний приклад з коректними та навмисно хибними рядками — [`data/input.csv`](data/input.csv).

### Збірка

Потрібна лише JDK 21; Maven завантажує Wrapper.

```text
mvnw.cmd clean verify          # Windows
./mvnw clean verify            # macOS / Ubuntu
```

`verify` виконує: компіляцію → тести JUnit 5 → пакування виконуваного JAR (maven-shade) → статичний аналіз SpotBugs.
Результат: `target/cppt-labs-2.2.0.jar`.

### Запуск

```text
java -jar target/cppt-labs-2.2.0.jar --help
java -jar target/cppt-labs-2.2.0.jar --version
java -jar target/cppt-labs-2.2.0.jar
java -jar target/cppt-labs-2.2.0.jar --input data/input.csv --output out/report.txt
```

| Аргумент          | Значення за замовчуванням | Опис                              |
|-------------------|---------------------------|-----------------------------------|
| `--help`          |                           | довідка                           |
| `--version`       |                           | версія і номер збірки, напр. `2.2.0+local` або `2.2.0+42` з CI |
| `--input <файл>`  | `data/input.csv`          | вхідний CSV                       |
| `--output <файл>` | `out/report.txt`          | файл звіту; каталог створюється автоматично |
| `--details`       |                           | додати розділ «Вартість і гарантований термін» (лаба № 3) |
| `--queries`       |                           | додати розділ «Запити Stream API» (лаба № 4) |
| `--find <номер>`  |                           | знайти посилку за номером (лаба № 4) |
| `--export <файл>` |                           | зберегти коректні посилки в CSV і перевірити round-trip (лаба № 5) |

Коди завершення: `0` — успіх, `1` — помилка читання/запису файла, `2` — неправильні аргументи,
`3` — у файлі немає жодного коректного запису (звіт усе одно записується).

> **Windows-консоль.** Якщо українські літери в `cmd` відображаються як `?`, перед запуском виконайте
> `chcp 65001`. Файл звіту завжди записується в UTF-8 незалежно від консолі.

### Приклад виводу

```text
Звіт: доставлення посилок (варіант 15)
Вхідний файл: data\input.csv
--------------------------------------------
Показник                            Значення
--------------------------------------------
Коректних записів                          5
Середня вага, кг                        4.39
Найбільший термін, дн.                     7
  (посилка UA-1004)
Експрес-доставлень                         2
--------------------------------------------
Пропущено рядків: 6
  Рядок 6: порожній рядок
  Рядок 7: weightKg має бути більшим за 0: '-3.00'
  Рядок 8: weightKg не є числом: 'абв'
  Рядок 9: очікується 5 полів, отримано 4
  Рядок 10: порожнє поле city
  Рядок 11: express має бути true або false, отримано 'так'
Звіт збережено: out\report.txt
```

### Структура проєкту

```text
.github/
  workflows/ci.yml            CI: verify на Ubuntu, Windows, macOS + JAR-артефакти
  workflows/python.yml        CI Python: pytest, ruff, wheel, CLI на трьох ОС
  ISSUE_TEMPLATE/             форми feature.yml і bug.yml
  PULL_REQUEST_TEMPLATE.md    чек-лист Pull Request
ai/                           ролі агентів ШІ (Менеджер, DevOps, Розробник, Валідатор, Документатор, Рецензент)
data/input.csv                приклад вхідних даних
data/parcels-lab04.csv        контрольний набір лаби № 4 (статуси, дубль номера, рівна вага)
data/parcels-lab05.csv        контрольний набір лаби № 5 (габарити, кома й лапки в місті, хибний рядок)
src/main/java/ua/lpnu/kzp/
  Main.java                   аргументи командного рядка, керування потоком
  Parcel.java                 абстрактний sealed базовий тип: інваріанти, фабрики, equals/hashCode
  RegularParcel.java          підтип: звичайне доставлення
  ExpressParcel.java          підтип: експрес-доставлення
  DeliveryKind.java           enum виду доставлення
  ParcelStatus.java           enum статусу посилки
  ParcelQueries.java          п'ять запитів Stream API і пошук через Optional
  Repository.java             параметризоване сховище Repository<T>
  CsvColumn.java              анотація CSV-стовпця
  CsvExporter.java            універсальний рефлексивний CSV-експортер
  CsvParser.java              документний CSV-парсер
  ParcelRecord.java           плоский запис посилки для CSV (варіант 15)
  ParcelCsvStore.java         імпорт ParcelRecord і перевірка round-trip
  DataStorageException.java   виняток зберігання з першопричиною
  WeightDelivery.java         record із підсумковими показниками
  ParcelFields.java           формат CSV: роздільник, індекси полів, split
  ParcelProcessor.java        рядки → Parcel; помилки з номером рядка
  ParcelStatistics.java       Repository<Parcel>, помилки, summary()
  ReportFormatter.java        один текст звіту (Locale.ROOT, %n)
  FileReport.java             читання/запис файлів у UTF-8 через Path
  BuildInfo.java              версія + номер збірки з version.properties
src/main/resources/version.properties   шаблон, який заповнює Maven
src/test/java/ua/lpnu/kzp/    159 тестів JUnit 5 (113 з лаб № 1–4 + 46 нових)
src/test/resources/           еталонний звіт лаби № 1 для тесту сумісності
docs/lab01/REPORT.md          звіт до лабораторної роботи № 1
docs/lab02/REPORT.md          звіт до лабораторної роботи № 2
docs/lab03/REPORT.md          звіт до лабораторної роботи № 3
docs/lab04/REPORT.md          звіт до лабораторної роботи № 4
docs/lab05/REPORT.md          звіт до лабораторної роботи № 5
docs/lab06/REPORT.md          звіт до лабораторної роботи № 6
REPORT.md                     звіт до лабораторної роботи № 7
python/                       Python-пакет лабораторних робіт № 6–7 (kzp_lab07)
```

### Версії

Версія продукту — у `pom.xml` і Git-тегу (SemVer): `v1.0.0` — лабораторна робота № 1, `v1.1.0` — лабораторна робота № 2,
`v2.0.0` — лабораторна робота № 3 (публічний конструктор `Parcel` прибрано — несумісна зміна Java API, зростає MAJOR;
поведінка CLI без `--details` не змінилася), `v2.1.0` — лабораторна робота № 4 (нові запити, прапорці й
необов'язкове поле статусу; старий код і старі файли працюють як раніше — зростає MINOR), `v2.2.0` —
лабораторна робота № 5 (сховище, CSV-експорт, поле габаритів; сумісні доповнення — зростає MINOR).
Python-пакет має власну версію: `py-v1.0.0` — лабораторна робота № 6, `py-v2.0.0` — лабораторна
робота № 7 (записи стали об'єктами, пакет перейменовано — несумісна зміна API, тому MAJOR).
Номер збірки CI (`github.run_number`) передається окремою властивістю `build.number`
і з'являється лише у виводі `--version` після знака `+`.
