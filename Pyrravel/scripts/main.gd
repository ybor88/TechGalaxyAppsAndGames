# Pyrravel – L'Ultimo Giuramento · menu principale, capitoli, caricamento livelli, finali. © Roberto Di Flumeri
extends Node

const LEVEL_SCRIPTS := [
	"res://scripts/levels/level1.gd",
	"res://scripts/levels/level2.gd",
	"res://scripts/levels/level3.gd",
	"res://scripts/levels/level4.gd",
	"res://scripts/levels/level5.gd",
	"res://scripts/levels/level6.gd",
]

var level: Node = null
var hud: Hud = null
var menu: CanvasLayer = null
var _args := {}


func _ready() -> void:
	Game.main = self
	process_mode = Node.PROCESS_MODE_ALWAYS
	for a in OS.get_cmdline_user_args():
		var kv := a.trim_prefix("--").split("=", true, 1)
		_args[kv[0]] = kv[1] if kv.size() > 1 else "1"
	if _args.has("smoke"):
		_smoke()
	elif _args.has("level"):
		_test_level()
	else:
		show_title()


# ------------------------------------------------------------------ menu principale
func _clear() -> void:
	get_tree().paused = false
	Game.paused = false
	Game.dialog_active = false
	Engine.time_scale = 1.0
	if level:
		level.queue_free()
		level = null
	if hud:
		hud.queue_free()
		hud = null
	if menu:
		menu.queue_free()
		menu = null
	Game.level = null
	Game.player = null
	Game.hud = null


func show_title() -> void:
	_clear()
	Input.mouse_mode = Input.MOUSE_MODE_VISIBLE
	Sfx.music("title")
	menu = CanvasLayer.new()
	add_child(menu)
	var bg := ColorRect.new()
	bg.set_anchors_preset(Control.PRESET_FULL_RECT)
	bg.color = Color(0.03, 0.015, 0.015)
	menu.add_child(bg)
	var glow := ColorRect.new()
	glow.set_anchors_preset(Control.PRESET_FULL_RECT)
	var gm := ShaderMaterial.new()
	var sh := Shader.new()
	sh.code = "shader_type canvas_item;\nvoid fragment(){ vec2 uv = UV - vec2(0.3, 0.55); float d = length(uv * vec2(1.6, 1.0)); float f = 0.5 + 0.5 * sin(TIME * 0.7); COLOR = vec4(0.55, 0.12, 0.03, (0.55 - d) * (0.8 + 0.2 * f)); }"
	gm.shader = sh
	glow.material = gm
	menu.add_child(glow)
	var embers := CPUParticles2D.new()
	embers.amount = 90
	embers.lifetime = 6.0
	embers.position = Vector2(640, 760)
	embers.emission_shape = CPUParticles2D.EMISSION_SHAPE_RECTANGLE
	embers.emission_rect_extents = Vector2(900, 10)
	embers.direction = Vector2(0, -1)
	embers.spread = 25.0
	embers.initial_velocity_min = 30.0
	embers.initial_velocity_max = 90.0
	embers.gravity = Vector2(8, -6)
	embers.scale_amount_min = 1.5
	embers.scale_amount_max = 4.0
	embers.color = Color(1.0, 0.5, 0.15, 0.9)
	menu.add_child(embers)
	var logo := TextureRect.new()
	logo.texture = load("res://assets/logo.png")
	logo.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	logo.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	logo.set_anchors_preset(Control.PRESET_LEFT_WIDE)
	logo.anchor_right = 0.55
	logo.offset_left = 30
	logo.offset_top = 20
	logo.offset_bottom = -40
	menu.add_child(logo)
	var panel := VBoxContainer.new()
	panel.set_anchors_preset(Control.PRESET_CENTER_RIGHT)
	panel.anchor_left = 0.58
	panel.anchor_right = 0.95
	panel.anchor_top = 0.2
	panel.anchor_bottom = 0.92
	panel.offset_left = 0
	panel.offset_right = 0
	panel.offset_top = 0
	panel.offset_bottom = 0
	panel.add_theme_constant_override("separation", 14)
	panel.alignment = BoxContainer.ALIGNMENT_CENTER
	menu.add_child(panel)
	var t := Label.new()
	t.text = "L'Ultimo Giuramento"
	t.add_theme_font_size_override("font_size", 34)
	t.add_theme_color_override("font_color", Color(0.95, 0.75, 0.35))
	t.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	panel.add_child(t)
	var sub := Label.new()
	sub.text = "Il regno di Valdren è sepolto dalla cenere.\nTu sei Aldric, l'ultimo cavaliere dell'Ordine del Giuramento."
	sub.add_theme_font_size_override("font_size", 17)
	sub.add_theme_color_override("font_color", Color(1.0, 0.85, 0.72))
	sub.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	sub.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	panel.add_child(sub)
	var unlocked := int(Game.data.get("unlocked", 1))
	var saved := FileAccess.file_exists(Game.SAVE_PATH)
	if saved:
		var cont := func(): start_level(mini(unlocked, 6))
		panel.add_child(Hud.button("Continua · Capitolo %d" % mini(unlocked, 6), cont, 26))
	var newg := func():
		if saved:
			_confirm_new()
		else:
			Game.new_game()
			_story_then_start()
	panel.add_child(Hud.button("Nuova partita", newg, 26))
	if saved and unlocked > 1:
		var chap := func(): _chapters()
		panel.add_child(Hud.button("Capitoli", chap, 22))
	var ctl := func(): _controls()
	panel.add_child(Hud.button("Comandi", ctl, 22))
	if not OS.has_feature("web") and not OS.has_feature("mobile"):
		var quit := func(): get_tree().quit()
		panel.add_child(Hud.button("Esci", quit, 22))
	var endings: Array = Game.data.get("endings", [])
	if not endings.is_empty():
		var e := Label.new()
		e.text = "Finali scoperti: %d/3" % endings.size()
		e.add_theme_font_size_override("font_size", 16)
		e.add_theme_color_override("font_color", Color(0.9, 0.7, 0.4))
		e.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		panel.add_child(e)
	var copy := Label.new()
	copy.text = Game.COPY + " · Pyrravel v1.0"
	copy.add_theme_font_size_override("font_size", 14)
	copy.add_theme_color_override("font_color", Color(0.75, 0.6, 0.5))
	copy.set_anchors_preset(Control.PRESET_CENTER_BOTTOM)
	copy.position = Vector2(-200, -34)
	copy.size = Vector2(400, 24)
	copy.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	menu.add_child(copy)


func _overlay(title: String) -> VBoxContainer:
	var layer := CanvasLayer.new()
	layer.layer = 20
	menu.add_child(layer)
	var dim := ColorRect.new()
	dim.set_anchors_preset(Control.PRESET_FULL_RECT)
	dim.color = Color(0, 0, 0, 0.75)
	layer.add_child(dim)
	var pc := PanelContainer.new()
	var st := StyleBoxFlat.new()
	st.bg_color = Color(0.07, 0.035, 0.03, 0.97)
	st.border_color = Color(0.8, 0.55, 0.2)
	st.set_border_width_all(2)
	st.set_corner_radius_all(8)
	st.content_margin_left = 26
	st.content_margin_right = 26
	st.content_margin_top = 20
	st.content_margin_bottom = 20
	pc.add_theme_stylebox_override("panel", st)
	pc.set_anchors_preset(Control.PRESET_CENTER)
	pc.position = Vector2(-380, -300)
	pc.custom_minimum_size = Vector2(760, 0)
	layer.add_child(pc)
	var v := VBoxContainer.new()
	v.add_theme_constant_override("separation", 12)
	pc.add_child(v)
	var t := Label.new()
	t.text = title
	t.add_theme_font_size_override("font_size", 30)
	t.add_theme_color_override("font_color", Color(0.95, 0.75, 0.35))
	t.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	v.add_child(t)
	v.set_meta("layer", layer)
	return v


func _close_overlay(v: VBoxContainer) -> void:
	(v.get_meta("layer") as Node).queue_free()


func _confirm_new() -> void:
	var v := _overlay("Nuova partita?")
	var l := Label.new()
	l.text = "Il cammino salvato verrà cancellato (i finali scoperti restano)."
	l.add_theme_font_size_override("font_size", 18)
	l.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	v.add_child(l)
	var yes := func():
		Game.new_game()
		_story_then_start()
	var no := func(): _close_overlay(v)
	v.add_child(Hud.button("Sì, ricomincia", yes, 22))
	v.add_child(Hud.button("Annulla", no, 22))


func _chapters() -> void:
	var v := _overlay("Capitoli")
	var unlocked := int(Game.data.get("unlocked", 1))
	for i in 6:
		var n := i + 1
		var go := func(): start_level(n)
		var b := Hud.button("%d · %s" % [n, Game.LEVELS[i]["name"]] if n <= unlocked else "%d · ???" % n, go, 20)
		b.disabled = n > unlocked
		v.add_child(b)
	var back := func(): _close_overlay(v)
	v.add_child(Hud.button("Indietro", back, 20))


func _controls() -> void:
	var v := _overlay("Comandi")
	var l := Label.new()
	l.text = "TASTIERA E MOUSE\nWASD muovi · Mouse visuale · Clic sinistro attacco (ripeti per la combo) · F attacco pesante · Clic destro o C para (premi proprio mentre arriva il colpo per la parata perfetta) · Shift schiva · Spazio salta e si arrampica · E usa/parla · R pozione · Q Fiamma del Giuramento · Z cambia Fiamma · T torcia · Tab mira · Esc pausa\n\nGAMEPAD\nLevette muovi e visuale · X attacco · Y pesante · LB para · B schiva · A salta · RB Fiamma · Croce: su pozione, giù usa, sinistra torcia, destra cambia Fiamma · Start pausa\n\nTOUCH\nLevetta a sinistra, trascina a destra per la visuale, pulsanti a destra."
	l.add_theme_font_size_override("font_size", 17)
	l.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	l.custom_minimum_size = Vector2(700, 0)
	v.add_child(l)
	var back := func(): _close_overlay(v)
	v.add_child(Hud.button("Indietro", back, 20))


func _story_then_start() -> void:
	_clear()
	hud = Hud.new()
	add_child(hud)
	var lines := [
		{"who": "Valdren", "text": "Da quando Vharzul, il Drago della Fiamma Nera, si è svegliato sul monte Pyrravel, il regno di Valdren è soffocato dalla cenere."},
		{"who": "Valdren", "text": "Cento cavalieri dell'Ordine del Giuramento giurarono di fermarlo. Nessuno è tornato."},
		{"who": "Aldric", "text": "Sono l'ultimo. Porto lo scudo spezzato del mio maestro e il suo giuramento. Salirò sul Pyrravel."},
	]
	hud.show_dialog(lines, func(): start_level(1))


# ------------------------------------------------------------------ livelli
func start_level(n: int) -> void:
	_clear()
	hud = Hud.new()
	add_child(hud)
	var scr: GDScript = load(LEVEL_SCRIPTS[clampi(n, 1, 6) - 1])
	level = scr.new()
	level.index = n
	add_child(level)


func next_level(done: int) -> void:
	var tw_sig: Signal = hud.fade_out(1.0)
	await tw_sig
	if done >= 6:
		return
	start_level(done + 1)


## Titoli di coda dopo il finale scelto.
func show_ending(title: String, lines: Array, id: String) -> void:
	var endings: Array = Game.data.get("endings", [])
	if not endings.has(id):
		endings.append(id)
	Game.data["endings"] = endings
	Game.save_game()
	hud.show_dialog(lines, func(): _credits(title))


func _credits(title: String) -> void:
	await hud.fade_out(1.5)
	_clear()
	Sfx.music("title")
	menu = CanvasLayer.new()
	add_child(menu)
	var bg := ColorRect.new()
	bg.set_anchors_preset(Control.PRESET_FULL_RECT)
	bg.color = Color(0.02, 0.01, 0.01)
	menu.add_child(bg)
	var v := VBoxContainer.new()
	v.set_anchors_preset(Control.PRESET_FULL_RECT)
	v.alignment = BoxContainer.ALIGNMENT_CENTER
	v.add_theme_constant_override("separation", 18)
	menu.add_child(v)
	var texts := [
		[title, 44, Color(0.95, 0.75, 0.35)],
		["PYRRAVEL – L'Ultimo Giuramento", 28, Color(1, 0.9, 0.8)],
		["Un gioco di Roberto Di Flumeri", 22, Color(1, 0.85, 0.7)],
		["Frammenti trovati: %d/6 · Cadute: %d" % [Game.fragment_count(), int(Game.data["deaths"])], 18, Color(0.85, 0.75, 0.65)],
		["Finali scoperti: %d/3" % (Game.data["endings"] as Array).size(), 18, Color(0.85, 0.75, 0.65)],
		[Game.COPY, 16, Color(0.7, 0.6, 0.5)],
	]
	for tx in texts:
		var l := Label.new()
		l.text = tx[0]
		l.add_theme_font_size_override("font_size", tx[1])
		l.add_theme_color_override("font_color", tx[2])
		l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		v.add_child(l)
	var back := func(): show_title()
	var b := Hud.button("Torna al menu", back, 22)
	b.size_flags_horizontal = Control.SIZE_SHRINK_CENTER
	v.add_child(b)


# ------------------------------------------------------------------ prove automatiche (screenshot e controllo dei livelli)
func _test_level() -> void:
	var n := int(_args.get("level", "1"))
	if _args.has("power"):
		for p in ["dash", "spin", "aura"]:
			Game.grant_power(p)
	start_level(n)
	await get_tree().process_frame
	await get_tree().process_frame
	Game.dialog_active = false
	if hud and hud.dialog_panel.visible:
		hud.dialog_panel.visible = false
	if _args.has("pos") and Game.player:
		var c: PackedStringArray = String(_args["pos"]).split(",")
		Game.player.global_position = Vector3(float(c[0]), float(c[1]), float(c[2]))
		Game.player.rig.global_position = Game.player.global_position + Vector3(0, 1.6, 0)
	if _args.has("yaw") and Game.player:
		Game.player.yaw = deg_to_rad(float(_args["yaw"]))
		Game.player.model.rotation.y = Game.player.yaw
	if _args.has("pitch") and Game.player:
		Game.player.pitch = deg_to_rad(float(_args["pitch"]))
	if _args.has("boss") and level:
		level._start_boss()
	var frames := int(_args.get("frames", "90"))
	for i in frames:
		if _args.has("bot"):
			_bot_step(i)
			if i % 600 == 0:
				_bot_report(i)
		if Game.dialog_active and hud and _args.has("skipdialog"):
			hud._dialog_cool = 0.0
			hud.dialog_text.visible_ratio = 1.0
			hud._advance()
		if _args.has("god") and Game.player:
			Game.player.hp = Game.player.max_hp
		if _args.has("phase") and level and "dragon" in level and level.dragon and i == 5:
			level.debug_phase(int(_args["phase"]))
		await get_tree().process_frame
	if _args.has("cam") and Game.player:
		# camera libera per le schermate: dx,dy,dz dal punto medio tra eroe e boss, guardando quel punto
		var o: PackedStringArray = String(_args["cam"]).split(",")
		var mid: Vector3 = Game.player.global_position + Vector3(0, 1.2, 0)
		if level and level.boss and is_instance_valid(level.boss):
			mid = (mid + (level.boss as Node3D).global_position + Vector3(0, 1.5, 0)) * 0.5
		var cam := Camera3D.new()
		cam.fov = 62.0
		add_child(cam)
		cam.global_position = mid + Vector3(float(o[0]), float(o[1]), float(o[2]))
		cam.look_at(mid)
		cam.make_current()
		await get_tree().process_frame
		await get_tree().process_frame
	if _args.has("shot"):
		await RenderingServer.frame_post_draw
		var img := get_viewport().get_texture().get_image()
		img.save_png(String(_args["shot"]))
		print("SHOT ", _args["shot"])
	if not _args.has("stay"):
		get_tree().quit()


## Giocatore automatico per i test: va verso il nemico più vicino, attacca, schiva e salta i dialoghi.
func _bot_step(i: int) -> void:
	for a in ["attack", "dodge", "move_forward", "interact", "heavy", "block", "power", "jump"]:
		Input.action_release(a)
	if hud and hud.dialog_panel.visible:
		hud._dialog_cool = 0.0
		hud.dialog_text.visible_ratio = 1.0
		hud._advance()
		return
	if hud and hud.choice_panel.visible:
		var btns := hud.choice_box.get_children().filter(func(c): return c is Button)
		if not btns.is_empty():
			(btns[int(_args.get("choice", "1")) - 1] as Button).pressed.emit()
		return
	if hud and hud.forge_panel.visible:
		hud.close_forge()
	var p: Player = Game.player
	if p == null or not p.is_alive():
		return
	if _args.has("god"):
		p.hp = p.max_hp
	if p.potions > 0 and p.hp < p.max_hp * 0.35 and p.state == "normal":
		Input.action_press("potion")
	var target: Node3D = null
	var bd := 9999.0
	for n in get_tree().get_nodes_in_group("hittable"):
		if is_instance_valid(n) and n.is_alive():
			var d := p.global_position.distance_to(n.hit_center())
			if d < bd:
				bd = d
				target = n
	var goal: Vector3
	var portal0: Node3D = null
	for c in level.get_children():
		if c is Props.ExitPortal:
			portal0 = c
	if portal0 and level.boss_done:
		target = null
		goal = portal0.global_position
	elif target and bd < 40.0:
		goal = target.hit_center()
	else:
		var portal: Node3D = null
		for c in level.get_children():
			if c is Props.ExitPortal:
				portal = c
		goal = portal.global_position if portal else p.global_position + Vector3(0, 0, -10)
	var to := goal - p.global_position
	p.yaw = atan2(-to.x, -to.z)
	var reach: float = 2.2 + (target.hit_radius if target else 0.0)
	if target == null or bd > reach:
		Input.action_press("move_forward")
		if i % 90 == 0:
			Input.action_press("jump")
	else:
		if i % 9 == 0:
			Input.action_press("attack")
		if i % 70 == 0:
			Input.action_press("power")
	var danger := false
	for e in get_tree().get_nodes_in_group("enemies"):
		if e.state == "windup" and e.global_position.distance_to(p.global_position) < 6.0:
			danger = true
	if danger and i % 20 == 0 and p.stamina > 30.0:
		Input.action_press("dodge")


func _bot_report(i: int) -> void:
	var p: Player = Game.player
	if p == null:
		print("BOT f=%d no player (level=%s)" % [i, str(level.index if level else 0)])
		return
	var boss_hp := -1.0
	if level and level.boss:
		if level.boss is Enemy and is_instance_valid(level.boss):
			boss_hp = level.boss.hp
		elif level.boss is Dragon:
			boss_hp = level.boss.phase * 1000 + level.boss.phase_frac() * 100
	print("BOT f=%d lvl=%d pos=(%.0f,%.1f,%.0f) hp=%.0f ferro=%d boss_active=%s boss_hp=%.0f done=%s deaths=%d" % [i, level.index, p.global_position.x, p.global_position.y, p.global_position.z, p.hp, int(Game.data["ferro"]), str(level.boss_active), boss_hp, str(level.boss_done), int(Game.data["deaths"])])


func _smoke() -> void:
	for n in range(1, 7):
		print("SMOKE level ", n)
		start_level(n)
		for i in 40:
			await get_tree().process_frame
		Game.dialog_active = false
		if level and level.has_method("_start_boss"):
			level._start_boss()
			if hud and hud.dialog_panel.visible:
				hud.dialog_panel.visible = false
				Game.dialog_active = false
				var cb: Callable = hud._dialog_cb
				if cb.is_valid():
					cb.call()
		for i in 60:
			await get_tree().process_frame
	print("SMOKE done")
	get_tree().quit()
