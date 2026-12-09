# SHADOWS OF THE LOST KINGDOM
## Documento Maestro de Arquitectura — FASE 0

---

## 1. Arquitectura Técnica General

- **Motor objetivo de producción multiplataforma:** Godot 4.x estable (GDScript tipado, renderer `Compatibility` / `Forward+` con filtrado `Nearest` y escalado entero `viewport` a `640x360`).
- **Implementación nativa ejecutada en este entorno Android (AI Studio):** Motor de renderizado pixel-perfect en Kotlin + Jetpack Compose (`EldoriaPixelRenderer` sobre framebuffer `640x360` con `FilterQuality.None`, `PixelCamera2D`, y persistencia DataStore), manteniendo paridad estructural con la arquitectura Godot 4.
- **Resolución virtual base:** `640x360` (relación 16:9), orientación **Landscape** bloqueada en Android (`sensorLandscape`).
- **Principio de separación de datos:** Los datos de ítems, enemigos, habilidades, diálogos y misiones viven en `Resource` (`.tres`) / modelos de datos desacoplados de la lógica de nodos o vistas.

---

## 2. Estructura Final de Carpetas

```text
shadows_of_the_lost_kingdom/
├── project.godot
├── export_presets.cfg
├── DEVELOPMENT_LOG.md
├── docs/
│   └── PHASE_0_ARCHITECTURE.md
├── autoload/
│   ├── game_manager.gd
│   ├── scene_manager.gd
│   ├── save_manager.gd
│   ├── audio_manager.gd
│   └── event_bus.gd
├── assets/
│   ├── sprites/
│   │   ├── player/
│   │   ├── enemies/
│   │   ├── bosses/
│   │   ├── npcs/
│   │   └── vfx/
│   ├── tilesets/
│   ├── backgrounds/
│   ├── ui/
│   ├── fonts/
│   └── audio/
│       ├── music/
│       └── sfx/
├── data/
│   ├── weapons/
│   ├── armor/
│   ├── abilities/
│   ├── enemies/
│   ├── quests/
│   └── dialogues/
├── scenes/
│   ├── core/
│   │   ├── game_root.tscn
│   │   └── pixel_camera.tscn
│   ├── player/
│   │   └── kael.tscn
│   ├── enemies/
│   ├── bosses/
│   ├── world/
│   │   ├── region_01_eldoria_forest/
│   │   ├── region_02_crystal_mines/
│   │   ├── region_03_swamp_of_souls/
│   │   ├── region_04_frozen_mountains/
│   │   ├── region_05_ashen_kingdom/
│   │   ├── region_06_castle_of_shadows/
│   │   └── region_07_the_lost_kingdom/
│   └── ui/
│       ├── main_menu.tscn
│       ├── hud.tscn
│       ├── touch_controls.tscn
│       ├── pause_menu.tscn
│       ├── settings_menu.tscn
│       └── inventory_menu.tscn
└── scripts/
    ├── core/
    ├── player/
    ├── combat/
    ├── enemies/
    ├── rpg/
    ├── save/
    └── ui/
```

---

## 3. Jerarquía de Escenas (Scene Hierarchy)

### Escena Principal (`GameRoot`)
```text
GameRoot (Node)
├── WorldContainer (Node2D)
│   └── CurrentArea (Node2D — ej. EldoriaClearing)
│       ├── ParallaxBackground
│       │   ├── SkyLayer (ParallaxLayer, motion_scale = 0.0)
│       │   ├── FarMountainLayer (ParallaxLayer, motion_scale = 0.15)
│       │   ├── RuinsSilhouetteLayer (ParallaxLayer, motion_scale = 0.35)
│       │   └── MidForestLayer (ParallaxLayer, motion_scale = 0.65)
│       ├── GroundTileMap (TileMapLayer — 16x16 / 32x32)
│       ├── PropsAndInteractables (Node2D)
│       ├── Enemies (Node2D)
│       ├── PlayerSpawnPoints (Node2D)
│       ├── Kael (CharacterBody2D)
│       └── PixelCamera2D (Camera2D)
└── UILayer (CanvasLayer)
    ├── GameHUD (Control)
    ├── TouchControls (Control — Joystick + Botones configurables)
    └── ActiveOverlay (PauseMenu / SettingsMenu / InventoryMenu)
```

### Escena de Kael (`Kael`)
```text
Kael (CharacterBody2D)
├── VisualRoot (Node2D)
│   ├── AnimatedSprite2D
│   └── AnimationPlayer
├── BodyCollision (CollisionShape2D — Capsule/Rectangle 16x40)
├── GroundCheckRay (RayCast2D)
├── LedgeDetectRayTop (RayCast2D)
├── LedgeDetectRayBottom (RayCast2D)
├── HurtboxComponent (Area2D + CollisionShape2D)
├── HitboxComponent (Area2D + CollisionShape2D)
├── StateMachine (Node)
│   ├── IdleState
│   ├── MoveState
│   ├── JumpState
│   ├── FallState
│   ├── AttackState
│   ├── BlockState
│   ├── DodgeState
│   ├── HurtState
│   └── DeadState
└── CombatStatsComponent (Node)
```

---

## 4. Diseño de Autoloads (Singletons Justificados)

1. **`GameManager`**: Estado global de sesión (`MAIN_MENU`, `PLAYING`, `PAUSED`, `CUTSCENE`, `GAME_OVER`), pausa del árbol (`get_tree().paused`), región actual y telemetría de rendimiento.
2. **`SceneManager`**: Transiciones asíncronas con fundido a negro (`ColorRect` en `CanvasLayer`), cambio de áreas por `spawn_id` y limpieza segura de escena previa.
3. **`SaveManager`**: Serialización JSON con versionado (`save_version`), suma de verificación, escritura atómica (`.tmp` -> `.bak` -> `.json`) y carga de respaldo ante corrupción.
4. **`AudioManager`**: Buses `Master`, `Music`, `SFX`, pool de reproductores `AudioStreamPlayer` para efectos simultáneos y crossfade musical por región.
5. **`EventBus`**: Señales desacopladas para eventos transversales (`player_stats_changed`, `shard_collected`, `quest_updated`, `boss_encounter_started`, `checkpoint_activated`).

---

## 5. Máquina de Estados del Jugador (`PlayerStateMachine`)

| Estado | Transiciones de Entrada | Transiciones de Salida | Reglas Clave |
| :--- | :--- | :--- | :--- |
| `Idle` | Aterrizaje, fin de ataque/esquiva sin movimiento | `Move`, `Jump`, `Fall`, `Attack`, `Block`, `Dodge`, `Hurt` | Respiración sutil, regeneración rápida de Stamina |
| `Move` | Input horizontal != 0 en suelo | `Idle`, `Jump`, `Fall`, `Attack`, `Block`, `Dodge`, `Hurt` | Aceleración/desaceleración, animación Walk/Run |
| `Jump` | Input salto (o Jump Buffer + Coyote Time) | `Fall`, `AerialAttack`, `Hurt` | Altura variable al soltar botón de salto |
| `Fall` | `!is_on_floor()` con `velocity.y > 0` | `Idle`, `Move` (al aterrizar), `AerialAttack`, `Dodge` | Activa ventana Coyote Time al salir de plataforma |
| `LightAttack / Combo` | Botón ataque ligero | `Combo2`, `Combo3`, `Idle`, `Move`, `Hurt` | Ventanas de cancelación hacia Dodge o siguiente golpe |
| `HeavyAttack` | Botón ataque pesado | `Idle`, `Move`, `Hurt` | Mayor daño de postura (`Stagger`), mayor recuperación |
| `AerialAttack` | Ataque en `Jump`/`Fall` | `Fall`, `Idle` | Permite ataque descendente (`DownwardAttack`) |
| `Block` | Mantener botón bloqueo | `Idle`, `CounterAttack`, `Hurt` | Consume Stamina al absorber impacto; Parry en primeros 140 ms |
| `Dodge` | Botón esquiva + Stamina suficiente | `Idle`, `Move`, `Fall` | Invulnerabilidad (`i-frames`) sincronizada con animación |
| `Hurt` | Impacto en `HurtboxComponent` | `Idle`, `Fall`, `Dead` | Knockback direccional + parpadeo de invulnerabilidad |
| `Dead` | `health <= 0` | Respawn en Checkpoint | Bloquea input, reproduce animación de muerte y pantalla Game Over |

---

## 6. Arquitectura de Combate Híbrido

- **Componentes desacoplados:**
  - `HitboxComponent` (`Area2D`): Propiedades `damage`, `stagger_power`, `element_type`, `knockback_vector`, `crit_chance`. Activado únicamente en frames exactos mediante `AnimationPlayer`.
  - `HurtboxComponent` (`Area2D`): Recibe `AttackPayload`, consulta estado de bloqueo/parry/invulnerabilidad y emite señal `damage_received`.
- **Economía de recursos:**
  - **Health (HP):** Supervivencia. Curación mediante pociones y santuarios.
  - **Stamina:** Consumida por `Dodge`, bloqueo sostenido y `HeavyAttack`. Se regenera tras `0.6s` de reposo.
  - **Mana (MP):** Consumido por hechizos de los 7 elementos (Fire, Ice, Lightning, Nature, Shadow, Light, Arcane).
  - **Special Energy:** Generada al conectar golpes y parries; habilita técnicas definitivas.

---

## 7. Arquitectura de Enemigos (`EnemyAI`)

- **Base compartida `EnemyBase (CharacterBody2D)`** con recursos `EnemyData` (HP, velocidad, daño, resistencia al stagger, tabla de botín, EXP).
- **Estados IA:** `Idle`, `Patrol`, `Detect`, `Chase`, `Attack`, `Defend`, `Stagger`, `Retreat`, `Death`.
- **Sensores:** `VisionRayCast` (línea de visión y obstáculos), `FloorEdgeRayCast` (evitar caídas involuntarias en patrulla), `DetectionZone (Area2D)`, `AttackRangeZone (Area2D)`.
- **Jefes (`BossBase`):** Extiende `EnemyBase` añadiendo controlador de fases (`Phase 1`, `Phase 2`, `Phase 3`), animaciones de telegrafía claras antes de ataques pesados, ventanas de vulnerabilidad post-ataque y barra de vida dedicada en el HUD.

---

## 8. Arquitectura de Guardado (`SaveSystem`)

- **Archivo principal:** `user://save_slot_1.json` (y en Android nativo Jetpack DataStore / archivo privado de la app).
- **Respaldo automático:** `user://save_slot_1.bak.json` escrito antes de cada actualización válida.
- **Esquema JSON v1:**
  - `save_version`, `timestamp_utc`, `checksum`
  - `player`: nivel, experiencia, atributos, HP/Stamina/Mana, posición y `checkpoint_id`
  - `inventory` y `equipment`: armas, armaduras, consumibles, materiales, moneda
  - `progression`: `discovered_areas`, `defeated_bosses`, `opened_chests`, `unlocked_skills`, `active_quests`, `completed_quests`, `crystal_shards`
  - `settings`: audio, escalado entero, configuración táctil (opacidad, escala, posiciones).
- **Protección contra corrupción:** Si falla la validación de esquema o checksum, intenta recuperar automáticamente `.bak.json` antes de informar error al usuario. Nunca sobrescribe un guardado existente sin confirmación explícita en `Nueva Partida`.

---

## 9. Guía de Producción de Arte (Pixel Art Pipeline)

| Entidad | Dimensiones Sprite | Tamaño Frame | Velocidad Base | Pivote | Hitbox/Colisión |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Kael (Protagonista)** | ~48×64 px | 64×64 px | 8–14 FPS | Centro-Base `(32, 64)` | Cuerpo `16×40` px |
| **Enemigos estándar** | 32–64 px alto | 48×48 / 64×64 px | 8–12 FPS | Centro-Base | Proporcional (`18×36` px) |
| **Jefes principales** | 96–160 px alto | 128×128 / 160×160 px | 8–12 FPS | Centro-Base | Multi-colisión + Hurtbox |
| **Tileset entorno** | 16×16 / 32×32 px | Grilla 16×16 px | N/A | Esquina Sup-Izq | Polígono/Rectángulo exacto |
| **UI / Iconos** | 16×16 / 24×24 px | 16×16 / 24×24 px | N/A | Centro | N/A |

- **Reglas estrictas:** Filtrado `Nearest` obligatorio en todos los sprites, cero suavizado lineal, contornos coherentes (dark outline tintado `#0C0F18` / `#141926`), iluminación crepuscular con acentos cian (`#47E5FF`) y oro antiguo (`#E0B454`).

---

## 10. Configuración Android

- **Orientación:** `sensorLandscape` obligatoria.
- **Edge-to-Edge y Safe Margins:** Uso de `WindowInsets.safeDrawing` (Android) / `DisplayServer.get_display_safe_area()` (Godot) para proteger HUD y controles táctiles de muescas/cámaras y barras de gestos.
- **Multitáctil:** Eventos táctiles independientes por índice de puntero para moverse, saltar y atacar simultáneamente.
- **Rendimiento:** Resolución virtual fija `640x360`, sin sombras 3D costosas, pool de partículas pixel-compatible.
- **Política Premium:** Cero SDKs de anuncios, cero compras integradas, funcionamiento 100% offline.

---

## 11. Estrategia de Pruebas (QA)

1. **Pruebas unitarias automatizadas:** Validación matemática del escalado entero `640x360`, límites de `PixelCamera2D`, serialización/validación de guardado y cálculo de daño.
2. **Pruebas de integración en viewport real (Android):** Verificación de orientación horizontal, ausencia de desenfoque en `Nearest`, estabilidad a 60 FPS, funcionamiento completo de `Nueva Partida`, `Continuar`, `Ajustes`, `Pausa` y retorno seguro al menú.
3. **Pruebas de regresión por fase:** Cada fase debe verificar que los menús, guardado y cámara de fases anteriores sigan operando intactos.

---

## 12. Plan Detallado de Implementación — FASE 1

1. Configurar proyecto con resolución virtual `640x360`, filtrado `Nearest`, escalado entero y orientación `Landscape`.
2. Configurar icono adaptativo personalizado, fuentes pixel/fantasía empaquetadas y paleta de color oficial.
3. Implementar cámara 2D pixel-perfect (`PixelCamera2D`) con seguimiento suavizado, look-ahead, límites del mundo, snap a grilla de píxeles y screen shake.
4. Construir escena de prueba y vista previa en **Eldoria Forest** con múltiples capas de parallax (cielo crepuscular, montañas, ruinas lejanas, bosque medio, suelo de losas 16×16, obelisco/santuario, Kael y luciérnagas).
5. Construir **Menú Principal** funcional (`Continuar`, `Nueva Partida` con confirmación si existe guardado, `Visor 640x360`, `Ajustes`, `Crónica`), **Menú de Ajustes** persistente (audio, escalado entero, opacidad táctil, telemetría) y **Menú de Pausa**.
