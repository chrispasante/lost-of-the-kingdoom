class_name EldoriaBoss
extends CharacterBody2D

signal boss_activated(boss_name: String)
signal phase_changed(new_phase: int, announcement: String)
signal boss_defeated

enum Phase { PHASE_1 = 1, PHASE_2 = 2, PHASE_3 = 3 }
enum BossState {
	DORMANT,
	INTRO_ROAR,
	IDLE_STALK,
	CLEAVE_SWEEP,
	THORN_VOLLEY,
	LEAP_SLAM,
	ROOT_ERUPTION,
	PHASE_TRANSITION,
	STAGGER,
	DEFEATED
}

@export var max_hp: float = 460.0
@export var max_poise: float = 140.0
@export var trigger_x: float = 1835.0
@export var arena_min_x: float = 1790.0
@export var arena_max_x: float = 2380.0

var current_hp: float = max_hp
var current_poise: float = max_poise
var current_phase: Phase = Phase.PHASE_1
var state: BossState = BossState.DORMANT
var state_timer: float = 0.0
var attack_cooldown: float = 0.6

func take_hit(damage: float, stagger_power: float) -> void:
	if state == BossState.DEFEATED:
		return
	var multiplier := 1.35 if state == BossState.STAGGER else 1.0
	current_hp = maxf(0.0, current_hp - damage * multiplier)
	current_poise = maxf(0.0, current_poise - stagger_power)

	if current_hp <= 0.0:
		state = BossState.DEFEATED
		velocity = Vector2.ZERO
		emit_signal("boss_defeated")
		return

	var hp_ratio := current_hp / max_hp
	if hp_ratio <= 0.30 and current_phase != Phase.PHASE_3:
		current_phase = Phase.PHASE_3
		state = BossState.PHASE_TRANSITION
		state_timer = 0.0
		current_poise = max_poise
		emit_signal("phase_changed", 3, "¡FASE III: NÚCLEO DESATADO!")
	elif hp_ratio <= 0.65 and current_phase == Phase.PHASE_1:
		current_phase = Phase.PHASE_2
		state = BossState.PHASE_TRANSITION
		state_timer = 0.0
		current_poise = max_poise
		emit_signal("phase_changed", 2, "¡FASE II: FURIA DE ZARZA!")
	elif current_poise <= 0.0 and state != BossState.STAGGER:
		state = BossState.STAGGER
		state_timer = 0.0
		velocity = Vector2.ZERO
