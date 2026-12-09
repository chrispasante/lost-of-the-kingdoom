extends Node
## Versioned offline save & settings manager with backup recovery.

const SAVE_PATH := "user://save_slot_1.json"
const BACKUP_PATH := "user://save_slot_1.bak.json"
const SETTINGS_PATH := "user://settings.cfg"
const SAVE_VERSION := 1


func has_valid_save() -> bool:
	return FileAccess.file_exists(SAVE_PATH) or FileAccess.file_exists(BACKUP_PATH)


func create_new_save(region_id: String, checkpoint_id: String) -> void:
	var payload := {
		"save_version": SAVE_VERSION,
		"region_id": region_id,
		"checkpoint_id": checkpoint_id,
		"player": {
			"level": 1,
			"xp": 0,
			"shards_found": 0
		},
		"playtime_seconds": 0
	}
	write_save(payload)


func write_save(payload: Dictionary) -> void:
	if FileAccess.file_exists(SAVE_PATH):
		var prev_text := FileAccess.get_file_as_string(SAVE_PATH)
		var bak := FileAccess.open(BACKUP_PATH, FileAccess.WRITE)
		if bak:
			bak.store_string(prev_text)
			bak.close()
	var file := FileAccess.open(SAVE_PATH, FileAccess.WRITE)
	if file:
		file.store_string(JSON.stringify(payload, "\t"))
		file.close()


func load_save() -> Dictionary:
	for path in [SAVE_PATH, BACKUP_PATH]:
		if FileAccess.file_exists(path):
			var raw := FileAccess.get_file_as_string(path)
			var parsed = JSON.parse_string(raw)
			if typeof(parsed) == TYPE_DICTIONARY and parsed.get("save_version", 0) == SAVE_VERSION:
				return parsed
	return {}
