# Blockbench: модель Гвен

## Модель

1. Создай humanoid-модель с отдельными костями `head`, `body`, `right_arm`, `left_arm`, `right_leg`, `left_leg` и `hat`.
2. Расположи pivot-кости в суставах, чтобы анимации поворотов выглядели корректно.
3. Используй текстуру 64×64 и сохрани исходник `.bbmodel` в `docs/models/`; такие файлы исключены из JAR.
4. Экспортируй геометрию в формате Bedrock Entity (`minecraft:geometry`) для model layers Palladium.
5. Помести экспортированный JSON в `src/main/resources/assets/spider_woman/palladium/model_layers/`, а текстуру — в `src/main/resources/assets/spider_woman/textures/models/`.

## Анимации

Текущая сила использует встроенный героический полёт Palladium. Для кастомной модели потребуется отдельный render layer и привязка анимаций.

Планируемые состояния:

- idle;
- takeoff;
- flight loop;
- web shot;
- web swing loop;
- landing.

Механика раскачивания на паутине пока не реализована.
