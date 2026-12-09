extends Node
class_name WorldRegionManager

## Shadows of the Lost Kingdom — Godot 4 Blueprint (Fase 8)
## Gestiona las 7 regiones conectadas, 14 obeliscos, portales bidireccionales, 5 jefes regionales y Viaje Rápido.

signal region_changed(new_region_id: String, spawn_x: float)
signal obelisk_discovered(obelisk_id: String, title: String)
signal regional_boss_defeated(boss_id: String, region_id: String)

enum RegionId {
	ELDORIA_FOREST,
	CRYSTAL_MINES,
	SWAMP_OF_SOULS,
	FROZEN_MOUNTAINS,
	ASHEN_KINGDOM,
	CASTLE_OF_SHADOWS,
	THE_LOST_KINGDOM
}

const REGION_METADATA: Dictionary = {
	"eldoria_forest": {
		"name": "Bosque de Eldoria",
		"world_width": 2440.0,
		"scene_path": "res://scenes/world/eldoria_forest.tscn"
	},
	"crystal_mines": {
		"name": "Minas de Cristal",
		"world_width": 2160.0,
		"scene_path": "res://scenes/world/crystal_mines.tscn"
	},
	"swamp_of_souls": {
		"name": "Pantano de las Almas",
		"world_width": 2240.0,
		"scene_path": "res://scenes/world/swamp_of_souls.tscn"
	},
	"frozen_mountains": {
		"name": "Montañas Heladas",
		"world_width": 2320.0,
		"scene_path": "res://scenes/world/frozen_mountains.tscn"
	},
	"ashen_kingdom": {
		"name": "Reino de Ceniza",
		"world_width": 2360.0,
		"scene_path": "res://scenes/world/ashen_kingdom.tscn"
	},
	"castle_of_shadows": {
		"name": "Castillo de las Sombras",
		"world_width": 2400.0,
		"scene_path": "res://scenes/world/castle_of_shadows.tscn"
	},
	"the_lost_kingdom": {
		"name": "El Reino Perdido",
		"world_width": 2480.0,
		"scene_path": "res://scenes/world/the_lost_kingdom.tscn"
	}
}

const OBELISKS: Dictionary = {
	"cp_awakening": { "region": "eldoria_forest", "title": "Obelisco del Despertar", "x": 180.0 },
	"cp_east_gate": { "region": "eldoria_forest", "title": "Obelisco del Portal del Este", "x": 1660.0 },
	"cp_mines_entry": { "region": "crystal_mines", "title": "Obelisco de la Galería de Cuarzo", "x": 160.0 },
	"cp_mines_depths": { "region": "crystal_mines", "title": "Obelisco de las Profundidades", "x": 1612.0 },
	"cp_swamp_edge": { "region": "swamp_of_souls", "title": "Obelisco del Borde Bruma", "x": 160.0 },
	"cp_swamp_sanctum": { "region": "swamp_of_souls", "title": "Obelisco del Santuario Espectral", "x": 1660.0 },
	"cp_mountains_pass": { "region": "frozen_mountains", "title": "Obelisco del Paso Boreal", "x": 160.0 },
	"cp_mountains_peak": { "region": "frozen_mountains", "title": "Obelisco de la Cumbre Eterna", "x": 1640.0 },
	"cp_ashen_gate": { "region": "ashen_kingdom", "title": "Obelisco de la Puerta de Brasas", "x": 160.0 },
	"cp_ashen_citadel": { "region": "ashen_kingdom", "title": "Obelisco de la Ciudadela Ígnea", "x": 1660.0 },
	"cp_castle_hall": { "region": "castle_of_shadows", "title": "Obelisco del Vestíbulo Sombrío", "x": 160.0 },
	"cp_castle_throne": { "region": "castle_of_shadows", "title": "Obelisco de la Antesala del Trono", "x": 1680.0 },
	"cp_lost_sanctum": { "region": "the_lost_kingdom", "title": "Obelisco de la Calzada Dorada", "x": 160.0 },
	"cp_lost_crown": { "region": "the_lost_kingdom", "title": "Obelisco del Sagrario Final", "x": 1720.0 }
}

const PORTALS: Dictionary = {
	"portal_to_mines": { "target_region": "crystal_mines", "spawn_x": 160.0, "checkpoint": "cp_mines_entry" },
	"portal_mines_to_forest": { "target_region": "eldoria_forest", "spawn_x": 2320.0, "checkpoint": "cp_east_gate" },
	"portal_mines_to_swamp": { "target_region": "swamp_of_souls", "spawn_x": 160.0, "checkpoint": "cp_swamp_edge" },
	"portal_swamp_to_mines": { "target_region": "crystal_mines", "spawn_x": 2000.0, "checkpoint": "cp_mines_depths" },
	"portal_swamp_to_mountains": { "target_region": "frozen_mountains", "spawn_x": 160.0, "checkpoint": "cp_mountains_pass" },
	"portal_mountains_to_swamp": { "target_region": "swamp_of_souls", "spawn_x": 2080.0, "checkpoint": "cp_swamp_sanctum" },
	"portal_mountains_to_ashen": { "target_region": "ashen_kingdom", "spawn_x": 160.0, "checkpoint": "cp_ashen_gate" },
	"portal_ashen_to_mountains": { "target_region": "frozen_mountains", "spawn_x": 2180.0, "checkpoint": "cp_mountains_peak" },
	"portal_ashen_to_castle": { "target_region": "castle_of_shadows", "spawn_x": 160.0, "checkpoint": "cp_castle_hall" },
	"portal_castle_to_ashen": { "target_region": "ashen_kingdom", "spawn_x": 2220.0, "checkpoint": "cp_ashen_citadel" },
	"portal_castle_to_lost": { "target_region": "the_lost_kingdom", "spawn_x": 160.0, "checkpoint": "cp_lost_sanctum" },
	"portal_lost_to_castle": { "target_region": "castle_of_shadows", "spawn_x": 2260.0, "checkpoint": "cp_castle_throne" }
}

const REGIONAL_BOSSES: Dictionary = {
	"eldoria_forest": { "id": "boss_sylvarion", "name": "Sylvarion, Señor de las Raíces", "hp": 460.0, "element": "FOREST" },
	"frozen_mountains": { "id": "boss_glacius", "name": "Glacius, Titán de Escarcha", "hp": 560.0, "element": "ICE" },
	"ashen_kingdom": { "id": "boss_ignis", "name": "Ignis, Soberano de Brasas", "hp": 640.0, "element": "ASH" },
	"castle_of_shadows": { "id": "boss_nyx", "name": "Nyx, Sombra del Trono", "hp": 720.0, "element": "SHADOW" },
	"the_lost_kingdom": { "id": "boss_aethel", "name": "Aethelgard, Rey del Eclipse", "hp": 860.0, "element": "ARCANE" }
}

var current_region_id: String = "eldoria_forest"
var discovered_obelisks: Dictionary = { "cp_awakening": true }
var broken_walls: Dictionary = {}
var defeated_uniques: Dictionary = {}

func discover_obelisk(obelisk_id: String) -> void:
	if not OBELISKS.has(obelisk_id):
		return
	if not discovered_obelisks.get(obelisk_id, false):
		discovered_obelisks[obelisk_id] = true
		emit_signal("obelisk_discovered", obelisk_id, OBELISKS[obelisk_id]["title"])

func activate_portal(portal_id: String) -> bool:
	if not PORTALS.has(portal_id):
		return false
	var portal: Dictionary = PORTALS[portal_id]
	return travel_to_region(portal["target_region"], portal["spawn_x"], portal["checkpoint"])

func fast_travel_to(obelisk_id: String) -> bool:
	if not discovered_obelisks.get(obelisk_id, false):
		return false
	if not OBELISKS.has(obelisk_id):
		return false
	var dest: Dictionary = OBELISKS[obelisk_id]
	return travel_to_region(dest["region"], dest["x"], obelisk_id)

func mark_boss_defeated(region_id: String) -> void:
	if not REGIONAL_BOSSES.has(region_id):
		return
	var boss_id: String = REGIONAL_BOSSES[region_id]["id"]
	defeated_uniques[boss_id] = true
	emit_signal("regional_boss_defeated", boss_id, region_id)

func travel_to_region(target_region: String, spawn_x: float, checkpoint_id: String = "") -> bool:
	if not REGION_METADATA.has(target_region):
		return false
	current_region_id = target_region
	if checkpoint_id != "":
		discover_obelisk(checkpoint_id)
	var max_w: float = REGION_METADATA[target_region]["world_width"]
	var clamped_x: float = clampf(spawn_x, 48.0, max_w - 48.0)
	emit_signal("region_changed", current_region_id, clamped_x)
	return true

