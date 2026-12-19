# Pyrravel – L'Ultimo Giuramento · base dei livelli: ambiente, scenografia, nemici, trigger, boss, checkpoint. © Roberto Di Flumeri
class_name LevelBase
extends Node3D

var index := 1
var player: Player
var checkpoint := Vector3.ZERO
var start_yaw := 0.0
var env: Environment
var sun: DirectionalLight3D
var ash: CPUParticles3D
var enemies: Array = []
var triggers: Array = []
var boss: Node = null
var boss_gate: Props.Gate = null
var boss_spawn := Vector3.ZERO
var boss_trigger: Dictionary = {}
var boss_active := false
var boss_done := false
var exit_pos := Vector3.ZERO
var _dying := false
var rng := RandomNumberGenerator.new()


# ------------------------------------------------------------------ da ridefinire nei livelli
func build() -> void:
	pass


func intro_lines() -> Array:
	return []


func on_boss_defeated() -> void:
	pass


# ------------------------------------------------------------------ avvio
func _ready() -> void:
	rng.seed = 1000 + index
	seed(2000 + index)
	Game.level = self
	build()
	player = Player.new()
	add_child(player)
	player.global_position = checkpoint
	player.yaw = start_yaw
	player.model.rotation.y = start_yaw
	player.died.connect(_on_player_died)
	Game.player = player
	if bool(Game.data["torch"]) and index == 2:
		pass
	ash = U.particles(self, Color(0.75, 0.7, 0.68), 160, 7.0, Vector3(22, 8, 22), Vector3.DOWN, 25.0, 0.07, Vector3(0.2, -0.4, 0.1), false, 0.4)
	Sfx.music("calm")
	var info: Dictionary = Game.LEVELS[index - 1]
	Game.hud.level_title(info["name"], "Capitolo %d · %s" % [index, info["sub"]])
	var lines := intro_lines()
	if not lines.is_empty():
		get_tree().create_timer(3.6).timeout.connect(func(): if is_instance_valid(self) and not _dying: Game.hud.show_dialog(lines))


func _physics_process(_delta: float) -> void:
	if player == null:
		return
	if ash:
		ash.global_position = player.global_position + Vector3(0, 6, 0)
	var pos := player.global_position
	for t in triggers:
		if t["done"]:
			continue
		var c: Vector3 = t["c"]
		var s: Vector3 = t["s"]
		if absf(pos.x - c.x) < s.x * 0.5 and absf(pos.z - c.z) < s.z * 0.5 and absf(pos.y - c.y) < s.y * 0.5:
			if t["once"]:
				t["done"] = true
			var cb: Callable = t["cb"]
			cb.call()


# ------------------------------------------------------------------ ambiente
func setup_env(o: Dictionary) -> void:
	env = Environment.new()
	var sky := Sky.new()
	var sm := ProceduralSkyMaterial.new()
	sm.sky_top_color = o.get("sky_top", Color(0.12, 0.06, 0.05))
	sm.sky_horizon_color = o.get("sky_hor", Color(0.45, 0.22, 0.12))
	sm.ground_horizon_color = o.get("sky_hor", Color(0.45, 0.22, 0.12))
	sm.ground_bottom_color = o.get("sky_bottom", Color(0.05, 0.03, 0.03))
	sm.sun_angle_max = 30.0
	sm.sky_curve = 0.12
	sky.sky_material = sm
	env.background_mode = Environment.BG_SKY
	env.sky = sky
	env.ambient_light_source = Environment.AMBIENT_SOURCE_COLOR
	env.ambient_light_color = o.get("ambient", Color(0.5, 0.35, 0.3))
	env.ambient_light_energy = o.get("ambient_e", 0.55)
	env.tonemap_mode = Environment.TONE_MAPPER_FILMIC
	env.tonemap_exposure = o.get("exposure", 1.0)
	env.glow_enabled = true
	env.glow_intensity = 0.7
	env.glow_bloom = 0.08
	env.glow_hdr_threshold = 0.9
	env.fog_enabled = true
	env.fog_light_color = o.get("fog", Color(0.35, 0.2, 0.15))
	env.fog_density = o.get("fog_d", 0.012)
	env.fog_sky_affect = 0.6
	env.adjustment_enabled = true
	env.adjustment_saturation = o.get("sat", 1.05)
	env.adjustment_contrast = 1.08
	var we := WorldEnvironment.new()
	we.environment = env
	add_child(we)
	sun = DirectionalLight3D.new()
	sun.light_color = o.get("sun", Color(1.0, 0.6, 0.4))
	sun.light_energy = o.get("sun_e", 0.9)
	sun.rotation_degrees = o.get("sun_rot", Vector3(-38, 35, 0))
	sun.shadow_enabled = true
	sun.directional_shadow_max_distance = 55.0
	sun.directional_shadow_mode = DirectionalLight3D.SHADOW_PARALLEL_2_SPLITS
	add_child(sun)


# ------------------------------------------------------------------ scenografia
func ground(size: Vector2, center: Vector3, m: Material, thick := 2.0) -> StaticBody3D:
	return U.solid_box(self, Vector3(size.x, thick, size.y), center - Vector3(0, thick * 0.5, 0), m, Vector3.ZERO, false)


## Confini invisibili di una zona rettangolare (con aperture opzionali gestite da muri separati).
func bounds(center: Vector3, size: Vector2, h := 12.0) -> void:
	U.wall(self, Vector3(size.x + 2, h, 1), center + Vector3(0, h * 0.5, -size.y * 0.5 - 0.5))
	U.wall(self, Vector3(size.x + 2, h, 1), center + Vector3(0, h * 0.5, size.y * 0.5 + 0.5))
	U.wall(self, Vector3(1, h, size.y + 2), center + Vector3(-size.x * 0.5 - 0.5, h * 0.5, 0))
	U.wall(self, Vector3(1, h, size.y + 2), center + Vector3(size.x * 0.5 + 0.5, h * 0.5, 0))


func rock(pos: Vector3, s: float, m: Material = null, solid := true) -> Node3D:
	var mat_ := m if m else U.mat(Color(0.2, 0.18, 0.17), 0.95)
	var holder: Node3D
	if solid:
		holder = U.solid_cyl(self, s * 0.8, s * 1.2, pos + Vector3(0, s * 0.4, 0), mat_, 6, s * 0.4)
		holder.rotation_degrees.y = rng.randf_range(0, 360)
	else:
		holder = Node3D.new()
		add_child(holder)
		holder.position = pos
		U.part(holder, U.sphere_mesh(s * 0.7, 6), mat_, Vector3(0, s * 0.2, 0), Vector3(rng.randf_range(0, 40), rng.randf_range(0, 360), 0), Vector3(1.2, 0.7, 1.0))
	return holder


func dead_tree(pos: Vector3, h := 6.0, burning := false) -> void:
	var bark := U.mat(Color(0.07, 0.06, 0.055), 0.95)
	var t := U.solid_cyl(self, 0.32 * h / 6.0, h, pos + Vector3(0, h * 0.5, 0), bark, 7, 0.12 * h / 6.0)
	t.rotation_degrees = Vector3(rng.randf_range(-5, 5), rng.randf_range(0, 360), rng.randf_range(-5, 5))
	for i in rng.randi_range(2, 4):
		var y := rng.randf_range(0.0, h * 0.35)
		var br := U.part(t, U.cyl_mesh(0.03, 0.12 * h / 6.0, h * rng.randf_range(0.3, 0.5), 5), bark, Vector3(0, y, 0), Vector3(rng.randf_range(35, 65), rng.randf_range(0, 360), 0))
		br.position += br.transform.basis.y * h * 0.15
	if burning:
		var e := U.particles(t, Color(1.0, 0.45, 0.1), 12, 1.4, Vector3(0.3, h * 0.3, 0.3), Vector3.UP, 15.0, 0.09, Vector3(0, 1.0, 0), false, 0.5)
		e.position = Vector3(0, h * 0.1, 0)


func house(pos: Vector3, rot_y: float, size := Vector3(6, 3.5, 5), ruined := true) -> void:
	var h := Node3D.new()
	add_child(h)
	h.position = pos
	h.rotation_degrees.y = rot_y
	var wall_m := U.mat(Color(0.3, 0.26, 0.23), 0.95)
	var wood := U.mat(Color(0.09, 0.07, 0.06), 0.95)
	var t := 0.35
	U.solid_box(h, Vector3(size.x, size.y, t), Vector3(0, size.y * 0.5, -size.z * 0.5), wall_m)
	U.solid_box(h, Vector3(t, size.y, size.z), Vector3(-size.x * 0.5, size.y * 0.5, 0), wall_m)
	U.solid_box(h, Vector3(t, size.y * (0.6 if ruined else 1.0), size.z), Vector3(size.x * 0.5, size.y * (0.3 if ruined else 0.5), 0), wall_m)
	# facciata con porta
	var door_w := 1.6
	var side_w := (size.x - door_w) * 0.5
	U.solid_box(h, Vector3(side_w, size.y, t), Vector3(-size.x * 0.5 + side_w * 0.5, size.y * 0.5, size.z * 0.5), wall_m)
	U.solid_box(h, Vector3(side_w, size.y * (0.7 if ruined else 1.0), t), Vector3(size.x * 0.5 - side_w * 0.5, size.y * (0.35 if ruined else 0.5), size.z * 0.5), wall_m)
	# travi del tetto bruciato
	for i in 4:
		var x := -size.x * 0.5 + 0.5 + i * (size.x - 1.0) / 3.0
		U.part(h, U.box_mesh(Vector3(0.2, 0.2, size.z + 0.6)), wood, Vector3(x, size.y + 0.6, 0), Vector3(rng.randf_range(-12, 12) if ruined else 0.0, 0, rng.randf_range(-8, 8)))
	if not ruined:
		U.part(h, U.prism_mesh(Vector3(size.x + 0.6, 1.8, size.z + 0.6)), U.mat(Color(0.22, 0.12, 0.08), 0.95), Vector3(0, size.y + 0.9, 0))
	else:
		U.part(h, U.prism_mesh(Vector3(size.x * 0.5, 1.2, size.z * 0.7)), wood, Vector3(-size.x * 0.22, size.y + 0.4, -0.4), Vector3(0, 0, 18))
		var em := U.particles(h, Color(1.0, 0.45, 0.1), 10, 1.5, Vector3(size.x * 0.4, 0.2, size.z * 0.4), Vector3.UP, 20.0, 0.08, Vector3(0, 1.0, 0), false, 0.4)
		em.position = Vector3(0, 0.4, 0)
		U.part(h, U.box_mesh(Vector3(size.x * 0.7, 0.05, size.z * 0.6)), U.glow(Color(0.8, 0.25, 0.05), 0.8), Vector3(0, 0.03, 0))


func torch_post(pos: Vector3, c := Color(1.0, 0.55, 0.2), energy := 2.0, rng_ := 10.0) -> void:
	var t := Node3D.new()
	add_child(t)
	t.position = pos
	U.part(t, U.cyl_mesh(0.07, 0.09, 2.2, 6), U.mat(Color(0.12, 0.09, 0.07)), Vector3(0, 1.1, 0))
	U.part(t, U.cyl_mesh(0.2, 0.1, 0.25, 6), U.mat(Color(0.2, 0.19, 0.19), 0.5, Color.BLACK, 0.0, 0.7), Vector3(0, 2.25, 0))
	U.particles(t, c, 16, 0.7, Vector3(0.08, 0.05, 0.08), Vector3.UP, 12.0, 0.14, Vector3(0, 1.6, 0), false, 0.8).position = Vector3(0, 2.4, 0)
	var l := OmniLight3D.new()
	l.light_color = c
	l.light_energy = energy
	l.omni_range = rng_
	l.position = Vector3(0, 2.6, 0)
	t.add_child(l)


func pillar(pos: Vector3, h := 6.0, r := 0.8, broken := false) -> StaticBody3D:
	var stone := U.mat(Color(0.32, 0.3, 0.29), 0.9)
	var hh := h * (rng.randf_range(0.4, 0.7) if broken else 1.0)
	var b := U.solid_cyl(self, r, hh, pos + Vector3(0, hh * 0.5, 0), stone, 10)
	U.part(b, U.box_mesh(Vector3(r * 2.6, 0.4, r * 2.6)), stone, Vector3(0, -hh * 0.5 + 0.2, 0))
	if not broken:
		U.part(b, U.box_mesh(Vector3(r * 2.6, 0.4, r * 2.6)), stone, Vector3(0, hh * 0.5 - 0.2, 0))
	return b


func ramp(from: Vector3, to: Vector3, width: float, m: Material) -> StaticBody3D:
	var d := to - from
	var flat_len := Vector2(d.x, d.z).length()
	var length := d.length()
	var mid := (from + to) * 0.5
	var b := U.solid_box(self, Vector3(width, 0.5, length), mid - Vector3(0, 0.25, 0), m)
	b.look_at_from_position(mid - Vector3(0, 0.25, 0), mid - Vector3(0, 0.25, 0) + d, Vector3.UP)
	return b


func scatter(fn: Callable, count: int, center: Vector3, size: Vector2, avoid_path_w := 0.0) -> void:
	var placed := 0
	var tries := 0
	while placed < count and tries < count * 10:
		tries += 1
		var p := center + Vector3(rng.randf_range(-size.x, size.x) * 0.5, 0, rng.randf_range(-size.y, size.y) * 0.5)
		if avoid_path_w > 0.0 and absf(p.x - center.x) < avoid_path_w * 0.5:
			continue
		fn.call(p)
		placed += 1


func gate(pos: Vector3, size: Vector3, open_ := false, rot_y := 0.0) -> Props.Gate:
	var g := Props.Gate.new().setup(size)
	add_child(g)
	g.position = pos
	g.rotation_degrees.y = rot_y
	if open_:
		g.start_open()
	return g


## Muro visibile da un punto a un altro (palizzate, mura, recinti delle arene).
func stone_wall(a: Vector3, b: Vector3, h: float, thick: float, m: Material) -> StaticBody3D:
	var d := b - a
	var mid := (a + b) * 0.5
	var w := U.solid_box(self, Vector3(thick, h, Vector2(d.x, d.z).length()), mid + Vector3(0, h * 0.5, 0), m)
	w.rotation.y = atan2(d.x, d.z)
	return w


## Recinto circolare di muri con un'apertura verso +Z (l'ingresso).
func ring_wall(center: Vector3, r: float, h: float, m: Material, gap_deg := 30.0, segs := 18) -> void:
	for i in segs:
		var a0 := TAU * i / segs
		var a1 := TAU * (i + 1) / segs
		var mid_a := (a0 + a1) * 0.5
		if absf(wrapf(mid_a, -PI, PI)) < deg_to_rad(gap_deg * 0.5):
			continue
		var p0 := center + Vector3(sin(a0) * r, 0, cos(a0) * r)
		var p1 := center + Vector3(sin(a1) * r, 0, cos(a1) * r)
		stone_wall(p0, p1, h * rng.randf_range(0.85, 1.1), 1.2, m)


# ------------------------------------------------------------------ nemici e trigger
func spawn_enemy(kind: String, pos: Vector3, aggro := 15.0) -> Enemy:
	var e := Enemy.new().setup(kind)
	e.aggro = aggro
	add_child(e)
	e.global_position = pos
	enemies.append(e)
	return e


func add_trigger(center: Vector3, size: Vector3, cb: Callable, once := true) -> void:
	triggers.append({"c": center, "s": size, "cb": cb, "once": once, "done": false})


func altar(pos: Vector3, rot_y := 0.0) -> Props.Altar:
	var a := Props.Altar.new()
	add_child(a)
	a.position = pos
	a.rotation_degrees.y = rot_y
	return a


func pickup(kind: String, pos: Vector3, n := 1) -> Pickup:
	var p := Pickup.new().setup(kind, n)
	add_child(p)
	p.position = pos
	return p


func fragment(pos: Vector3) -> void:
	if not (Game.data["fragments"] as Array).has(index - 1):
		pickup("fragment", pos, index - 1)


func npc(name_: String, style: String, pos: Vector3, rot_y: float, lines: Array, prompt_: String, after := Callable()) -> Props.Npc:
	var n := Props.Npc.new().setup(name_, style, lines, prompt_)
	n.after = after
	add_child(n)
	n.position = pos
	n.rotation_degrees.y = rot_y
	return n


func sera(pos: Vector3, rot_y: float, lines: Array) -> Props.Npc:
	return npc("Sera", "sera", pos, rot_y, lines, "Parla con Sera (fucina)", func(): Game.hud.show_forge())


func hint_zone(center: Vector3, size: Vector3, text: String, secs := 4.0) -> void:
	add_trigger(center, size, func(): Game.hud.hint(text, secs))


## Testo diverso per tastiera e per touch.
func kb(keyboard: String, touch: String) -> String:
	return touch if Game.touch_mode else keyboard


# ------------------------------------------------------------------ boss
func setup_boss(b: Node, spawn: Vector3, arena_trigger_c: Vector3, arena_trigger_s: Vector3, gate: Props.Gate) -> void:
	boss = b
	boss_spawn = spawn
	boss_gate = gate
	if b is Enemy:
		var e := b as Enemy
		e.active = false
		e.aggro = 60.0
		e.died.connect(func(_e): _boss_killed())
	boss_trigger = {"c": arena_trigger_c, "s": arena_trigger_s, "cb": _start_boss, "once": true, "done": false}
	triggers.append(boss_trigger)


func boss_intro_lines() -> Array:
	return []


func _start_boss() -> void:
	if boss_active or boss_done:
		return
	boss_active = true
	if boss_gate:
		boss_gate.close()
	var lines := boss_intro_lines()
	var go := func():
		Sfx.music("battle")
		if boss is Enemy:
			(boss as Enemy).active = true
			Game.hud.show_boss(boss, (boss as Enemy).display_name)
		elif boss is Dragon:
			(boss as Dragon).start()
			Game.hud.show_boss(boss, Dragon.NAME)
	if lines.is_empty():
		go.call()
	else:
		Game.hud.show_dialog(lines, go)


func _boss_killed() -> void:
	if boss_done:
		return
	boss_done = true
	boss_active = false
	if boss_gate:
		boss_gate.open()
	Game.hud.hide_boss()
	Sfx.music("calm")
	player.hp = player.max_hp
	get_tree().create_timer(2.2).timeout.connect(func(): if is_instance_valid(self): on_boss_defeated())


func grant_power(id: String, after := Callable()) -> void:
	Game.grant_power(id)
	var p := {}
	for pw in Game.POWERS:
		if pw["id"] == id:
			p = pw
	player.fervor = 100.0
	Sfx.play("power")
	U.burst(self, player.global_position + Vector3(0, 1.2, 0), Color(1.0, 0.7, 0.25), 60, 5.0, 0.14)
	Game.hud.show_dialog([{"who": "Fiamma del Giuramento: " + String(p.get("name", "")), "text": String(p.get("desc", "")) + " Si usa con Q (o il pulsante Fiamma) e consuma Fervore, che si accumula colpendo i nemici e con le parate perfette."}], after)


func spawn_exit(pos: Vector3) -> void:
	var ex := Props.ExitPortal.new()
	ex.on_enter = complete_level
	add_child(ex)
	ex.position = pos


func complete_level() -> void:
	Game.data["unlocked"] = maxi(int(Game.data["unlocked"]), index + 1)
	Game.save_game()
	if Game.main:
		Game.main.next_level(index)


# ------------------------------------------------------------------ morte e ritorno all'altare
func _on_player_died() -> void:
	if _dying:
		return
	_dying = true
	Game.hud.show_death(true)
	Game.save_game()
	get_tree().create_timer(2.8).timeout.connect(respawn_player)


func respawn_player() -> void:
	if not is_instance_valid(self):
		return
	_dying = false
	Game.hud.show_death(false)
	Game.hud.fade_in(0.6)
	player.respawn(checkpoint)
	player.yaw = start_yaw
	if boss_active and not boss_done:
		reset_boss()
	for e in enemies:
		if is_instance_valid(e) and e.is_alive() and e != boss:
			e.hp = e.max_hp
			e.state = "idle"


func reset_boss() -> void:
	boss_active = false
	boss_trigger["done"] = false
	Game.hud.hide_boss()
	Sfx.music("calm")
	if boss_gate:
		boss_gate.open()
	if boss is Enemy:
		var e := boss as Enemy
		e.hp = e.max_hp
		e.rage = 1.0
		e._fired.clear()
		e.active = false
		e.state = "idle"
		e.global_position = boss_spawn
		e.velocity = Vector3.ZERO
	on_boss_reset()


func on_boss_reset() -> void:
	pass
