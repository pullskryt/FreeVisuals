# FreeVisuals 0.7.0-alpha.8

Исправлен краш запуска вместе с Sodium 0.8.14 на Minecraft 1.21.11: Sodium заменяет `LevelRenderer.prepareChunkRenders`, а ванильный Chunk Animator пытался внедриться внутрь заменённого метода. Плагин Mixin теперь исключает только этот ванильный хук при наличии Sodium до применения инъекций. Остальные хуки FreeVisuals сохраняются. Chunk Animator с Sodium недоступен; это указано в настройках. Без Sodium ванильная анимация продолжает применяться.

Включены все изменения [alpha.7](alpha7.md), [alpha.6](alpha6.md) и [alpha.5](alpha5.md). В релизе доступны отдельный JAR и ZIP с папкой `mods`: FreeVisuals, Fabric API 0.141.6+1.21.11, IAS 9.0.8+1.21.11 и Simple Voice Chat 2.6.27. Нужны Minecraft 1.21.11, Fabric Loader и Java 21; игра и лаунчер в архив не входят.

Проверка `sodiumCompatibilitySmoke` проверяет решение плагина для всех зарегистрированных миксинов с Sodium и без него, привязку плагина в JSON, отсутствие обращения к классам игры при его загрузке и существование ванильного целевого метода/конструктора. Дополнительно пройдены сборка и проверки alphaSevenSmoke, p2Smoke, configKeySmoke и localVisualsSmoke. Minecraft не запускался: запуск полной сборки тестера с Sodium и остальными модами остаётся игровым тестом.
