class_name ItemData
extends Resource

enum Category {
	WEAPON,
	SHIELD,
	CONSUMABLE,
	KEY_ITEM
}

@export var id: String = ""
@export var display_name: String = ""
@export var category: Category = Category.CONSUMABLE
@export_multiline var description: String = ""
@export var attack_bonus: float = 0.0
@export var defense_bonus: float = 0.0
@export_range(0.0, 1.0, 0.01) var crit_bonus: float = 0.0
@export var heal_amount: float = 0.0
@export var icon_texture: Texture2D
