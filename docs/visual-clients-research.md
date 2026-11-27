# Исследование визуальных клиентов Minecraft

Проверено 27 ноября 2026 года. Это ориентир для развития FreeVisuals, а не список уже реализованных функций.

## Первичные источники

- [ReallyVisuals — официальный сайт](https://eu.reallyvisuals.me/): перемещаемый и масштабируемый HUD, Fullbright/Glow, метки, конфиги.
- [ReallyVisuals Update #3, 13.08.2026](https://telegra.ph/POSLEDNEE-LETNEE-OBNOVLENIE-ReallyVisuals-08-13): Chunk Animator, Crystal Color, Custom Swords, Item Physics, Slipstream, Firmament, Projectile Hit, Hit Counter, Sound Controller, редактор прицела, Custom World, Kill Effects и World Particles.
- [PulseVisuals — официальный сайт](https://pulsevisuals.pro/?lang=en): Aspect Ratio, China Hit, Crosshair, Custom Hand, Full Bright, Hit Color, Hitbox Customizer, Jump Circles, Particles, Render Tweaks, Scope Overlay, Tracer Lines, Item Overlay, Keystrokes; HUD Keybinds/Potions/target card/watermark/death marker. На сайте указаны Fabric и версии Java 1.16.5, 1.21.4, 1.21.11.
- [PulseVisuals — beta 26.3](https://t.me/pulsevisuals/189): более новая beta объявлена отдельно от списка версий на сайте.
- [PulseVisuals — Trails](https://t.me/pulsevisuals/173): настраиваемые следы.
- [Kimiko — официальный сайт](https://kimiko.tech/): версия 1.21.11, отключение эффектов по отдельности, цвет/размер/положение элементов. Полный список названий модулей и загрузчик публично не подтверждены.
- [ArgonVisuals](https://modrinth.com/project/argonvisuals): дополнительный ориентир для HUD Editor и визуальных QoL-функций.
- [Zoomify](https://modrinth.com/mod/zoomify): плавное удерживаемое приближение и настройки FOV.
- [BetterHurtCam](https://modrinth.com/mod/betterhurtcam): ванильный Damage Tilt уже покрывает базовое отключение наклона камеры при уроне.

## Приоритеты для FreeVisuals

| Приоритет | Что развивать |
|---|---|
| P0 | Нативное Liquid Glass меню, RShift, реальные данные HUD, конфиг/пресеты, кейбинды, перетаскивание/масштаб HUD |
| P1 | Fullbright, Custom Hand/View Model, Item Physics, Crosshair, Hit Color/Particles, Time/Weather Changer, Zoom |
| P2 | Motion Blur, Jump Circles/Trails, Custom World, World Particles, Chunk Animator, Kill Effects |
| P3 | Локальные крылья/плащи/эмоции; сетевую синхронизацию проектировать отдельно |

Подробные параметры для FreeVisuals — проектные решения, а не утверждение о полном совпадении с настройками конкурентов. GitHub-проект `PulseVisual` без `s` не подтверждён как код PulseVisuals. Для Kimiko недоступные закрытые материалы не использованы.

Автоматизация боя, рыбалки, продажи и игровых команд не входит в косметический объём FreeVisuals. Чужие клиентские бинарники не скачивались и не запускались.
