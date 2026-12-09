extends Camera2D
class_name PixelCamera2D
## Pixel-snapped 2D side-scrolling camera for 640x360 virtual viewport.

@export var follow_speed: float = 7.5
@export var look_ahead_distance: float = 42.0

var _target: Node2D
var _facing_dir: int = 1
var _shake_amplitude: float = 0.0
var _shake_duration: float = 0.0
var _shake_elapsed: float = 0.0
var _logical_position: Vector2 = Vector2.ZERO


func set_target(node: Node2D) -> void:
	_target = node
	if _target:
		_logical_position = _target.global_position
		global_position = _logical_position.round()


func set_facing_direction(dir: int) -> void:
	if dir != 0:
		_facing_dir = signi(dir)


func trigger_shake(amplitude_px: float = 4.0, duration_sec: float = 0.28) -> void:
	_shake_amplitude = amplitude_px
	_shake_duration = duration_sec
	_shake_elapsed = 0.0


func _process(delta: float) -> void:
	if _target:
		var target_pos := _target.global_position + Vector2(_facing_dir * look_ahead_distance, 0.0)
		var weight := 1.0 - exp(-follow_speed * delta)
		_logical_position = _logical_position.lerp(target_pos, weight)

	var shake_offset := Vector2.ZERO
	if _shake_elapsed < _shake_duration and _shake_duration > 0.0:
		_shake_elapsed += delta
		var decay := clampf(1.0 - (_shake_elapsed / _shake_duration), 0.0, 1.0)
		var wave := _shake_elapsed * 68.0
		shake_offset = Vector2(sin(wave), sin(wave * 1.43 + 1.1) * 0.7) * (_shake_amplitude * decay)

	global_position = (_logical_position + shake_offset).round()
