# MyMod

Minecraft 1.20.1 mod на Fabric + Palladium. Первым героем будет Гвен Стейси — Паук-женщина.

## Текущий прогресс

- Каркас Fabric мода и Gradle wrapper.
- Аддон-пак Palladium `spider_woman`.
- Сила `spider_woman:gwen_stacy` с настройками героического полёта.
- Локализация `en_us` и `ru_ru`.
- Заметки по будущей Blockbench-модели в `docs/blockbench.md`.

## Зависимости

- Minecraft 1.20.1
- Fabric Loader 0.20.1+
- Fabric API 0.92.13+1.20.1
- Palladium 4.5.10 for Fabric/Quilt 1.20.1

## Сборка

Для сборки нужен JDK 25; байт-код мода targets Java 17.

```bash
./gradlew build
```

Готовый JAR появится в `build/libs/`.

## Запуск клиентской версии для разработки

```bash
./gradlew runClient
```

## Проверка в игре

1. Выдай силу командой:

   ```text
   /superpower add spider_woman:gwen_stacy @s
   ```

2. Дважды нажми `Space`, чтобы включить полёт.
3. Управляй высотой и направлением; удержание движения вместе со sprint даёт ускорение.

## Дальнейшие шаги

- Импорт модели Гвен из Blockbench.
- Кастомные анимации полёта и раскачивания на паутине.
- Выстрел паутины, привязка к блокам и физика раскачивания.
- Костюм и предметы снаряжения.
