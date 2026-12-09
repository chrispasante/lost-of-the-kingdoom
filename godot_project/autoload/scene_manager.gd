extends Node
## Scene transition manager for Shadows of the Lost Kingdom.


func change_scene(scene_path: String) -> void:
	get_tree().paused = false
	var err := get_tree().change_scene_to_file(scene_path)
	if err != OK:
		push_error("SceneManager failed to load scene: %s (code %d)" % [scene_path, err])
