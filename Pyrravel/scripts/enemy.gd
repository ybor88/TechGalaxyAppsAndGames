# Pyrravel – L'Ultimo Giuramento · nemici e boss: statistiche, attacchi telegrafati, parate, fasi. © Roberto Di Flumeri
class_name Enemy
extends CharacterBody3D

signal died(e: Enemy)
signal threshold(e: Enemy, frac: float)

var kind := "wolf"
var display_name := ""
var max_hp := 40.0
var hp := 40.0
var speed := 4.0
var aggro := 15.0
var hit_radius := 0.7
var height := 1.0
var lockable := true
var is_boss := false
var ghost := false
var floating := false
var armored_front := false
var keep_distance := 0.0
var poise_max := 15.0
var poise := 15.0
var attacks: Array = []
var thresholds: Array = []
var cur: Dictionary = {}
var state := "idle"
var state_t := 0.0
var cooldown := 1.0
var drops := {"ferro": 2}
var model_scale := 1.0
var knight: KnightModel
var creature: CreatureModel
var invulnerable := false
var active := true
var rage := 1.0
var dmg_mult := 1.0
var _struck := false
var _flash_t := 0.0
var _fired: Array = []
var _strafe := 1.0
var _strafe_t := 0.0
var _hover_y := 0.0
var _shot_count := 0


func setup(k: String) -> Enemy:
	kind = k
	match k:
		"wolf":
			display_name = "Lupo di cenere"
			max_hp = 34.0; speed = 6.2; hit_radius = 0.6; height = 0.7; poise_max = 10.0
			drops = {"ferro": 2}
			attacks = [
				{"n": "bite", "r": 2.0, "w": 0.45, "a": 0.3, "rec": 0.55, "d": 9.0, "arc": 100.0, "lunge": 6.0, "cd": 0.6},
				{"n": "bite", "type": "pounce", "r": 6.5, "minr": 3.0, "w": 0.55, "a": 0.45, "rec": 0.7, "d": 13.0, "arc": 100.0, "lunge": 11.0, "cd": 1.5},
			]
		"husk":
			display_name = "Carbonide"
			max_hp = 52.0; speed = 3.3; hit_radius = 0.55; height = 1.0; poise_max = 18.0
			drops = {"ferro": 3}
			attacks = [
				{"n": "attack1", "r": 2.1, "w": 0.55, "a": 0.35, "rec": 0.6, "d": 11.0, "arc": 120.0, "lunge": 3.0, "cd": 0.8},
				{"n": "attack3", "r": 2.2, "w": 0.85, "a": 0.4, "rec": 0.9, "d": 17.0, "arc": 90.0, "lunge": 2.0, "fire": true, "cd": 1.2},
			]
		"ghost":
			display_name = "Spettro giurato"
			max_hp = 46.0; speed = 3.8; hit_radius = 0.55; height = 1.1; poise_max = 16.0
			ghost = true; floating = true
			drops = {"ferro": 3}
			attacks = [
				{"n": "attack2", "r": 2.3, "w": 0.6, "a": 0.35, "rec": 0.5, "d": 12.0, "arc": 120.0, "lunge": 4.0, "cd": 0.8},
				{"n": "attack3", "r": 6.0, "minr": 3.0, "w": 0.7, "a": 0.45, "rec": 0.8, "d": 14.0, "arc": 90.0, "lunge": 11.0, "cd": 1.4},
			]
		"armor":
			display_name = "Armatura vuota"
			max_hp = 85.0; speed = 3.0; hit_radius = 0.6; height = 1.1; poise_max = 35.0
			drops = {"ferro": 5}
			attacks = [
				{"n": "attack1", "r": 2.4, "w": 0.65, "a": 0.35, "rec": 0.7, "d": 14.0, "arc": 130.0, "lunge": 3.0, "cd": 0.9, "next": {"n": "attack2", "r": 2.4, "w": 0.15, "a": 0.35, "rec": 0.8, "d": 12.0, "arc": 130.0, "lunge": 3.0}},
				{"n": "attack3", "r": 2.4, "w": 0.95, "a": 0.4, "rec": 1.0, "d": 22.0, "arc": 90.0, "lunge": 2.0, "cd": 1.3},
			]
		"imp":
			display_name = "Salamandra di lava"
			max_hp = 30.0; speed = 4.2; hit_radius = 0.5; height = 0.6; poise_max = 10.0
			keep_distance = 6.5
			drops = {"ferro": 3}
			attacks = [
				{"n": "spit", "type": "projectile", "r": 14.0, "minr": 3.5, "w": 0.75, "a": 0.2, "rec": 0.8, "d": 12.0, "cd": 1.6},
				{"n": "bite", "r": 1.9, "w": 0.4, "a": 0.3, "rec": 0.6, "d": 8.0, "arc": 100.0, "lunge": 5.0, "fire": true, "cd": 0.8},
			]
		"ember_wolf":
			display_name = "Lupo di Brace"
			is_boss = true
			max_hp = 420.0; speed = 7.0; hit_radius = 1.3; height = 1.5; poise_max = 70.0; model_scale = 2.2
			drops = {"ferro": 15, "scaglie": 1}
			thresholds = [0.5]
			attacks = [
				{"n": "bite", "r": 3.4, "w": 0.5, "a": 0.35, "rec": 0.6, "d": 15.0, "arc": 110.0, "lunge": 7.0, "fire": true, "cd": 0.7, "next": {"n": "bite", "r": 3.4, "w": 0.25, "a": 0.35, "rec": 0.7, "d": 13.0, "arc": 110.0, "lunge": 7.0, "fire": true}},
				{"n": "bite", "type": "pounce", "r": 11.0, "minr": 4.5, "w": 0.75, "a": 0.6, "rec": 0.9, "d": 20.0, "arc": 120.0, "lunge": 14.0, "cd": 1.6},
				{"n": "breath", "type": "breath", "r": 7.5, "w": 0.9, "a": 1.5, "rec": 0.9, "d": 26.0, "cd": 2.6},
			]
		"treant":
			display_name = "Treant di Carbone"
			is_boss = true
			max_hp = 650.0; speed = 1.5; hit_radius = 1.8; height = 3.0; poise_max = 140.0
			drops = {"ferro": 20, "scaglie": 1}
			thresholds = [0.5]
			attacks = [
				{"n": "sweep", "r": 5.2, "w": 0.95, "a": 0.5, "rec": 0.9, "d": 18.0, "arc": 210.0, "lunge": 0.0, "cd": 1.0},
				{"n": "slam", "type": "shockwave", "r": 4.6, "w": 1.15, "a": 0.4, "rec": 1.7, "d": 24.0, "arc": 110.0, "lunge": 1.0, "cd": 1.2},
				{"n": "roots", "type": "roots", "r": 22.0, "minr": 0.0, "w": 0.8, "a": 0.3, "rec": 1.0, "d": 18.0, "cd": 1.4},
			]
		"ash_knight", "ash_knight2":
			display_name = "Il Cavaliere Cinereo"
			is_boss = true
			var final := k == "ash_knight2"
			max_hp = 820.0 if final else 520.0
			speed = 5.0 if final else 4.6
			hit_radius = 0.65; height = 1.1; poise_max = 80.0; model_scale = 1.12
			drops = {"ferro": 25, "scaglie": 2} if final else {"ferro": 18, "scaglie": 1}
			thresholds = [0.5] if final else [0.4]
			attacks = [
				{"n": "attack1", "r": 2.7, "w": 0.5, "a": 0.32, "rec": 0.45, "d": 15.0, "arc": 130.0, "lunge": 4.0, "cd": 0.5, "next": {"n": "attack2", "r": 2.7, "w": 0.12, "a": 0.32, "rec": 0.7, "d": 13.0, "arc": 130.0, "lunge": 4.0, "fire": final}},
				{"n": "attack3", "r": 6.5, "minr": 2.5, "w": 0.65, "a": 0.45, "rec": 0.8, "d": 18.0, "arc": 90.0, "lunge": 12.0, "cd": 1.0},
				{"n": "heavy", "type": "wave", "r": 15.0, "minr": 4.0, "w": 0.8, "a": 0.3, "rec": 0.9, "d": 14.0, "cd": 1.8},
			]
			if final:
				attacks.append({"n": "spin", "r": 3.3, "w": 0.7, "a": 0.7, "rec": 0.8, "d": 16.0, "arc": 360.0, "lunge": 2.0, "fire": true, "cd": 1.2})
		"golem":
			display_name = "Golem d'Armatura"
			is_boss = true
			max_hp = 900.0; speed = 2.3; hit_radius = 1.7; height = 2.7; poise_max = 9999.0
			armored_front = true
			drops = {"ferro": 30, "scaglie": 2}
			thresholds = [0.5]
			attacks = [
				{"n": "slam", "type": "shockwave", "r": 4.3, "w": 1.2, "a": 0.4, "rec": 1.9, "d": 26.0, "arc": 110.0, "lunge": 0.0, "ub": true, "cd": 1.0},
				{"n": "sweep", "r": 4.8, "w": 0.9, "a": 0.5, "rec": 1.0, "d": 18.0, "arc": 210.0, "lunge": 0.0, "cd": 1.0},
				{"n": "charge", "type": "charge", "r": 16.0, "minr": 6.5, "w": 1.0, "a": 1.0, "rec": 1.5, "d": 22.0, "arc": 120.0, "lunge": 12.0, "ub": true, "cd": 1.5},
			]
	hp = max_hp
	poise = poise_max
	return self


func _ready() -> void:
	add_to_group("enemies")
	add_to_group("hittable")
	collision_layer = U.LAYER_ENEMY
	collision_mask = U.LAYER_WORLD | U.LAYER_PLAYER | U.LAYER_ENEMY
	floor_snap_length = 0.4
	var cs := CollisionShape3D.new()
	var cap := CapsuleShape3D.new()
	cap.radius = clampf(hit_radius * 0.8, 0.3, 1.6)
	cap.height = maxf(cap.radius * 2.0 + 0.1, height * 1.8)
	cs.shape = cap
	cs.position = Vector3(0, cap.height * 0.5, 0)
	add_child(cs)
	match kind:
		"husk", "ghost", "armor", "ash_knight", "ash_knight2":
			knight = KnightModel.new()
			add_child(knight)
			var st := {"husk": "husk", "ghost": "ghost", "armor": "armor"}.get(kind, "dark") as String
			knight.build(st)
			knight.scale = Vector3.ONE * model_scale
		_:
			creature = CreatureModel.new()
			add_child(creature)
			creature.build(kind)
			creature.scale = Vector3.ONE * model_scale
	_hover_y = global_position.y
	_strafe = 1.0 if randf() < 0.5 else -1.0


func is_alive() -> bool:
	return state != "dead"


func hit_center() -> Vector3:
	return global_position + Vector3(0, height, 0)


func model() -> Node3D:
	return knight if knight else creature


func fwd() -> Vector3:
	return -model().global_transform.basis.z


func _face(dir: Vector3, k: float) -> void:
	if dir.length() < 0.01:
		return
	var want := atan2(-dir.x, -dir.z)
	model().rotation.y = lerp_angle(model().rotation.y, want, clampf(k, 0.0, 1.0))


# ------------------------------------------------------------------ ciclo
func _physics_process(delta: float) -> void:
	_flash_t -= delta
	if _flash_t <= 0.0 and _flash_t > -1.0:
		_set_flash(false)
		_flash_t = -2.0
	if state == "dead":
		velocity.x = move_toward(velocity.x, 0.0, 20.0 * delta)
		velocity.z = move_toward(velocity.z, 0.0, 20.0 * delta)
		if not floating:
			velocity.y -= 24.0 * delta
		move_and_slide()
		_animate(delta)
		return
	state_t += delta
	cooldown -= delta * rage
	var p := Game.player as Player
	if not active or p == null or Game.dialog_active:
		velocity.x = move_toward(velocity.x, 0.0, 20.0 * delta)
		velocity.z = move_toward(velocity.z, 0.0, 20.0 * delta)
		_gravity(delta)
		move_and_slide()
		_animate(delta)
		return
	var dist := U.flat_dist(global_position, p.global_position)
	var to_p := U.flat_dir(global_position, p.global_position)
	match state:
		"idle":
			velocity.x = 0.0
			velocity.z = 0.0
			if p.is_alive() and dist < aggro and absf(p.global_position.y - global_position.y) < 8.0:
				_set_state("chase")
				cooldown = randf_range(0.3, 1.0)
				if is_boss:
					Sfx.play("roar" if kind in ["ember_wolf", "treant", "golem"] else "growl")
		"chase":
			if not p.is_alive():
				_set_state("idle")
			else:
				_face(to_p, delta * 8.0)
				if cooldown <= 0.0 and _pick_attack(dist):
					pass
				else:
					_chase_move(delta, dist, to_p)
		"windup":
			var track := 6.0 if state_t < cur["w"] * 0.7 else 1.5
			_face(to_p, delta * track)
			velocity.x = move_toward(velocity.x, 0.0, 30.0 * delta)
			velocity.z = move_toward(velocity.z, 0.0, 30.0 * delta)
			if state_t >= float(cur["w"]) / rage:
				_set_state("active")
				_struck = false
				_on_active_start(p)
		"active":
			_do_active(delta, p, dist)
			if state_t >= float(cur["a"]):
				if cur.has("next"):
					cur = cur["next"]
					_set_state("windup")
				else:
					_set_state("recover")
		"recover":
			velocity.x = move_toward(velocity.x, 0.0, 25.0 * delta)
			velocity.z = move_toward(velocity.z, 0.0, 25.0 * delta)
			if state_t >= float(cur.get("rec", 0.6)) / rage:
				cooldown = float(cur.get("cd", 0.8)) * randf_range(0.7, 1.3)
				_set_state("chase")
		"stagger", "stun":
			velocity.x = move_toward(velocity.x, 0.0, 15.0 * delta)
			velocity.z = move_toward(velocity.z, 0.0, 15.0 * delta)
			if state_t >= (0.55 if state == "stagger" else (1.3 if is_boss else 1.8)):
				_set_state("chase")
				cooldown = 0.4
	_gravity(delta)
	move_and_slide()
	_animate(delta)


func _gravity(delta: float) -> void:
	if floating:
		var target := _hover_y + 0.25 + sin(Time.get_ticks_msec() * 0.003) * 0.15
		velocity.y = (target - global_position.y) * 4.0
	else:
		velocity.y -= 24.0 * delta


func _set_state(s: String) -> void:
	state = s
	state_t = 0.0


func _chase_move(delta: float, dist: float, to_p: Vector3) -> void:
	var want := Vector3.ZERO
	var min_r := 1.6 + hit_radius * 0.5
	if keep_distance > 0.0:
		if dist > keep_distance + 2.0:
			want = to_p
		elif dist < keep_distance - 1.5:
			want = -to_p
		else:
			want = to_p.cross(Vector3.UP) * _strafe * 0.7
	elif dist > min_r:
		want = to_p
		if dist < 5.0 and not is_boss:
			want = (to_p + to_p.cross(Vector3.UP) * _strafe * 0.5).normalized()
	_strafe_t -= delta
	if _strafe_t <= 0.0:
		_strafe_t = randf_range(1.5, 3.5)
		_strafe = -_strafe
	var v := want * speed * rage
	velocity.x = move_toward(velocity.x, v.x, 30.0 * delta)
	velocity.z = move_toward(velocity.z, v.z, 30.0 * delta)


func _pick_attack(dist: float) -> bool:
	var options: Array = []
	var total := 0.0
	for a in attacks:
		if dist <= float(a["r"]) and dist >= float(a.get("minr", 0.0)):
			options.append(a)
			total += float(a.get("weight", 1.0))
	if options.is_empty():
		return false
	var roll := randf() * total
	for a in options:
		roll -= float(a.get("weight", 1.0))
		if roll <= 0.0:
			cur = a
			break
	if cur.is_empty():
		cur = options[0]
	_set_state("windup")
	if is_boss and randf() < 0.35:
		Sfx.play("growl", -6.0)
	return true


# ------------------------------------------------------------------ attacchi
func _on_active_start(p: Player) -> void:
	var type: String = cur.get("type", "melee")
	var head := global_position + Vector3(0, height * 1.1, 0) + fwd() * (hit_radius + 0.3)
	Sfx.play("swing" if not is_boss else "swing_heavy", -4.0, 0.8 if is_boss else 1.0)
	match type:
		"pounce":
			velocity.y = 6.5
		"projectile":
			var n := 1 if not is_boss else 3
			for i in n:
				var aim := (p.global_position + Vector3(0, 1.0, 0) + p.velocity * 0.25 - head).normalized()
				if n > 1:
					aim = aim.rotated(Vector3.UP, deg_to_rad((i - 1) * 14.0))
				var fb := Hazards.Fireball.new().setup(aim, 13.0, float(cur["d"]) * dmg_mult, 0.32, 0.6 if is_boss else 0.0)
				get_parent().add_child(fb)
				fb.global_position = head
			Sfx.play("fire", -8.0, 1.4)
		"breath":
			var br := Hazards.FireBreath.new().setup(float(cur["r"]) + 1.0, 34.0, float(cur["d"]) * dmg_mult, float(cur["a"]) - 0.1)
			model().add_child(br)
			br.position = Vector3(0, height * 1.05 / model_scale, -(hit_radius + 0.2) / model_scale)
			br.scale = Vector3.ONE / model_scale
		"shockwave":
			var sw := Hazards.Shockwave.new().setup(10.0 if kind == "golem" else 8.0, float(cur["d"]) * 0.7 * dmg_mult, 8.5)
			get_parent().add_child(sw)
			sw.global_position = global_position + fwd() * (hit_radius + 1.2)
			sw.global_position.y = global_position.y
			Sfx.play("explode", -2.0, 0.6)
			if p:
				p.shake = maxf(p.shake, 0.5)
		"roots":
			var count := 3 if rage <= 1.0 else 5
			for i in count:
				var off := Vector3.ZERO if i == 0 else Vector3(randf_range(-4, 4), 0, randf_range(-4, 4))
				var rs := Hazards.RootSpike.new().setup(0.85 + i * 0.15, float(cur["d"]) * dmg_mult)
				get_parent().add_child(rs)
				rs.global_position = p.global_position + p.velocity * 0.3 * (1 if i == 0 else 0) + off
			Sfx.play("growl", -4.0, 0.6)
		"wave":
			var waves := 1 if rage <= 1.0 else 3
			for i in waves:
				var d := fwd().rotated(Vector3.UP, deg_to_rad((i - (waves - 1) * 0.5) * 22.0))
				var gw := Hazards.GroundWave.new().setup(d, float(cur["d"]) * dmg_mult)
				get_parent().add_child(gw)
				gw.global_position = global_position + d * 1.2
			Sfx.play("fire", -4.0)


func _do_active(delta: float, p: Player, dist: float) -> void:
	var type: String = cur.get("type", "melee")
	var lunge := float(cur.get("lunge", 0.0))
	if type == "charge":
		_face(U.flat_dir(global_position, p.global_position), delta * 1.5)
	var f := fwd()
	if lunge > 0.0 and state_t < float(cur["a"]) * 0.85:
		velocity.x = f.x * lunge * rage
		velocity.z = f.z * lunge * rage
	else:
		velocity.x = move_toward(velocity.x, 0.0, 30.0 * delta)
		velocity.z = move_toward(velocity.z, 0.0, 30.0 * delta)
	if type in ["projectile", "breath", "roots", "wave"]:
		return
	if _struck or not p.is_alive():
		return
	var reach := (float(cur["r"]) if type in ["melee", "shockwave"] else 1.4) + 0.4
	if type == "pounce":
		reach = 1.6 + hit_radius * 0.6
	if type == "charge":
		reach = hit_radius + 1.0
	var ang := rad_to_deg(f.angle_to(U.flat_dir(global_position, p.global_position)))
	if dist <= reach and ang <= float(cur.get("arc", 100.0)) * 0.5 and absf(p.global_position.y - global_position.y) < 2.0 + height:
		_struck = true
		var kind_dmg := "fire" if bool(cur.get("fire", false)) else "phys"
		p.take_hit(float(cur["d"]) * dmg_mult, global_position, kind_dmg, bool(cur.get("ub", false)), self)


## Parata perfetta del giocatore: il nemico resta stordito e prende danni extra.
func parried() -> void:
	if state == "dead":
		return
	_set_state("stun")
	cur = {}
	velocity = -fwd() * 3.0
	U.burst(get_parent(), hit_center(), Color(1.0, 0.95, 0.6), 20, 4.0)


# ------------------------------------------------------------------ danni
## Restituisce false se il colpo non ha effetto (spettri senza arma benedetta).
func take_damage(amount: float, from: Vector3, power: int, blessed: bool) -> bool:
	if state == "dead":
		return true
	if ghost and not blessed:
		return false
	if invulnerable:
		Sfx.play("clang", -8.0, 0.8)
		return true
	if power == -1:
		hp -= amount
		_check_thresholds()
		if hp <= 0.0:
			die()
		return true
	var mult := 1.6 if state == "stun" else 1.0
	if armored_front and state != "recover" and state != "stun":
		var to_attacker := U.flat_dir(global_position, from)
		if fwd().dot(to_attacker) > 0.2:
			mult *= 0.35
			Sfx.play("clang", -6.0, 0.6)
			U.burst(get_parent(), hit_center(), Color(0.7, 0.8, 1.0), 8, 3.0)
			if Game.hud and randf() < 0.3:
				Game.hud.hint("L'armatura respinge i colpi: colpisci la placca runica sulla schiena o quando resta incastrato.", 3.0)
		else:
			mult *= 1.6
	hp -= amount * mult
	_set_flash(true)
	_flash_t = 0.1
	if hp <= 0.0:
		hp = 0.0
		die()
		return true
	_check_thresholds()
	poise -= amount * (1.0 if power >= 1 else 0.5)
	if poise <= 0.0:
		poise = poise_max
		if state != "stun":
			_set_state("stagger")
			cur = {}
	if not is_boss:
		velocity += -U.flat_dir(global_position, from) * 2.5
	if state == "idle":
		_set_state("chase")
	return true


func _check_thresholds() -> void:
	for th in thresholds:
		if hp / max_hp <= float(th) and not _fired.has(th):
			_fired.append(th)
			_on_threshold(float(th))
			threshold.emit(self, float(th))


func _on_threshold(_th: float) -> void:
	match kind:
		"ember_wolf":
			Sfx.play("roar")
			rage = 1.2
			if Game.level and Game.level.has_method("spawn_enemy"):
				for i in 2:
					Game.level.spawn_enemy("wolf", global_position + Vector3(randf_range(-6, 6), 0.5, randf_range(-6, 6)))
			if Game.hud:
				Game.hud.hint("Il Lupo di Brace ulula e richiama il branco!", 2.5)
		"treant":
			rage = 1.3
			Sfx.play("roar", 0.0, 0.7)
			if Game.hud:
				Game.hud.hint("Il nucleo del Treant arde più forte: le radici si moltiplicano.", 2.5)
		"ash_knight2", "golem":
			rage = 1.3
			Sfx.play("roar", -2.0, 1.2 if kind == "ash_knight2" else 0.6)
			if kind == "ash_knight2" and knight:
				knight.set_blade_glow(U.glow(Color(1.0, 0.25, 0.05), 4.0))


func _set_flash(on: bool) -> void:
	if knight:
		knight.set_flash(on)
	elif creature:
		creature.set_flash(on)


func die() -> void:
	if state == "dead":
		return
	_set_state("dead")
	remove_from_group("hittable")
	collision_layer = 0
	collision_mask = U.LAYER_WORLD
	Sfx.play("death", -2.0, 0.7 if is_boss else 1.0)
	U.burst(get_parent(), hit_center(), Color(1.0, 0.45, 0.1), 30 if not is_boss else 80, 5.0, 0.12)
	if not drops.is_empty() and Game.level:
		for k in drops.keys():
			var pk := Pickup.new().setup(k, int(drops[k]))
			get_parent().add_child(pk)
			pk.global_position = global_position + Vector3(randf_range(-0.6, 0.6), 0.6, randf_range(-0.6, 0.6))
	died.emit(self)
	var tw := create_tween()
	tw.tween_interval(1.6 if not is_boss else 3.0)
	tw.tween_property(self, "position:y", position.y - 2.0 * model_scale, 1.5)
	tw.tween_callback(queue_free)


# ------------------------------------------------------------------ animazione
func _animate(delta: float) -> void:
	var hspeed := Vector2(velocity.x, velocity.z).length()
	if knight:
		knight.speed = hspeed if state == "chase" else 0.0
		match state:
			"windup":
				knight.pose = String(cur.get("n", "attack1"))
				knight.t = 0.0 if knight.pose != "heavy" else clampf(state_t / maxf(float(cur["w"]), 0.01) * 0.6, 0.0, 0.6)
			"active":
				knight.pose = String(cur.get("n", "attack1"))
				knight.t = clampf(state_t / maxf(float(cur["a"]), 0.01), 0.0, 1.0)
				if knight.pose == "heavy":
					knight.t = 0.6 + knight.t * 0.4
				if knight.pose == "spin":
					knight.rotation.y += delta * TAU * 1.4
			"stagger", "stun":
				knight.pose = "stagger"
			"dead":
				knight.pose = "dead"
			_:
				knight.pose = "walk"
	elif creature:
		creature.speed = hspeed if state == "chase" else 0.0
		match state:
			"windup":
				creature.pose = "sweep" if cur.get("n", "") == "sweep" else "windup"
				creature.t = state_t / maxf(float(cur["w"]), 0.01)
			"active":
				creature.pose = "strike" if cur.get("n", "") != "sweep" else "sweep"
				creature.t = 1.0
				if cur.get("n", "") == "sweep":
					creature.rotation.y += delta * deg_to_rad(cur.get("arc", 180.0)) / maxf(float(cur["a"]), 0.1) * 0.5
			"stagger", "stun":
				creature.pose = "stagger"
			"dead":
				creature.pose = "dead"
			_:
				creature.pose = "idle"
		if state != "active" and creature.rotation.y != 0.0 and cur.get("n", "") != "sweep":
			pass
