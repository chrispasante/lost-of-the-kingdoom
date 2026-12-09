extends Node
## Audio bus volume controller for Master, Music, and SFX buses.

var master_volume: float = 0.85
var music_volume: float = 0.75
var sfx_volume: float = 0.90


func set_bus_volume(bus_name: String, linear_value: float) -> void:
	var clamped := clampf(linear_value, 0.0, 1.0)
	match bus_name:
		"Master":
			master_volume = clamped
		"Music":
			music_volume = clamped
		"SFX":
			sfx_volume = clamped
	var idx := AudioServer.get_bus_index(bus_name)
	if idx >= 0:
		AudioServer.set_bus_volume_db(idx, linear_to_db(maxf(clamped, 0.0001)))
