# Pyrravel – L'Ultimo Giuramento · oggetti da raccogliere: ferro, scaglie, frammenti, torcia, scudo ignifugo, fiaschette. © Roberto Di Flumeri
class_name Pickup
extends Node3D

var type := "ferro"
var amount := 1
var _t := 0.0
var _vis: Node3D
var _taken := false


func setup(k: String, n := 1) -> Pickup:
	type = k
	amount = n
	return self


func _ready() -> void:
	_t = randf() * 3.0
	_vis = Node3D.new()
	add_child(_vis)
	var c := Color(1.0, 0.55, 0.15)
	match type:
		"ferro":
			U.part(_vis, U.box_mesh(Vector3(0.22, 0.14, 0.18)), U.mat(Color(0.45, 0.42, 0.42), 0.4, Color(1.0, 0.4, 0.1), 0.8, 0.8), Vector3.ZERO, Vector3(20, 30, 10))
			U.part(_vis, U.box_mesh(Vector3(0.14, 0.1, 0.14)), U.mat(Color(0.45, 0.42, 0.42), 0.4, Color(1.0, 0.4, 0.1), 0.8, 0.8), Vector3(0.12, -0.04, 0.05), Vector3(-10, 60, 20))
		"scaglie":
			c = Color(1.0, 0.2, 0.15)
			U.part(_vis, U.prism_mesh(Vector3(0.3, 0.4, 0.06)), U.mat(Color(0.6, 0.05, 0.05), 0.3, c, 1.5, 0.5))
		"fragment":
			c = Color(1.0, 0.85, 0.4)
			U.part(_vis, U.box_mesh(Vector3(0.32, 0.42, 0.03)), U.glow(Color(1.0, 0.9, 0.65), 2.0))
			U.part(_vis, U.box_mesh(Vector3(0.22, 0.03, 0.035)), U.mat(Color(0.3, 0.2, 0.1)), Vector3(0, 0.08, 0))
			U.part(_vis, U.box_mesh(Vector3(0.22, 0.03, 0.035)), U.mat(Color(0.3, 0.2, 0.1)), Vector3(0, -0.02, 0))
		"torch":
			U.part(_vis, U.cyl_mesh(0.04, 0.035, 0.7, 6), U.mat(Color(0.3, 0.18, 0.08)), Vector3.ZERO, Vector3(0, 0, 70))
			U.part(_vis, U.sphere_mesh(0.12, 6), U.glow(Color(1.0, 0.55, 0.15), 3.0), Vector3(0.32, 0.12, 0))
		"fire_shield":
			c = Color(1.0, 0.5, 0.1)
			U.part(_vis, U.cyl_mesh(0.45, 0.45, 0.08, 7), U.mat(Color(0.2, 0.2, 0.22), 0.3, Color(1.0, 0.4, 0.05), 1.2, 0.9), Vector3.ZERO, Vector3(90, 0, 0))
		"potion_up":
			c = Color(0.4, 1.0, 0.5)
			U.part(_vis, U.sphere_mesh(0.16, 8), U.glow(Color(0.35, 1.0, 0.5, 0.85), 2.0))
			U.part(_vis, U.cyl_mesh(0.05, 0.06, 0.16, 6), U.mat(Color(0.4, 0.25, 0.1)), Vector3(0, 0.2, 0))
	var l := OmniLight3D.new()
	l.light_color = c
	l.light_energy = 1.0 if type in ["ferro", "scaglie"] else 2.0
	l.omni_range = 2.5 if type in ["ferro", "scaglie"] else 5.0
	add_child(l)
	if type in ["fragment", "torch", "fire_shield", "potion_up"]:
		U.particles(self, c, 16, 1.4, Vector3(0.3, 0.1, 0.3), Vector3.UP, 15.0, 0.06, Vector3(0, 0.6, 0), false, 0.5)


func _physics_process(delta: float) -> void:
	_t += delta
	_vis.position.y = 0.45 + sin(_t * 2.5) * 0.12
	_vis.rotation.y += delta * 1.8
	var p := Game.player as Player
	if p == null or _taken or not p.is_alive():
		return
	var target := p.global_position + Vector3(0, 0.9, 0)
	var d := global_position.distance_to(target)
	if type in ["ferro", "scaglie"] and d < 4.0:
		global_position = global_position.move_toward(target, delta * (10.0 - d * 1.5))
	if d < 1.3:
		_collect(p)


func _collect(p: Player) -> void:
	_taken = true
	var hud = Game.hud
	match type:
		"ferro", "scaglie":
			Game.data[type] = int(Game.data[type]) + amount
			if hud:
				hud.toast("+%d %s" % [amount, "Ferro di brace" if type == "ferro" else ("Scaglia di drago" if amount == 1 else "Scaglie di drago")])
		"fragment":
			if Game.add_fragment(amount):
				Game.save_game()
				if hud:
					hud.show_dialog([{"who": "Frammento della storia (%d/6)" % Game.fragment_count(), "text": Game.FRAGMENTS[amount]}])
		"torch":
			Game.data["torch"] = true
			p.torch_on = true
			p.model.set_torch(true)
			if hud:
				hud.show_dialog([{"who": "Torcia", "text": "Hai trovato una torcia. Premi T (o il pulsante Torcia) per accenderla e spegnerla. Con la torcia accesa illumini il bosco e puoi bruciare i rovi e accendere i bracieri, ma non puoi parare con lo scudo."}])
		"fire_shield":
			Game.data["fire_shield"] = true
			p.refresh_stats()
			if hud:
				hud.show_dialog([{"who": "Scudo ignifugo", "text": "Sera ha temprato lo scudo spezzato con il metallo delle gole: ora regge le fiamme. Parando blocchi del tutto fuoco e lava schizzata, e le fiamme ti feriscono meno."}])
		"potion_up":
			Game.data["potions_max"] = int(Game.data["potions_max"]) + 1
			p.potions += 1
			if hud:
				hud.toast("Fiaschetta in più! Ora ne porti %d" % int(Game.data["potions_max"]))
	Sfx.play("pickup")
	U.burst(get_parent(), global_position + Vector3(0, 0.5, 0), Color(1.0, 0.8, 0.4), 12, 2.0)
	queue_free()
