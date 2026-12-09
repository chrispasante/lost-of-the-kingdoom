extends Area2D
class_name HitboxComponent
## Reusable Godot 4 Hitbox component synchronized with AnimationPlayer attack windows.

@export var damage: float = 18.0
@export var stagger_power: float = 20.0
@export var knockback_force: Vector2 = Vector2(95.0, 0.0)
@export var crit_chance: float = 0.12
@export var is_heavy_or_unblockable: bool = false

var source_node: Node2D
var _hit_targets: Array[Node] = []


func reset_swing() -> void:
	_hit_targets.clear()


func register_hit(target: Node) -> bool:
	if target in _hit_targets:
		return false
	_hit_targets.append(target)
	return true
