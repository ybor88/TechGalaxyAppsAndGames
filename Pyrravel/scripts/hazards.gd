# Pyrravel – L'Ultimo Giuramento · proiettili e pericoli: palle di fuoco, onde d'urto, radici, onde di brace. © Roberto Di Flumeri
class_name Hazards
extends RefCounted


static func _player() -> Player:
	return Game.player as Player


## Palla di fuoco: si para con lo scudo (lo scudo ignifugo la blocca del tutto).
class Fireball extends Node3D:
	var dir := Vector3.FORWARD
	var speed := 12.0
	var dmg := 12.0
	var life := 4.0
	var homing := 0.0
	var radius := 0.35
	var target_dragon := false

	func setup(d: Vector3, spd: float, damage: float, size := 0.35, home := 0.0) -> Fireball:
		dir = d.normalized()
		speed = spd
		dmg = damage
		radius = size
		homing = home
		return self

	func _ready() -> void:
		var core := U.part(self, U.sphere_mesh(radius, 8), U.glow(Color(1.0, 0.55, 0.12), 4.0))
		core.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		var l := OmniLight3D.new()
		l.light_color = Color(1.0, 0.5, 0.15)
		l.light_energy = 2.0
		l.omni_range = 4.0
		add_child(l)
		U.particles(self, Color(1.0, 0.45, 0.1), 24, 0.45, Vector3(radius * 0.5, radius * 0.5, radius * 0.5), Vector3.UP, 180.0, radius * 0.7, Vector3.ZERO, false, 0.6)

	func _physics_process(delta: float) -> void:
		life -= delta
		var p := Hazards._player()
		if p and homing > 0.0 and p.is_alive():
			var want := (p.global_position + Vector3(0, 1.0, 0) - global_position).normalized()
			dir = dir.lerp(want, clampf(homing * delta, 0.0, 1.0)).normalized()
		var step := dir * speed * delta
		var space := get_world_3d().direct_space_state
		var q := PhysicsRayQueryParameters3D.create(global_position, global_position + step * 1.2, U.LAYER_WORLD)
		var hit := space.intersect_ray(q)
		global_position += step
		if dmg > 0.0 and p and p.is_alive() and global_position.distance_to(p.global_position + Vector3(0, 1.0, 0)) < radius + 0.55:
			p.take_hit(dmg, global_position - dir, "fire", false, null)
			_explode()
			return
		if not hit.is_empty() or life <= 0.0:
			_explode()

	func _explode() -> void:
		U.burst(get_parent(), global_position, Color(1.0, 0.5, 0.1), 22, 5.0, 0.14)
		Sfx.play("explode", -8.0, 1.3)
		queue_free()


## Onda di brace che corre sul terreno: si evita saltando o rotolando.
class GroundWave extends Node3D:
	var dir := Vector3.FORWARD
	var speed := 11.0
	var dmg := 14.0
	var life := 2.2
	var hit_done := false

	func setup(d: Vector3, damage: float) -> GroundWave:
		dir = U.flat(d).normalized()
		dmg = damage
		return self

	func _ready() -> void:
		var m := U.part(self, U.box_mesh(Vector3(2.2, 0.6, 0.35)), U.glow(Color(1.0, 0.45, 0.1, 0.85), 3.0), Vector3(0, 0.3, 0))
		m.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		U.particles(self, Color(1.0, 0.5, 0.1), 30, 0.5, Vector3(1.1, 0.1, 0.15), Vector3.UP, 20.0, 0.12, Vector3(0, 2, 0), false, 2.0)
		look_at(global_position + dir, Vector3.UP)

	func _physics_process(delta: float) -> void:
		life -= delta
		global_position += dir * speed * delta
		var p := Hazards._player()
		if p and not hit_done and p.is_alive():
			var rel := p.global_position - global_position
			var along := rel.dot(dir)
			var side := absf(rel.dot(dir.cross(Vector3.UP)))
			if absf(along) < 0.5 and side < 1.2 and rel.y < 0.6:
				hit_done = true
				p.take_hit(dmg, global_position - dir, "fire", true, null)
		if life <= 0.0:
			queue_free()


## Onda d'urto ad anello (schianti del golem e del treant): saltala.
class Shockwave extends Node3D:
	var r := 0.5
	var max_r := 9.0
	var speed := 8.0
	var dmg := 16.0
	var hit_done := false
	var ring: MeshInstance3D

	func setup(maximum: float, damage: float, spd := 8.0) -> Shockwave:
		max_r = maximum
		dmg = damage
		speed = spd
		return self

	func _ready() -> void:
		var tm := TorusMesh.new()
		tm.inner_radius = 0.85
		tm.outer_radius = 1.0
		tm.rings = 32
		tm.ring_segments = 6
		ring = U.part(self, tm, U.glow(Color(1.0, 0.6, 0.25, 0.8), 2.5), Vector3(0, 0.15, 0), Vector3.ZERO, Vector3(r, 2.0, r))
		ring.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF

	func _physics_process(delta: float) -> void:
		r += speed * delta
		ring.scale = Vector3(r, 2.5, r)
		var p := Hazards._player()
		if p and not hit_done and p.is_alive():
			var d := U.flat_dist(p.global_position, global_position)
			if absf(d - r) < 0.55 and p.global_position.y - global_position.y < 0.7:
				hit_done = true
				p.take_hit(dmg, global_position, "phys", true, null)
		if r >= max_r:
			queue_free()


## Radice che spunta dal terreno dopo un segnale rosso: non si para, si schiva.
class RootSpike extends Node3D:
	var delay := 0.9
	var dmg := 18.0
	var t := 0.0
	var risen := false
	var marker: MeshInstance3D
	var spike: Node3D
	var color := Color(1.0, 0.3, 0.1)

	func setup(wait: float, damage: float, c := Color(1.0, 0.3, 0.1)) -> RootSpike:
		delay = wait
		dmg = damage
		color = c
		return self

	func _ready() -> void:
		marker = U.part(self, U.cyl_mesh(1.1, 1.1, 0.04, 16), U.glow(Color(color.r, color.g, color.b, 0.45), 1.5), Vector3(0, 0.05, 0))
		marker.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		spike = Node3D.new()
		add_child(spike)
		var bark := U.mat(Color(0.08, 0.06, 0.05), 0.95)
		for i in 5:
			var a := TAU * i / 5.0
			U.part(spike, U.cyl_mesh(0.02, 0.22, 1.8, 5), bark, Vector3(cos(a) * 0.4, 0.9, sin(a) * 0.4), Vector3(cos(a) * 15.0, 0, sin(a) * 15.0))
		U.part(spike, U.cyl_mesh(0.02, 0.3, 2.4, 5), bark, Vector3(0, 1.2, 0))
		spike.position.y = -2.6

	func _physics_process(delta: float) -> void:
		t += delta
		if not risen:
			marker.scale = Vector3.ONE * (0.4 + 0.6 * clampf(t / delay, 0.0, 1.0))
			if t >= delay:
				risen = true
				Sfx.play("hit_heavy", -6.0, 0.6)
				U.burst(get_parent(), global_position + Vector3(0, 0.3, 0), color, 14, 4.0)
				var p := Hazards._player()
				if p and p.is_alive() and U.flat_dist(p.global_position, global_position) < 1.25 and p.global_position.y - global_position.y < 1.5:
					p.take_hit(dmg, global_position, "phys", true, null)
		else:
			spike.position.y = lerpf(spike.position.y, 0.0, clampf(delta * 18.0, 0.0, 1.0))
			marker.visible = false
			if t > delay + 1.2:
				spike.position.y -= delta * 8.0
			if t > delay + 1.6:
				queue_free()


## Getto di fuoco a cono (soffio del lupo di brace e di Vharzul): dietro un pilastro sei al sicuro.
class FireBreath extends Node3D:
	var length := 7.0
	var angle := 30.0
	var dps := 30.0
	var life := 1.4
	var check_cover := false
	var emitter: CPUParticles3D
	var _acc := 0.0
	var _tick := 0.0

	func setup(len: float, ang: float, damage_per_sec: float, dur: float, cover := false) -> FireBreath:
		length = len
		angle = ang
		dps = damage_per_sec
		life = dur
		check_cover = cover
		return self

	func _ready() -> void:
		emitter = U.particles(self, Color(1.0, 0.5, 0.12), 90, length / 14.0, Vector3(0.1, 0.1, 0.1), Vector3.FORWARD, angle * 0.5, 0.45, Vector3.ZERO, false, 14.0)
		var core := U.particles(self, Color(1.0, 0.85, 0.4), 40, length / 18.0, Vector3(0.05, 0.05, 0.05), Vector3.FORWARD, angle * 0.25, 0.3, Vector3.ZERO, false, 16.0)
		core.position = Vector3.ZERO
		var l := OmniLight3D.new()
		l.light_color = Color(1.0, 0.5, 0.15)
		l.light_energy = 3.0
		l.omni_range = length
		l.position = Vector3(0, 0, -length * 0.4)
		add_child(l)
		Sfx.play("fire", -2.0)

	func _physics_process(delta: float) -> void:
		life -= delta
		if life <= 0.0:
			emitter.emitting = false
			set_physics_process(false)
			get_tree().create_timer(0.8).timeout.connect(queue_free)
			return
		var p := Hazards._player()
		if p == null or not p.is_alive():
			return
		var target := p.global_position + Vector3(0, 1.0, 0)
		var to := target - global_position
		var fwd := -global_transform.basis.z
		if to.length() > length or rad_to_deg(fwd.angle_to(to.normalized())) > angle * 0.5:
			return
		if check_cover:
			var q := PhysicsRayQueryParameters3D.create(global_position, target, U.LAYER_WORLD)
			if not get_world_3d().direct_space_state.intersect_ray(q).is_empty():
				return
		# il danno arriva a scatti, così si vede e si sente
		_acc += dps * delta
		_tick += delta
		if _tick >= 0.3:
			p.take_hit(_acc, global_position, "fire", false, null)
			_acc = 0.0
			_tick = 0.0
