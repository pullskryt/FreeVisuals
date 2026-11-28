# FreeVisuals FV1 — офлайн-ключ конфигурации

Ключ содержит все параметры функций, цвета, расположение и масштаб HUD, клавиши, макросы и имя профиля. Сервис или сервер не нужны. Каждая буква обозначает одну функцию; регистр важен. После латинских A–Z/a–z используются греческие α–η.

Порядок полей FV1 закреплён в KeySchemaV1. Числа записываются в системе 36 в шагах настройки. Блок `~` — сжатые дополнительные параметры; `#` — CRC32 от текста ключа. CRC проверяет целостность при копировании. Это формат конфигурации, не шифрование. Пользовательские аудиофайлы не вкладываются в ключ: он переносит их настройки и идентификаторы. Сами файлы нужно перенести отдельно.

| Буква | Функция | Параметры |
| --- | --- | --- |
| A | cosmeticWind | cosmeticWind, windStrength |
| B | cosmeticPet | cosmeticPet, livePet, petSounds, petVolume, petType, petSize, petDistance, petSide, petHeight, petColor, petAccent, petFaceColor, petMotion, petExpressions, petFace |
| C | cosmeticWings | cosmeticWings, wingsStyle, wingsAccent, wingsColor, wingsSecondary, wingsSize, wingsMotion, wingsOpacity, wingsGlow |
| D | cosmeticMantle | cosmeticMantle, mantleStyle, mantleColor, mantleAccent, mantleTrim, mantleLength, mantleMotion, mantleCollision |
| E | cosmeticHeadpiece | cosmeticHeadpiece, headpieceStyle, headpieceColor, headpieceAccent, headpieceSize, headpieceOffset, headpieceMotion |
| F | chinaHat | chinaHat, hatRadius, hatHeight, hatOpacity, hatAccent, hatColor, hatOutline |
| G | fullbright | fullbright, brightness |
| H | timeChanger | timeChanger, worldTime |
| I | weatherChanger | weatherChanger, weather |
| J | customWorld | customWorld, worldColor, worldTint, skyTint, fogTint |
| K | worldParticles | worldParticles, particleDensity, particleRadius |
| L | chunkAnimator | chunkAnimator, chunkDuration, chunkHeight |
| M | itemPhysics | itemPhysics, itemSpin |
| N | aspectRatio | aspectRatio, aspectPreset, aspectCustom |
| O | motionBlurEnabled | motionBlurEnabled, motionBlur |
| P | colorCorrection | colorCorrection, saturation |
| Q | noHurtCam | noHurtCam |
| R | itemTint | itemTint, itemTintColor, itemTintStrength, itemTintOpacity, itemTintHand, itemTintGui, itemTintGround |
| S | customHand | customHand, viewModel, handX, handY, handZ, handPitch, handYaw, handRoll |
| T | swordSwing | swordSwing, swordStyle, swordStrength, swordTempo, sidewaysAngle |
| U | hitParticles | hitParticles, hitParticleType, hitParticleCount |
| V | hitColor | hitColor, hitColorTint |
| W | hitEffects | hitEffects, hitEffectStyle, hitEffectSize, hitEffectLife |
| X | killEffects | killEffects, killEffectStyle, killEffectSize, killEffectLife |
| Y | jumpCircles | jumpCircles, jumpStyle, jumpSize, jumpLife |
| Z | trails | trails, trailLife, trailWidth |
| a | effectSounds | effectSounds, soundPack, hitSound, killSound, effectVolume, effectPitch |
| b | uncappedFps | uncappedFps |
| c | crosshair | crosshair, crosshairShape, crosshairSize, crosshairThickness, crosshairGap, crosshairColor, crosshairOutline |
| d | hitboxes | hitboxes |
| e | freelook | freelook, freelookSensitivity, freelookView |
| f | zoom | zoom, zoomMode, zoomFactor, zoomDuration, zoomSensitivity |
| g | watermark | watermark, logo, fps, ping, timer, watermarkMode |
| h | keystrokes | keystrokes |
| i | coordinates | coordinates |
| j | armor | armor |
| k | potions | potions |
| l | targetHud | targetHud, targetRange |
| m | keybindHud | keybindHud |
| n | worldMusicText | worldMusicText, worldMusicDistance, worldMusicVertical, worldMusicSize, worldMusicWidth, worldMusicAccent, worldMusicColor, worldMusicOpacity, worldMusicGlow |
| o | musicPlayer | musicPlayer, onlineLyrics |
| p | miniModel | miniModel, modelShowHit, modelHitMarker, modelBackground, modelTitle, modelCaption, modelPartCaption, modelHitColor, modelHitDuration, modelYaw |
| q | miniInventory | miniInventory, inventoryHudTitle |
| r | visualInventory | visualInventory, inventorySlotAnimation, inventorySlotMotionBlur |
| s | visualHotbar | visualHotbar, slotAnimation, slotMotionBlur |
| t | hudScale | hudScale |
| u | voiceChatStyle | voiceChatStyle |
| v | discordPresence | discordPresence |
| w | customFrontMenu | customFrontMenu, menuIntro |
| x | uiStyle | uiStyle, menuScale, glassBlur, refraction, radius |
| y | customAccent | customAccent, accentColor, accent |
| z | glow | glow |
| α | animations | animations |
| β | magnetic | magnetic |
| γ | armorTransparency | armorTransparency, armorOpacity |
| δ | nearHud | nearHud, nearRange, nearRows |
| ε | inventoryWatermark | inventoryWatermark |
| ζ | keystrokesCps | keystrokesCpsLeft, keystrokesCpsRight |
| η | streamerMode | streamerMode |

Alpha.5 добавляет θ — петушок, ι — CPS, κ — дальность сущностей, λ — частицы, μ — облака, ν — обновление HUD, ξ — настройки приватности. Новые блоки необязательны при чтении старых ключей.

Alpha.6: ο — Self Name Tag, π — звук интерфейса, ρ — комбинирование украшений головы, σ — показатели, τ — тотем, υ — Fake Player, φ — Hit Marker. Имя и предметы Fake Player, ссылка на пользовательский звук тотема находятся в блоке дополнительных данных. Аудиофайлы переносятся отдельно.

Alpha.7: χ — выбор/громкость/закрытие интерфейса; ψ — здоровье, урон и бесконечные тотемы Fake Player. Старые FV1-ключи принимаются.

Alpha.9: ω — Target ESP (эффект, кристаллы, размер, скорость, непрозрачность, нити и цвет). Новые звуки добавлены в конец существующих списков; номера старых наборов/импортированных файлов не менялись.

Alpha.10: Ж — задержка/исчезновение цели; И — Онлайн (значок, чужая косметика, дальность). Адрес сервиса и локальный lease не входят в пересылаемый ключ.

## Alpha.17

Добавлены отдельные FV1-блоки Н (Freecam), О (жемчуг), П (траектории), Р (попадание снарядом), С (аукцион), Т (UNO), У (медиа-HUD), Ф (режим микрофона). Существующие буквы и порядок их параметров сохранены. `freecamKey` и `pearlKey` находятся в метаданных. Кнопки мыши кодируются -100…-107, колесо — -110/-111, -1 — не назначено. Локальные `mediaFile` и `skullFolder` исключены из передачи через FV1.
