extends CharacterBody2D
class_name EnemyBase
## Reusable Godot 4 Enemy AI state machine base class (Phase 3).

enum AIState {
	IDLE,
	PATROL,
	DETECT,
	CHASE,
	ATTACK,
	DEFEND,
	STAGGER,
	RETREAT,
	DEATH
}

@export var max_hp: float = 95.0
@export var max_poise: float = 55.0
@export var move_speed: float = 68.0
@export var detect_range: float = 165.0
@export var attack_range: float = 32.0

var current_state: AIState = AIState.PATROL
var hp: float
var poise: float


func _ready() -> void:
	hp = max_hp
	poise = max_poise


func take_hit(damage: float, stagger: float, knockback: Vector2) -> void:
	if current_state == AIState.DEATH:
		return
	hp = maxf(0.0, hp - damage)
	poise = maxf(0.0, poise - stagger)
	velocity = knockback
	if hp <= 0.0:
		current_state = AIState.DEATH
	elif poise <= 0.0:
		current_state = AIState.STAGGER
