extends Node
## Global session state and pause controller for Shadows of the Lost Kingdom.

enum GameState {
	MAIN_MENU,
	PLAYING,
	PAUSED,
	CUTSCENE,
	GAME_OVER
}

signal game_state_changed(new_state: GameState)

var current_state: GameState = GameState.MAIN_MENU
var current_region_id: String = "eldoria_forest"
var current_checkpoint_id: String = "eldoria_awakening_clearing"


func set_game_state(new_state: GameState) -> void:
	if current_state == new_state:
		return
	current_state = new_state
	get_tree().paused = (new_state == GameState.PAUSED)
	game_state_changed.emit(new_state)


func start_new_game() -> void:
	current_region_id = "eldoria_forest"
	current_checkpoint_id = "eldoria_awakening_clearing"
	SaveManager.create_new_save(current_region_id, current_checkpoint_id)
	set_game_state(GameState.PLAYING)
	SceneManager.change_scene("res://scenes/world/eldoria_preview.tscn")


func continue_game() -> void:
	if not SaveManager.has_valid_save():
		return
	var data := SaveManager.load_save()
	current_region_id = data.get("region_id", "eldoria_forest")
	current_checkpoint_id = data.get("checkpoint_id", "eldoria_awakening_clearing")
	set_game_state(GameState.PLAYING)
	SceneManager.change_scene("res://scenes/world/eldoria_preview.tscn")
