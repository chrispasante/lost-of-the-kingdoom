package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GameSettings
import com.example.data.SaveGameSnapshot
import com.example.data.toCombatWorldState
import com.example.engine.CombatSimulation
import com.example.engine.CombatWorldState
import com.example.engine.EldoriaLevel
import com.example.engine.EldoriaPixelRenderer
import com.example.engine.EldoriaRpgCatalog
import com.example.engine.GameSoundEffect
import com.example.engine.InteractableType
import com.example.engine.PixelCamera2D
import com.example.engine.PixelViewportSurface
import com.example.engine.PlayerInputFrame
import com.example.engine.QuestStatus
import com.example.engine.RegionId
import com.example.engine.RetroSoundEngine
import com.example.engine.ViewportTransform
import com.example.engine.WorldRegionRegistry
import com.example.ui.components.GameHudOverlay
import com.example.ui.components.PixelFramePanel
import com.example.ui.components.PixelMenuButton
import com.example.ui.components.TouchControlsOverlay
import com.example.ui.theme.BoneText
import com.example.ui.theme.CrownGold
import com.example.ui.theme.CrystalCyan
import com.example.ui.theme.EldoriaEmerald
import com.example.ui.theme.MutedMist
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.StoneBorder
import com.example.ui.theme.StonePanel
import kotlin.math.roundToInt

@Composable
fun ViewportSceneScreen(
    settings: GameSettings,
    isPaused: Boolean,
    initialSnapshot: SaveGameSnapshot?,
    sessionToken: Int,
    onTogglePause: () -> Unit,
    onOpenSettings: () -> Unit,
    onReturnToMenu: () -> Unit,
    onRecordPlaytime: (Long) -> Unit,
    onCheckpointActivated: (String) -> Unit,
    onRpgProgressChanged: (level: Int, shards: Int) -> Unit,
    onSaveWorldState: (CombatWorldState) -> Unit
) {
    val renderer = remember { EldoriaPixelRenderer() }
    val soundEngine = remember { RetroSoundEngine() }
    val haptic = LocalHapticFeedback.current
    val levelCache = remember { HashMap<RegionId, EldoriaLevel>(RegionId.entries.size) }
    val simulation = remember(sessionToken) { CombatSimulation() }
    var worldState by remember(sessionToken) {
        mutableStateOf(initialSnapshot?.toCombatWorldState() ?: CombatWorldState())
    }
    val camera = remember(sessionToken) {
        PixelCamera2D().apply {
            updateBounds(worldState.currentRegion.worldWidth)
            setImmediate(worldState.kael.x - 320f)
        }
    }
    val focusRequester = remember { FocusRequester() }
    var showGridOverlay by remember { mutableStateOf(false) }

    // Active RPG Modals (Dialogue, Inventory/Quests or Victory Epilogue)
    var activeDialogueNodeId by remember { mutableStateOf<String?>(null) }
    var activeRpgTab by remember { mutableStateOf<RpgModalTab?>(null) }
    var showEndingEpilogue by remember(sessionToken) { mutableStateOf(false) }
    var needsRenderFrame by remember(sessionToken) { mutableStateOf(true) }

    val isWorldFrozen = isPaused || activeDialogueNodeId != null || activeRpgTab != null || showEndingEpilogue

    BackHandler {
        when {
            showEndingEpilogue -> showEndingEpilogue = false
            activeDialogueNodeId != null -> activeDialogueNodeId = null
            activeRpgTab != null -> activeRpgTab = null
            else -> onTogglePause()
        }
    }

    var joyX by remember { mutableFloatStateOf(0f) }
    var joyY by remember { mutableFloatStateOf(0f) }
    var jumpHeld by remember { mutableStateOf(false) }
    var jumpJustPressed by remember { mutableStateOf(false) }
    var jumpJustReleased by remember { mutableStateOf(false) }
    var dodgeJustPressed by remember { mutableStateOf(false) }
    var interactJustPressed by remember { mutableStateOf(false) }
    var lightAttackJustPressed by remember { mutableStateOf(false) }
    var heavyAttackJustPressed by remember { mutableStateOf(false) }
    var blockHeld by remember { mutableStateOf(false) }
    var blockJustPressed by remember { mutableStateOf(false) }
    var specialJustPressed by remember { mutableStateOf(false) }
    var healJustPressed by remember { mutableStateOf(false) }
    var castSpellJustPressed by remember { mutableStateOf(false) }

    var keyLeft by remember { mutableStateOf(false) }
    var keyRight by remember { mutableStateOf(false) }
    var keyUp by remember { mutableStateOf(false) }
    var keyDown by remember { mutableStateOf(false) }

    var bannerTitle by remember { mutableStateOf<String?>(null) }
    var bannerMessage by remember { mutableStateOf<String?>(null) }
    var bannerTimer by remember { mutableFloatStateOf(0f) }

    var elapsedTime by remember { mutableFloatStateOf(0f) }
    var frameTick by remember { mutableLongStateOf(0L) }
    var fpsEstimate by remember { mutableIntStateOf(60) }
    var lastTransform by remember {
        mutableStateOf(
            ViewportTransform(
                scale = 2f,
                destWidth = 1280,
                destHeight = 720,
                offsetX = 0,
                offsetY = 0,
                isIntegerScale = true
            )
        )
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    var accumulatedPlaytime by remember { mutableFloatStateOf(0f) }
    DisposableEffect(Unit) {
        onDispose {
            val whole = accumulatedPlaytime.toLong()
            if (whole > 0L) onRecordPlaytime(whole)
            soundEngine.release()
        }
    }

    LaunchedEffect(isWorldFrozen, showGridOverlay, worldState) {
        needsRenderFrame = true
    }

    LaunchedEffect(isWorldFrozen, showGridOverlay) {
        var lastNanos = 0L
        var fpsAccumTime = 0f
        var fpsFrameCount = 0
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val delta = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.04f)
                    fpsAccumTime += delta
                    fpsFrameCount++
                    if (fpsAccumTime >= 0.25f) {
                        fpsEstimate = (fpsFrameCount / fpsAccumTime).roundToInt().coerceIn(1, 120)
                        fpsAccumTime = 0f
                        fpsFrameCount = 0
                    }

                    if (!isWorldFrozen) {
                        elapsedTime += delta
                        accumulatedPlaytime += delta
                        if (accumulatedPlaytime >= 5f) {
                            val whole = accumulatedPlaytime.toLong()
                            accumulatedPlaytime -= whole
                            onRecordPlaytime(whole)
                        }

                        if (bannerTimer > 0f) {
                            bannerTimer = (bannerTimer - delta).coerceAtLeast(0f)
                            if (bannerTimer <= 0f) {
                                bannerTitle = null
                                bannerMessage = null
                            }
                        }

                        val keyAxisX = (if (keyRight) 1f else 0f) - (if (keyLeft) 1f else 0f)
                        val keyAxisY = (if (keyDown) 1f else 0f) - (if (keyUp) 1f else 0f)
                        val combinedX = if (kotlin.math.abs(joyX) > 0.05f) joyX else keyAxisX
                        val combinedY = if (kotlin.math.abs(joyY) > 0.05f) joyY else keyAxisY

                        val inputFrame = PlayerInputFrame(
                            moveX = combinedX,
                            moveY = combinedY,
                            jumpJustPressed = jumpJustPressed,
                            jumpHeld = jumpHeld,
                            jumpJustReleased = jumpJustReleased,
                            dodgeJustPressed = dodgeJustPressed,
                            interactJustPressed = interactJustPressed,
                            lightAttackJustPressed = lightAttackJustPressed,
                            heavyAttackJustPressed = heavyAttackJustPressed,
                            blockHeld = blockHeld,
                            blockJustPressed = blockJustPressed,
                            specialJustPressed = specialJustPressed,
                            healJustPressed = healJustPressed,
                            castSpellJustPressed = castSpellJustPressed
                        )
                        jumpJustPressed = false
                        jumpJustReleased = false
                        dodgeJustPressed = false
                        interactJustPressed = false
                        lightAttackJustPressed = false
                        heavyAttackJustPressed = false
                        blockJustPressed = false
                        specialJustPressed = false
                        healJustPressed = false
                        castSpellJustPressed = false

                        val activeLevel = levelCache.getOrPut(worldState.currentRegion) {
                            WorldRegionRegistry.createLevel(worldState.currentRegion)
                        }
                        val (nextWorld, signals) = simulation.step(
                            world = worldState,
                            input = inputFrame,
                            level = activeLevel,
                            deltaSec = delta
                        )
                        worldState = nextWorld

                        if (signals.soundEvents.isNotEmpty()) {
                            for (sfx in signals.soundEvents) {
                                soundEngine.play(sfx, settings.masterVolume, settings.sfxVolume)
                                if (sfx == GameSoundEffect.BOSS_ROAR ||
                                    sfx == GameSoundEffect.BOSS_VICTORY ||
                                    sfx == GameSoundEffect.PARRY_CLANG ||
                                    sfx == GameSoundEffect.PLAYER_HURT
                                ) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                            }
                        }

                        if (signals.traveledToRegion != null) {
                            val destLevel = levelCache.getOrPut(signals.traveledToRegion) {
                                WorldRegionRegistry.createLevel(signals.traveledToRegion)
                            }
                            camera.updateBounds(destLevel.worldWidth)
                            camera.setImmediate(nextWorld.kael.x - 320f)
                        }

                        if (signals.cameraShakeAmplitude > 0f) {
                            camera.triggerShake(signals.cameraShakeAmplitude, signals.cameraShakeDuration)
                        }

                        if (signals.openLyraDialogue) {
                            activeDialogueNodeId = "start"
                        }

                        if (signals.respawned) {
                            val respawnLevel = levelCache.getOrPut(nextWorld.currentRegion) {
                                WorldRegionRegistry.createLevel(nextWorld.currentRegion)
                            }
                            camera.updateBounds(respawnLevel.worldWidth)
                            camera.setImmediate(nextWorld.kael.x - 320f)
                            bannerTitle = "Santuario de Eldoria"
                            bannerMessage = "Has reaparecido en el último obelisco sintonizado."
                            bannerTimer = 3.2f
                        }

                        if (signals.customBannerTitle != null && signals.customBannerMessage != null) {
                            bannerTitle = signals.customBannerTitle
                            bannerMessage = signals.customBannerMessage
                            bannerTimer = 4.2f
                        }

                        if (signals.interactedWith?.type == InteractableType.CHECKPOINT_OBELISK) {
                            onCheckpointActivated(signals.interactedWith.title)
                        }

                        if (signals.showEndingEpilogue) {
                            showEndingEpilogue = true
                            onRpgProgressChanged(nextWorld.playerLevel, countTotalShards(nextWorld))
                            onSaveWorldState(nextWorld)
                        } else if (signals.progressDirty) {
                            onRpgProgressChanged(nextWorld.playerLevel, countTotalShards(nextWorld))
                            onSaveWorldState(nextWorld)
                        }

                        camera.update(
                            targetCenterX = nextWorld.kael.x,
                            facingDir = nextWorld.kael.facing,
                            deltaSec = delta
                        )
                    }

                    if (!isWorldFrozen || needsRenderFrame) {
                        val renderLevel = levelCache.getOrPut(worldState.currentRegion) {
                            WorldRegionRegistry.createLevel(worldState.currentRegion)
                        }
                        renderer.renderFrame(
                            cameraX = camera.snappedX,
                            cameraY = camera.snappedY,
                            timeSec = elapsedTime,
                            level = renderLevel,
                            kael = worldState.kael,
                            enemies = worldState.enemies,
                            boss = worldState.boss,
                            walls = worldState.walls,
                            openedChests = worldState.openedChests,
                            questStatus = worldState.mainQuest.status,
                            equippedElement = worldState.equippedElement,
                            projectiles = worldState.projectiles,
                            slashVfxs = worldState.slashVfxs,
                            floatingTexts = worldState.floatingTexts,
                            showParallaxGridOverlay = showGridOverlay
                        )
                        frameTick++
                        needsRenderFrame = false
                    }
                }
                lastNanos = frameNanos
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { keyEvent ->
                val isDown = keyEvent.type == KeyEventType.KeyDown
                val isUp = keyEvent.type == KeyEventType.KeyUp
                if (!isDown && !isUp) return@onPreviewKeyEvent false

                when (keyEvent.key) {
                    Key.A, Key.DirectionLeft -> { keyLeft = isDown; true }
                    Key.D, Key.DirectionRight -> { keyRight = isDown; true }
                    Key.W, Key.DirectionUp -> { keyUp = isDown; true }
                    Key.S, Key.DirectionDown -> { keyDown = isDown; true }
                    Key.Spacebar, Key.K -> {
                        if (isDown && !jumpHeld) {
                            jumpJustPressed = true; jumpHeld = true
                        } else if (isUp) {
                            jumpHeld = false; jumpJustReleased = true
                        }
                        true
                    }
                    Key.ShiftLeft, Key.L -> { if (isDown) dodgeJustPressed = true; true }
                    Key.J -> { if (isDown) lightAttackJustPressed = true; true }
                    Key.U -> { if (isDown) heavyAttackJustPressed = true; true }
                    Key.I, Key.CtrlLeft -> {
                        if (isDown && !blockHeld) {
                            blockHeld = true; blockJustPressed = true
                        } else if (isUp) {
                            blockHeld = false
                        }
                        true
                    }
                    Key.O -> { if (isDown) specialJustPressed = true; true }
                    Key.M -> { if (isDown) castSpellJustPressed = true; true }
                    Key.R -> {
                        if (isDown) {
                            worldState = simulation.cycleEquippedElement(worldState)
                        }
                        true
                    }
                    Key.H -> { if (isDown) healJustPressed = true; true }
                    Key.B, Key.Tab -> {
                        if (isDown) activeRpgTab = if (activeRpgTab == RpgModalTab.INVENTORY) null else RpgModalTab.INVENTORY
                        true
                    }
                    Key.F -> {
                        if (isDown) activeRpgTab = if (activeRpgTab == RpgModalTab.FORGE) null else RpgModalTab.FORGE
                        true
                    }
                    Key.T -> {
                        if (isDown) activeRpgTab = if (activeRpgTab == RpgModalTab.SKILLS) null else RpgModalTab.SKILLS
                        true
                    }
                    Key.V, Key.N -> {
                        if (isDown) activeRpgTab = if (activeRpgTab == RpgModalTab.MAP) null else RpgModalTab.MAP
                        true
                    }
                    Key.Q -> {
                        if (isDown) activeRpgTab = if (activeRpgTab == RpgModalTab.QUESTS) null else RpgModalTab.QUESTS
                        true
                    }
                    Key.E, Key.Enter -> { if (isDown) interactJustPressed = true; true }
                    Key.Escape -> {
                        if (isDown) {
                            when {
                                showEndingEpilogue -> showEndingEpilogue = false
                                activeDialogueNodeId != null -> activeDialogueNodeId = null
                                activeRpgTab != null -> activeRpgTab = null
                                else -> onTogglePause()
                            }
                        }
                        true
                    }
                    else -> false
                }
            }
    ) {
        PixelViewportSurface(
            frameBuffer = renderer.imageBitmap,
            frameTick = frameTick,
            integerScalingEnabled = settings.integerScalingEnabled,
            onTransformComputed = { lastTransform = it }
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(10.dp)
        ) {
            GameHudOverlay(
                world = worldState,
                cameraX = camera.snappedX,
                cameraY = camera.snappedY,
                fpsEstimate = fpsEstimate,
                transform = lastTransform,
                settings = settings,
                activeBannerTitle = bannerTitle,
                activeBannerMessage = bannerMessage,
                onCycleElement = {
                    val updated = simulation.cycleEquippedElement(worldState)
                    worldState = updated
                    onSaveWorldState(updated)
                },
                modifier = Modifier.align(Alignment.TopCenter)
            )

            // Top-Right RPG Quick Bar (Heal, Inventory, Forge/Magic, Quests, Grid, Pause)
            Row(
                modifier = Modifier.align(Alignment.TopEnd),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (worldState.potionCount > 0 && worldState.kael.hp < worldState.kael.maxHp) {
                    TopIconChip(
                        icon = Icons.Filled.Favorite,
                        label = "x${worldState.potionCount}",
                        tint = Color(0xFF5EE896),
                        highlighted = true,
                        testTag = "quick_heal_button",
                        onClick = { healJustPressed = true }
                    )
                }
                TopIconChip(
                    icon = Icons.Filled.Backpack,
                    label = null,
                    tint = CrownGold,
                    highlighted = activeRpgTab == RpgModalTab.INVENTORY || activeRpgTab == RpgModalTab.FORGE,
                    testTag = "open_inventory_button",
                    onClick = { activeRpgTab = RpgModalTab.INVENTORY }
                )
                TopIconChip(
                    icon = Icons.Filled.AutoAwesome,
                    label = if (worldState.skillPoints > 0) "${worldState.skillPoints}" else null,
                    tint = EldoriaEmerald,
                    highlighted = activeRpgTab == RpgModalTab.SKILLS || worldState.skillPoints > 0,
                    testTag = "open_skills_button",
                    onClick = { activeRpgTab = RpgModalTab.SKILLS }
                )
                TopIconChip(
                    icon = Icons.Filled.Explore,
                    label = null,
                    tint = CrystalCyan,
                    highlighted = activeRpgTab == RpgModalTab.MAP,
                    testTag = "open_map_button",
                    onClick = { activeRpgTab = RpgModalTab.MAP }
                )
                TopIconChip(
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    label = null,
                    tint = CrownGold,
                    highlighted = activeRpgTab == RpgModalTab.QUESTS,
                    testTag = "open_quests_button",
                    onClick = { activeRpgTab = RpgModalTab.QUESTS }
                )
                TopIconChip(
                    icon = Icons.Filled.GridOn,
                    label = null,
                    tint = if (showGridOverlay) CrystalCyan else MutedMist,
                    highlighted = showGridOverlay,
                    testTag = "toggle_grid_button",
                    onClick = { showGridOverlay = !showGridOverlay }
                )
                TopIconChip(
                    icon = Icons.Filled.Pause,
                    label = null,
                    tint = BoneText,
                    highlighted = false,
                    testTag = "pause_button",
                    onClick = onTogglePause
                )
            }

            if (!isWorldFrozen) {
                TouchControlsOverlay(
                    settings = settings,
                    canInteract = worldState.kael.nearbyInteractable != null,
                    specialReady = worldState.kael.specialEnergy >= worldState.kael.maxSpecialEnergy,
                    counterReady = worldState.kael.counterWindowTimer > 0f,
                    canCastSpell = worldState.kael.mana >= worldState.effectiveManaCost(),
                    elementLabel = worldState.equippedElement.displayName,
                    elementColor = Color(worldState.equippedElement.primaryColorHex),
                    interactLabel = when (worldState.kael.nearbyInteractable?.type) {
                        InteractableType.NPC_LYRA -> "HABLAR"
                        InteractableType.REGION_PORTAL -> "PORTAL"
                        else -> "USAR"
                    },
                    onJoystickAxis = { x, y -> joyX = x; joyY = y },
                    onJumpPressed = { jumpJustPressed = true; jumpHeld = true },
                    onJumpReleased = { jumpHeld = false; jumpJustReleased = true },
                    onDodgePressed = { dodgeJustPressed = true },
                    onLightAttackPressed = { lightAttackJustPressed = true },
                    onHeavyAttackPressed = { heavyAttackJustPressed = true },
                    onBlockPressed = { blockHeld = true; blockJustPressed = true },
                    onBlockReleased = { blockHeld = false },
                    onSpecialPressed = { specialJustPressed = true },
                    onSpellPressed = { castSpellJustPressed = true },
                    onInteractPressed = { interactJustPressed = true }
                )
            }
        }

        // NPC Lyra Dialogue Modal
        val dialogueId = activeDialogueNodeId
        if (dialogueId != null) {
            val nodes = remember(worldState.mainQuest) {
                EldoriaRpgCatalog.buildLyraDialogue(worldState.mainQuest)
            }
            val currentNode = nodes[dialogueId]
            if (currentNode != null) {
                NpcDialogueOverlay(
                    node = currentNode,
                    onSelectOption = { nextNodeId, actionTag ->
                        if (actionTag != null) {
                            val updated = simulation.applyDialogueAction(worldState, actionTag)
                            worldState = updated
                            onRpgProgressChanged(updated.playerLevel, countTotalShards(updated))
                            onSaveWorldState(updated)
                        }
                        activeDialogueNodeId = nextNodeId
                    }
                )
            } else {
                activeDialogueNodeId = null
            }
        }

        // RPG Inventory / Forge / Skills & Magic / Map / Quest Journal Modal
        val tab = activeRpgTab
        if (tab != null) {
            RpgMenuModal(
                world = worldState,
                activeTab = tab,
                onSelectTab = { activeRpgTab = it },
                onEquipOrUseItem = { item ->
                    val updated = simulation.equipItem(worldState, item)
                    worldState = updated
                    onSaveWorldState(updated)
                },
                onForgeItem = { item ->
                    val updated = simulation.forgeItem(worldState, item)
                    worldState = updated
                    soundEngine.play(GameSoundEffect.PARRY_CLANG, settings.masterVolume, settings.sfxVolume)
                    onSaveWorldState(updated)
                },
                onUnlockSkill = { node ->
                    val updated = simulation.unlockSkillNode(worldState, node)
                    worldState = updated
                    soundEngine.play(GameSoundEffect.LEVEL_UP, settings.masterVolume, settings.sfxVolume)
                    onSaveWorldState(updated)
                },
                onUnlockElement = { element, useSp ->
                    val updated = simulation.unlockElement(worldState, element, payWithSkillPoint = useSp)
                    worldState = updated
                    soundEngine.play(GameSoundEffect.SPELL_CAST, settings.masterVolume, settings.sfxVolume)
                    onSaveWorldState(updated)
                },
                onSelectElement = { element ->
                    val updated = simulation.selectElement(worldState, element)
                    worldState = updated
                    onSaveWorldState(updated)
                },
                onFastTravelObelisk = { obeliskId ->
                    val updated = simulation.fastTravelToObelisk(worldState, obeliskId)
                    worldState = updated
                    val destLevel = levelCache.getOrPut(updated.currentRegion) {
                        WorldRegionRegistry.createLevel(updated.currentRegion)
                    }
                    camera.updateBounds(destLevel.worldWidth)
                    camera.setImmediate(updated.kael.x - 320f)
                    WorldRegionRegistry.findObelisk(obeliskId)?.let { onCheckpointActivated(it.title) }
                    soundEngine.play(GameSoundEffect.PORTAL_WARP, settings.masterVolume, settings.sfxVolume)
                    onSaveWorldState(updated)
                    activeRpgTab = null
                    bannerTitle = "Viaje Rápido"
                    bannerMessage = "Has llegado a ${updated.currentRegion.displayName}."
                    bannerTimer = 3.6f
                },
                onDismiss = { activeRpgTab = null }
            )
        }

        // Pause Modal Overlay
        if (isPaused) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianNight.copy(alpha = 0.78f))
                    .clickable(enabled = false) {},
                contentAlignment = Alignment.Center
            ) {
                PixelFramePanel(
                    modifier = Modifier.widthIn(min = 280.dp, max = 340.dp),
                    borderColor = CrownGold
                ) {
                    Text(
                        text = stringResource(R.string.pause_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = CrownGold
                    )
                    Text(
                        text = "${worldState.currentRegion.displayName} · Edición Completa (7 Regiones y 5 Jefes)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedMist
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    PixelMenuButton(
                        text = stringResource(R.string.pause_resume),
                        icon = Icons.Filled.PlayArrow,
                        testTag = "resume_button",
                        highlighted = true,
                        onClick = onTogglePause
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    PixelMenuButton(
                        text = "GUARDAR PARTIDA (JSON)",
                        icon = Icons.Filled.Save,
                        testTag = "save_json_button",
                        onClick = {
                            onSaveWorldState(worldState)
                            bannerTitle = "Guardado Offline JSON"
                            bannerMessage = "Progreso, inventario y estado del mundo guardados."
                            bannerTimer = 3.2f
                            onTogglePause()
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    PixelMenuButton(
                        text = "INVENTARIO Y EQUIPO",
                        icon = Icons.Filled.Backpack,
                        testTag = "pause_inventory_button",
                        onClick = {
                            onTogglePause()
                            activeRpgTab = RpgModalTab.INVENTORY
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    PixelMenuButton(
                        text = stringResource(R.string.menu_settings),
                        icon = Icons.Filled.Settings,
                        testTag = "pause_settings_button",
                        onClick = onOpenSettings
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    PixelMenuButton(
                        text = stringResource(R.string.pause_return_menu),
                        icon = Icons.Filled.Home,
                        testTag = "return_menu_button",
                        onClick = {
                            onSaveWorldState(worldState)
                            onReturnToMenu()
                        }
                    )
                }
            }
        }

        if (showEndingEpilogue) {
            val bossesPurified = listOf(
                "boss_sylvarion",
                "boss_glacius",
                "boss_ignis",
                "boss_nyx",
                "boss_aethel"
            ).count { id ->
                worldState.defeatedUniqueIds.contains(id) || (!worldState.boss.isAlive && worldState.boss.id == id)
            }
            VictoryEpilogueModal(
                playerLevel = worldState.playerLevel,
                shardsCollected = countTotalShards(worldState),
                bossesPurified = bossesPurified,
                gold = worldState.gold,
                onContinueExploring = { showEndingEpilogue = false },
                onReturnToMenu = {
                    onSaveWorldState(worldState)
                    showEndingEpilogue = false
                    onReturnToMenu()
                }
            )
        }
    }
}

@Composable
private fun TopIconChip(
    icon: ImageVector,
    label: String?,
    tint: Color,
    highlighted: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .size(width = if (label != null) 72.dp else 48.dp, height = 48.dp)
            .testTag(testTag)
            .background(
                color = if (highlighted) tint.copy(alpha = 0.24f) else StonePanel.copy(alpha = 0.85f),
                shape = MaterialTheme.shapes.small
            )
            .border(
                width = 2.dp,
                color = if (highlighted) tint else StoneBorder,
                shape = MaterialTheme.shapes.small
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label ?: testTag,
            tint = tint
        )
        if (label != null) {
            Spacer(modifier = Modifier.width(4.dp))
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = BoneText)
        }
    }
}

private fun countTotalShards(world: CombatWorldState): Int {
    var count = 0
    if (world.mainQuest.status == QuestStatus.COMPLETED ||
        world.inventory.any { it.item.id == EldoriaRpgCatalog.forestCrystalShard.id }
    ) {
        count++
    }
    if ((world.currentRegion == RegionId.ELDORIA_FOREST && !world.boss.isAlive) ||
        world.defeatedUniqueIds.contains("boss_sylvarion") ||
        world.inventory.any { it.item.id == EldoriaRpgCatalog.sylvarionHeart.id }
    ) {
        count++
    }
    if (world.inventory.any { it.item.id == EldoriaRpgCatalog.crystalMinesShard.id }) count++
    if (world.inventory.any { it.item.id == EldoriaRpgCatalog.swampSoulShard.id }) count++
    if (world.inventory.any { it.item.id == EldoriaRpgCatalog.frozenMountainsShard.id }) count++
    if (world.inventory.any { it.item.id == EldoriaRpgCatalog.ashenKingdomShard.id }) count++
    if (world.inventory.any { it.item.id == EldoriaRpgCatalog.castleShadowsShard.id }) count++
    if (world.inventory.any { it.item.id == EldoriaRpgCatalog.lostKingdomShard.id }) count++
    return count
}
