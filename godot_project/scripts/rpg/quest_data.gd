class_name QuestData
extends Resource

enum Status {
	NOT_STARTED,
	IN_PROGRESS,
	READY_TO_TURN_IN,
	COMPLETED
}

@export var quest_id: String = "q_main_eldoria_echoes"
@export var title: String = "Ecos del Cristal Perdido"
@export_multiline var description: String = ""
@export var status: Status = Status.NOT_STARTED
@export var warden_defeated: bool = false
@export var shrine_chest_opened: bool = false
@export var reward_gold: int = 80
@export var reward_xp: int = 120

func get_current_objective() -> String:
	match status:
		Status.NOT_STARTED:
			return "Habla con Lyra junto al Obelisco del Despertar."
		Status.IN_PROGRESS:
			if not warden_defeated:
				return "Derrota al Guardián de Raíz al este del Santuario (0/1)."
			if not shrine_chest_opened:
				return "Abre el Relicario del Santuario sobre la terraza (0/1)."
			return "Regresa con Lyra para entregar el hallazgo."
		Status.READY_TO_TURN_IN:
			return "Vuelve con Lyra para completar la misión."
		Status.COMPLETED:
			return "Misión completada · Fragmento del Bosque asegurado."
	return ""
