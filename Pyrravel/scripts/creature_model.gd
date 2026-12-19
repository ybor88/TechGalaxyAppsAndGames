# Pyrravel – L'Ultimo Giuramento · modelli delle creature (lupi, salamandre, treant, golem) con animazioni procedurali. © Roberto Di Flumeri
class_name CreatureModel
extends Node3D

var kind := "wolf"
var pose := "idle"     # idle, walk, windup, strike, recover, stagger, dead
var t := 0.0
var speed := 0.0
var body: Node3D
var head: Node3D
var legs: Array[Node3D] = []
var arms: Array[Node3D] = []
var tail: Node3D
var core: MeshInstance3D
var _phase := 0.0
var _parts: Array[MeshInstance3D] = []


func build(k: String) -> void:
	kind = k
	match k:
		"wolf", "ember_wolf":
			_build_wolf(k == "ember_wolf")
		"imp":
			_build_imp()
		"treant":
			_build_treant()
		"golem":
			_build_golem()


func _p(parent: Node3D, mesh: Mesh, m: Material, pos: Vector3, rot := Vector3.ZERO, scl := Vector3.ONE) -> MeshInstance3D:
	var mi := U.part(parent, mesh, m, pos, rot, scl)
	_parts.append(mi)
	return mi


func set_flash(on: bool) -> void:
	for p in _parts:
		if is_instance_valid(p):
			p.material_overlay = U.flash_mat() if on else null


# ------------------------------------------------------------------ lupo di cenere / lupo di brace
func _build_wolf(boss: bool) -> void:
	var fur := U.mat(Color(0.16, 0.14, 0.14), 0.95)
	var fur2 := U.mat(Color(0.26, 0.23, 0.22), 0.95)
	var ember := U.glow(Color(1.0, 0.4, 0.08), 2.4 if boss else 1.4)
	var eye := U.glow(Color(1.0, 0.75, 0.2), 4.0)
	body = U.pivot(self, Vector3(0, 0.72, 0), "Body")
	_p(body, U.box_mesh(Vector3(0.55, 0.5, 1.25)), fur, Vector3.ZERO)
	_p(body, U.box_mesh(Vector3(0.6, 0.55, 0.5)), fur2, Vector3(0, 0.06, -0.42))
	_p(body, U.box_mesh(Vector3(0.08, 0.06, 1.0)), ember, Vector3(0, 0.26, 0.05))
	_p(body, U.box_mesh(Vector3(0.58, 0.05, 0.08)), ember, Vector3(0, 0.1, 0.25), Vector3(0, 0, 10))
	_p(body, U.box_mesh(Vector3(0.58, 0.05, 0.08)), ember, Vector3(0, -0.05, -0.1), Vector3(0, 0, -12))
	head = U.pivot(body, Vector3(0, 0.22, -0.72), "Head")
	_p(head, U.box_mesh(Vector3(0.4, 0.36, 0.42)), fur2, Vector3.ZERO)
	_p(head, U.box_mesh(Vector3(0.24, 0.2, 0.36)), fur, Vector3(0, -0.06, -0.34))
	_p(head, U.box_mesh(Vector3(0.22, 0.05, 0.3)), ember, Vector3(0, -0.16, -0.36))   # fauci incandescenti
	_p(head, U.prism_mesh(Vector3(0.12, 0.2, 0.08)), fur, Vector3(0.12, 0.26, 0.05))
	_p(head, U.prism_mesh(Vector3(0.12, 0.2, 0.08)), fur, Vector3(-0.12, 0.26, 0.05))
	_p(head, U.box_mesh(Vector3(0.07, 0.05, 0.03)), eye, Vector3(0.11, 0.06, -0.22))
	_p(head, U.box_mesh(Vector3(0.07, 0.05, 0.03)), eye, Vector3(-0.11, 0.06, -0.22))
	for i in 4:
		var x := 0.2 if i % 2 == 0 else -0.2
		var z := -0.42 if i < 2 else 0.45
		var lg := U.pivot(body, Vector3(x, -0.15, z), "Leg%d" % i)
		_p(lg, U.box_mesh(Vector3(0.14, 0.62, 0.16)), fur, Vector3(0, -0.3, 0))
		_p(lg, U.box_mesh(Vector3(0.16, 0.08, 0.22)), fur2, Vector3(0, -0.6, -0.04))
		legs.append(lg)
	tail = U.pivot(body, Vector3(0, 0.12, 0.62), "Tail")
	_p(tail, U.box_mesh(Vector3(0.12, 0.12, 0.65)), fur2, Vector3(0, 0.05, 0.3), Vector3(25, 0, 0))
	_p(tail, U.box_mesh(Vector3(0.08, 0.08, 0.3)), ember, Vector3(0, 0.18, 0.58), Vector3(25, 0, 0))
	if boss:
		U.particles(body, Color(1.0, 0.45, 0.1), 40, 1.0, Vector3(0.3, 0.2, 0.6), Vector3.UP, 20.0, 0.12, Vector3(0, 2.0, 0), false, 1.0).position = Vector3(0, 0.3, 0)
		var l := OmniLight3D.new()
		l.light_color = Color(1.0, 0.45, 0.15)
		l.light_energy = 1.4
		l.omni_range = 5.0
		body.add_child(l)


# ------------------------------------------------------------------ salamandra di lava
func _build_imp() -> void:
	var skin := U.mat(Color(0.2, 0.08, 0.05), 0.8)
	var lava := U.glow(Color(1.0, 0.45, 0.05), 2.6)
	var eye := U.glow(Color(1.0, 0.95, 0.4), 4.0)
	body = U.pivot(self, Vector3(0, 0.55, 0), "Body")
	_p(body, U.sphere_mesh(0.42, 10), skin, Vector3.ZERO, Vector3.ZERO, Vector3(1, 0.85, 1.25))
	_p(body, U.sphere_mesh(0.3, 8), lava, Vector3(0, 0.08, 0.05), Vector3.ZERO, Vector3(1.1, 0.8, 1.2))
	head = U.pivot(body, Vector3(0, 0.25, -0.45), "Head")
	_p(head, U.sphere_mesh(0.26, 8), skin, Vector3.ZERO, Vector3.ZERO, Vector3(1, 0.8, 1.2))
	_p(head, U.box_mesh(Vector3(0.3, 0.06, 0.2)), lava, Vector3(0, -0.08, -0.2))
	_p(head, U.box_mesh(Vector3(0.06, 0.05, 0.03)), eye, Vector3(0.1, 0.08, -0.26))
	_p(head, U.box_mesh(Vector3(0.06, 0.05, 0.03)), eye, Vector3(-0.1, 0.08, -0.26))
	_p(head, U.prism_mesh(Vector3(0.08, 0.2, 0.08)), lava, Vector3(0, 0.25, 0.05))
	for i in 4:
		var x := 0.32 if i % 2 == 0 else -0.32
		var z := -0.22 if i < 2 else 0.25
		var lg := U.pivot(body, Vector3(x, -0.15, z))
		_p(lg, U.box_mesh(Vector3(0.12, 0.38, 0.12)), skin, Vector3(0, -0.18, 0), Vector3(0, 0, 25 if x > 0 else -25))
		legs.append(lg)
	tail = U.pivot(body, Vector3(0, 0, 0.5))
	_p(tail, U.cyl_mesh(0.03, 0.14, 0.7, 6), skin, Vector3(0, 0, 0.3), Vector3(80, 0, 0))
	_p(tail, U.sphere_mesh(0.09, 6), lava, Vector3(0, -0.05, 0.66))
	U.particles(body, Color(1.0, 0.5, 0.1), 10, 0.8, Vector3(0.2, 0.1, 0.3), Vector3.UP, 20.0, 0.07, Vector3(0, 1.5, 0), false, 0.6)


# ------------------------------------------------------------------ treant di carbone
func _build_treant() -> void:
	var bark := U.mat(Color(0.07, 0.06, 0.06), 0.95)
	var bark2 := U.mat(Color(0.14, 0.11, 0.09), 0.95)
	var ember := U.glow(Color(1.0, 0.35, 0.05), 2.2)
	var eye := U.glow(Color(1.0, 0.7, 0.15), 5.0)
	body = U.pivot(self, Vector3(0, 0, 0), "Body")
	_p(body, U.cyl_mesh(0.9, 1.4, 4.2, 9), bark, Vector3(0, 2.6, 0))
	_p(body, U.cyl_mesh(1.0, 0.8, 1.6, 9), bark2, Vector3(0, 5.3, 0))
	for i in 6:
		var a := TAU * i / 6.0
		_p(body, U.box_mesh(Vector3(0.35, 0.4, 1.6)), bark2, Vector3(cos(a) * 1.4, 0.25, sin(a) * 1.4), Vector3(-20, -rad_to_deg(a) + 90, 0))
	for i in 5:
		_p(body, U.box_mesh(Vector3(0.08, 1.2, 0.08)), ember, Vector3(randf_range(-0.6, 0.6), randf_range(1.6, 4.4), -0.95), Vector3(0, 0, randf_range(-30, 30)))
	core = _p(body, U.sphere_mesh(0.42, 10), U.glow(Color(1.0, 0.55, 0.1), 3.5), Vector3(0, 3.4, -0.85))
	head = U.pivot(body, Vector3(0, 6.0, 0), "Head")
	_p(head, U.box_mesh(Vector3(1.3, 0.9, 1.1)), bark, Vector3.ZERO)
	_p(head, U.box_mesh(Vector3(0.26, 0.14, 0.05)), eye, Vector3(0.32, 0.05, -0.56))
	_p(head, U.box_mesh(Vector3(0.26, 0.14, 0.05)), eye, Vector3(-0.32, 0.05, -0.56))
	_p(head, U.box_mesh(Vector3(0.7, 0.12, 0.05)), ember, Vector3(0, -0.28, -0.56))
	for i in 5:
		_p(head, U.cyl_mesh(0.04, 0.16, 1.8, 5), bark2, Vector3(randf_range(-0.6, 0.6), 1.1, randf_range(-0.4, 0.4)), Vector3(randf_range(-35, 35), 0, randf_range(-35, 35)))
	for side in [1, -1]:
		var a := U.pivot(body, Vector3(1.3 * side, 4.8, 0), "Arm")
		_p(a, U.cyl_mesh(0.22, 0.38, 3.4, 7), bark2, Vector3(0, -1.6, 0))
		_p(a, U.cyl_mesh(0.05, 0.18, 1.2, 5), bark, Vector3(0.3 * side, -3.4, -0.2), Vector3(30, 0, 25 * side))
		_p(a, U.cyl_mesh(0.05, 0.18, 1.2, 5), bark, Vector3(-0.2 * side, -3.5, -0.3), Vector3(35, 0, -20 * side))
		_p(a, U.box_mesh(Vector3(0.06, 1.4, 0.06)), ember, Vector3(0, -1.6, -0.3))
		arms.append(a)
	U.particles(body, Color(1.0, 0.4, 0.1), 30, 2.0, Vector3(1.0, 2.5, 1.0), Vector3.UP, 30.0, 0.1, Vector3(0, 1.0, 0), false, 0.6).position = Vector3(0, 3, 0)


# ------------------------------------------------------------------ golem d'armatura
func _build_golem() -> void:
	var iron := U.mat(Color(0.3, 0.29, 0.3), 0.5, Color.BLACK, 0.0, 0.7)
	var iron_d := U.mat(Color(0.16, 0.15, 0.16), 0.6, Color.BLACK, 0.0, 0.6)
	var rust := U.mat(Color(0.4, 0.2, 0.1), 0.85)
	var rune := U.glow(Color(0.35, 0.75, 1.0), 3.0)
	body = U.pivot(self, Vector3(0, 2.4, 0), "Body")
	_p(body, U.box_mesh(Vector3(2.4, 1.9, 1.4)), iron, Vector3(0, 0.6, 0))
	_p(body, U.box_mesh(Vector3(1.8, 0.8, 1.2)), iron_d, Vector3(0, -0.6, 0))
	_p(body, U.box_mesh(Vector3(2.5, 0.25, 1.5)), rust, Vector3(0, 0.1, 0))
	core = _p(body, U.box_mesh(Vector3(0.5, 0.5, 0.1)), rune, Vector3(0, 0.7, 0.72))   # placca runica sulla schiena
	_p(body, U.box_mesh(Vector3(0.6, 0.3, 0.08)), rune, Vector3(0, 0.9, -0.72))
	head = U.pivot(body, Vector3(0, 1.75, -0.1), "Head")
	_p(head, U.box_mesh(Vector3(0.8, 0.7, 0.8)), iron_d, Vector3.ZERO)
	_p(head, U.box_mesh(Vector3(0.55, 0.1, 0.05)), rune, Vector3(0, 0.05, -0.41))
	_p(head, U.prism_mesh(Vector3(0.9, 0.3, 0.85)), iron, Vector3(0, 0.5, 0))
	for side in [1, -1]:
		var a := U.pivot(body, Vector3(1.5 * side, 1.2, 0), "Arm")
		_p(a, U.sphere_mesh(0.55, 8), iron_d, Vector3.ZERO)
		_p(a, U.box_mesh(Vector3(0.7, 1.4, 0.7)), iron, Vector3(0, -0.9, 0))
		_p(a, U.box_mesh(Vector3(0.95, 0.95, 0.95)), iron_d, Vector3(0, -2.0, 0))
		_p(a, U.box_mesh(Vector3(0.1, 0.5, 0.1)), rune, Vector3(0, -0.9, -0.36))
		arms.append(a)
	for side in [1, -1]:
		var lg := U.pivot(body, Vector3(0.6 * side, -1.0, 0))
		_p(lg, U.box_mesh(Vector3(0.75, 1.4, 0.8)), iron, Vector3(0, -0.7, 0))
		_p(lg, U.box_mesh(Vector3(0.9, 0.3, 1.1)), iron_d, Vector3(0, -1.3, -0.1))
		legs.append(lg)


# ------------------------------------------------------------------ animazione
func _process(delta: float) -> void:
	var walk := clampf(speed / 5.0, 0.0, 1.5)
	_phase += delta * (3.0 + speed * 2.2)
	var sw := sin(_phase) * walk
	var e := 1.0 - pow(1.0 - clampf(t, 0.0, 1.0), 3.0)
	match kind:
		"wolf", "ember_wolf", "imp":
			for i in legs.size():
				var s := sw if (i == 0 or i == 3) else -sw
				legs[i].rotation_degrees.x = s * 40.0
			var lean := 0.0
			var hx := 0.0
			match pose:
				"windup":
					lean = -12.0 * e
					hx = -15.0 * e
				"strike":
					lean = 10.0
					hx = 20.0
				"stagger":
					lean = -20.0
				"dead":
					rotation_degrees.z = lerpf(rotation_degrees.z, 90.0, delta * 6.0)
			body.rotation_degrees.x = lerpf(body.rotation_degrees.x, lean, delta * 12.0)
			head.rotation_degrees.x = lerpf(head.rotation_degrees.x, hx + sin(_phase * 0.5) * 3.0, delta * 10.0)
			if tail:
				tail.rotation_degrees.y = sin(_phase * 1.3) * 18.0
			body.position.y = (0.72 if kind != "imp" else 0.55) + absf(sin(_phase)) * 0.06 * walk
		"treant":
			var a0 := 0.0
			var a1 := 0.0
			var lean2 := 0.0
			match pose:
				"windup":
					a0 = -120.0 * e
					a1 = -120.0 * e
					lean2 = -8.0 * e
				"strike":
					a0 = -10.0
					a1 = -10.0
					lean2 = 12.0
				"sweep":
					a0 = lerpf(-60, -90, e)
				"stagger":
					lean2 = -14.0
				"dead":
					lean2 = lerpf(body.rotation_degrees.x, 80.0, delta * 2.0)
				_:
					a0 = sin(_phase * 0.6) * 8.0
					a1 = -sin(_phase * 0.6) * 8.0
			arms[0].rotation_degrees.x = lerpf(arms[0].rotation_degrees.x, a0, delta * 10.0)
			arms[1].rotation_degrees.x = lerpf(arms[1].rotation_degrees.x, a1, delta * 10.0)
			body.rotation_degrees.x = lerpf(body.rotation_degrees.x, lean2, delta * 6.0)
			body.rotation_degrees.z = sin(_phase * 0.5) * 2.0 * walk
		"golem":
			for i in legs.size():
				legs[i].rotation_degrees.x = (sw if i == 0 else -sw) * 22.0
			var g0 := sin(_phase) * 12.0 * walk
			var g1 := -g0
			var lean3 := 0.0
			match pose:
				"windup":
					g0 = -150.0 * e
					g1 = -150.0 * e
					lean3 = -10.0 * e
				"strike":
					g0 = -20.0
					g1 = -20.0
					lean3 = 18.0
				"sweep":
					g0 = -80.0
					g1 = 0.0
				"stagger":
					lean3 = 25.0
					g0 = 30.0
					g1 = 30.0
				"dead":
					lean3 = 60.0
			arms[0].rotation_degrees.x = lerpf(arms[0].rotation_degrees.x, g0, delta * 9.0)
			arms[1].rotation_degrees.x = lerpf(arms[1].rotation_degrees.x, g1, delta * 9.0)
			body.rotation_degrees.x = lerpf(body.rotation_degrees.x, lean3, delta * 6.0)
			body.position.y = 2.4 + absf(sin(_phase)) * 0.12 * walk - (1.0 if pose == "dead" else 0.0)
