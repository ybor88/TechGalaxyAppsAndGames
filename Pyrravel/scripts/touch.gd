# Pyrravel – L'Ultimo Giuramento · comandi touch (levetta, visuale, pulsanti) con più dita insieme. © Roberto Di Flumeri
class_name TouchControls
extends Control

const STICK_R := 75.0

var _touches := {}           # indice dito -> {"role": ..., "start": Vector2}
var _stick_center := Vector2.ZERO
var _stick_pos := Vector2.ZERO
var _stick_on := false
var _buttons: Array = []
var _pressed := {}


func _ready() -> void:
	set_anchors_preset(Control.PRESET_FULL_RECT)
	mouse_filter = Control.MOUSE_FILTER_IGNORE
	get_viewport().size_changed.connect(_layout)
	_layout()


func _layout() -> void:
	var s := size if size.x > 10.0 else get_viewport_rect().size
	var r := s.x
	var b := s.y
	_buttons = [
		{"a": "attack", "t": "Attacco", "p": Vector2(r - 120, b - 120), "r": 62.0},
		{"a": "heavy", "t": "Pesante", "p": Vector2(r - 250, b - 85), "r": 46.0},
		{"a": "block", "t": "Para", "p": Vector2(r - 95, b - 260), "r": 46.0},
		{"a": "dodge", "t": "Schiva", "p": Vector2(r - 225, b - 205), "r": 44.0},
		{"a": "jump", "t": "Salta", "p": Vector2(r - 350, b - 70), "r": 40.0},
		{"a": "interact", "t": "Usa", "p": Vector2(r - 340, b - 180), "r": 36.0},
		{"a": "potion", "t": "Pozione", "p": Vector2(r - 70, b - 380), "r": 36.0},
		{"a": "power", "t": "Fiamma", "p": Vector2(r - 165, b - 330), "r": 38.0},
		{"a": "power_next", "t": "Cambia", "p": Vector2(r - 260, b - 310), "r": 28.0},
		{"a": "lock_on", "t": "Mira", "p": Vector2(r - 70, b - 480), "r": 32.0},
		{"a": "torch", "t": "Torcia", "p": Vector2(r - 165, b - 440), "r": 30.0, "need": "torch"},
		{"a": "pause", "t": "II", "p": Vector2(r - 50, 120), "r": 30.0},
	]
	queue_redraw()


func _visible_buttons() -> Array:
	var out: Array = []
	for bt in _buttons:
		if bt.has("need") and not bool(Game.data.get(bt["need"], false)):
			continue
		out.append(bt)
	return out


func _input(event: InputEvent) -> void:
	if Game.level == null or not is_visible_in_tree():
		return
	if not (event is InputEventScreenTouch or event is InputEventScreenDrag):
		return
	var e := make_input_local(event)
	if e is InputEventScreenTouch:
		var t := e as InputEventScreenTouch
		if t.pressed:
			_on_press(t.index, t.position)
		else:
			_on_release(t.index)
	elif e is InputEventScreenDrag:
		var d := e as InputEventScreenDrag
		if not _touches.has(d.index):
			return
		var role: String = _touches[d.index]["role"]
		if role == "stick":
			_stick_pos = d.position
			_apply_stick()
		elif role == "look":
			if Game.player and not Game.is_blocking_input():
				Game.player.add_touch_look(d.relative)
		queue_redraw()


func _on_press(idx: int, pos: Vector2) -> void:
	if Game.paused or Game.dialog_active:
		# in pausa o nei dialoghi i tocchi vanno ai pulsanti del menu
		for bt in _visible_buttons():
			if bt["a"] == "pause" and pos.distance_to(bt["p"]) < float(bt["r"]) + 12.0 and Game.paused:
				_touches[idx] = {"role": "btn", "a": "pause"}
				Input.action_press("pause")
		return
	for bt in _visible_buttons():
		if pos.distance_to(bt["p"]) < float(bt["r"]) + 12.0:
			_touches[idx] = {"role": "btn", "a": bt["a"]}
			Input.action_press(bt["a"])
			_pressed[bt["a"]] = true
			queue_redraw()
			return
	var s := size if size.x > 10.0 else get_viewport_rect().size
	if pos.x < s.x * 0.42 and pos.y > s.y * 0.3:
		_touches[idx] = {"role": "stick"}
		_stick_on = true
		_stick_center = pos
		_stick_pos = pos
		_apply_stick()
	else:
		_touches[idx] = {"role": "look"}
	queue_redraw()


func _on_release(idx: int) -> void:
	if not _touches.has(idx):
		return
	var info: Dictionary = _touches[idx]
	_touches.erase(idx)
	match info["role"]:
		"btn":
			Input.action_release(info["a"])
			_pressed.erase(info["a"])
		"stick":
			_stick_on = false
			for a in ["move_left", "move_right", "move_forward", "move_back"]:
				Input.action_release(a)
	queue_redraw()


func _apply_stick() -> void:
	var v := (_stick_pos - _stick_center) / STICK_R
	if v.length() > 1.0:
		v = v.normalized()
	_set_axis("move_right", "move_left", v.x)
	_set_axis("move_back", "move_forward", v.y)


func _set_axis(pos_a: String, neg_a: String, v: float) -> void:
	if v > 0.15:
		Input.action_press(pos_a, v)
		Input.action_release(neg_a)
	elif v < -0.15:
		Input.action_press(neg_a, -v)
		Input.action_release(pos_a)
	else:
		Input.action_release(pos_a)
		Input.action_release(neg_a)


func _process(_d: float) -> void:
	visible = Game.level != null and not Game.dialog_active
	if not visible and not _touches.is_empty():
		for idx in _touches.keys():
			_on_release(idx)


func _draw() -> void:
	var font := get_theme_default_font()
	if _stick_on:
		draw_circle(_stick_center, STICK_R, Color(1, 1, 1, 0.08))
		draw_arc(_stick_center, STICK_R, 0, TAU, 40, Color(1, 0.8, 0.5, 0.4), 2.0)
		var k := _stick_center + (_stick_pos - _stick_center).limit_length(STICK_R)
		draw_circle(k, 32.0, Color(1, 0.75, 0.4, 0.35))
	else:
		var s := size if size.x > 10.0 else get_viewport_rect().size
		var c := Vector2(150, s.y - 150)
		draw_arc(c, STICK_R, 0, TAU, 40, Color(1, 0.8, 0.5, 0.18), 2.0)
		draw_circle(c, 28.0, Color(1, 0.75, 0.4, 0.12))
	for bt in _visible_buttons():
		var on: bool = _pressed.has(bt["a"])
		var p: Vector2 = bt["p"]
		var r: float = bt["r"]
		draw_circle(p, r, Color(0.45, 0.1, 0.04, 0.55 if on else 0.32))
		draw_arc(p, r, 0, TAU, 32, Color(1.0, 0.7, 0.3, 0.8 if on else 0.5), 2.5)
		var txt: String = bt["t"]
		var fs := 16 if r > 35.0 else 13
		var w := font.get_string_size(txt, HORIZONTAL_ALIGNMENT_CENTER, -1, fs).x
		draw_string(font, p + Vector2(-w * 0.5, fs * 0.35), txt, HORIZONTAL_ALIGNMENT_LEFT, -1, fs, Color(1, 0.92, 0.8, 0.9))
