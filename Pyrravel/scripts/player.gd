# Pyrravel – L'Ultimo Giuramento · Aldric: movimento, telecamera, combattimento, poteri. © Roberto Di Flumeri
class_name Player
extends CharacterBody3D

signal died

const WALK := 5.6
const GRAVITY := 24.0
const JUMP := 8.6
const STAMINA_MAX := 100.0

var hp := 100.0
var max_hp := 100.0
var stamina := STAMINA_MAX
var fervor := 0.0            # si riempie colpendo i nemici: alimenta le Fiamme del Giuramento
var potions := 3
var state := "normal"        # normal, attack, heavy, roll, stagger, drink, power, climb, dead, locked
var state_t := 0.0
var state_len := 0.0
var combo := 0
var queued_attack := false
var hit_done := false
var block_held := false
var block_start := -10.0
var invuln := 0.0
var aura_t := 0.0
var stamina_wait := 0.0
var torch_on := false
var fire_res := false
var lock_target: Node3D = null
var spawn_point := Vector3.ZERO
var climb_wall: Node = null
var model: KnightModel
var rig: Node3D
var arm: SpringArm3D
var cam: Camera3D
var yaw := 0.0
var pitch := -0.32
var touch_look := Vector2.ZERO
var _step_t := 0.0
var _hurt_flash := 0.0
var _dash_dir := Vector3.ZERO
var _hit_list: Array = []
var shake := 0.0


func _ready() -> void:
	add_to_group("player")
	collision_layer = U.LAYER_PLAYER
	collision_mask = U.LAYER_WORLD | U.LAYER_ENEMY
	floor_snap_length = 0.35
	floor_max_angle = deg_to_rad(50)
	var cs := CollisionShape3D.new()
	var cap := CapsuleShape3D.new()
	cap.radius = 0.38
	cap.height = 1.85
	cs.shape = cap
	cs.position = Vector3(0, 0.925, 0)
	add_child(cs)
	model = KnightModel.new()
	add_child(model)
	model.build("aldric")
	rig = Node3D.new()
	rig.top_level = true
	add_child(rig)
	arm = SpringArm3D.new()
	arm.spring_length = 5.2
	arm.collision_mask = U.LAYER_WORLD
	arm.margin = 0.25
	var probe := SphereShape3D.new()
	probe.radius = 0.25
	arm.shape = probe
	rig.add_child(arm)
	cam = Camera3D.new()
	cam.fov = 68.0
	cam.far = 400.0
	arm.add_child(cam)
	cam.current = true
	refresh_stats(true)
	spawn_point = global_position
	yaw = rotation.y
	rotation.y = 0.0
	model.rotation.y = yaw


func refresh_stats(full := false) -> void:
	max_hp = Game.max_hp()
	if full:
		hp = max_hp
		potions = int(Game.data["potions_max"])
	hp = minf(hp, max_hp)
	fire_res = bool(Game.data["fire_shield"])
	if bool(Game.data["blessed"]):
		model.set_blade_glow(U.glow(Color(0.75, 0.9, 1.0), 1.6))


func is_alive() -> bool:
	return state != "dead"


func forward() -> Vector3:
	return -model.global_transform.basis.z


# ------------------------------------------------------------------ input
func _unhandled_input(event: InputEvent) -> void:
	if event is InputEventMouseMotion and Input.mouse_mode == Input.MOUSE_MODE_CAPTURED and not Game.is_blocking_input():
		var m := event as InputEventMouseMotion
		yaw -= m.relative.x * Game.mouse_sens
		pitch = clampf(pitch - m.relative.y * Game.mouse_sens, -1.2, 0.5)


func add_touch_look(rel: Vector2) -> void:
	yaw -= rel.x * 0.006
	pitch = clampf(pitch - rel.y * 0.005, -1.2, 0.5)


func _input_dir() -> Vector2:
	return Input.get_vector("move_left", "move_right", "move_forward", "move_back")


func _cam_basis_dir(v: Vector2) -> Vector3:
	var fwd := Vector3(-sin(yaw), 0, -cos(yaw))
	var right := Vector3(cos(yaw), 0, -sin(yaw))
	return (right * v.x + fwd * -v.y)


# ------------------------------------------------------------------ ciclo principale
func _physics_process(delta: float) -> void:
	var blocked := Game.is_blocking_input()
	state_t += delta
	invuln = maxf(0.0, invuln - delta)
	aura_t = maxf(0.0, aura_t - delta)
	_hurt_flash = maxf(0.0, _hurt_flash - delta)
	shake = maxf(0.0, shake - delta * 2.5)
	stamina_wait = maxf(0.0, stamina_wait - delta)
	if stamina_wait <= 0.0 and state in ["normal", "climb"] and not block_held:
		stamina = minf(STAMINA_MAX, stamina + 32.0 * delta)
	elif stamina_wait <= 0.0 and block_held:
		stamina = minf(STAMINA_MAX, stamina + 10.0 * delta)
	if aura_t > 0.0:
		_aura_burn(delta)

	var look := Input.get_vector("cam_left", "cam_right", "cam_up", "cam_down")
	if look.length() > 0.1 and not blocked:
		yaw -= look.x * 2.6 * delta
		pitch = clampf(pitch - look.y * 1.8 * delta, -1.2, 0.5)

	if lock_target != null:
		if not is_instance_valid(lock_target) or not lock_target.is_alive() or U.flat_dist(global_position, lock_target.hit_center()) > 28.0:
			lock_target = null
		else:
			var to: Vector3 = lock_target.hit_center() - global_position
			var want := atan2(-to.x, -to.z)
			yaw = lerp_angle(yaw, want, clampf(delta * 6.0, 0.0, 1.0))
			pitch = lerpf(pitch, -0.28, delta * 3.0)

	if state == "dead":
		velocity.x = 0.0
		velocity.z = 0.0
		velocity.y -= GRAVITY * delta
		move_and_slide()
		_update_camera(delta)
		return

	if not blocked:
		_handle_actions()
	else:
		block_held = false

	match state:
		"normal":
			_move_normal(delta, blocked)
		"attack", "heavy":
			_do_attack(delta)
		"roll":
			_do_roll(delta)
		"power":
			_do_power(delta)
		"climb":
			_do_climb(delta, blocked)
		"stagger", "drink", "locked":
			velocity.x = move_toward(velocity.x, 0.0, 30.0 * delta)
			velocity.z = move_toward(velocity.z, 0.0, 30.0 * delta)
			if state == "drink" and state_t > 0.55 and not hit_done:
				hit_done = true
				hp = minf(max_hp, hp + max_hp * 0.45)
				Sfx.play("potion")
				U.burst(get_parent(), global_position + Vector3(0, 1.2, 0), Color(0.4, 1.0, 0.5), 20, 2.5)
			if state != "locked" and state_t >= state_len:
				_set_state("normal")

	if state != "climb":
		velocity.y -= GRAVITY * delta
	move_and_slide()
	if global_position.y < -40.0:
		take_hit(9999.0, global_position, "fall", true)
	_update_model(delta)
	_update_camera(delta)


func _set_state(s: String, length := 0.0) -> void:
	state = s
	state_t = 0.0
	state_len = length
	hit_done = false


func _handle_actions() -> void:
	block_held = Input.is_action_pressed("block") and not torch_on and state in ["normal"]
	if Input.is_action_just_pressed("block") and not torch_on:
		block_start = Time.get_ticks_msec() / 1000.0
	if Input.is_action_just_pressed("lock_on"):
		if lock_target != null:
			lock_target = null
		else:
			lock_target = U.nearest_target(get_tree(), global_position, 22.0)
	if Input.is_action_just_pressed("torch") and bool(Game.data["torch"]):
		torch_on = not torch_on
		model.set_torch(torch_on)
	if Input.is_action_just_pressed("power_next"):
		var owned: Array = Game.data["powers"]
		if owned.size() > 1:
			Game.data["power_sel"] = (int(Game.data["power_sel"]) + 1) % owned.size()
			Sfx.play("ui")
	if Input.is_action_just_pressed("interact") and state == "normal":
		if _try_interact():
			return
	if state == "climb":
		return
	if Input.is_action_just_pressed("attack"):
		if state == "attack":
			queued_attack = true
		elif state == "normal" and stamina > 4.0:
			_start_attack(0)
	if Input.is_action_just_pressed("heavy") and state == "normal" and stamina > 8.0:
		_start_heavy()
	if Input.is_action_just_pressed("dodge") and stamina > 10.0 and state in ["normal", "attack"] and (state == "normal" or state_t > 0.22):
		_start_roll()
	if Input.is_action_just_pressed("jump") and state == "normal":
		if _try_climb():
			return
		if is_on_floor():
			velocity.y = JUMP
			Sfx.play("step", -4.0, 0.8)
	if Input.is_action_just_pressed("potion") and state == "normal" and potions > 0 and hp < max_hp:
		potions -= 1
		_set_state("drink", 1.0)
	if Input.is_action_just_pressed("power") and state == "normal":
		_try_power()


# ------------------------------------------------------------------ movimento
func _move_normal(delta: float, blocked: bool) -> void:
	var v := Vector2.ZERO if blocked else _input_dir()
	var dir := _cam_basis_dir(v)
	var spd := WALK * (0.45 if block_held else 1.0)
	if not is_on_floor():
		spd *= 0.9
	var target := dir * spd
	var acc := 40.0 if is_on_floor() else 12.0
	velocity.x = move_toward(velocity.x, target.x, acc * delta)
	velocity.z = move_toward(velocity.z, target.z, acc * delta)
	if lock_target != null:
		_face(U.flat_dir(global_position, lock_target.hit_center()), delta * 12.0)
	elif dir.length() > 0.1:
		_face(dir, delta * 12.0)
	if is_on_floor() and Vector2(velocity.x, velocity.z).length() > 1.0:
		_step_t -= delta
		if _step_t <= 0.0:
			_step_t = 0.36
			Sfx.play("step", -12.0)


func _face(dir: Vector3, k: float) -> void:
	if dir.length() < 0.01:
		return
	var want := atan2(-dir.x, -dir.z)
	model.rotation.y = lerp_angle(model.rotation.y, want, clampf(k, 0.0, 1.0))


func _facing_input_or_lock() -> void:
	var v := _input_dir()
	if lock_target != null:
		_face(U.flat_dir(global_position, lock_target.hit_center()), 1.0)
	elif v.length() > 0.2:
		_face(_cam_basis_dir(v), 1.0)


# ------------------------------------------------------------------ attacchi
func _start_attack(n: int) -> void:
	combo = n
	queued_attack = false
	_facing_input_or_lock()
	stamina -= 11.0
	stamina_wait = 0.5
	_set_state("attack", 0.5 if n < 2 else 0.62)
	_hit_list.clear()
	Sfx.play("swing", -3.0, 1.0 + 0.08 * n)


func _start_heavy() -> void:
	_facing_input_or_lock()
	stamina -= 24.0
	stamina_wait = 0.7
	_set_state("heavy", 1.05)
	_hit_list.clear()


func _do_attack(delta: float) -> void:
	var fwd := forward()
	var heavy := state == "heavy"
	var lunge_until := 0.62 if heavy else 0.2
	var sp := (5.0 if heavy else 3.2) if (state_t < lunge_until and state_t > (0.5 if heavy else 0.05)) else 0.0
	velocity.x = fwd.x * sp
	velocity.z = fwd.z * sp
	var hit_from := 0.55 if heavy else (0.14 if combo < 2 else 0.22)
	var hit_to := 0.75 if heavy else (0.3 if combo < 2 else 0.38)
	if heavy and state_t > 0.5 and not hit_done:
		hit_done = true
		Sfx.play("swing_heavy")
	if state_t >= hit_from and state_t <= hit_to:
		var dmg := (26.0 if heavy else (10.0 if combo < 2 else 14.0)) * Game.sword_mult()
		_strike(2.4 if not heavy else 2.8, 150.0 if not heavy else 120.0, dmg, 1 if heavy else 0)
	if heavy and state_t > 0.62 and state_t < 0.7:
		shake = maxf(shake, 0.25)
	model.t = clampf(state_t / state_len, 0.0, 1.0) if not heavy else clampf(state_t / 0.85, 0.0, 1.0)
	if state_t >= state_len:
		if queued_attack and combo < 2 and stamina > 4.0:
			_start_attack(combo + 1)
		else:
			_set_state("normal")
	elif state == "attack" and state_t > state_len * 0.6 and queued_attack and combo < 2 and stamina > 4.0:
		_start_attack(combo + 1)


## Colpisce ciò che c'è nell'arco davanti (una volta per bersaglio a colpo).
func _strike(rng: float, arc: float, dmg: float, power: int) -> void:
	var c := global_position + Vector3(0, 1.0, 0)
	for n in U.targets_in_arc(get_tree(), c, forward(), rng, arc):
		if _hit_list.has(n):
			continue
		_hit_list.append(n)
		var res: Variant = n.take_damage(dmg, global_position, power, bool(Game.data["blessed"]))
		if res == false:
			Sfx.play("clang", -6.0, 0.7)
			if Game.hud:
				Game.hud.hint("La tua lama passa attraverso lo spettro: serve un'arma benedetta.", 2.5)
			continue
		fervor = minf(100.0, fervor + (6.0 if power == 0 else 12.0))
		Sfx.play("hit" if power == 0 else "hit_heavy")
		U.burst(get_parent(), n.hit_center(), Color(1.0, 0.55, 0.2), 14, 4.0)
		shake = maxf(shake, 0.12 if power == 0 else 0.3)
		_hitstop(0.045 if power == 0 else 0.09)


func _hitstop(d: float) -> void:
	Engine.time_scale = 0.12
	await get_tree().create_timer(d, true, false, true).timeout
	Engine.time_scale = 1.0


# ------------------------------------------------------------------ schivata
func _start_roll() -> void:
	var v := _input_dir()
	_dash_dir = _cam_basis_dir(v).normalized() if v.length() > 0.2 else -forward()
	if v.length() > 0.2:
		_face(_dash_dir, 1.0)
	stamina -= 20.0
	stamina_wait = 0.6
	_set_state("roll", 0.55)
	Sfx.play("roll", -4.0)


func _do_roll(_delta: float) -> void:
	var sp := 9.5 * (1.0 - state_t / state_len * 0.6)
	velocity.x = _dash_dir.x * sp
	velocity.z = _dash_dir.z * sp
	if state_t > 0.05 and state_t < 0.42:
		invuln = maxf(invuln, 0.02)
	model.t = state_t / state_len
	if state_t >= state_len:
		_set_state("normal")


# ------------------------------------------------------------------ Fiamme del Giuramento
func _try_power() -> void:
	var p := Game.selected_power()
	if p.is_empty():
		if Game.hud:
			Game.hud.hint("Non hai ancora nessuna Fiamma del Giuramento: si ottengono sconfiggendo i boss.", 2.5)
		return
	if fervor < float(p["cost"]):
		if Game.hud:
			Game.hud.hint("Fervore insufficiente: colpisci i nemici per accumularlo.", 2.0)
		Sfx.play("ui", -6.0, 0.6)
		return
	fervor -= float(p["cost"])
	Sfx.play("power")
	_hit_list.clear()
	match p["id"]:
		"dash":
			_facing_input_or_lock()
			_dash_dir = forward()
			_set_state("power", 0.45)
		"spin":
			_set_state("power", 0.6)
		"aura":
			aura_t = 8.0
			_set_state("power", 0.5)
			U.burst(get_parent(), global_position + Vector3(0, 1, 0), Color(1.0, 0.7, 0.2), 40, 5.0, 0.14)
	state_len = state_len


func _do_power(delta: float) -> void:
	var p := Game.selected_power()
	var id: String = p.get("id", "")
	invuln = maxf(invuln, 0.05)
	match id:
		"dash":
			velocity.x = _dash_dir.x * 18.0
			velocity.z = _dash_dir.z * 18.0
			_strike(2.0, 200.0, 30.0 * Game.sword_mult(), 2)
			if Engine.get_physics_frames() % 2 == 0:
				U.burst(get_parent(), global_position + Vector3(0, 1, 0), Color(1.0, 0.45, 0.1), 6, 1.5, 0.15)
		"spin":
			velocity.x = 0.0
			velocity.z = 0.0
			model.rotation.y += delta * TAU / state_len * 1.2
			if state_t > 0.1:
				_strike(3.4, 360.0, 28.0 * Game.sword_mult(), 2)
			if Engine.get_physics_frames() % 3 == 0:
				U.burst(get_parent(), global_position + forward() * 1.6 + Vector3(0, 1, 0), Color(1.0, 0.6, 0.15), 5, 1.5)
		_:
			velocity.x = 0.0
			velocity.z = 0.0
	if state_t >= state_len:
		_set_state("normal")


func _aura_burn(delta: float) -> void:
	for n in U.targets_in_arc(get_tree(), global_position + Vector3(0, 1, 0), forward(), 3.2, 360.0):
		n.take_damage(7.0 * delta, global_position, -1, true)
	if Engine.get_physics_frames() % 4 == 0:
		U.burst(get_parent(), global_position + Vector3(randf_range(-0.8, 0.8), randf_range(0.2, 1.8), randf_range(-0.8, 0.8)), Color(1.0, 0.65, 0.2), 3, 1.0, 0.1)


# ------------------------------------------------------------------ arrampicata
func _try_climb() -> bool:
	for w in get_tree().get_nodes_in_group("climbable"):
		if w.can_grab(global_position, forward()):
			climb_wall = w
			_set_state("climb")
			velocity = Vector3.ZERO
			_face(-w.normal(), 1.0)
			return true
	return false


func _do_climb(_delta: float, blocked: bool) -> void:
	var v := Vector2.ZERO if blocked else _input_dir()
	velocity = Vector3(0, -v.y * 3.2, 0) - climb_wall.normal() * 0.6
	if global_position.y > climb_wall.top_y() - 0.1:
		global_position = climb_wall.top_point(global_position)
		velocity = Vector3.ZERO
		_set_state("normal")
	elif Input.is_action_just_pressed("dodge") or (is_on_floor() and v.y > 0.3):
		velocity = climb_wall.normal() * 3.0
		_set_state("normal")


# ------------------------------------------------------------------ interazione
func _try_interact() -> bool:
	var best: Node = null
	var bd := 2.8
	for n in get_tree().get_nodes_in_group("interactable"):
		if not n.can_interact():
			continue
		var d := global_position.distance_to(n.global_position)
		if d < bd:
			bd = d
			best = n
	if best:
		best.interact(self)
		return true
	return false


func nearest_prompt() -> String:
	var best: Node = null
	var bd := 2.8
	for n in get_tree().get_nodes_in_group("interactable"):
		if not n.can_interact():
			continue
		var d := global_position.distance_to(n.global_position)
		if d < bd:
			bd = d
			best = n
	if best:
		return best.prompt
	for w in get_tree().get_nodes_in_group("climbable"):
		if w.can_grab(global_position, forward()):
			return "Arrampicati"
	return ""


# ------------------------------------------------------------------ danni subiti
## kind: "phys", "fire", "fall". Restituisce "parry", "block" o "hit".
func take_hit(amount: float, from: Vector3, kind := "phys", unblockable := false, attacker: Node = null) -> String:
	if state == "dead" or invuln > 0.0 or Game.dialog_active:
		return "miss"
	var to_attacker := U.flat_dir(global_position, from)
	var facing := forward().dot(to_attacker) > 0.25
	if block_held and facing and not unblockable and kind != "fall":
		var now := Time.get_ticks_msec() / 1000.0
		if now - block_start < 0.22 and attacker != null and attacker.has_method("parried"):
			attacker.parried()
			Sfx.play("parry")
			U.burst(get_parent(), global_position + Vector3(0, 1.3, 0) + to_attacker * 0.6, Color(1.0, 0.95, 0.6), 26, 5.0)
			fervor = minf(100.0, fervor + 15.0)
			if Game.hud:
				Game.hud.flash_text("PARATA PERFETTA")
			return "parry"
		if kind == "fire" and not fire_res:
			amount *= 0.5
		else:
			var cost := amount * 1.3 * Game.block_cost_mult()
			stamina -= cost
			stamina_wait = 0.5
			Sfx.play("clang", -2.0)
			U.burst(get_parent(), global_position + Vector3(0, 1.2, 0) + to_attacker * 0.5, Color(1.0, 0.8, 0.4), 10, 3.0)
			velocity += -to_attacker * 3.0
			if stamina < 0.0:
				stamina = 0.0
				_set_state("stagger", 0.9)
				if Game.hud:
					Game.hud.hint("Guardia spezzata!", 1.2)
			return "block"
	if kind == "fire" and fire_res:
		amount *= 0.45
	if aura_t > 0.0:
		amount *= 0.5
	if kind != "fall":
		amount *= Game.armor_mult()
	hp -= amount
	_hurt_flash = 0.3
	shake = maxf(shake, 0.35)
	model.set_flash(true)
	get_tree().create_timer(0.1).timeout.connect(func(): if is_instance_valid(model): model.set_flash(false))
	Sfx.play("hurt")
	if Game.hud:
		Game.hud.damage_flash()
	if hp <= 0.0:
		hp = 0.0
		_die()
		return "hit"
	if amount >= 12.0 and state not in ["power", "climb"]:
		_set_state("stagger", 0.45)
		velocity = -to_attacker * 4.0 + Vector3(0, velocity.y, 0)
	invuln = 0.35
	return "hit"


func _die() -> void:
	_set_state("dead")
	lock_target = null
	Sfx.play("death")
	Game.data["deaths"] = int(Game.data["deaths"]) + 1
	died.emit()


func respawn(at: Vector3) -> void:
	global_position = at
	velocity = Vector3.ZERO
	hp = max_hp
	stamina = STAMINA_MAX
	potions = int(Game.data["potions_max"])
	_set_state("normal")
	invuln = 1.5
	model.hip.rotation_degrees = Vector3.ZERO


# ------------------------------------------------------------------ grafica
func _update_model(delta: float) -> void:
	model.speed = Vector2(velocity.x, velocity.z).length() if state == "normal" else 0.0
	match state:
		"normal":
			if block_held:
				model.pose = "block"
			elif not is_on_floor() and velocity.y < -2.0:
				model.pose = "fall"
			else:
				model.pose = "walk"
		"attack":
			model.pose = "attack%d" % (combo + 1)
		"heavy":
			model.pose = "heavy"
		"roll":
			model.pose = "roll"
		"drink":
			model.pose = "drink"
		"stagger", "locked":
			model.pose = "stagger" if state == "stagger" else "walk"
		"climb":
			model.pose = "climb"
			model.speed = absf(velocity.y) * 2.0
		"power":
			var id: String = Game.selected_power().get("id", "")
			model.pose = "spin" if id == "spin" else ("roll" if id == "dash" else "cast")
			model.t = state_t / maxf(state_len, 0.01)
		"dead":
			model.pose = "dead"
	if _hurt_flash <= 0.0 and invuln > 0.4:
		model.visible = int(invuln * 20.0) % 2 == 0
	else:
		model.visible = true


func _update_camera(delta: float) -> void:
	var target := global_position + Vector3(0, 1.6, 0)
	rig.global_position = rig.global_position.lerp(target, clampf(delta * 12.0, 0.0, 1.0)) if rig.global_position.distance_to(target) < 6.0 else target
	rig.rotation = Vector3(pitch, yaw, 0)
	if shake > 0.0:
		cam.h_offset = randf_range(-1.0, 1.0) * shake * 0.25
		cam.v_offset = randf_range(-1.0, 1.0) * shake * 0.25
	else:
		cam.h_offset = 0.0
		cam.v_offset = 0.0
