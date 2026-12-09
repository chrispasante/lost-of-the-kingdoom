extends Node
class_name MagicAndProgressionSystem

## Shadows of the Lost Kingdom — Godot 4 Blueprint (Fase 6)
## Gestiona los 7 Elementos Mágicos, el Árbol de Habilidades y la Forja de Equipo.

enum MagicElement {
	FOREST,
	CRYSTAL,
	SOUL,
	ICE,
	ASH,
	SHADOW,
	ARCANE
}

enum SkillNodeId {
	IRON_VITALITY,
	ENDURANCE_FLOW,
	LETHAL_PRECISION,
	PARRY_MASTERY,
	ARCANE_RESERVOIR,
	ELEMENTAL_SURGE
}

const MAX_FORGE_LEVEL: int = 5

const SPELL_CATALOG: Dictionary = {
	MagicElement.FOREST: {
		"name": "Espora de Eldoria",
		"region": "Eldoria Forest",
		"mana_cost": 14.0,
		"damage": 24.0,
		"stagger": 20.0,
		"speed": 235.0,
		"heal": 10.0,
		"crit_bonus": 0.12,
		"unlock_gold": 0
	},
	MagicElement.CRYSTAL: {
		"name": "Lanza de Cuarzo",
		"region": "Crystal Mines",
		"mana_cost": 16.0,
		"damage": 28.0,
		"stagger": 38.0,
		"speed": 315.0,
		"heal": 0.0,
		"crit_bonus": 0.16,
		"unlock_gold": 0
	},
	MagicElement.SOUL: {
		"name": "Orbe Espectral",
		"region": "Swamp of Souls",
		"mana_cost": 18.0,
		"damage": 30.0,
		"stagger": 24.0,
		"speed": 210.0,
		"heal": 8.0,
		"crit_bonus": 0.18,
		"unlock_gold": 45
	},
	MagicElement.ICE: {
		"name": "Estaca Glacial",
		"region": "Frozen Mountains",
		"mana_cost": 16.0,
		"damage": 27.0,
		"stagger": 48.0,
		"speed": 265.0,
		"heal": 0.0,
		"crit_bonus": 0.14,
		"unlock_gold": 45
	},
	MagicElement.ASH: {
		"name": "Llama de Ceniza",
		"region": "Ashen Kingdom",
		"mana_cost": 20.0,
		"damage": 42.0,
		"stagger": 32.0,
		"speed": 250.0,
		"heal": 0.0,
		"crit_bonus": 0.22,
		"unlock_gold": 55
	},
	MagicElement.SHADOW: {
		"name": "Filo Umbrío",
		"region": "Castle of Shadows",
		"mana_cost": 18.0,
		"damage": 34.0,
		"stagger": 28.0,
		"speed": 300.0,
		"heal": 0.0,
		"crit_bonus": 0.35,
		"unlock_gold": 65
	},
	MagicElement.ARCANE: {
		"name": "Nova del Reino",
		"region": "The Lost Kingdom",
		"mana_cost": 24.0,
		"damage": 52.0,
		"stagger": 56.0,
		"speed": 280.0,
		"heal": 12.0,
		"crit_bonus": 0.28,
		"unlock_gold": 80
	}
}

var skill_points: int = 1
var unlocked_skills: Dictionary = {}
var unlocked_elements: Dictionary = {
	MagicElement.FOREST: true,
	MagicElement.CRYSTAL: true
}
var equipped_element: int = MagicElement.FOREST
var weapon_upgrades: Dictionary = {}
var shield_upgrades: Dictionary = {}

static func get_forge_cost_gold(current_level: int) -> int:
	return 35 + current_level * 25

static func get_weapon_attack_bonus(upgrade_level: int) -> float:
	return clampi(upgrade_level, 0, MAX_FORGE_LEVEL) * 4.0

static func get_shield_defense_bonus(upgrade_level: int) -> float:
	return clampi(upgrade_level, 0, MAX_FORGE_LEVEL) * 0.06

func get_effective_mana_cost(element: int) -> float:
	var base_cost: float = SPELL_CATALOG[element]["mana_cost"]
	var reduction: float = 3.0 if unlocked_skills.get(SkillNodeId.ARCANE_RESERVOIR, false) else 0.0
	return maxf(6.0, base_cost - reduction)

func get_effective_spell_damage(element: int) -> float:
	var base_dmg: float = SPELL_CATALOG[element]["damage"]
	var mult: float = 1.25 if unlocked_skills.get(SkillNodeId.ELEMENTAL_SURGE, false) else 1.0
	return roundf(base_dmg * mult)
