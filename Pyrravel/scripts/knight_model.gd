# Pyrravel – L'Ultimo Giuramento · modello 3D del cavaliere (Aldric e il Cavaliere Cinereo) con animazioni procedurali. © Roberto Di Flumeri
class_name KnightModel
extends Node3D

## Pose: idle, walk, run, attack1..3, heavy, spin, roll, block, drink, stagger, dead, climb, cast, fall
var pose := "idle"
var t := 0.0            # avanzamento della posa d'attacco (0..1)
var speed := 0.0        # velocità orizzontale per camminata/corsa
var has_torch := false

var hip: Node3D
var torso: Node3D
var head: Node3D
var rarm: Node3D
var larm: Node3D
var rleg: Node3D
var lleg: Node3D
var sword: Node3D
var blade: MeshInstance3D
var shield: Node3D
var torch: Node3D
var torch_light: OmniLight3D
var cape: MeshInstance3D
var _phase := 0.0
var _parts: Array[MeshInstance3D] = []


## style: "aldric", "dark" (Cavaliere Cinereo), "ghost" (spettro), "armor" (armatura vuota), "husk" (carbonide).
var style := "aldric"


func build(st := "aldric") -> void:
	style = st
	var dark := st == "dark"
	var steel := U.mat(Color(0.55, 0.56, 0.6), 0.35, Color.BLACK, 0.0, 0.8)
	var steel_d := U.mat(Color(0.32, 0.33, 0.36), 0.45, Color.BLACK, 0.0, 0.7)
	var cloth := U.mat(Color(0.55, 0.06, 0.06), 0.9)
	var leather := U.mat(Color(0.25, 0.15, 0.08), 0.9)
	var gold := U.mat(Color(0.85, 0.62, 0.2), 0.3, Color.BLACK, 0.0, 0.9)
	var blade_m := U.mat(Color(0.8, 0.82, 0.86), 0.2, Color.BLACK, 0.0, 1.0)
	if dark:
		steel = U.mat(Color(0.16, 0.15, 0.16), 0.5, Color.BLACK, 0.0, 0.6)
		steel_d = U.mat(Color(0.1, 0.09, 0.1), 0.6, Color.BLACK, 0.0, 0.5)
		cloth = U.mat(Color(0.35, 0.33, 0.32), 0.95)
		gold = U.mat(Color(0.9, 0.3, 0.08), 0.4, Color(1, 0.35, 0.05), 1.2)
		blade_m = U.glow(Color(1.0, 0.42, 0.1), 2.2)
	elif st == "ghost":
		steel = U.glow(Color(0.45, 0.85, 1.0, 0.45), 0.9)
		steel_d = U.glow(Color(0.3, 0.6, 0.9, 0.35), 0.7)
		cloth = U.glow(Color(0.5, 0.9, 1.0, 0.3), 0.6)
		leather = steel_d
		gold = U.glow(Color(0.7, 1.0, 1.0, 0.6), 1.2)
		blade_m = U.glow(Color(0.7, 0.95, 1.0, 0.7), 1.5)
	elif st == "armor":
		steel = U.mat(Color(0.42, 0.34, 0.28), 0.6, Color.BLACK, 0.0, 0.6)
		steel_d = U.mat(Color(0.26, 0.21, 0.18), 0.7, Color.BLACK, 0.0, 0.5)
		cloth = U.mat(Color(0.2, 0.18, 0.25), 0.95)
		gold = U.mat(Color(0.5, 0.45, 0.3), 0.5, Color.BLACK, 0.0, 0.7)
		blade_m = U.mat(Color(0.5, 0.45, 0.42), 0.5, Color.BLACK, 0.0, 0.8)
	elif st == "husk":
		steel = U.mat(Color(0.08, 0.07, 0.07), 0.95)
		steel_d = U.mat(Color(0.12, 0.1, 0.09), 0.95)
		cloth = U.glow(Color(1.0, 0.35, 0.05), 1.6)
		leather = steel_d
		gold = U.glow(Color(1.0, 0.5, 0.1), 2.0)

	hip = U.pivot(self, Vector3(0, 0.95, 0), "Hip")
	torso = U.pivot(hip, Vector3(0, 0.05, 0), "Torso")
	_p(torso, U.box_mesh(Vector3(0.56, 0.62, 0.34)), steel, Vector3(0, 0.33, 0))
	_p(torso, U.box_mesh(Vector3(0.6, 0.18, 0.38)), steel_d, Vector3(0, 0.02, 0))
	_p(torso, U.box_mesh(Vector3(0.36, 0.5, 0.05)), cloth, Vector3(0, 0.1, -0.19))   # tabarro
	_p(torso, U.box_mesh(Vector3(0.12, 0.12, 0.04)), gold, Vector3(0, 0.42, -0.2))  # stemma
	_p(torso, U.sphere_mesh(0.16, 8), steel_d, Vector3(0.36, 0.58, 0), Vector3.ZERO, Vector3(1, 0.8, 1))
	_p(torso, U.sphere_mesh(0.16, 8), steel_d, Vector3(-0.36, 0.58, 0), Vector3.ZERO, Vector3(1, 0.8, 1))
	cape = _p(torso, U.box_mesh(Vector3(0.62, 1.0, 0.04)), cloth, Vector3(0, 0.12, 0.2), Vector3(8, 0, 0))

	head = U.pivot(torso, Vector3(0, 0.7, 0), "Head")
	_p(head, U.cyl_mesh(0.17, 0.19, 0.36, 10), steel, Vector3(0, 0.12, 0))
	_p(head, U.sphere_mesh(0.18, 10), steel, Vector3(0, 0.29, 0), Vector3.ZERO, Vector3(1, 0.7, 1))
	_p(head, U.box_mesh(Vector3(0.28, 0.04, 0.05)), U.mat(Color(0.02, 0.02, 0.02)), Vector3(0, 0.16, -0.17))
	_p(head, U.box_mesh(Vector3(0.04, 0.16, 0.05)), steel_d, Vector3(0, 0.08, -0.18))
	if st in ["aldric", "dark"]:
		var plume := _p(head, U.box_mesh(Vector3(0.06, 0.18, 0.4)), cloth, Vector3(0, 0.45, 0.08), Vector3(-15, 0, 0))
		plume.name = "Plume"
	if st in ["armor", "ghost", "husk"]:
		var eye_c := Color(0.4, 0.8, 1.0) if st != "husk" else Color(1.0, 0.5, 0.1)
		_p(head, U.box_mesh(Vector3(0.22, 0.035, 0.03)), U.glow(eye_c, 3.0), Vector3(0, 0.16, -0.19))

	# braccio destro con la spada
	rarm = U.pivot(torso, Vector3(0.38, 0.55, 0), "RArm")
	_p(rarm, U.box_mesh(Vector3(0.17, 0.62, 0.17)), steel, Vector3(0, -0.3, 0))
	_p(rarm, U.box_mesh(Vector3(0.19, 0.14, 0.19)), leather, Vector3(0, -0.62, 0))
	sword = U.pivot(rarm, Vector3(0, -0.64, 0), "Sword")
	_p(sword, U.box_mesh(Vector3(0.05, 0.24, 0.05)), leather, Vector3(0, 0, 0))
	_p(sword, U.box_mesh(Vector3(0.4, 0.06, 0.08)), gold, Vector3(0, -0.13, 0))
	blade = _p(sword, U.box_mesh(Vector3(0.08, 1.15, 0.025)), blade_m, Vector3(0, -0.72, 0))
	_p(sword, U.prism_mesh(Vector3(0.08, 0.14, 0.025)), blade_m, Vector3(0, -1.36, 0), Vector3(0, 0, 180))
	_p(sword, U.sphere_mesh(0.045, 6), gold, Vector3(0, 0.14, 0))
	sword.rotation_degrees = Vector3(-90, 0, 0)

	# braccio sinistro con lo scudo spezzato del maestro (o la torcia)
	larm = U.pivot(torso, Vector3(-0.38, 0.55, 0), "LArm")
	_p(larm, U.box_mesh(Vector3(0.17, 0.62, 0.17)), steel, Vector3(0, -0.3, 0))
	shield = U.pivot(larm, Vector3(-0.1, -0.42, -0.05), "Shield")
	var sh_m := U.mat(Color(0.42, 0.1, 0.08), 0.7) if not dark else U.mat(Color(0.12, 0.11, 0.11), 0.7)
	_p(shield, U.cyl_mesh(0.42, 0.42, 0.07, 7), sh_m, Vector3.ZERO, Vector3(0, 0, 90))
	_p(shield, U.cyl_mesh(0.44, 0.44, 0.05, 7), steel_d, Vector3(0.012, 0, 0), Vector3(0, 0, 90), Vector3(1, 1, 1))
	_p(shield, U.box_mesh(Vector3(0.09, 0.5, 0.1)), gold, Vector3(-0.05, 0, 0))
	if st == "aldric":
		# la crepa dello scudo spezzato
		_p(shield, U.box_mesh(Vector3(0.1, 0.5, 0.035)), U.mat(Color(0.03, 0.02, 0.02)), Vector3(-0.03, 0.12, 0.1), Vector3(0, 0, 0), Vector3(1, 1, 1)).rotation_degrees = Vector3(25, 0, 0)
	torch = U.pivot(larm, Vector3(0, -0.62, -0.05), "Torch")
	_p(torch, U.cyl_mesh(0.035, 0.03, 0.7, 6), leather, Vector3(0, 0, -0.2), Vector3(-80, 0, 0))
	_p(torch, U.sphere_mesh(0.1, 6), U.glow(Color(1.0, 0.55, 0.15), 3.0), Vector3(0, 0.06, -0.55))
	torch_light = OmniLight3D.new()
	torch_light.light_color = Color(1.0, 0.6, 0.3)
	torch_light.light_energy = 2.2
	torch_light.omni_range = 11.0
	torch_light.position = Vector3(0, 0.2, -0.55)
	torch.add_child(torch_light)
	U.particles(torch, Color(1.0, 0.5, 0.1), 14, 0.7, Vector3(0.05, 0.05, 0.05), Vector3.UP, 15.0, 0.07, Vector3(0, 1.5, 0), false, 0.8).position = Vector3(0, 0.1, -0.55)
	torch.visible = false

	# gambe
	rleg = U.pivot(hip, Vector3(0.15, 0.0, 0), "RLeg")
	_p(rleg, U.box_mesh(Vector3(0.2, 0.5, 0.22)), steel_d, Vector3(0, -0.25, 0))
	_p(rleg, U.box_mesh(Vector3(0.18, 0.45, 0.2)), steel, Vector3(0, -0.66, 0))
	_p(rleg, U.box_mesh(Vector3(0.2, 0.1, 0.3)), steel_d, Vector3(0, -0.9, -0.05))
	lleg = U.pivot(hip, Vector3(-0.15, 0.0, 0), "LLeg")
	_p(lleg, U.box_mesh(Vector3(0.2, 0.5, 0.22)), steel_d, Vector3(0, -0.25, 0))
	_p(lleg, U.box_mesh(Vector3(0.18, 0.45, 0.2)), steel, Vector3(0, -0.66, 0))
	_p(lleg, U.box_mesh(Vector3(0.2, 0.1, 0.3)), steel_d, Vector3(0, -0.9, -0.05))
	if st == "husk":
		sword.visible = false
		shield.visible = false
		# artigli di brace
		_p(rarm, U.box_mesh(Vector3(0.05, 0.3, 0.05)), gold, Vector3(0.05, -0.8, -0.05))
		_p(rarm, U.box_mesh(Vector3(0.05, 0.3, 0.05)), gold, Vector3(-0.05, -0.8, -0.05))
		_p(larm, U.box_mesh(Vector3(0.05, 0.3, 0.05)), gold, Vector3(0.05, -0.8, -0.05))
		_p(larm, U.box_mesh(Vector3(0.05, 0.3, 0.05)), gold, Vector3(-0.05, -0.8, -0.05))
	if st == "ghost":
		rleg.visible = false
		lleg.visible = false
		_p(hip, U.cyl_mesh(0.3, 0.05, 0.9, 8), cloth, Vector3(0, -0.4, 0))
	if st in ["ghost", "husk"]:
		for mi in _parts:
			mi.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF if st == "ghost" else GeometryInstance3D.SHADOW_CASTING_SETTING_ON


func _p(parent: Node3D, mesh: Mesh, m: Material, pos: Vector3, rot := Vector3.ZERO, scl := Vector3.ONE) -> MeshInstance3D:
	var mi := U.part(parent, mesh, m, pos, rot, scl)
	_parts.append(mi)
	return mi


func set_flash(on: bool) -> void:
	for p in _parts:
		if is_instance_valid(p):
			p.material_overlay = U.flash_mat() if on else null


func set_blade_glow(m: Material) -> void:
	blade.material_override = m


func set_torch(on: bool) -> void:
	has_torch = on
	torch.visible = on
	shield.visible = not on


## Rotazioni-obiettivo delle articolazioni per ogni posa; le pose d'attacco usano t (0..1).
func _process(delta: float) -> void:
	var walk := clampf(speed / 6.0, 0.0, 1.4)
	_phase += delta * (4.0 + speed * 1.6)
	var sw := sin(_phase) * walk
	var ra := Vector3(-25, 0, 8)      # braccio destro (spada pronta)
	var la := Vector3(-20, 0, -8)     # braccio sinistro (scudo)
	var rl := Vector3(sw * 38.0, 0, 0)
	var ll := Vector3(-sw * 38.0, 0, 0)
	var tor := Vector3(-walk * 6.0, 0, 0)
	var hd := Vector3.ZERO
	var hip_y := 0.95 + absf(sin(_phase)) * 0.05 * walk
	var body_rot := Vector3.ZERO
	var sword_rot := Vector3(-90, 0, 0)
	var e := _ease(t)
	match pose:
		"idle", "walk", "run":
			ra.x += -sw * 20.0
			la.x += sw * 20.0
			hip_y += sin(_phase * 0.5) * 0.01
		"attack1":   # fendente da destra a sinistra
			ra = Vector3(-85, lerpf(75, -80, e), 0)
			tor = Vector3(0, lerpf(30, -35, e), 0)
			sword_rot = Vector3(-90, 0, lerpf(-40, 40, e))
		"attack2":   # rovescio
			ra = Vector3(-85, lerpf(-70, 80, e), 0)
			tor = Vector3(0, lerpf(-30, 35, e), 0)
			sword_rot = Vector3(-90, 0, lerpf(40, -40, e))
		"attack3":   # dall'alto
			ra = Vector3(lerpf(-190, -35, e), 0, 0)
			tor = Vector3(lerpf(-10, 22, e), 0, 0)
			sword_rot = Vector3(lerpf(-60, -100, e), 0, 0)
		"heavy":     # carica e grande colpo dall'alto
			var k := clampf(t / 0.55, 0.0, 1.0)
			var s := _ease(clampf((t - 0.55) / 0.25, 0.0, 1.0))
			ra = Vector3(lerpf(lerpf(-25, -200, k), -25, s), 0, 0)
			la = Vector3(lerpf(lerpf(-20, -150, k), -30, s), 0, 0)
			tor = Vector3(lerpf(lerpf(0, -18, k), 28, s), 0, 0)
			sword_rot = Vector3(-80, 0, 0)
			hip_y -= s * 0.12
		"spin":
			ra = Vector3(-90, -10, 0)
			la = Vector3(-60, 0, -30)
			sword_rot = Vector3(-90, 0, 50)
		"roll":
			body_rot = Vector3(-360.0 * e, 0, 0)
			hip_y = 0.6
			ra = Vector3(-60, 0, 0)
			la = Vector3(-60, 0, 0)
			rl = Vector3(-70, 0, 0)
			ll = Vector3(-70, 0, 0)
		"block":
			la = Vector3(-80, -35, -10)
			ra = Vector3(-45, 0, 12)
			tor = Vector3(5, 8, 0)
			hip_y -= 0.05
		"drink":
			ra = Vector3(-150, 40, 0)
			hd = Vector3(-25, 0, 0)
		"stagger":
			tor = Vector3(-22, 0, 0)
			ra = Vector3(20, 0, 30)
			la = Vector3(20, 0, -30)
		"cast":
			ra = Vector3(-170, 0, 10)
			la = Vector3(-170, 0, -10)
			hd = Vector3(-20, 0, 0)
		"climb":
			var c := sin(_phase * 1.5)
			ra = Vector3(-160 + c * 25.0, 0, 0)
			la = Vector3(-160 - c * 25.0, 0, 0)
			rl = Vector3(-30 - c * 25.0, 0, 0)
			ll = Vector3(-30 + c * 25.0, 0, 0)
		"fall":
			ra = Vector3(-60, 0, 40)
			la = Vector3(-60, 0, -40)
			rl = Vector3(-20, 0, 0)
			ll = Vector3(15, 0, 0)
		"dead":
			body_rot = Vector3(85, 0, 0)
			hip_y = 0.25
	if has_torch and pose in ["idle", "walk", "run", "attack1", "attack2", "attack3", "heavy"]:
		la = Vector3(-70, 0, -10)
	var fast := pose.begins_with("attack") or pose in ["heavy", "roll", "spin"]
	var k2 := 1.0 if fast else clampf(delta * 14.0, 0.0, 1.0)
	_lerp_rot(rarm, ra, k2)
	_lerp_rot(larm, la, k2)
	_lerp_rot(rleg, rl, k2)
	_lerp_rot(lleg, ll, k2)
	_lerp_rot(torso, tor, k2)
	_lerp_rot(head, hd, k2)
	_lerp_rot(sword, sword_rot, k2)
	hip.position.y = lerpf(hip.position.y, hip_y, k2 if fast else clampf(delta * 12.0, 0.0, 1.0))
	hip.rotation_degrees = body_rot if fast or pose == "dead" else hip.rotation_degrees.lerp(body_rot, k2)
	cape.rotation_degrees.x = 8.0 + walk * 22.0 + sin(_phase * 0.7) * 3.0


func _lerp_rot(n: Node3D, target: Vector3, k: float) -> void:
	n.rotation_degrees = n.rotation_degrees.lerp(target, k)


func _ease(x: float) -> float:
	return 1.0 - pow(1.0 - clampf(x, 0.0, 1.0), 3.0)
