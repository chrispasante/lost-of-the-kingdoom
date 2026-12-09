extends Node
class_name SaveManager

const SAVE_PATH := "user://eldoria_slot_1.json"
const SAVE_VERSION := 2

func save_game_snapshot(payload: Dictionary) -> bool:
	payload["saveVersion"] = SAVE_VERSION
	payload["savedAtEpochMs"] = Time.get_unix_time_from_system() * 1000
	var json_text := JSON.stringify(payload, "  ")
	var tmp_path := SAVE_PATH + ".tmp"
	var file := FileAccess.open(tmp_path, FileAccess.WRITE)
	if file == null:
		return false
	file.store_string(json_text)
	file.close()
	DirAccess.rename_absolute(ProjectSettings.globalize_path(tmp_path), ProjectSettings.globalize_path(SAVE_PATH))
	return true

func load_game_snapshot() -> Dictionary:
	if not FileAccess.file_exists(SAVE_PATH):
		return {}
	var file := FileAccess.open(SAVE_PATH, FileAccess.READ)
	if file == null:
		return {}
	var parsed = JSON.parse_string(file.get_as_text())
	file.close()
	if parsed is Dictionary:
		return parsed
	return {}

func has_save_file() -> bool:
	return FileAccess.file_exists(SAVE_PATH)
