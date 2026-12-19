# Pyrravel – L'Ultimo Giuramento · Vharzul, il Drago della Fiamma Nera: modello e scontro in 3 fasi. © Roberto Di Flumeri
class_name Dragon
extends Node3D

signal phase_changed(n: int)
signal defeated

const NAME := "Vharzul, il Drago della Fiamma Nera"

var phase := 0                 # 0 in attesa, 1 a terra, 2 in volo, 3 ira, 4 sconfitto
var center := Vector3.ZERO     # centro dell'arena
var leg_hp := 520.0
var leg_hp_max := 520.0
var rune_hp := 420.0
var rune_hp_max := 420.0
var bolts := 0
var bolts_needed := 3
var state := "idle"            # idle, turn, windup, active, recover, flying, breath, crash, rear, dead
var state_t := 0.0
var cur := ""
var cooldown := 2.0
var fly_angle := 0.0
var exposed := false           # fase 3: petto scoperto
var _struck := false

var body: Node3D
var neck: Array[Node3D] = []
var head: Node3D
var jaw: Node3D
var wings: Array[Node3D] = []
var legs: Array[Node3D] = []
var tail: Array[Node3D] = []
var rune: MeshInstance3D
var rune_light: OmniLight3D
var zones: Array = []
var _parts: Array[MeshInstance3D] = []
var _t := 0.0
var _flash := 0.0


func _ready() -> void:
	_build()


func _p(parent: Node3D, mesh: Mesh, m: Material, pos: Vector3, rot := Vector3.ZERO, scl := Vector3.ONE) -> MeshInstance3D:
	var mi := U.part(parent, mesh, m, pos, rot, scl)
	_parts.append(mi)
	return mi


# ------------------------------------------------------------------ modello
func _build() -> void:
	var scale_r := U.mat(Color(0.32, 0.05, 0.04), 0.6, Color.BLACK, 0.0, 0.2)
	var scale_d := U.mat(Color(0.12, 0.03, 0.03), 0.7)
	var belly := U.mat(Color(0.45, 0.2, 0.08), 0.7)
	var horn := U.mat(Color(0.12, 0.1, 0.09), 0.5)
	var ember := U.glow(Color(1.0, 0.35, 0.05), 2.2)
	var eye := U.glow(Color(1.0, 0.8, 0.2), 6.0)
	var chain := U.mat(Color(0.25, 0.25, 0.28), 0.4, Color.BLACK, 0.0, 0.9)
	body = U.pivot(self, Vector3(0, 3.6, 0), "Body")
	_p(body, U.sphere_mesh(1.0, 16), scale_r, Vector3.ZERO, Vector3.ZERO, Vector3(2.2, 2.0, 4.6))
	_p(body, U.sphere_mesh(1.0, 12), belly, Vector3(0, -0.55, -0.4), Vector3.ZERO, Vector3(1.6, 1.4, 3.6))
	for i in 7:
		_p(body, U.prism_mesh(Vector3(0.25, 0.9, 0.7)), horn, Vector3(0, 2.0 - absf(i - 3) * 0.12, -2.6 + i * 0.9))
	for i in 4:
		_p(body, U.box_mesh(Vector3(0.1, 0.06, 2.2)), ember, Vector3(1.6 * (1 if i % 2 == 0 else -1), 0.2 - i * 0.25, -0.5 + i * 0.4), Vector3(0, 0, 70 * (1 if i % 2 == 0 else -1)))
	# catena runica sul petto (la cicatrice del tradimento)
	for i in 6:
		var a := TAU * i / 6.0
		var tm := TorusMesh.new()
		tm.inner_radius = 0.18
		tm.outer_radius = 0.3
		_p(body, tm, chain, Vector3(cos(a) * 1.9, sin(a) * 1.6 + 0.1, -3.0), Vector3(90, 0, rad_to_deg(a)))
	rune = _p(body, U.cyl_mesh(0.7, 0.7, 0.12, 6), U.glow(Color(0.5, 0.85, 1.0), 2.0), Vector3(0, 0.3, -4.0), Vector3(90, 0, 0))
	rune_light = OmniLight3D.new()
	rune_light.light_color = Color(0.5, 0.85, 1.0)
	rune_light.light_energy = 1.2
	rune_light.omni_range = 6.0
	rune_light.position = Vector3(0, 0.3, -4.6)
	body.add_child(rune_light)
	# collo e testa
	var prev := body
	var pos := Vector3(0, 1.0, -3.8)
	for i in 5:
		var seg := U.pivot(prev, pos, "Neck%d" % i)
		_p(seg, U.sphere_mesh(0.85 - i * 0.07, 10), scale_r, Vector3.ZERO, Vector3.ZERO, Vector3(1, 1, 1.3))
		_p(seg, U.prism_mesh(Vector3(0.18, 0.5, 0.4)), horn, Vector3(0, 0.8 - i * 0.06, 0))
		neck.append(seg)
		prev = seg
		pos = Vector3(0, 0.55, -0.85)
	head = U.pivot(prev, Vector3(0, 0.3, -1.0), "Head")
	_p(head, U.box_mesh(Vector3(1.3, 0.9, 1.6)), scale_r, Vector3(0, 0, -0.2))
	_p(head, U.box_mesh(Vector3(1.0, 0.55, 1.4)), scale_r, Vector3(0, -0.05, -1.4))
	_p(head, U.box_mesh(Vector3(0.25, 0.12, 0.06)), eye, Vector3(0.45, 0.25, -0.95))
	_p(head, U.box_mesh(Vector3(0.25, 0.12, 0.06)), eye, Vector3(-0.45, 0.25, -0.95))
	_p(head, U.cyl_mesh(0.02, 0.2, 1.6, 6), horn, Vector3(0.5, 0.75, 0.5), Vector3(-60, 0, -20))
	_p(head, U.cyl_mesh(0.02, 0.2, 1.6, 6), horn, Vector3(-0.5, 0.75, 0.5), Vector3(-60, 0, 20))
	_p(head, U.cyl_mesh(0.02, 0.12, 0.9, 5), horn, Vector3(0.65, 0.1, 0.4), Vector3(-80, 0, -50))
	_p(head, U.cyl_mesh(0.02, 0.12, 0.9, 5), horn, Vector3(-0.65, 0.1, 0.4), Vector3(-80, 0, 50))
	for i in 4:
		_p(head, U.prism_mesh(Vector3(0.08, 0.2, 0.08)), U.mat(Color(0.9, 0.88, 0.8)), Vector3(-0.35 + i * 0.23, -0.38, -1.9), Vector3(180, 0, 0))
	jaw = U.pivot(head, Vector3(0, -0.35, -0.3), "Jaw")
	_p(jaw, U.box_mesh(Vector3(0.9, 0.3, 1.9)), scale_d, Vector3(0, -0.1, -1.0))
	_p(jaw, U.box_mesh(Vector3(0.7, 0.06, 1.6)), ember, Vector3(0, 0.07, -1.0))
	# ali (membrana costruita triangolo per triangolo)
	for side in [1, -1]:
		var w := U.pivot(body, Vector3(1.4 * side, 1.4, -1.6), "Wing")
		w.scale = Vector3(side, 1, 1)
		_p(w, U.cyl_mesh(0.14, 0.2, 5.0, 6), horn, Vector3(2.4, 0.6, 0), Vector3(0, 0, -78))
		_p(w, U.cyl_mesh(0.06, 0.12, 4.5, 5), horn, Vector3(6.0, 0.6, 1.4), Vector3(-70, 0, -60))
		_p(w, U.cyl_mesh(0.05, 0.1, 4.8, 5), horn, Vector3(5.4, 0.2, 2.6), Vector3(-90, 30, -45))
		var mi := MeshInstance3D.new()
		mi.mesh = _wing_mesh()
		mi.material_override = U.mat(Color(0.22, 0.03, 0.03), 0.8)
		w.add_child(mi)
		_parts.append(mi)
		wings.append(w)
	# zampe
	for i in 4:
		var side := 1 if i % 2 == 0 else -1
		var z := -2.3 if i < 2 else 2.0
		var lg := U.pivot(body, Vector3(1.6 * side, -0.9, z), "Leg%d" % i)
		_p(lg, U.sphere_mesh(0.75, 10), scale_r, Vector3(0, 0, 0), Vector3.ZERO, Vector3(1, 1.3, 1))
		_p(lg, U.cyl_mesh(0.35, 0.5, 2.2, 8), scale_r, Vector3(0, -1.3, -0.1))
		_p(lg, U.box_mesh(Vector3(0.9, 0.35, 1.1)), scale_d, Vector3(0, -2.4, -0.4))
		for c in 3:
			_p(lg, U.prism_mesh(Vector3(0.12, 0.45, 0.12)), U.mat(Color(0.85, 0.82, 0.75)), Vector3(-0.3 + c * 0.3, -2.45, -1.05), Vector3(-90, 0, 0))
		legs.append(lg)
	# coda
	prev = body
	pos = Vector3(0, 0, 4.2)
	for i in 8:
		var seg := U.pivot(prev, pos, "Tail%d" % i)
		var r := 0.8 - i * 0.09
		_p(seg, U.sphere_mesh(r, 8), scale_r, Vector3.ZERO, Vector3.ZERO, Vector3(1, 0.9, 1.5))
		_p(seg, U.prism_mesh(Vector3(0.12, 0.4, 0.3)), horn, Vector3(0, r * 0.9, 0))
		tail.append(seg)
		prev = seg
		pos = Vector3(0, -0.08, r * 1.6 + 0.2)
	_p(prev, U.prism_mesh(Vector3(0.9, 0.9, 0.12)), horn, Vector3(0, 0, 0.6), Vector3(90, 0, 0))
	U.particles(body, Color(1.0, 0.4, 0.08), 50, 2.0, Vector3(1.5, 1.0, 3.5), Vector3.UP, 25.0, 0.14, Vector3(0, 1.5, 0), false, 0.8)
	# punti vulnerabili
	for i in 2:
		var z2 := DragonZone.new()
		z2.dragon = self
		z2.zone = "leg"
		z2.hit_radius = 1.3
		legs[i].add_child(z2)
		z2.position = Vector3(0, -1.4, 0)
		zones.append(z2)
	var zr := DragonZone.new()
	zr.dragon = self
	zr.zone = "rune"
	zr.hit_radius = 1.4
	body.add_child(zr)
	zr.position = Vector3(0, 0.0, -4.2)
	zones.append(zr)


func _wing_mesh() -> ArrayMesh:
	var pts := [Vector3(0, 0, 0), Vector3(4.6, 2.6, -0.3), Vector3(8.6, 1.2, 1.2), Vector3(8.0, -0.2, 3.0), Vector3(6.4, -0.4, 4.4), Vector3(3.6, -0.3, 4.2), Vector3(1.0, -0.2, 2.6)]
	var st := SurfaceTool.new()
	st.begin(Mesh.PRIMITIVE_TRIANGLES)
	for i in range(1, pts.size() - 1):
		st.add_vertex(pts[0])
		st.add_vertex(pts[i])
		st.add_vertex(pts[i + 1])
	st.generate_normals()
	var m := st.commit()
	return m


func set_flash(on: bool) -> void:
	for p in _parts:
		if is_instance_valid(p):
			p.material_overlay = U.flash_mat() if on else null


func fwd() -> Vector3:
	return -global_transform.basis.z


func head_pos() -> Vector3:
	return head.global_position + (-head.global_transform.basis.z) * 1.6


# ------------------------------------------------------------------ fasi
func start() -> void:
	phase = 1
	state = "idle"
	cooldown = 1.5
	Sfx.play("roar", 2.0, 0.7)
	phase_changed.emit(1)


func phase_frac() -> float:
	match phase:
		1:
			return leg_hp / leg_hp_max
		2:
			return 1.0 - float(bolts) / bolts_needed
		3:
			return rune_hp / rune_hp_max
	return 0.0


func zone_alive(zone: String) -> bool:
	if zone == "leg":
		return phase == 1 and state != "dead"
	if zone == "rune":
		return phase == 3 and state != "dead"
	return false


func zone_hit(zone: String, amount: float) -> void:
	set_flash(true)
	_flash = 0.1
	if zone == "leg" and phase == 1:
		leg_hp -= amount
		if leg_hp <= 0.0:
			leg_hp = 0.0
			_to_phase2()
	elif zone == "rune" and phase == 3:
		rune_hp -= amount * (1.8 if exposed else 0.35)
		if not exposed:
			Sfx.play("clang", -6.0, 0.5)
		if rune_hp <= 0.0:
			rune_hp = 0.0
			_die()


func bolt_hit() -> void:
	if phase != 2:
		return
	bolts += 1
	Sfx.play("roar", 2.0, 1.1)
	U.burst(get_parent(), body.global_position, Color(1.0, 0.6, 0.2), 60, 7.0, 0.2)
	set_flash(true)
	_flash = 0.2
	if bolts >= bolts_needed:
		state = "crash"
		state_t = 0.0


func _to_phase2() -> void:
	phase = 2
	state = "takeoff"
	state_t = 0.0
	Sfx.play("roar", 3.0, 0.8)
	phase_changed.emit(2)


func _to_phase3() -> void:
	phase = 3
	state = "idle"
	state_t = 0.0
	cooldown = 2.0
	Sfx.play("roar", 3.0, 0.6)
	phase_changed.emit(3)


func _die() -> void:
	phase = 4
	state = "dead"
	state_t = 0.0
	exposed = false
	Sfx.play("roar", 3.0, 0.5)
	defeated.emit()


# ------------------------------------------------------------------ comportamento
func _physics_process(delta: float) -> void:
	_t += delta
	state_t += delta
	_flash -= delta
	if _flash <= 0.0 and _flash > -1.0:
		set_flash(false)
		_flash = -2.0
	var p := Game.player as Player
	if phase == 0 or p == null:
		_animate(delta, p)
		return
	if Game.dialog_active:
		_animate(delta, p)
		return
	match phase:
		1:
			_ground_ai(delta, p, false)
		2:
			_flight_ai(delta, p)
		3:
			_ground_ai(delta, p, true)
		4:
			body.position.y = lerpf(body.position.y, 2.0, delta * 1.5)
			rotation.z = lerpf(rotation.z, deg_to_rad(8.0), delta)
	if phase in [1, 3] and p.is_alive():
		var d := U.flat_dist(p.global_position, global_position)
		if d < 3.4:
			var push := U.flat_dir(global_position, p.global_position) * (3.4 - d)
			p.global_position += push
	_animate(delta, p)


func _turn_to(target: Vector3, rate: float, delta: float) -> float:
	var d := U.flat_dir(global_position, target)
	var want := atan2(-d.x, -d.z)
	var diff := wrapf(want - rotation.y, -PI, PI)
	rotation.y += clampf(diff, -rate * delta, rate * delta)
	return absf(diff)


func _ground_ai(delta: float, p: Player, rage_phase: bool) -> void:
	var dist := U.flat_dist(global_position, p.global_position)
	var to_p := U.flat_dir(global_position, p.global_position)
	var behind := fwd().dot(to_p) < -0.2
	var speed_mul := 1.25 if rage_phase else 1.0
	match state:
		"idle":
			cooldown -= delta * speed_mul
			var ang := _turn_to(p.global_position, 1.1 * speed_mul, delta)
			if dist > 13.0 and ang < 0.6:
				global_position += fwd() * 3.2 * delta
			if cooldown <= 0.0 and p.is_alive():
				if behind and dist < 10.0:
					cur = "tail"
				elif dist < 8.5 and ang < 0.7:
					cur = ["claw", "claw", "bite", "stomp"][randi() % 4]
				elif dist < 14.0 and ang < 0.5:
					cur = "breath" if randf() < 0.6 else "bite"
				elif rage_phase:
					cur = "meteors"
				else:
					cur = "breath" if ang < 0.5 else ""
				if cur != "":
					state = "windup"
					state_t = 0.0
					_struck = false
					Sfx.play("growl", 0.0, 0.6)
		"windup":
			var w := _windup_time(cur) / speed_mul
			if cur in ["claw", "bite", "breath"]:
				_turn_to(p.global_position, 0.8, delta)
			if state_t >= w:
				state = "active"
				state_t = 0.0
				_active_start(p)
		"active":
			_active_update(delta, p, dist)
			if state_t >= _active_time(cur):
				state = "recover"
				state_t = 0.0
		"recover":
			var rec := 1.1 if not rage_phase else 0.6
			if state_t >= rec:
				if rage_phase and randf() < 0.55:
					state = "rear"
					state_t = 0.0
					exposed = true
					Sfx.play("roar", 0.0, 0.9)
					if Game.hud:
						Game.hud.hint("Vharzul si accascia sfinito: la runa della catena è scoperta, colpiscila!", 2.0)
				else:
					state = "idle"
					cooldown = randf_range(0.8, 1.6)
		"rear":
			if state_t >= 3.0:
				exposed = false
				state = "idle"
				cooldown = 1.0
		"crash":
			pass


func _windup_time(a: String) -> float:
	return {"claw": 0.9, "bite": 0.8, "tail": 1.0, "stomp": 1.1, "breath": 1.0, "meteors": 0.8}.get(a, 1.0)


func _active_time(a: String) -> float:
	return {"claw": 0.45, "bite": 0.5, "tail": 0.7, "stomp": 0.4, "breath": 2.0, "meteors": 0.6}.get(a, 0.5)


func _active_start(p: Player) -> void:
	match cur:
		"breath":
			var br := Hazards.FireBreath.new().setup(15.0, 32.0, 34.0, 1.9, true)
			head.add_child(br)
			br.position = Vector3(0, -0.2, -2.0)
			Sfx.play("roar", -2.0, 1.2)
		"stomp":
			var sw := Hazards.Shockwave.new().setup(12.0, 20.0, 9.0)
			get_parent().add_child(sw)
			sw.global_position = Vector3(global_position.x, center.y, global_position.z) + fwd() * 3.0
			Sfx.play("explode", 0.0, 0.5)
			p.shake = maxf(p.shake, 0.6)
		"meteors":
			for i in 6:
				var off := Vector3(randf_range(-5, 5), 0, randf_range(-5, 5)) if i > 0 else Vector3.ZERO
				var rs := Hazards.RootSpike.new().setup(1.0 + i * 0.2, 18.0, Color(1.0, 0.5, 0.1))
				get_parent().add_child(rs)
				rs.global_position = p.global_position + off
				_meteor_visual(rs)
		_:
			Sfx.play("swing_heavy", 0.0, 0.6)


## Le "meteore" del drago usano lo stesso segnale a terra delle radici, ma cadono dal cielo come palle di fuoco.
func _meteor_visual(rs: Node3D) -> void:
	var fb := Hazards.Fireball.new().setup(Vector3.DOWN, 0.0, 0.0, 0.6, 0.0)
	fb.life = rs.delay
	get_parent().add_child(fb)
	fb.global_position = rs.global_position + Vector3(0, 18, 0)
	fb.speed = 18.0 / maxf(rs.delay, 0.1)
	fb.dmg = 0.0


func _active_update(_delta: float, p: Player, dist: float) -> void:
	if _struck or not p.is_alive():
		return
	var to_p := U.flat_dir(global_position, p.global_position)
	var ang := rad_to_deg(fwd().angle_to(to_p))
	match cur:
		"claw":
			if state_t > 0.15 and dist < 9.0 and ang < 60.0:
				_struck = true
				p.take_hit(24.0, global_position, "phys", false, self)
		"bite":
			if state_t > 0.2 and dist < 10.5 and ang < 35.0:
				_struck = true
				p.take_hit(28.0, global_position, "fire", false, self)
		"tail":
			if state_t > 0.2 and dist < 10.0 and p.global_position.y - center.y < 0.9:
				_struck = true
				p.take_hit(22.0, global_position, "phys", true, null)


## Parata perfetta contro il drago: barcolla e, nella fase dell'ira, scopre la runa.
func parried() -> void:
	if phase == 3:
		state = "rear"
		state_t = 0.0
		exposed = true
	else:
		state = "recover"
		state_t = -0.8


func _flight_ai(delta: float, p: Player) -> void:
	match state:
		"takeoff":
			body.position.y = lerpf(body.position.y, 3.6, delta)
			global_position.y = lerpf(global_position.y, center.y + 13.0, delta * 0.9)
			if state_t > 3.0:
				state = "flying"
				state_t = 0.0
				cooldown = 2.5
				fly_angle = atan2(global_position.x - center.x, global_position.z - center.z)
		"flying", "breath_pass":
			fly_angle += delta * 0.32
			var target := center + Vector3(sin(fly_angle) * 23.0, 13.0 + sin(_t * 0.7) * 1.5, cos(fly_angle) * 23.0)
			global_position = global_position.lerp(target, clampf(delta * 1.5, 0.0, 1.0))
			var tangent := Vector3(cos(fly_angle), 0, -sin(fly_angle))
			var look_dir := tangent if state == "flying" else U.flat_dir(global_position, p.global_position)
			var want := atan2(-look_dir.x, -look_dir.z)
			rotation.y = lerp_angle(rotation.y, want, clampf(delta * 2.5, 0.0, 1.0))
			cooldown -= delta
			if state == "flying" and cooldown <= 0.0 and p.is_alive():
				state = "breath_pass"
				state_t = 0.0
				Sfx.play("roar", 0.0, 1.1)
			if state == "breath_pass":
				if state_t > 1.0 and state_t < 1.1:
					if randf() < 0.55:
						var br := Hazards.FireBreath.new().setup(30.0, 16.0, 30.0, 2.4, true)
						head.add_child(br)
						br.position = Vector3(0, -0.2, -2.0)
						br.look_at(p.global_position + Vector3(0, 0.5, 0), Vector3.UP)
					else:
						for i in 3:
							var aim := (p.global_position + Vector3(0, 1, 0) + p.velocity * 0.4 - head_pos()).normalized().rotated(Vector3.UP, deg_to_rad((i - 1) * 9.0))
							var fb := Hazards.Fireball.new().setup(aim, 16.0, 18.0, 0.6, 0.4)
							get_parent().add_child(fb)
							fb.global_position = head_pos()
						Sfx.play("fire", 0.0, 0.8)
				if state_t > 3.6:
					state = "flying"
					cooldown = randf_range(2.5, 4.0)
		"crash":
			global_position = global_position.lerp(Vector3(center.x, center.y, center.z), clampf(delta * 1.8, 0.0, 1.0))
			rotation.z = sin(state_t * 10.0) * 0.1
			if global_position.distance_to(center) < 1.0 or state_t > 3.0:
				global_position = center
				rotation.z = 0.0
				Sfx.play("explode", 3.0, 0.4)
				if p:
					p.shake = 1.0
				U.burst(get_parent(), center + Vector3(0, 1, 0), Color(1.0, 0.5, 0.15), 90, 9.0, 0.25)
				var sw := Hazards.Shockwave.new().setup(14.0, 15.0, 10.0)
				get_parent().add_child(sw)
				sw.global_position = center
				_to_phase3()


# ------------------------------------------------------------------ animazione
func _animate(delta: float, p: Player) -> void:
	var flying := phase == 2 and state != "crash"
	for i in wings.size():
		var w := wings[i]
		if flying:
			w.rotation_degrees.z = sin(_t * 4.0) * 35.0
			w.rotation_degrees.y = 0.0
		elif state == "rear":
			w.rotation_degrees.z = lerpf(w.rotation_degrees.z, 40.0, delta * 4.0)
		else:
			w.rotation_degrees.z = lerpf(w.rotation_degrees.z, -25.0, delta * 3.0)
			w.rotation_degrees.y = lerpf(w.rotation_degrees.y, -35.0, delta * 3.0)
	for i in tail.size():
		tail[i].rotation_degrees.y = sin(_t * 1.4 - i * 0.6) * 9.0
		tail[i].rotation_degrees.x = 3.0 if not flying else sin(_t * 2.0 - i * 0.5) * 6.0
	if state == "active" and cur == "tail":
		rotation.y += delta * TAU * 0.9
	var jaw_open := 0.0
	var neck_pitch := -12.0
	var body_pitch := 0.0
	var leg_raise := 0.0
	match state:
		"windup":
			match cur:
				"claw":
					leg_raise = -70.0 * clampf(state_t / 0.9, 0.0, 1.0)
				"bite":
					neck_pitch = -30.0
					jaw_open = 15.0
				"breath":
					jaw_open = 30.0
					neck_pitch = -25.0
				"stomp":
					body_pitch = -18.0
		"active":
			match cur:
				"claw":
					leg_raise = 35.0
				"bite":
					neck_pitch = 10.0
					jaw_open = 35.0 if state_t < 0.25 else 0.0
				"breath":
					jaw_open = 40.0
				"stomp":
					body_pitch = 8.0
		"takeoff":
			body_pitch = -28.0
			jaw_open = 30.0
			neck_pitch = -35.0
		"rear":
			# sfinito, abbassa il petto fino a terra: la runa è a portata di spada
			body_pitch = 12.0
			jaw_open = 20.0
			neck_pitch = 30.0
		"breath_pass":
			jaw_open = 40.0 if state_t > 0.9 else 10.0
			neck_pitch = 25.0
		"dead":
			neck_pitch = 30.0
			body_pitch = 4.0
	if phase != 2 and phase != 4:
		body.position.y = lerpf(body.position.y, 2.3 if state == "rear" else 3.6, delta * 4.0)
	jaw.rotation_degrees.x = lerpf(jaw.rotation_degrees.x, jaw_open, delta * 10.0)
	body.rotation_degrees.x = lerpf(body.rotation_degrees.x, body_pitch, delta * 4.0)
	for i in neck.size():
		neck[i].rotation_degrees.x = lerpf(neck[i].rotation_degrees.x, neck_pitch * 0.25 + sin(_t * 1.1 + i) * 2.0, delta * 5.0)
	legs[0].rotation_degrees.x = lerpf(legs[0].rotation_degrees.x, leg_raise, delta * 10.0)
	for i in range(1, 4):
		legs[i].rotation_degrees.x = lerpf(legs[i].rotation_degrees.x, -40.0 if flying else 0.0, delta * 3.0)
	if p and phase in [1, 3] and state in ["idle", "windup"]:
		var to := p.global_position + Vector3(0, 1, 0) - head.global_position
		head.rotation.y = lerp_angle(head.rotation.y, clampf(wrapf(atan2(-to.x, -to.z) - global_rotation.y, -PI, PI), -0.7, 0.7), delta * 3.0)
	var glow_e := 2.0 + (4.0 * absf(sin(_t * 6.0)) if exposed else 0.0)
	rune.material_override = U.glow(Color(0.5, 0.85, 1.0) if phase < 3 else Color(1.0, 0.85, 0.5), snappedf(glow_e, 0.5))
	rune_light.light_energy = 1.2 + (3.0 if exposed else 0.0)


## Punto vulnerabile del drago (zampe anteriori nella prima fase, runa nella terza).
class DragonZone extends Node3D:
	var dragon: Dragon
	var zone := "leg"
	var hit_radius := 1.3
	var lockable := true

	func _ready() -> void:
		add_to_group("hittable")

	func is_alive() -> bool:
		return dragon != null and dragon.zone_alive(zone)

	func hit_center() -> Vector3:
		return global_position

	func take_damage(amount: float, _from: Vector3, power: int, _blessed: bool) -> bool:
		if not is_alive():
			return true
		dragon.zone_hit(zone, amount if power != -1 else amount * 0.5)
		return true
