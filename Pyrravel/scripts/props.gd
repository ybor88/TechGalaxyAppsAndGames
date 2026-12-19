# Pyrravel – L'Ultimo Giuramento · elementi del mondo: altari, personaggi, leve, cancelli, piattaforme, trappole, lava, baliste. © Roberto Di Flumeri
class_name Props
extends RefCounted


## Base degli oggetti con cui si interagisce (tasto E).
class Interactable extends Node3D:
	var prompt := "Interagisci"
	var enabled := true
	var on_use: Callable

	func _ready() -> void:
		add_to_group("interactable")

	func can_interact() -> bool:
		return enabled

	func interact(_p: Player) -> void:
		if on_use.is_valid():
			on_use.call()


## Altare di Fra' Odone: checkpoint, salva la partita, ricarica pozioni e salute.
class Altar extends Interactable:
	var flame: OmniLight3D
	var lit := false

	func _ready() -> void:
		super._ready()
		prompt = "Prega all'altare (salva)"
		var stone := U.mat(Color(0.35, 0.33, 0.32), 0.9)
		U.solid_box(self, Vector3(1.6, 0.4, 1.2), Vector3(0, 0.2, 0), stone)
		U.solid_box(self, Vector3(1.1, 0.8, 0.8), Vector3(0, 0.8, 0), stone)
		U.part(self, U.box_mesh(Vector3(1.3, 0.12, 0.95)), U.mat(Color(0.45, 0.42, 0.4), 0.85), Vector3(0, 1.26, 0))
		U.part(self, U.box_mesh(Vector3(0.7, 0.35, 0.04)), U.glow(Color(0.5, 0.8, 1.0), 1.8), Vector3(0, 0.85, -0.42))
		U.part(self, U.cyl_mesh(0.18, 0.22, 0.12, 8), U.mat(Color(0.6, 0.5, 0.3), 0.4, Color.BLACK, 0.0, 0.8), Vector3(0, 1.38, 0))
		flame = OmniLight3D.new()
		flame.light_color = Color(0.55, 0.8, 1.0)
		flame.light_energy = 0.6
		flame.omni_range = 7.0
		flame.position = Vector3(0, 1.8, 0)
		add_child(flame)

	func interact(p: Player) -> void:
		var first := not lit
		lit = true
		flame.light_energy = 2.2
		flame.light_color = Color(1.0, 0.75, 0.4)
		if first:
			U.particles(self, Color(1.0, 0.7, 0.3), 20, 1.2, Vector3(0.1, 0.05, 0.1), Vector3.UP, 10.0, 0.1, Vector3(0, 1.2, 0), false, 0.6).position = Vector3(0, 1.45, 0)
		p.hp = p.max_hp
		p.potions = int(Game.data["potions_max"])
		p.stamina = Player.STAMINA_MAX
		if Game.level:
			Game.level.checkpoint = global_position + global_transform.basis.z * 1.8 + Vector3(0, 0.2, 0)
		Game.save_game()
		Sfx.play("altar")
		if Game.hud:
			Game.hud.toast("Partita salvata · salute e fiaschette ricaricate")
		if on_use.is_valid():
			on_use.call()


## Personaggio che parla (Sera, Fra' Odone…).
class Npc extends Interactable:
	var who := "Sera"
	var look := "sera"
	var lines: Array = []
	var after: Callable
	var talked := false

	func setup(name_: String, style: String, dialog: Array, prompt_: String) -> Npc:
		who = name_
		look = style
		lines = dialog
		prompt = prompt_
		return self

	func _ready() -> void:
		super._ready()
		var robe := U.mat(Color(0.3, 0.2, 0.12), 0.95)
		var skin := U.mat(Color(0.85, 0.65, 0.5), 0.8)
		var hair := U.mat(Color(0.55, 0.2, 0.08), 0.9)
		if look == "odone":
			robe = U.mat(Color(0.32, 0.28, 0.22), 0.95)
			hair = U.mat(Color(0.8, 0.8, 0.78), 0.9)
		U.part(self, U.cyl_mesh(0.2, 0.42, 1.3, 9), robe, Vector3(0, 0.65, 0))
		U.part(self, U.cyl_mesh(0.16, 0.24, 0.5, 8), robe, Vector3(0, 1.45, 0))
		U.part(self, U.sphere_mesh(0.17, 10), skin, Vector3(0, 1.85, 0))
		if look == "odone":
			U.part(self, U.sphere_mesh(0.21, 10), robe, Vector3(0, 1.9, 0.04), Vector3.ZERO, Vector3(1, 1.05, 1))
			U.part(self, U.box_mesh(Vector3(0.18, 0.2, 0.08)), hair, Vector3(0, 1.72, -0.14))
			U.part(self, U.cyl_mesh(0.03, 0.03, 1.8, 5), U.mat(Color(0.35, 0.22, 0.1)), Vector3(0.35, 0.9, -0.1))
		else:
			U.part(self, U.sphere_mesh(0.18, 10), hair, Vector3(0, 1.92, 0.04), Vector3.ZERO, Vector3(1, 0.8, 1))
			U.part(self, U.box_mesh(Vector3(0.14, 0.4, 0.1)), hair, Vector3(0, 1.7, 0.16))
			U.part(self, U.box_mesh(Vector3(0.45, 0.5, 0.05)), U.mat(Color(0.2, 0.12, 0.08), 0.9), Vector3(0, 1.0, -0.22))   # grembiule
			U.part(self, U.cyl_mesh(0.03, 0.03, 0.5, 5), U.mat(Color(0.3, 0.2, 0.1)), Vector3(0.33, 0.95, -0.1), Vector3(0, 0, 20))
			U.part(self, U.box_mesh(Vector3(0.22, 0.12, 0.12)), U.mat(Color(0.3, 0.3, 0.32), 0.4, Color.BLACK, 0.0, 0.8), Vector3(0.42, 1.2, -0.1))   # martello
			# fucina accanto a Sera
			var forge := Node3D.new()
			add_child(forge)
			forge.position = Vector3(1.6, 0, 0.2)
			U.solid_box(forge, Vector3(1.0, 0.9, 1.0), Vector3(0, 0.45, 0), U.mat(Color(0.25, 0.22, 0.2), 0.9))
			U.part(forge, U.box_mesh(Vector3(0.7, 0.1, 0.7)), U.glow(Color(1.0, 0.45, 0.1), 2.5), Vector3(0, 0.92, 0))
			U.particles(forge, Color(1.0, 0.5, 0.1), 16, 1.0, Vector3(0.3, 0.05, 0.3), Vector3.UP, 15.0, 0.07, Vector3(0, 1.5, 0), false, 0.8).position = Vector3(0, 1.0, 0)
			var fl := OmniLight3D.new()
			fl.light_color = Color(1.0, 0.5, 0.2)
			fl.light_energy = 1.8
			fl.omni_range = 6.0
			fl.position = Vector3(0, 1.4, 0)
			forge.add_child(fl)
			U.part(forge, U.box_mesh(Vector3(0.6, 0.35, 0.3)), U.mat(Color(0.2, 0.2, 0.22), 0.4, Color.BLACK, 0.0, 0.9), Vector3(-0.9, 0.55, 0.3))   # incudine

	func interact(_p: Player) -> void:
		if Game.player:
			var d := U.flat_dir(global_position, Game.player.global_position)
			rotation.y = atan2(-d.x, -d.z) + PI
		if not talked and not lines.is_empty():
			talked = true
			Game.hud.show_dialog(lines, after if after.is_valid() else Callable())
		elif after.is_valid():
			after.call()
		elif not lines.is_empty():
			Game.hud.show_dialog([lines[lines.size() - 1]])


## Leva: apre cancelli o attiva meccanismi.
class Lever extends Interactable:
	var handle: Node3D
	var used := false

	func _ready() -> void:
		super._ready()
		prompt = "Tira la leva"
		U.solid_box(self, Vector3(0.6, 1.0, 0.4), Vector3(0, 0.5, 0), U.mat(Color(0.3, 0.28, 0.27), 0.9))
		handle = U.pivot(self, Vector3(0, 1.0, 0))
		U.part(handle, U.cyl_mesh(0.04, 0.04, 0.8, 6), U.mat(Color(0.35, 0.33, 0.33), 0.4, Color.BLACK, 0.0, 0.8), Vector3(0, 0.4, 0))
		U.part(handle, U.sphere_mesh(0.08, 6), U.mat(Color(0.6, 0.1, 0.08)), Vector3(0, 0.8, 0))
		handle.rotation_degrees.x = -40.0

	func can_interact() -> bool:
		return enabled and not used

	func interact(_p: Player) -> void:
		used = true
		var tw := create_tween()
		tw.tween_property(handle, "rotation_degrees:x", 40.0, 0.4)
		Sfx.play("gate", -4.0, 1.4)
		super.interact(_p)


## Cancello o saracinesca che si apre (sale).
class Gate extends Node3D:
	var size := Vector3(4, 4, 0.4)
	var body: StaticBody3D
	var opened := false

	func setup(s: Vector3) -> Gate:
		size = s
		return self

	func _ready() -> void:
		body = StaticBody3D.new()
		body.collision_layer = U.LAYER_WORLD
		add_child(body)
		var cs := CollisionShape3D.new()
		var sh := BoxShape3D.new()
		sh.size = size
		cs.shape = sh
		cs.position = Vector3(0, size.y * 0.5, 0)
		body.add_child(cs)
		var iron := U.mat(Color(0.2, 0.19, 0.2), 0.5, Color.BLACK, 0.0, 0.7)
		var n := int(size.x / 0.45)
		for i in n:
			U.part(body, U.box_mesh(Vector3(0.09, size.y, 0.09)), iron, Vector3(-size.x * 0.5 + 0.22 + i * 0.45, size.y * 0.5, 0))
		for j in 3:
			U.part(body, U.box_mesh(Vector3(size.x, 0.12, 0.14)), iron, Vector3(0, size.y * (0.2 + 0.3 * j), 0))

	## Parte già aperto (cancelli dei boss: si chiudono alle tue spalle).
	func start_open() -> void:
		opened = true
		body.position.y = size.y + 0.2

	func open() -> void:
		if opened:
			return
		opened = true
		Sfx.play("gate")
		var tw := create_tween()
		tw.tween_property(body, "position:y", size.y + 0.2, 1.6).set_trans(Tween.TRANS_SINE)

	func close() -> void:
		if not opened and body.position.y == 0.0:
			return
		opened = false
		Sfx.play("gate", 0.0, 1.3)
		var tw := create_tween()
		tw.tween_property(body, "position:y", 0.0, 0.6)


## Parete con rampicanti: ci si arrampica premendo Salta davanti.
class ClimbWall extends Node3D:
	var size := Vector3(3, 6, 0.6)

	func setup(s: Vector3) -> ClimbWall:
		size = s
		return self

	func _ready() -> void:
		add_to_group("climbable")
		U.solid_box(self, size, Vector3(0, size.y * 0.5, 0), U.mat(Color(0.22, 0.2, 0.19), 0.95))
		var vine := U.mat(Color(0.12, 0.16, 0.08), 0.95)
		var n := int(size.x / 0.5)
		for i in n:
			var x := -size.x * 0.5 + 0.25 + i * 0.5
			U.part(self, U.box_mesh(Vector3(0.07, size.y * randf_range(0.8, 1.0), 0.06)), vine, Vector3(x, size.y * 0.5, size.z * 0.5 + 0.03), Vector3(0, 0, randf_range(-6, 6)))
		for j in int(size.y / 0.8):
			U.part(self, U.box_mesh(Vector3(size.x * 0.9, 0.05, 0.06)), vine, Vector3(0, 0.4 + j * 0.8, size.z * 0.5 + 0.04), Vector3(0, 0, randf_range(-5, 5)))

	func normal() -> Vector3:
		return global_transform.basis.z.normalized()

	func top_y() -> float:
		return global_position.y + size.y

	func can_grab(pos: Vector3, fwd: Vector3) -> bool:
		var local := to_local(pos)
		if absf(local.x) > size.x * 0.5 + 0.2:
			return false
		var front := local.z - size.z * 0.5
		if front < -0.1 or front > 1.1:
			return false
		if pos.y > top_y() - 0.8 or pos.y < global_position.y - 1.0:
			return false
		return fwd.dot(-normal()) > 0.4

	func top_point(pos: Vector3) -> Vector3:
		var local := to_local(pos)
		return to_global(Vector3(clampf(local.x, -size.x * 0.5 + 0.4, size.x * 0.5 - 0.4), size.y + 0.15, size.z * 0.5 - 0.9))


## Piattaforma mobile (avanti e indietro tra due punti).
class MovingPlatform extends AnimatableBody3D:
	var a := Vector3.ZERO
	var b := Vector3.ZERO
	var period := 4.0
	var size := Vector3(3, 0.5, 3)
	var phase := 0.0
	var _t := 0.0
	var mat_: Material

	func setup(from: Vector3, to: Vector3, per: float, s: Vector3, m: Material, ph := 0.0) -> MovingPlatform:
		a = from
		b = to
		period = per
		size = s
		mat_ = m
		phase = ph
		return self

	func _ready() -> void:
		collision_layer = U.LAYER_WORLD
		sync_to_physics = true
		var cs := CollisionShape3D.new()
		var sh := BoxShape3D.new()
		sh.size = size
		cs.shape = sh
		add_child(cs)
		U.part(self, U.box_mesh(size), mat_)
		U.part(self, U.box_mesh(Vector3(size.x * 0.9, 0.08, size.z * 0.9)), U.glow(Color(1.0, 0.4, 0.05), 1.2), Vector3(0, -size.y * 0.5 - 0.03, 0))
		global_position = a

	func _physics_process(delta: float) -> void:
		_t += delta
		var k := 0.5 - 0.5 * cos((_t / period + phase) * TAU)
		global_position = a.lerp(b, k)


## Piastre con spuntoni che salgono a ritmo.
class SpikeTrap extends Node3D:
	var size := Vector3(3, 0.1, 3)
	var period := 2.4
	var offset := 0.0
	var spikes: Node3D
	var _t := 0.0
	var _hit := false

	func setup(s: Vector3, per := 2.4, off := 0.0) -> SpikeTrap:
		size = s
		period = per
		offset = off
		return self

	func _ready() -> void:
		U.part(self, U.box_mesh(Vector3(size.x, 0.06, size.z)), U.mat(Color(0.18, 0.16, 0.16), 0.6, Color.BLACK, 0.0, 0.5), Vector3(0, 0.03, 0))
		spikes = Node3D.new()
		add_child(spikes)
		var iron := U.mat(Color(0.5, 0.48, 0.48), 0.3, Color.BLACK, 0.0, 0.9)
		var nx := int(size.x / 0.5)
		var nz := int(size.z / 0.5)
		for i in nx:
			for j in nz:
				U.part(spikes, U.cyl_mesh(0.0, 0.09, 0.6, 5), iron, Vector3(-size.x * 0.5 + 0.25 + i * 0.5, 0.3, -size.z * 0.5 + 0.25 + j * 0.5))
		spikes.position.y = -0.62

	func _physics_process(delta: float) -> void:
		_t += delta
		var ph := fposmod(_t / period + offset, 1.0)
		var up := ph > 0.55 and ph < 0.85
		var warn := ph > 0.42 and ph <= 0.55
		spikes.position.y = lerpf(spikes.position.y, 0.0 if up else (-0.5 if warn else -0.62), clampf(delta * (25.0 if up else 8.0), 0.0, 1.0))
		if not up:
			_hit = false
			return
		var p := Game.player as Player
		if p and not _hit and p.is_alive():
			var l := to_local(p.global_position)
			if absf(l.x) < size.x * 0.5 and absf(l.z) < size.z * 0.5 and l.y < 0.8:
				_hit = true
				p.take_hit(22.0, p.global_position + Vector3(0, -1, 0), "phys", true, null)


## Lama oscillante appesa (pendolo).
class SwingBlade extends Node3D:
	var length := 4.0
	var period := 2.6
	var offset := 0.0
	var arm: Node3D
	var _t := 0.0
	var _cool := 0.0

	func setup(len: float, per := 2.6, off := 0.0) -> SwingBlade:
		length = len
		period = per
		offset = off
		return self

	func _ready() -> void:
		arm = U.pivot(self, Vector3.ZERO)
		var iron := U.mat(Color(0.3, 0.29, 0.3), 0.4, Color.BLACK, 0.0, 0.8)
		U.part(arm, U.cyl_mesh(0.05, 0.05, length, 6), iron, Vector3(0, -length * 0.5, 0))
		var blade := U.part(arm, U.cyl_mesh(1.1, 1.1, 0.06, 16), U.mat(Color(0.7, 0.7, 0.72), 0.2, Color.BLACK, 0.0, 1.0), Vector3(0, -length, 0), Vector3(0, 0, 90), Vector3(1, 1, 1))
		blade.scale = Vector3(1, 1, 0.5)

	func _physics_process(delta: float) -> void:
		_t += delta
		_cool -= delta
		arm.rotation.z = sin((_t / period + offset) * TAU) * deg_to_rad(65.0)
		var tip := arm.global_transform * Vector3(0, -length, 0)
		var p := Game.player as Player
		if p and _cool <= 0.0 and p.is_alive() and tip.distance_to(p.global_position + Vector3(0, 1.0, 0)) < 1.25:
			_cool = 0.8
			p.take_hit(24.0, tip, "phys", true, null)


## Getto di fuoco dal terreno, a intervalli.
class FireJet extends Node3D:
	var period := 3.0
	var offset := 0.0
	var radius := 1.0
	var emitter: CPUParticles3D
	var _t := 0.0
	var _cool := 0.0
	var vent: MeshInstance3D

	func setup(per := 3.0, off := 0.0, r := 1.0) -> FireJet:
		period = per
		offset = off
		radius = r
		return self

	func _ready() -> void:
		vent = U.part(self, U.cyl_mesh(radius * 0.7, radius * 0.8, 0.12, 10), U.glow(Color(0.6, 0.2, 0.05), 1.0), Vector3(0, 0.06, 0))
		emitter = U.particles(self, Color(1.0, 0.5, 0.12), 60, 0.9, Vector3(radius * 0.4, 0.1, radius * 0.4), Vector3.UP, 8.0, 0.5, Vector3.ZERO, false, 7.0)
		emitter.emitting = false

	func _physics_process(delta: float) -> void:
		_t += delta
		_cool -= delta
		var ph := fposmod(_t / period + offset, 1.0)
		var on := ph > 0.6 and ph < 0.9
		emitter.emitting = on
		vent.material_override = U.glow(Color(1.0, 0.45, 0.1), 2.5) if ph > 0.45 else U.glow(Color(0.6, 0.2, 0.05), 1.0)
		if not on:
			return
		var p := Game.player as Player
		if p and _cool <= 0.0 and p.is_alive():
			var l := p.global_position - global_position
			if Vector2(l.x, l.z).length() < radius + 0.3 and l.y < 5.0 and l.y > -0.5:
				_cool = 0.45
				p.take_hit(14.0, global_position, "fire", true, null)


## Lago o fiume di lava: brucia chi ci cade dentro. Il livello può farlo salire.
class LavaZone extends Node3D:
	var size := Vector2(20, 20)
	var surface := 0.0
	var dps := 40.0
	var plane: MeshInstance3D
	var _cool := 0.0
	var _t := 0.0

	func setup(s: Vector2, dmg := 40.0) -> LavaZone:
		size = s
		dps = dmg
		return self

	func _ready() -> void:
		surface = global_position.y
		var pm := PlaneMesh.new()
		pm.size = size
		pm.subdivide_width = 0
		pm.subdivide_depth = 0
		plane = U.part(self, pm, U.glow(Color(0.85, 0.24, 0.03), 1.25))
		plane.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		var crust := U.part(self, pm, U.mat(Color(0.1, 0.04, 0.03, 0.7), 0.9), Vector3(0, 0.02, 0), Vector3(0, 45, 0), Vector3(0.6, 1, 0.6))
		crust.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		var n := int(size.x * size.y / 60.0) + 2
		for i in mini(n, 10):
			var l := OmniLight3D.new()
			l.light_color = Color(1.0, 0.4, 0.1)
			l.light_energy = 1.4
			l.omni_range = 9.0
			l.position = Vector3(randf_range(-size.x, size.x) * 0.4, 1.0, randf_range(-size.y, size.y) * 0.4)
			add_child(l)
		var em := U.particles(self, Color(1.0, 0.5, 0.1), mini(80, int(size.x * size.y / 8.0) + 10), 2.0, Vector3(size.x * 0.5, 0.1, size.y * 0.5), Vector3.UP, 20.0, 0.1, Vector3(0, 1.0, 0), false, 1.5)
		em.position.y = 0.1

	func set_surface(y: float) -> void:
		surface = y
		global_position.y = y

	func _physics_process(delta: float) -> void:
		_t += delta
		_cool -= delta
		plane.position.y = sin(_t * 0.8) * 0.04
		var p := Game.player as Player
		if p == null or not p.is_alive() or _cool > 0.0:
			return
		var l := p.global_position - global_position
		if absf(l.x) < size.x * 0.5 and absf(l.z) < size.y * 0.5 and l.y < 0.35:
			_cool = 0.3
			p.take_hit(dps * 0.3, p.global_position + Vector3(0, -1, 0), "lava", true, null)
			if l.y < -0.6:
				p.velocity.y = 9.0


## Colata di lava che attraversa il sentiero a intervalli: prima si illumina, poi scorre.
class LavaFlow extends Node3D:
	var size := Vector2(4, 14)
	var period := 6.0
	var offset := 0.0
	var plane: MeshInstance3D
	var emitter: CPUParticles3D
	var _t := 0.0
	var _cool := 0.0

	func setup(s: Vector2, per := 6.0, off := 0.0) -> LavaFlow:
		size = s
		period = per
		offset = off
		return self

	func _ready() -> void:
		var pm := PlaneMesh.new()
		pm.size = size
		U.part(self, pm, U.mat(Color(0.1, 0.05, 0.04), 0.95), Vector3(0, 0.01, 0))
		plane = U.part(self, pm, U.glow(Color(1.0, 0.38, 0.05), 2.4), Vector3(0, 0.06, 0))
		plane.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		emitter = U.particles(self, Color(1.0, 0.5, 0.1), 50, 1.0, Vector3(size.x * 0.5, 0.1, size.y * 0.5), Vector3.UP, 25.0, 0.14, Vector3(0, 2, 0), false, 2.0)

	func _physics_process(delta: float) -> void:
		_t += delta
		_cool -= delta
		var ph := fposmod(_t / period + offset, 1.0)
		var on := ph > 0.55
		var warn := ph > 0.38 and not on
		plane.visible = on or (warn and int(_t * 8.0) % 2 == 0)
		plane.scale = Vector3(1, 1, 1) if on else Vector3(1, 1, 0.15)
		emitter.emitting = on
		if not on:
			return
		var p := Game.player as Player
		if p and _cool <= 0.0 and p.is_alive():
			var l := to_local(p.global_position)
			if absf(l.x) < size.x * 0.5 and absf(l.z) < size.y * 0.5 and l.y < 0.5:
				_cool = 0.35
				p.take_hit(16.0, p.global_position + Vector3(0, -1, 0), "fire", true, null)


## Braciere da accendere con la torcia (enigmi della foresta).
class Brazier extends Interactable:
	var lit := false
	var light: OmniLight3D
	var fire: CPUParticles3D

	func _ready() -> void:
		super._ready()
		prompt = "Accendi il braciere (serve la torcia)"
		var iron := U.mat(Color(0.2, 0.19, 0.19), 0.5, Color.BLACK, 0.0, 0.7)
		U.solid_cyl(self, 0.18, 1.2, Vector3(0, 0.6, 0), iron, 8)
		U.part(self, U.cyl_mesh(0.5, 0.25, 0.4, 10), iron, Vector3(0, 1.35, 0))
		light = OmniLight3D.new()
		light.light_color = Color(1.0, 0.55, 0.2)
		light.light_energy = 0.0
		light.omni_range = 9.0
		light.position = Vector3(0, 2.0, 0)
		add_child(light)
		fire = U.particles(self, Color(1.0, 0.5, 0.12), 30, 0.8, Vector3(0.25, 0.05, 0.25), Vector3.UP, 12.0, 0.22, Vector3(0, 2.0, 0), false, 1.2)
		fire.position = Vector3(0, 1.5, 0)
		fire.emitting = false

	func can_interact() -> bool:
		return not lit

	func interact(p: Player) -> void:
		if not p.torch_on:
			Game.hud.hint("Serve una torcia accesa (tasto T).", 2.0)
			return
		lit = true
		light.light_energy = 2.5
		fire.emitting = true
		Sfx.play("fire", -4.0, 1.2)
		super.interact(p)


## Rovi neri che si bruciano con la torcia.
class Thorns extends Interactable:
	var size := Vector3(4, 2.5, 1)
	var body: StaticBody3D

	func setup(s: Vector3) -> Thorns:
		size = s
		return self

	func _ready() -> void:
		super._ready()
		prompt = "Brucia i rovi (serve la torcia)"
		body = U.wall(self, size, Vector3(0, size.y * 0.5, 0))
		var thorn := U.mat(Color(0.06, 0.05, 0.05), 0.95)
		for i in int(size.x * 6):
			U.part(body, U.cyl_mesh(0.0, 0.07, randf_range(1.0, 2.4), 4), thorn, Vector3(randf_range(-size.x, size.x) * 0.5, randf_range(0.2, size.y) - size.y * 0.5, randf_range(-size.z, size.z) * 0.5), Vector3(randf_range(-70, 70), randf_range(0, 180), randf_range(-70, 70)))

	func interact(p: Player) -> void:
		if not p.torch_on:
			Game.hud.hint("I rovi sono troppo fitti: bruciali con una torcia accesa (tasto T).", 2.5)
			return
		enabled = false
		Sfx.play("fire")
		U.burst(get_parent(), global_position + Vector3(0, 1, 0), Color(1.0, 0.5, 0.1), 50, 4.0, 0.15)
		var tw := create_tween()
		tw.tween_property(self, "scale", Vector3(1, 0.05, 1), 1.0)
		tw.tween_callback(queue_free)
		super.interact(p)


## Balista: con il drago in volo, spara un dardo enorme verso di lui.
class Ballista extends Interactable:
	var ready_t := 0.0
	var top: Node3D
	var can_fire: Callable
	var on_fire: Callable

	func _ready() -> void:
		super._ready()
		prompt = "Usa la balista"
		var wood := U.mat(Color(0.3, 0.18, 0.09), 0.9)
		var iron := U.mat(Color(0.25, 0.24, 0.25), 0.5, Color.BLACK, 0.0, 0.7)
		U.solid_box(self, Vector3(1.4, 0.8, 1.4), Vector3(0, 0.4, 0), wood)
		top = U.pivot(self, Vector3(0, 1.0, 0))
		U.part(top, U.box_mesh(Vector3(0.35, 0.3, 2.6)), wood, Vector3.ZERO)
		U.part(top, U.box_mesh(Vector3(2.6, 0.15, 0.2)), wood, Vector3(0, 0.1, -0.9), Vector3(0, 0, 0))
		U.part(top, U.cyl_mesh(0.05, 0.05, 2.4, 6), iron, Vector3(0, 0.25, -0.2), Vector3(90, 0, 0))
		U.part(top, U.prism_mesh(Vector3(0.2, 0.35, 0.2)), iron, Vector3(0, 0.25, -1.5), Vector3(-90, 0, 0))

	func _process(delta: float) -> void:
		ready_t -= delta
		if Game.level and "dragon" in Game.level and Game.level.dragon:
			var d: Vector3 = Game.level.dragon.global_position + Vector3(0, 3, 0)
			var l := top.global_position
			if d.distance_to(l) > 1.0:
				top.look_at(d, Vector3.UP)

	func can_interact() -> bool:
		return enabled and ready_t <= 0.0 and (not can_fire.is_valid() or can_fire.call())

	func interact(_p: Player) -> void:
		ready_t = 5.0
		Sfx.play("bolt")
		if on_fire.is_valid():
			on_fire.call(top.global_position, -top.global_transform.basis.z)


## Portale d'uscita del livello.
class ExitPortal extends Node3D:
	var on_enter: Callable
	var used := false

	func _ready() -> void:
		var tm := TorusMesh.new()
		tm.inner_radius = 1.3
		tm.outer_radius = 1.6
		var ring := U.part(self, tm, U.glow(Color(1.0, 0.75, 0.35), 2.5), Vector3(0, 1.8, 0), Vector3(90, 0, 0))
		ring.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		var disc := U.part(self, U.cyl_mesh(1.3, 1.3, 0.02, 24), U.glow(Color(1.0, 0.6, 0.3, 0.35), 1.5), Vector3(0, 1.8, 0), Vector3(90, 0, 0))
		disc.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		U.particles(self, Color(1.0, 0.75, 0.4), 40, 1.5, Vector3(1.2, 1.2, 0.1), Vector3.UP, 30.0, 0.08, Vector3(0, 0.5, 0), false, 0.6).position = Vector3(0, 1.8, 0)
		var l := OmniLight3D.new()
		l.light_color = Color(1.0, 0.7, 0.4)
		l.light_energy = 3.0
		l.omni_range = 8.0
		l.position = Vector3(0, 1.8, 0)
		add_child(l)

	func _physics_process(_delta: float) -> void:
		var p := Game.player as Player
		if used or p == null or not p.is_alive():
			return
		if U.flat_dist(p.global_position, global_position) < 1.4 and absf(p.global_position.y - global_position.y) < 2.5:
			used = true
			Sfx.play("altar")
			if on_enter.is_valid():
				on_enter.call()
