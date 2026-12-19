# Pyrravel – L'Ultimo Giuramento · stato della partita, salvataggio, comandi. © Roberto Di Flumeri
extends Node

const SAVE_PATH := "user://pyrravel_save.json"
const COPY := "© Roberto Di Flumeri"

const LEVELS := [
	{"name": "Borgo di Cenere", "sub": "Il villaggio bruciato"},
	{"name": "Foresta dei Rami Neri", "sub": "Il bosco carbonizzato"},
	{"name": "Palude dei Giuramenti Infranti", "sub": "Dove riposano i cavalieri caduti"},
	{"name": "Fortezza di Grauhold", "sub": "Il castello abbandonato"},
	{"name": "Gole di Lava", "sub": "Il canyon che brucia"},
	{"name": "Vetta di Pyrravel", "sub": "Il nido del drago"},
]

const POWERS := [
	{"id": "dash", "name": "Scatto Infuocato", "cost": 30.0, "desc": "Ti lanci in avanti avvolto dal fuoco e bruci chi trovi sulla strada."},
	{"id": "spin", "name": "Colpo Rotante", "cost": 35.0, "desc": "Un fendente a giro che colpisce tutti i nemici intorno a te."},
	{"id": "aura", "name": "Aura del Giuramento", "cost": 45.0, "desc": "Per alcuni secondi dimezzi i danni e bruci chi ti sta vicino."},
]

## Testi dei frammenti segreti: la vera storia di Vharzul.
const FRAGMENTS := [
	"«Prima che il regno avesse un nome, un drago vegliava sul monte. Il suo fuoco scaldava le valli e teneva lontani gli inverni.» — Cronaca di Valdren, foglio strappato",
	"«Re Ostram guardava la montagna ogni sera. Diceva che un fuoco così non doveva appartenere a una bestia, ma a un re.»",
	"«I cento cavalieri giurarono di proteggere il regno. Nessuno disse loro che il nemico era stato, un tempo, il suo guardiano.»",
	"«Nelle segrete di Grauhold forgiammo una catena di rune. Il re la chiamò Giustizia. Noi fabbri la chiamammo vergogna.» — Diario di un fabbro",
	"«Incatenato, il drago bruciava di dolore e non più di calore. Da quel giorno la cenere cadde su Valdren.»",
	"«Chi spezzerà la catena non libererà un mostro. Restituirà al monte il suo custode.» — Ultima pagina del Libro del Giuramento",
]

var data: Dictionary = {}
var player = null   # Player
var hud = null      # Hud
var level = null    # LevelBase
var main = null
var dialog_active := false
var paused := false
var touch_mode := false
var mouse_sens := 0.0025


func _ready() -> void:
	process_mode = Node.PROCESS_MODE_ALWAYS
	_setup_input()
	load_game()
	touch_mode = OS.has_feature("mobile") or OS.has_feature("web_android") or OS.has_feature("web_ios") or (DisplayServer.is_touchscreen_available() and not OS.has_feature("pc"))
	if touch_mode:
		# Sul telefono ogni tocco genera anche un clic: tolgo i clic dalle azioni di gioco.
		for a in ["attack", "block", "lock_on", "power_next"]:
			for ev in InputMap.action_get_events(a):
				if ev is InputEventMouseButton:
					InputMap.action_erase_event(a, ev)


func default_data() -> Dictionary:
	return {
		"unlocked": 1, "ferro": 0, "scaglie": 0,
		"sword": 0, "shield": 0, "armor": 0, "potions_max": 3,
		"powers": [], "power_sel": 0, "fragments": [],
		"blessed": false, "fire_shield": false, "torch": false,
		"endings": [], "deaths": 0,
	}


func new_game() -> void:
	var keep_endings: Array = data.get("endings", [])
	data = default_data()
	data["endings"] = keep_endings
	save_game()


func has_save() -> bool:
	return FileAccess.file_exists(SAVE_PATH) and int(data.get("unlocked", 1)) >= 1


func load_game() -> void:
	data = default_data()
	if not FileAccess.file_exists(SAVE_PATH):
		return
	var f := FileAccess.open(SAVE_PATH, FileAccess.READ)
	if f == null:
		return
	var parsed: Variant = JSON.parse_string(f.get_as_text())
	if typeof(parsed) != TYPE_DICTIONARY:
		return
	var d: Dictionary = parsed
	for k in d.keys():
		data[k] = d[k]
	# JSON restituisce numeri decimali: riporto a interi quelli che lo sono.
	for k in ["unlocked", "ferro", "scaglie", "sword", "shield", "armor", "potions_max", "power_sel", "deaths"]:
		data[k] = int(data.get(k, 0))
	var fr: Array = []
	for v in data.get("fragments", []):
		fr.append(int(v))
	data["fragments"] = fr


func save_game() -> void:
	var f := FileAccess.open(SAVE_PATH, FileAccess.WRITE)
	if f:
		f.store_string(JSON.stringify(data))


# ------------------------------------------------------------------ statistiche del cavaliere
func max_hp() -> float:
	return 100.0 + 25.0 * int(data["armor"])


func sword_mult() -> float:
	return 1.0 + 0.22 * int(data["sword"])


func block_cost_mult() -> float:
	return 1.0 - 0.15 * int(data["shield"])


func armor_mult() -> float:
	return 1.0 - 0.08 * int(data["armor"])


func has_power(id: String) -> bool:
	return (data["powers"] as Array).has(id)


func grant_power(id: String) -> void:
	if not has_power(id):
		(data["powers"] as Array).append(id)
		data["power_sel"] = (data["powers"] as Array).size() - 1


func selected_power() -> Dictionary:
	var owned: Array = data["powers"]
	if owned.is_empty():
		return {}
	var id: String = owned[clampi(int(data["power_sel"]), 0, owned.size() - 1)]
	for p in POWERS:
		if p["id"] == id:
			return p
	return {}


func add_fragment(i: int) -> bool:
	var fr: Array = data["fragments"]
	if fr.has(i):
		return false
	fr.append(i)
	return true


func fragment_count() -> int:
	return (data["fragments"] as Array).size()


func is_blocking_input() -> bool:
	return dialog_active or paused


# ------------------------------------------------------------------ comandi (tastiera, mouse, gamepad)
func _add(action: String, events: Array) -> void:
	if not InputMap.has_action(action):
		InputMap.add_action(action, 0.25)
	for e in events:
		# -1 = qualsiasi dispositivo (anche il clic simulato dal tocco sul telefono e ogni gamepad)
		(e as InputEvent).device = -1
		InputMap.action_add_event(action, e)


func _k(code: Key) -> InputEventKey:
	var e := InputEventKey.new()
	e.physical_keycode = code
	return e


func _m(b: MouseButton) -> InputEventMouseButton:
	var e := InputEventMouseButton.new()
	e.button_index = b
	return e


func _j(b: JoyButton) -> InputEventJoypadButton:
	var e := InputEventJoypadButton.new()
	e.button_index = b
	return e


func _ja(axis: JoyAxis, v: float) -> InputEventJoypadMotion:
	var e := InputEventJoypadMotion.new()
	e.axis = axis
	e.axis_value = v
	return e


func _setup_input() -> void:
	_add("move_forward", [_k(KEY_W), _k(KEY_UP), _ja(JOY_AXIS_LEFT_Y, -1.0)])
	_add("move_back", [_k(KEY_S), _k(KEY_DOWN), _ja(JOY_AXIS_LEFT_Y, 1.0)])
	_add("move_left", [_k(KEY_A), _k(KEY_LEFT), _ja(JOY_AXIS_LEFT_X, -1.0)])
	_add("move_right", [_k(KEY_D), _k(KEY_RIGHT), _ja(JOY_AXIS_LEFT_X, 1.0)])
	_add("cam_left", [_ja(JOY_AXIS_RIGHT_X, -1.0)])
	_add("cam_right", [_ja(JOY_AXIS_RIGHT_X, 1.0)])
	_add("cam_up", [_ja(JOY_AXIS_RIGHT_Y, -1.0)])
	_add("cam_down", [_ja(JOY_AXIS_RIGHT_Y, 1.0)])
	_add("jump", [_k(KEY_SPACE), _j(JOY_BUTTON_A)])
	_add("dodge", [_k(KEY_SHIFT), _j(JOY_BUTTON_B)])
	_add("attack", [_m(MOUSE_BUTTON_LEFT), _j(JOY_BUTTON_X)])
	_add("heavy", [_k(KEY_F), _j(JOY_BUTTON_Y), _ja(JOY_AXIS_TRIGGER_RIGHT, 1.0)])
	_add("block", [_m(MOUSE_BUTTON_RIGHT), _k(KEY_C), _j(JOY_BUTTON_LEFT_SHOULDER)])
	_add("power", [_k(KEY_Q), _j(JOY_BUTTON_RIGHT_SHOULDER)])
	_add("power_next", [_k(KEY_Z), _m(MOUSE_BUTTON_WHEEL_DOWN), _j(JOY_BUTTON_DPAD_RIGHT)])
	_add("potion", [_k(KEY_R), _j(JOY_BUTTON_DPAD_UP)])
	_add("interact", [_k(KEY_E), _j(JOY_BUTTON_DPAD_DOWN)])
	_add("torch", [_k(KEY_T), _j(JOY_BUTTON_DPAD_LEFT)])
	_add("lock_on", [_k(KEY_TAB), _m(MOUSE_BUTTON_MIDDLE), _j(JOY_BUTTON_RIGHT_STICK)])
	_add("pause", [_k(KEY_ESCAPE), _k(KEY_P), _j(JOY_BUTTON_START)])
	_add("advance", [_k(KEY_E), _k(KEY_ENTER), _k(KEY_SPACE), _m(MOUSE_BUTTON_LEFT), _j(JOY_BUTTON_A)])
