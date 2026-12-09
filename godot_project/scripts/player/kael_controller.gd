extends CharacterBody2D
class_name KaelController
## Godot 4 CharacterBody2D controller & state machine for Kael (Phase 2).

enum State {
	IDLE,
	WALK,
	RUN,
	JUMP,
	FALL,
	LAND,
	LEDGE_GRAB,
	DODGE,
	HURT,
	DEAD,
	INTERACT
}

@export var walk_speed: float = 92.0
@export var run_speed: float = 156.0
@export var jump_velocity: float = -290.0
@export var gravity_up: float = 740.0
@export var gravity_down: float = 1080.0
@export var coyote_duration: float = 0.12
@export var jump_buffer_duration: float = 0.12

var current_state: State = State.IDLE
var facing_dir: int = 1
var coyote_timer: float = 0.0
var jump_buffer_timer: float = 0.0
var stamina: float = 100.0
var max_stamina: float = 100.0


func _physics_process(delta: float) -> void:
	coyote_timer = maxf(0.0, coyote_timer - delta)
	jump_buffer_timer = maxf(0.0, jump_buffer_timer - delta)

	if is_on_floor():
		coyote_timer = coyote_duration

	if Input.is_action_just_pressed("jump"):
		jump_buffer_timer = jump_buffer_duration

	var move_x := Input.get_axis("move_left", "move_right")
	if absf(move_x) > 0.14:
		facing_dir = signi(int(signf(move_x)))

	var target_speed := 0.0
	if absf(move_x) >= 0.72:
		target_speed = signf(move_x) * run_speed
	elif absf(move_x) > 0.14:
		target_speed = signf(move_x) * walk_speed

	velocity.x = move_toward(velocity.x, target_speed, 980.0 * delta)

	if jump_buffer_timer > 0.0 and coyote_timer > 0.0:
		velocity.y = jump_velocity
		coyote_timer = 0.0
		jump_buffer_timer = 0.0
		current_state = State.JUMP

	if Input.is_action_just_released("jump") and velocity.y < -85.0:
		velocity.y *= 0.52

	if not is_on_floor():
		var g := gravity_up if velocity.y < 0.0 else gravity_down
		velocity.y = minf(velocity.y + g * delta, 340.0)

	move_and_slide()

	if not is_on_floor():
		current_state = State.JUMP if velocity.y < 0.0 else State.FALL
	elif absf(velocity.x) > walk_speed + 14.0:
		current_state = State.RUN
	elif absf(velocity.x) > 6.0:
		current_state = State.WALK
	else:
		current_state = State.IDLE
