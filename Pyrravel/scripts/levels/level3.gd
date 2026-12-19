# Pyrravel – L'Ultimo Giuramento · Capitolo 3: Palude dei Giuramenti Infranti (spiriti, arma benedetta, Cavaliere Cinereo). © Roberto Di Flumeri
extends LevelBase

var fled := false


func build() -> void:
	setup_env({
		"sky_top": Color(0.05, 0.08, 0.09), "sky_hor": Color(0.2, 0.27, 0.27), "sky_bottom": Color(0.03, 0.04, 0.04),
		"fog": Color(0.16, 0.22, 0.22), "fog_d": 0.03,
		"sun": Color(0.6, 0.75, 0.8), "sun_e": 0.4, "sun_rot": Vector3(-50, -30, 0),
		"ambient": Color(0.4, 0.5, 0.52), "ambient_e": 0.45, "sat": 0.85,
	})
	var mud := U.mat(Color(0.1, 0.1, 0.08), 0.95)
	var moss := U.mat(Color(0.13, 0.16, 0.1), 0.95)
	var water := U.mat(Color(0.08, 0.14, 0.14, 0.75), 0.1, Color.BLACK, 0.0, 0.3)
	var stone := U.mat(Color(0.3, 0.31, 0.3), 0.9)
	var wood := U.mat(Color(0.16, 0.12, 0.09), 0.95)
	ground(Vector2(70, 200), Vector3(0, -0.3, -78), mud)
	bounds(Vector3(0, 0, -78), Vector2(66, 196), 20.0)
	checkpoint = Vector3(0, 0.3, 6)
	# pozze d'acqua scura e sentiero di assi
	for i in 16:
		var p := Vector3(rng.randf_range(-28, 28), -0.26, rng.randf_range(-150, 0))
		if absf(p.x) < 5.0:
			p.x += 9.0 * signf(p.x + 0.01)
		var pm := PlaneMesh.new()
		pm.size = Vector2(rng.randf_range(5, 11), rng.randf_range(5, 11))
		U.part(self, pm, water, p)
	for i in 34:
		var z := 2.0 - i * 3.0
		U.solid_box(self, Vector3(4.2, 0.25, 2.6), Vector3(sin(i * 0.4) * 1.2, -0.2, z), wood, Vector3(0, rng.randf_range(-6, 6), rng.randf_range(-2, 2)))
	U.part(self, U.box_mesh(Vector3(70, 0.02, 200)), moss, Vector3(0, -0.29, -78))
	for i in 40:
		var x := rng.randf_range(7.0, 31.0) * (1 if i % 2 == 0 else -1)
		dead_tree(Vector3(x, -0.3, rng.randf_range(-150, 4)), rng.randf_range(5, 9))
	# cimitero dei cento cavalieri: spade piantate nel fango
	for i in 26:
		var p := Vector3(rng.randf_range(-25, 25), -0.3, rng.randf_range(-100, -30))
		if absf(p.x) < 4.5:
			continue
		var s := Node3D.new()
		add_child(s)
		s.position = p
		s.rotation_degrees = Vector3(rng.randf_range(-15, 15), rng.randf_range(0, 360), rng.randf_range(-15, 15))
		U.part(s, U.box_mesh(Vector3(0.08, 1.2, 0.025)), U.mat(Color(0.45, 0.45, 0.47), 0.4, Color.BLACK, 0.0, 0.8), Vector3(0, 0.5, 0))
		U.part(s, U.box_mesh(Vector3(0.36, 0.06, 0.07)), U.mat(Color(0.4, 0.32, 0.2), 0.5, Color.BLACK, 0.0, 0.6), Vector3(0, 1.1, 0))
		if i % 3 == 0:
			U.solid_box(self, Vector3(0.9, 1.2, 0.3), p + Vector3(1.0, 0.3, 0), stone, Vector3(rng.randf_range(-10, 10), rng.randf_range(0, 360), 0))
	# fuochi fatui
	for i in 14:
		var w := Node3D.new()
		add_child(w)
		w.position = Vector3(rng.randf_range(-26, 26), rng.randf_range(0.8, 2.5), rng.randf_range(-150, 0))
		U.part(w, U.sphere_mesh(0.12, 6), U.glow(Color(0.5, 0.95, 1.0), 4.0))
		var l := OmniLight3D.new()
		l.light_color = Color(0.5, 0.9, 1.0)
		l.light_energy = 1.0
		l.omni_range = 5.0
		w.add_child(l)

	# santuario di Fra' Odone: benedizione della spada
	var shrine := Node3D.new()
	add_child(shrine)
	shrine.position = Vector3(-6, -0.3, -16)
	U.solid_box(shrine, Vector3(4, 0.5, 4), Vector3(0, 0.25, 0), stone)
	for x in [-1.6, 1.6]:
		for z in [-1.6, 1.6]:
			U.solid_box(shrine, Vector3(0.4, 3.2, 0.4), Vector3(x, 1.85, z), stone)
	U.part(shrine, U.box_mesh(Vector3(4.4, 0.4, 4.4)), stone, Vector3(0, 3.6, 0))
	U.part(shrine, U.sphere_mesh(0.3, 10), U.glow(Color(0.7, 0.9, 1.0), 3.0), Vector3(0, 1.4, 0))
	var sl := OmniLight3D.new()
	sl.light_color = Color(0.7, 0.9, 1.0)
	sl.light_energy = 2.0
	sl.omni_range = 9.0
	sl.position = Vector3(0, 2, 0)
	shrine.add_child(sl)
	var bless_lines := [
		{"who": "Fra' Odone", "text": "Sei arrivato, Aldric. Guarda queste spade piantate nel fango: sono i giuramenti dei cento. I loro spiriti non trovano pace, e la cenere li ha resi rabbiosi."},
		{"who": "Fra' Odone", "text": "L'acciaio comune li attraversa come nebbia. Porgimi la tua spada."},
		{"who": "Fra' Odone", "text": "Per il giuramento che ti lega e per quelli che furono spezzati: questa lama tocchi ciò che non ha corpo. Ora va', e libera i tuoi fratelli."},
	]
	var odone := npc("Fra' Odone", "odone", Vector3(-3.6, -0.3, -16), -90.0, bless_lines, "Parla con Fra' Odone", _bless)
	odone.position.y = -0.05
	altar(Vector3(-6, -0.05, -21), 90.0)
	spawn_enemy("ghost", Vector3(2, 0.4, -9), 9.0)
	hint_zone(Vector3(0, 1, -4), Vector3(14, 6, 4), "Uno spettro! La spada comune lo attraversa: raggiungi il santuario di Fra' Odone sulla sinistra.", 4.0)

	spawn_enemy("ghost", Vector3(-3, 0.4, -36))
	spawn_enemy("ghost", Vector3(4, 0.4, -41))
	spawn_enemy("husk", Vector3(0, 0.2, -48))
	spawn_enemy("ghost", Vector3(-5, 0.4, -60))
	spawn_enemy("ghost", Vector3(5, 0.4, -63))
	spawn_enemy("husk", Vector3(-2, 0.2, -72))
	spawn_enemy("ghost", Vector3(2, 0.4, -76))
	fragment(Vector3(19, -0.3, -58))
	pickup("ferro", Vector3(-17, -0.3, -46), 6)
	pickup("potion_up", Vector3(-22, -0.3, -98))
	pickup("ferro", Vector3(20, -0.3, -90), 6)

	altar(Vector3(6, -0.05, -88), -90.0)
	sera(Vector3(-7, -0.3, -90), 90.0, [
		{"who": "Sera", "text": "Questa palude mette i brividi persino a me. Ho visto un cavaliere in armatura nera aggirarsi tra le rovine della cappella."},
		{"who": "Sera", "text": "Si muove come uno dell'Ordine, ma la cenere gli cola dalle giunture. Para i suoi colpi al momento giusto: un tempo mi raccontavano che nessuno parava meglio di lui."},
	])

	# cortile della cappella in rovina
	var arena_c := Vector3(0, -0.3, -128)
	var chapel := U.mat(Color(0.26, 0.27, 0.26), 0.9)
	U.part(self, U.cyl_mesh(18.0, 18.0, 0.1, 32), U.mat(Color(0.2, 0.21, 0.2), 0.9), arena_c + Vector3(0, 0.05, 0))
	ring_wall(arena_c, 20.0, 5.0, chapel, 26.0, 20)
	var g := gate(Vector3(0, -0.3, -108.2), Vector3(8.6, 5, 0.5), true)
	stone_wall(Vector3(-4.6, -0.3, -108.2), Vector3(-9.3, -0.3, -108.6), 5.5, 1.2, chapel)
	stone_wall(Vector3(4.6, -0.3, -108.2), Vector3(9.3, -0.3, -108.6), 5.5, 1.2, chapel)
	for i in 6:
		var a := TAU * i / 6.0 + 0.5
		var p := arena_c + Vector3(sin(a) * 14.0, 0, cos(a) * 14.0)
		if p.z > -113.0:
			continue
		pillar(p, 7.0, 0.7, i % 2 == 0)
	U.solid_box(self, Vector3(10, 7, 1.2), arena_c + Vector3(0, 3.5, -19), chapel)
	U.part(self, U.box_mesh(Vector3(3, 4, 0.2)), U.glow(Color(0.4, 0.6, 0.7), 0.6), arena_c + Vector3(0, 4.5, -18.3))
	for i in 4:
		var a := TAU * i / 4.0 + 0.8
		torch_post(arena_c + Vector3(sin(a) * 16.0, 0, cos(a) * 16.0), Color(0.5, 0.85, 1.0), 2.0, 14.0)
	var k := spawn_enemy("ash_knight", arena_c + Vector3(0, 0.4, -8))
	k.threshold.connect(_on_knight_threshold)
	setup_boss(k, arena_c + Vector3(0, 0.4, -8), Vector3(0, 1, -113), Vector3(16, 6, 6), g)
	exit_pos = arena_c + Vector3(0, 0, -14)


func _bless() -> void:
	if bool(Game.data["blessed"]):
		return
	Game.data["blessed"] = true
	player.refresh_stats()
	Sfx.play("altar")
	U.burst(self, player.global_position + Vector3(0, 1.4, 0), Color(0.7, 0.9, 1.0), 50, 4.0, 0.12)
	Game.hud.hint("La tua spada è benedetta: ora puoi colpire gli spettri.", 4.0)
	Game.save_game()


func _on_knight_threshold(e: Enemy, _frac: float) -> void:
	if fled:
		return
	fled = true
	e.invulnerable = true
	e.active = false
	e.state = "idle"
	var go := func():
		U.burst(self, e.hit_center(), Color(0.6, 0.6, 0.6), 70, 6.0, 0.18)
		Sfx.play("fire", 0.0, 0.6)
		pickup("scaglie", e.global_position + Vector3(0.5, 0, 0), 1)
		pickup("ferro", e.global_position + Vector3(-0.5, 0, 0), 18)
		e.visible = false
		e.remove_from_group("hittable")
		e.collision_layer = 0
		e.queue_free()
		_boss_killed()
	Game.hud.show_dialog([
		{"who": "Il Cavaliere Cinereo", "text": "Basta così. Sei migliore di quanto pensassi, Aldric."},
		{"who": "Aldric", "text": "Corvin, fermati! Che cosa ti è successo sulla montagna?"},
		{"who": "Il Cavaliere Cinereo", "text": "Ho visto la verità, e la verità brucia. Ci rivedremo nelle Gole di Lava, dove il fuoco non perdona."},
	], go)


func on_boss_reset() -> void:
	fled = false


func intro_lines() -> Array:
	return [
		{"who": "Vharzul", "text": "Li senti? Sono i tuoi fratelli. Salirono per uccidermi credendo di salvare il regno. Nessuno disse loro la verità."},
		{"who": "Aldric", "text": "Quale verità?"},
		{"who": "Vharzul", "text": "Quella che il tuo re ha sepolto sotto la cenere."},
	]


func boss_intro_lines() -> Array:
	return [
		{"who": "Il Cavaliere Cinereo", "text": "Aldric. Ti ricordi di me? Eravamo cento. Io sono l'unico che la montagna non ha voluto bruciare."},
		{"who": "Aldric", "text": "Ser Corvin... la cenere ti ha divorato l'anima."},
		{"who": "Il Cavaliere Cinereo", "text": "La cenere mi ha aperto gli occhi. Il giuramento era una menzogna. Vediamo se la tua spada vale ancora qualcosa."},
	]


func on_boss_defeated() -> void:
	var show_exit := func(): spawn_exit(exit_pos)
	grant_power("aura", show_exit)
