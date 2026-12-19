# Pyrravel – L'Ultimo Giuramento · interfaccia di gioco: barre, dialoghi, scelte, pausa, fucina, morte. © Roberto Di Flumeri
class_name Hud
extends CanvasLayer

const GOLD := Color(0.95, 0.75, 0.35)
const EMBER := Color(1.0, 0.45, 0.12)

var root: Control
var hp_bar: ProgressBar
var st_bar: ProgressBar
var fv_bar: ProgressBar
var potion_lbl: Label
var power_lbl: Label
var res_lbl: Label
var boss_box: Control
var boss_name: Label
var boss_bar: ProgressBar
var hint_lbl: Label
var flash_lbl: Label
var prompt_lbl: Label
var toast_box: VBoxContainer
var title_lbl: Label
var title_sub: Label
var vignette: ColorRect
var fade: ColorRect
var dialog_panel: PanelContainer
var dialog_who: Label
var dialog_text: Label
var choice_panel: PanelContainer
var choice_box: VBoxContainer
var pause_panel: PanelContainer
var forge_panel: PanelContainer
var forge_box: VBoxContainer
var death_panel: Control
var touch: Control

var _hint_t := 0.0
var _flash_t := 0.0
var _vig_t := 0.0
var _dialog: Array = []
var _dialog_i := 0
var _dialog_cb: Callable
var _dialog_cool := 0.0
var _boss_src: Object = null
var _menu_open := false


func _ready() -> void:
	layer = 10
	process_mode = Node.PROCESS_MODE_ALWAYS
	Game.hud = self
	root = Control.new()
	root.set_anchors_preset(Control.PRESET_FULL_RECT)
	root.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(root)
	vignette = ColorRect.new()
	vignette.set_anchors_preset(Control.PRESET_FULL_RECT)
	vignette.color = Color(0.7, 0.0, 0.0, 0.0)
	vignette.mouse_filter = Control.MOUSE_FILTER_IGNORE
	root.add_child(vignette)
	_build_bars()
	_build_center()
	_build_dialog()
	_build_choice()
	_build_pause()
	_build_forge()
	_build_death()
	if Game.touch_mode:
		touch = TouchControls.new()
		root.add_child(touch)
	fade = ColorRect.new()
	fade.set_anchors_preset(Control.PRESET_FULL_RECT)
	fade.color = Color(0, 0, 0, 1)
	fade.mouse_filter = Control.MOUSE_FILTER_IGNORE
	root.add_child(fade)
	var tw := create_tween()
	tw.tween_property(fade, "color:a", 0.0, 1.2)


# ------------------------------------------------------------------ costruzione
func _label(text: String, size: int, color := Color.WHITE, parent: Node = null) -> Label:
	var l := Label.new()
	l.text = text
	l.add_theme_font_size_override("font_size", size)
	l.add_theme_color_override("font_color", color)
	l.add_theme_color_override("font_outline_color", Color(0, 0, 0, 0.9))
	l.add_theme_constant_override("outline_size", maxi(2, size / 6))
	l.mouse_filter = Control.MOUSE_FILTER_IGNORE
	if parent:
		parent.add_child(l)
	return l


func _bar(color: Color, w: float, h: float) -> ProgressBar:
	var b := ProgressBar.new()
	b.custom_minimum_size = Vector2(w, h)
	b.show_percentage = false
	b.max_value = 100.0
	var bg := StyleBoxFlat.new()
	bg.bg_color = Color(0.05, 0.03, 0.03, 0.75)
	bg.border_color = Color(0.5, 0.38, 0.2, 0.9)
	bg.set_border_width_all(2)
	bg.set_corner_radius_all(3)
	var fg := StyleBoxFlat.new()
	fg.bg_color = color
	fg.set_corner_radius_all(2)
	b.add_theme_stylebox_override("background", bg)
	b.add_theme_stylebox_override("fill", fg)
	b.mouse_filter = Control.MOUSE_FILTER_IGNORE
	return b


func _panel_style(alpha := 0.88) -> StyleBoxFlat:
	var s := StyleBoxFlat.new()
	s.bg_color = Color(0.06, 0.035, 0.03, alpha)
	s.border_color = Color(0.75, 0.5, 0.2, 0.95)
	s.set_border_width_all(2)
	s.set_corner_radius_all(8)
	s.content_margin_left = 22
	s.content_margin_right = 22
	s.content_margin_top = 16
	s.content_margin_bottom = 16
	return s


static func button(text: String, cb: Callable, size := 24) -> Button:
	var b := Button.new()
	b.text = text
	b.add_theme_font_size_override("font_size", size)
	var n := StyleBoxFlat.new()
	n.bg_color = Color(0.22, 0.08, 0.05, 0.95)
	n.border_color = Color(0.85, 0.55, 0.2)
	n.set_border_width_all(2)
	n.set_corner_radius_all(6)
	n.content_margin_left = 18
	n.content_margin_right = 18
	n.content_margin_top = 8
	n.content_margin_bottom = 8
	var h := n.duplicate() as StyleBoxFlat
	h.bg_color = Color(0.5, 0.16, 0.06, 1.0)
	b.add_theme_stylebox_override("normal", n)
	b.add_theme_stylebox_override("hover", h)
	b.add_theme_stylebox_override("pressed", h)
	b.add_theme_stylebox_override("focus", h)
	b.add_theme_color_override("font_color", Color(1.0, 0.9, 0.75))
	var on_press := func():
		Sfx.play("ui")
		cb.call()
	b.pressed.connect(on_press)
	return b


func _build_bars() -> void:
	var box := VBoxContainer.new()
	box.position = Vector2(24, 20)
	box.add_theme_constant_override("separation", 5)
	box.mouse_filter = Control.MOUSE_FILTER_IGNORE
	root.add_child(box)
	hp_bar = _bar(Color(0.78, 0.1, 0.08), 330, 18)
	st_bar = _bar(Color(0.75, 0.7, 0.25), 260, 11)
	fv_bar = _bar(EMBER, 200, 9)
	box.add_child(hp_bar)
	box.add_child(st_bar)
	box.add_child(fv_bar)
	var row := HBoxContainer.new()
	row.add_theme_constant_override("separation", 18)
	row.mouse_filter = Control.MOUSE_FILTER_IGNORE
	box.add_child(row)
	potion_lbl = _label("", 18, Color(0.55, 1.0, 0.6), row)
	power_lbl = _label("", 18, GOLD, row)
	res_lbl = _label("", 18, Color(1.0, 0.85, 0.65))
	res_lbl.set_anchors_preset(Control.PRESET_TOP_RIGHT)
	res_lbl.position = Vector2(-330, 20)
	res_lbl.size = Vector2(310, 60)
	res_lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_RIGHT
	root.add_child(res_lbl)
	boss_box = VBoxContainer.new()
	boss_box.set_anchors_preset(Control.PRESET_CENTER_BOTTOM)
	boss_box.position = Vector2(-360, -110)
	boss_box.size = Vector2(720, 60)
	boss_box.mouse_filter = Control.MOUSE_FILTER_IGNORE
	root.add_child(boss_box)
	boss_name = _label("", 22, GOLD, boss_box)
	boss_name.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	boss_bar = _bar(Color(0.85, 0.2, 0.05), 720, 16)
	boss_box.add_child(boss_bar)
	boss_box.visible = false


func _build_center() -> void:
	hint_lbl = _label("", 22, Color(1.0, 0.92, 0.8))
	hint_lbl.set_anchors_preset(Control.PRESET_CENTER_TOP)
	hint_lbl.position = Vector2(-450, 110)
	hint_lbl.size = Vector2(900, 80)
	hint_lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	hint_lbl.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	root.add_child(hint_lbl)
	flash_lbl = _label("", 40, GOLD)
	flash_lbl.set_anchors_preset(Control.PRESET_CENTER)
	flash_lbl.position = Vector2(-400, -120)
	flash_lbl.size = Vector2(800, 60)
	flash_lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	root.add_child(flash_lbl)
	prompt_lbl = _label("", 22, Color(1, 1, 1))
	prompt_lbl.set_anchors_preset(Control.PRESET_CENTER_BOTTOM)
	prompt_lbl.position = Vector2(-300, -170)
	prompt_lbl.size = Vector2(600, 40)
	prompt_lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	root.add_child(prompt_lbl)
	toast_box = VBoxContainer.new()
	toast_box.set_anchors_preset(Control.PRESET_TOP_RIGHT)
	toast_box.position = Vector2(-420, 90)
	toast_box.size = Vector2(400, 200)
	toast_box.alignment = BoxContainer.ALIGNMENT_BEGIN
	toast_box.mouse_filter = Control.MOUSE_FILTER_IGNORE
	root.add_child(toast_box)
	title_lbl = _label("", 56, GOLD)
	title_lbl.set_anchors_preset(Control.PRESET_CENTER)
	title_lbl.position = Vector2(-600, -150)
	title_lbl.size = Vector2(1200, 80)
	title_lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	root.add_child(title_lbl)
	title_sub = _label("", 26, Color(1.0, 0.85, 0.7))
	title_sub.set_anchors_preset(Control.PRESET_CENTER)
	title_sub.position = Vector2(-600, -70)
	title_sub.size = Vector2(1200, 40)
	title_sub.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	root.add_child(title_sub)


func _build_dialog() -> void:
	dialog_panel = PanelContainer.new()
	dialog_panel.add_theme_stylebox_override("panel", _panel_style())
	dialog_panel.set_anchors_preset(Control.PRESET_CENTER_BOTTOM)
	dialog_panel.position = Vector2(-430, -230)
	dialog_panel.custom_minimum_size = Vector2(860, 170)
	dialog_panel.size = Vector2(860, 170)
	root.add_child(dialog_panel)
	var v := VBoxContainer.new()
	v.add_theme_constant_override("separation", 8)
	dialog_panel.add_child(v)
	dialog_who = _label("", 22, GOLD, v)
	dialog_text = _label("", 21, Color(1.0, 0.95, 0.88), v)
	dialog_text.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	dialog_text.custom_minimum_size = Vector2(810, 80)
	var hint := _label("Continua »  (E / Spazio / tocca)", 15, Color(0.8, 0.7, 0.55), v)
	hint.horizontal_alignment = HORIZONTAL_ALIGNMENT_RIGHT
	var on_gui := func(e: InputEvent):
		if (e is InputEventMouseButton and e.pressed) or (e is InputEventScreenTouch and e.pressed):
			_advance()
	dialog_panel.gui_input.connect(on_gui)
	dialog_panel.visible = false


func _build_choice() -> void:
	choice_panel = PanelContainer.new()
	choice_panel.add_theme_stylebox_override("panel", _panel_style(0.94))
	choice_panel.set_anchors_preset(Control.PRESET_CENTER)
	choice_panel.position = Vector2(-380, -170)
	choice_panel.custom_minimum_size = Vector2(760, 300)
	root.add_child(choice_panel)
	choice_box = VBoxContainer.new()
	choice_box.add_theme_constant_override("separation", 14)
	choice_panel.add_child(choice_box)
	choice_panel.visible = false


func _build_pause() -> void:
	pause_panel = PanelContainer.new()
	pause_panel.add_theme_stylebox_override("panel", _panel_style(0.95))
	pause_panel.set_anchors_preset(Control.PRESET_CENTER)
	pause_panel.position = Vector2(-330, -280)
	pause_panel.custom_minimum_size = Vector2(660, 560)
	root.add_child(pause_panel)
	pause_panel.visible = false


func _build_forge() -> void:
	forge_panel = PanelContainer.new()
	forge_panel.add_theme_stylebox_override("panel", _panel_style(0.95))
	forge_panel.set_anchors_preset(Control.PRESET_CENTER)
	forge_panel.position = Vector2(-380, -260)
	forge_panel.custom_minimum_size = Vector2(760, 520)
	root.add_child(forge_panel)
	forge_box = VBoxContainer.new()
	forge_box.add_theme_constant_override("separation", 12)
	forge_panel.add_child(forge_box)
	forge_panel.visible = false


func _build_death() -> void:
	death_panel = Control.new()
	death_panel.set_anchors_preset(Control.PRESET_FULL_RECT)
	death_panel.mouse_filter = Control.MOUSE_FILTER_IGNORE
	root.add_child(death_panel)
	var bg := ColorRect.new()
	bg.set_anchors_preset(Control.PRESET_FULL_RECT)
	bg.color = Color(0.1, 0.0, 0.0, 0.55)
	bg.mouse_filter = Control.MOUSE_FILTER_IGNORE
	death_panel.add_child(bg)
	var l := _label("IL GIURAMENTO VACILLA", 54, Color(0.9, 0.2, 0.12), death_panel)
	l.set_anchors_preset(Control.PRESET_CENTER)
	l.position = Vector2(-600, -60)
	l.size = Vector2(1200, 80)
	l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	var s := _label("Torni all'ultimo altare…", 24, Color(1.0, 0.85, 0.75), death_panel)
	s.set_anchors_preset(Control.PRESET_CENTER)
	s.position = Vector2(-600, 20)
	s.size = Vector2(1200, 40)
	s.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	death_panel.visible = false


# ------------------------------------------------------------------ messaggi
func hint(text: String, secs := 3.0) -> void:
	hint_lbl.text = text
	_hint_t = secs


func flash_text(text: String) -> void:
	flash_lbl.text = text
	_flash_t = 1.0


func toast(text: String) -> void:
	var l := _label(text, 18, Color(1.0, 0.9, 0.7), toast_box)
	l.horizontal_alignment = HORIZONTAL_ALIGNMENT_RIGHT
	var tw := create_tween()
	tw.tween_interval(2.4)
	tw.tween_property(l, "modulate:a", 0.0, 0.6)
	tw.tween_callback(l.queue_free)


func damage_flash() -> void:
	_vig_t = 0.35


func level_title(name: String, sub: String) -> void:
	title_lbl.text = name
	title_sub.text = sub
	title_lbl.modulate.a = 0.0
	title_sub.modulate.a = 0.0
	var tw := create_tween()
	tw.tween_property(title_lbl, "modulate:a", 1.0, 0.8)
	tw.parallel().tween_property(title_sub, "modulate:a", 1.0, 0.8)
	tw.tween_interval(2.6)
	tw.tween_property(title_lbl, "modulate:a", 0.0, 1.0)
	tw.parallel().tween_property(title_sub, "modulate:a", 0.0, 1.0)


func fade_out(secs := 0.8) -> Signal:
	var tw := create_tween()
	tw.tween_property(fade, "color:a", 1.0, secs)
	return tw.finished


func fade_in(secs := 0.8) -> void:
	var tw := create_tween()
	tw.tween_property(fade, "color:a", 0.0, secs)


func show_boss(src: Object, name: String) -> void:
	_boss_src = src
	boss_name.text = name
	boss_box.visible = true


func hide_boss() -> void:
	_boss_src = null
	boss_box.visible = false


func show_death(on: bool) -> void:
	death_panel.visible = on


# ------------------------------------------------------------------ dialoghi
## lines: [{who, text}]. cb viene chiamata alla fine.
func show_dialog(lines: Array, cb := Callable()) -> void:
	if lines.is_empty():
		if cb.is_valid():
			cb.call()
		return
	_dialog = lines
	_dialog_i = 0
	_dialog_cb = cb
	Game.dialog_active = true
	dialog_panel.visible = true
	_dialog_cool = 0.35
	_show_line()


func _show_line() -> void:
	var l: Dictionary = _dialog[_dialog_i]
	dialog_who.text = String(l.get("who", ""))
	dialog_text.text = String(l.get("text", ""))
	dialog_text.visible_ratio = 0.0
	var tw := create_tween()
	tw.tween_property(dialog_text, "visible_ratio", 1.0, clampf(dialog_text.text.length() / 70.0, 0.3, 2.0))


func _advance() -> void:
	if not dialog_panel.visible or _dialog_cool > 0.0:
		return
	_dialog_cool = 0.2
	if dialog_text.visible_ratio < 1.0:
		dialog_text.visible_ratio = 1.0
		return
	Sfx.play("ui", -8.0)
	_dialog_i += 1
	if _dialog_i >= _dialog.size():
		dialog_panel.visible = false
		Game.dialog_active = false
		var cb := _dialog_cb
		_dialog_cb = Callable()
		if cb.is_valid():
			cb.call()
	else:
		_show_line()


## Scelta con più opzioni: options = [{text, cb}].
func show_choice(question: String, options: Array) -> void:
	for c in choice_box.get_children():
		c.queue_free()
	var q := _label(question, 26, GOLD, choice_box)
	q.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	q.custom_minimum_size = Vector2(700, 0)
	q.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	for o in options:
		var cb: Callable = o["cb"]
		var pick := func():
			choice_panel.visible = false
			Game.dialog_active = false
			_menu_open = false
			cb.call()
		var b := button(String(o["text"]), pick, 22)
		b.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
		choice_box.add_child(b)
	Game.dialog_active = true
	_menu_open = true
	choice_panel.visible = true


# ------------------------------------------------------------------ pausa
func toggle_pause() -> void:
	if forge_panel.visible or choice_panel.visible:
		return
	var on := not pause_panel.visible
	pause_panel.visible = on
	_menu_open = on
	Game.paused = on
	get_tree().paused = on
	if on:
		_fill_pause()


func _fill_pause() -> void:
	for c in pause_panel.get_children():
		c.queue_free()
	var v := VBoxContainer.new()
	v.add_theme_constant_override("separation", 12)
	pause_panel.add_child(v)
	var t := _label("PAUSA", 36, GOLD, v)
	t.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	var lv = Game.level
	if lv:
		var info := _label("%s · Frammenti %d/6" % [Game.LEVELS[lv.index - 1]["name"], Game.fragment_count()], 18, Color(1, 0.85, 0.7), v)
		info.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	v.add_child(button("Riprendi", toggle_pause))
	var music_cb := func():
		Sfx.set_music_on(not Sfx.music_on)
		_fill_pause()
	var restart_cb := func():
		toggle_pause()
		if Game.level:
			Game.level.respawn_player()
	var menu_cb := func():
		toggle_pause()
		Game.save_game()
		if Game.main:
			Game.main.show_title()
	v.add_child(button("Musica: " + ("sì" if Sfx.music_on else "no"), music_cb))
	v.add_child(button("Ricomincia dall'ultimo altare", restart_cb))
	v.add_child(button("Torna al menu principale", menu_cb))
	var keys := _label(controls_text(), 15, Color(0.85, 0.78, 0.68), v)
	keys.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	keys.custom_minimum_size = Vector2(600, 0)
	_label(Game.COPY, 14, Color(0.7, 0.6, 0.5), v).horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER


func controls_text() -> String:
	if Game.touch_mode:
		return "Levetta a sinistra per muoverti, trascina a destra per girare la visuale. Pulsanti: Attacco, Pesante, Para (tieni premuto, al momento giusto è parata perfetta), Schiva, Salta, Usa, Pozione, Fiamma, Mira."
	return "WASD muovi · Mouse visuale · Clic sinistro attacco · F attacco pesante · Clic destro (o C) para: premuto al momento del colpo = parata perfetta · Shift schiva · Spazio salta/arrampicati · E usa · R pozione · Q Fiamma del Giuramento · Z cambia Fiamma · T torcia · Tab mira · Esc pausa. Funziona anche con il gamepad."


# ------------------------------------------------------------------ fucina di Sera
func _cost(kind: String) -> Vector2i:
	var lvl := int(Game.data[kind])
	return Vector2i(12 + lvl * 14, lvl)


func show_forge() -> void:
	_menu_open = true
	Game.dialog_active = true
	forge_panel.visible = true
	_fill_forge()


func _fill_forge() -> void:
	for c in forge_box.get_children():
		c.queue_free()
	var t := _label("LA FUCINA DI SERA", 32, GOLD, forge_box)
	t.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	var have := _label("Hai: %d Ferro di brace · %d Scaglie di drago" % [int(Game.data["ferro"]), int(Game.data["scaglie"])], 19, Color(1, 0.85, 0.7), forge_box)
	have.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	var rows := [
		{"k": "sword", "name": "Spada", "max": 5, "desc": "+22% di danno a ogni livello"},
		{"k": "shield", "name": "Scudo", "max": 4, "desc": "Parare consuma meno stamina"},
		{"k": "armor", "name": "Armatura", "max": 4, "desc": "+25 salute e meno danni subiti"},
	]
	for r in rows:
		var k: String = r["k"]
		var lvl := int(Game.data[k])
		var c := _cost(k)
		var h := HBoxContainer.new()
		h.add_theme_constant_override("separation", 14)
		forge_box.add_child(h)
		var info := _label("%s  liv. %d/%d\n%s" % [r["name"], lvl, int(r["max"]), r["desc"]], 18, Color(1, 0.95, 0.88), h)
		info.custom_minimum_size = Vector2(380, 0)
		if lvl >= int(r["max"]):
			_label("Al massimo", 18, GOLD, h)
		else:
			var txt := "Potenzia: %d ferro" % c.x + (" + %d scaglie" % c.y if c.y > 0 else "")
			var up := func(): _upgrade(k)
			var b := button(txt, up, 18)
			b.disabled = int(Game.data["ferro"]) < c.x or int(Game.data["scaglie"]) < c.y
			h.add_child(b)
	var pot := HBoxContainer.new()
	forge_box.add_child(pot)
	var pm := int(Game.data["potions_max"])
	var pinfo := _label("Fiaschette: %d\nUna fiaschetta in più per il viaggio" % pm, 18, Color(1, 0.95, 0.88), pot)
	pinfo.custom_minimum_size = Vector2(380, 0)
	if pm < 6:
		var pc := 25 + (pm - 3) * 20
		var buy := func():
			if int(Game.data["ferro"]) >= pc:
				Game.data["ferro"] = int(Game.data["ferro"]) - pc
				Game.data["potions_max"] = pm + 1
				if Game.player:
					Game.player.potions += 1
				Sfx.play("clang")
				Game.save_game()
				_fill_forge()
		var pb := button("Aggiungi: %d ferro" % pc, buy, 18)
		pb.disabled = int(Game.data["ferro"]) < pc
		pot.add_child(pb)
	forge_box.add_child(button("Chiudi", close_forge))


func _upgrade(k: String) -> void:
	var c := _cost(k)
	if int(Game.data["ferro"]) < c.x or int(Game.data["scaglie"]) < c.y:
		return
	Game.data["ferro"] = int(Game.data["ferro"]) - c.x
	Game.data["scaglie"] = int(Game.data["scaglie"]) - c.y
	Game.data[k] = int(Game.data[k]) + 1
	Sfx.play("clang")
	Sfx.play("parry", -6.0)
	if Game.player:
		Game.player.refresh_stats()
		if k == "armor":
			Game.player.hp = Game.player.max_hp
	Game.save_game()
	_fill_forge()


func close_forge() -> void:
	forge_panel.visible = false
	_menu_open = false
	Game.dialog_active = false


# ------------------------------------------------------------------ aggiornamento
func _process(delta: float) -> void:
	_dialog_cool -= delta
	if Input.is_action_just_pressed("pause") and Game.level and not dialog_panel.visible:
		if forge_panel.visible:
			close_forge()
		else:
			toggle_pause()
	if dialog_panel.visible and Input.is_action_just_pressed("advance"):
		_advance()
	_hint_t -= delta
	hint_lbl.modulate.a = clampf(_hint_t * 2.0, 0.0, 1.0)
	_flash_t -= delta
	flash_lbl.modulate.a = clampf(_flash_t * 2.0, 0.0, 1.0)
	flash_lbl.scale = Vector2.ONE
	_vig_t -= delta
	var p := Game.player as Player
	var low := 0.0
	if p:
		hp_bar.max_value = p.max_hp
		hp_bar.value = p.hp
		hp_bar.custom_minimum_size.x = 330.0 * p.max_hp / 100.0 * 0.8 + 66.0
		st_bar.value = p.stamina
		fv_bar.value = p.fervor
		potion_lbl.text = "Fiaschette %d/%d" % [p.potions, int(Game.data["potions_max"])]
		var pw := Game.selected_power()
		power_lbl.text = ("Fiamma: %s (%d)" % [pw["name"], int(pw["cost"])]) if not pw.is_empty() else ""
		power_lbl.add_theme_color_override("font_color", GOLD if not pw.is_empty() and p.fervor >= float(pw["cost"]) else Color(0.6, 0.5, 0.4))
		var pr := "" if Game.dialog_active or not p.is_alive() else p.nearest_prompt()
		prompt_lbl.text = ("[E] " if not Game.touch_mode else "[Usa] ") + pr if pr != "" else ""
		if p.hp < p.max_hp * 0.25 and p.is_alive():
			low = 0.12 + 0.08 * sin(Time.get_ticks_msec() * 0.008)
	res_lbl.text = "Ferro di brace %d\nScaglie di drago %d · Frammenti %d/6" % [int(Game.data["ferro"]), int(Game.data["scaglie"]), Game.fragment_count()]
	vignette.color.a = maxf(clampf(_vig_t, 0.0, 0.35), low)
	if _boss_src != null and is_instance_valid(_boss_src):
		if _boss_src is Enemy:
			var e := _boss_src as Enemy
			boss_bar.max_value = e.max_hp
			boss_bar.value = e.hp
		elif _boss_src is Dragon:
			var d := _boss_src as Dragon
			boss_bar.max_value = 1.0
			boss_bar.value = d.phase_frac()
			boss_name.text = Dragon.NAME + ["", " · I: a terra", " · II: in volo — usa le baliste", " · III: l'ira", ""][clampi(d.phase, 0, 4)]
	elif _boss_src != null:
		hide_boss()
	_update_mouse()


func _update_mouse() -> void:
	if Game.touch_mode:
		return
	var want := Game.level != null and not Game.dialog_active and not Game.paused and not _menu_open
	if not want and Input.mouse_mode == Input.MOUSE_MODE_CAPTURED:
		Input.mouse_mode = Input.MOUSE_MODE_VISIBLE
	elif want and Input.mouse_mode != Input.MOUSE_MODE_CAPTURED and not OS.has_feature("web"):
		Input.mouse_mode = Input.MOUSE_MODE_CAPTURED


func _input(event: InputEvent) -> void:
	# Dialoghi: sul telefono basta toccare un punto qualsiasi dello schermo.
	if Game.touch_mode and dialog_panel.visible and event is InputEventScreenTouch and event.pressed:
		_advance()
		return
	# Nel browser il puntatore si blocca solo dopo un clic.
	if Game.touch_mode or not OS.has_feature("web"):
		return
	if event is InputEventMouseButton and event.pressed and Game.level and not Game.dialog_active and not Game.paused and not _menu_open:
		if Input.mouse_mode != Input.MOUSE_MODE_CAPTURED:
			Input.mouse_mode = Input.MOUSE_MODE_CAPTURED
