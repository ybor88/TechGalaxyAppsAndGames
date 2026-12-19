# Pyrravel – L'Ultimo Giuramento · Capitolo 6: Vetta di Pyrravel (Vharzul in 3 fasi, scelta finale). © Roberto Di Flumeri
extends LevelBase

var dragon: Dragon
var lava: Props.LavaZone
var tiles: Array = []
var arena_c := Vector3(0, 0, -100)
var ballistas: Array = []


func build() -> void:
	setup_env({
		"sky_top": Color(0.08, 0.02, 0.02), "sky_hor": Color(0.5, 0.12, 0.04), "sky_bottom": Color(0.12, 0.03, 0.02),
		"fog": Color(0.22, 0.08, 0.05), "fog_d": 0.009,
		"sun": Color(1.0, 0.45, 0.25), "sun_e": 0.8, "sun_rot": Vector3(-35, 200, 0),
		"ambient": Color(0.6, 0.28, 0.2), "ambient_e": 0.5,
	})
	var basalt := U.mat(Color(0.16, 0.12, 0.1), 0.9)
	var basalt_d := U.mat(Color(0.09, 0.07, 0.06), 0.95)
	var obsid := U.mat(Color(0.05, 0.04, 0.05), 0.3, Color.BLACK, 0.0, 0.3)
	lava = Props.LavaZone.new().setup(Vector2(110, 190), 45.0)
	add_child(lava)
	lava.position = Vector3(0, -2.0, -55)
	bounds(Vector3(0, 0, -55), Vector2(100, 180), 50.0)
	# pinnacoli lontani
	for i in 26:
		var a := rng.randf_range(0, TAU)
		var r := rng.randf_range(36, 48)
		var h := rng.randf_range(10, 30)
		U.part(self, U.cyl_mesh(rng.randf_range(0.5, 2.0), rng.randf_range(3, 6), h, 6), basalt_d, arena_c + Vector3(sin(a) * r, h * 0.5 - 3, cos(a) * r * 1.3))
	checkpoint = Vector3(0, 0.3, 4)
	if bool(Game.data.get("l6_camp", false)):
		checkpoint = Vector3(4, 0.3, -52)

	# sentiero verso la vetta
	U.solid_box(self, Vector3(14, 4, 64), Vector3(0, -2, -26), basalt)
	U.solid_box(self, Vector3(10, 4, 18), Vector3(0, -2, -66), basalt)
	for i in 14:
		var z := 2.0 - i * 4.4
		var s := 1 if i % 2 == 0 else -1
		rock(Vector3(s * rng.randf_range(5.5, 6.5), 0, z), rng.randf_range(0.8, 1.6), basalt_d)
	spawn_enemy("imp", Vector3(-3, 0.5, -16), 16.0)
	spawn_enemy("ghost", Vector3(3, 0.5, -22), 14.0)
	spawn_enemy("armor", Vector3(0, 0.5, -30), 14.0)
	spawn_enemy("imp", Vector3(4, 0.5, -38), 16.0)
	spawn_enemy("ghost", Vector3(-4, 0.5, -40), 14.0)
	spawn_enemy("husk", Vector3(0, 0.5, -44), 14.0)
	pickup("ferro", Vector3(-5, 0, -8), 12)
	fragment(Vector3(5.5, 0, -33))
	var fj := Props.FireJet.new().setup(3.2, 0.0, 1.1)
	add_child(fj)
	fj.position = Vector3(0, 0, -26)

	# accampamento: ultimo altare, Sera e Fra' Odone
	var a := altar(Vector3(-5, 0, -52), 90.0)
	a.on_use = func(): Game.data["l6_camp"] = true
	sera(Vector3(5.5, 0, -49), -90.0, [
		{"who": "Sera", "text": "Eccoci. Sopra di noi c'è il nido. Lo senti il calore? Non è rabbia, è dolore."},
		{"who": "Sera", "text": "Mio nonno forgiò la catena di Grauhold. È per questo che vago di fucina in fucina: cerco di rimediare. Qualunque cosa sceglierai, la tua spada sarà la migliore che io abbia mai temprato."},
	])
	npc("Fra' Odone", "odone", Vector3(-5.5, 0, -57), 90.0, [
		{"who": "Fra' Odone", "text": "Il Libro del Giuramento dice: proteggi il regno. Non dice: uccidi il drago. Gli uomini hanno aggiunto quelle parole dopo."},
		{"who": "Fra' Odone", "text": "Quando sarai lassù, ascolta il tuo cuore prima della tua spada. E se hai raccolto tutti i frammenti della storia, il regno potrà conoscere la verità intera."},
		{"who": "Fra' Odone", "text": "Nel combattimento: colpisci le zampe quando è a terra; quando vola riparati dietro i pilastri e usa le baliste; quando si accascia, colpisci la runa sul petto."},
	], "Parla con Fra' Odone")

	# arena: disco centrale e anello esterno che crollerà
	U.solid_cyl(self, 14.0, 4.0, arena_c + Vector3(0, -1.2, 0), obsid, 24)
	U.part(self, U.cyl_mesh(13.6, 13.6, 0.05, 32), U.mat(Color(0.12, 0.08, 0.07), 0.9), arena_c + Vector3(0, 0.82, 0))
	var rune_ring := TorusMesh.new()
	rune_ring.inner_radius = 9.0
	rune_ring.outer_radius = 9.4
	rune_ring.rings = 48
	U.part(self, rune_ring, U.glow(Color(1.0, 0.45, 0.1), 1.5), arena_c + Vector3(0, 0.85, 0), Vector3.ZERO, Vector3(1, 0.05, 1))
	var segs := 14
	for i in segs:
		var ang := TAU * (i + 0.5) / segs
		var t := StaticBody3D.new()
		t.collision_layer = U.LAYER_WORLD
		add_child(t)
		t.position = arena_c + Vector3(sin(ang) * 20.0, -1.5, cos(ang) * 20.0)
		t.rotation.y = ang
		var cs := CollisionShape3D.new()
		var sh := BoxShape3D.new()
		sh.size = Vector3(2.0 * 26.0 * sin(PI / segs) + 0.4, 3.0, 12.6)
		cs.shape = sh
		t.add_child(cs)
		U.part(t, U.box_mesh(sh.size), basalt)
		tiles.append(t)
	var pillar_angles := [50.0, 100.0, 150.0, 210.0, 260.0, 310.0]
	for deg in pillar_angles:
		var ang := deg_to_rad(deg)
		var idx := int(floor(ang / TAU * segs)) % segs
		var tile: StaticBody3D = tiles[idx]
		var p := U.solid_cyl(tile, 1.3, 9.0, Vector3.ZERO, U.mat(Color(0.25, 0.22, 0.2), 0.9), 10)
		p.global_position = arena_c + Vector3(sin(ang) * 18.5, 4.5, cos(ang) * 18.5)
	for deg in [75.0, 180.0, 285.0]:
		var ang := deg_to_rad(deg)
		var idx := int(floor(ang / TAU * segs)) % segs
		var tile: StaticBody3D = tiles[idx]
		var bl := Props.Ballista.new()
		bl.can_fire = func(): return dragon != null and dragon.phase == 2 and dragon.state in ["flying", "breath_pass"]
		bl.on_fire = _fire_bolt
		tile.add_child(bl)
		bl.global_position = arena_c + Vector3(sin(ang) * 23.0, 0.0, cos(ang) * 23.0)
		bl.look_at(arena_c, Vector3.UP)
		ballistas.append(bl)
	for i in 6:
		var ang := TAU * i / 6.0 + 0.25
		torch_post(arena_c + Vector3(sin(ang) * 12.5, 0.8, cos(ang) * 12.5), Color(1.0, 0.45, 0.15), 2.0, 14.0)

	dragon = Dragon.new()
	add_child(dragon)
	dragon.center = arena_c + Vector3(0, 0.8, 0)
	dragon.global_position = arena_c + Vector3(0, 0.8, -4)
	dragon.phase_changed.connect(_on_phase)
	dragon.defeated.connect(_on_dragon_defeated)
	setup_boss(dragon, dragon.global_position, Vector3(0, 1, -79), Vector3(14, 6, 6), null)


# ------------------------------------------------------------------ baliste
func _fire_bolt(origin: Vector3, dir: Vector3) -> void:
	var b := Bolt.new()
	b.target = dragon
	b.dir = dir
	add_child(b)
	b.global_position = origin
	Game.hud.hint("Dardo scagliato!", 1.2)


class Bolt extends Node3D:
	var target: Dragon
	var dir := Vector3.FORWARD
	var life := 2.5

	func _ready() -> void:
		var iron := U.mat(Color(0.3, 0.3, 0.32), 0.4, Color.BLACK, 0.0, 0.8)
		U.part(self, U.cyl_mesh(0.08, 0.08, 2.6, 6), U.mat(Color(0.35, 0.22, 0.1)), Vector3.ZERO, Vector3(90, 0, 0))
		U.part(self, U.prism_mesh(Vector3(0.3, 0.5, 0.3)), iron, Vector3(0, 0, -1.4), Vector3(-90, 0, 0))
		U.particles(self, Color(1.0, 0.8, 0.5), 20, 0.4, Vector3(0.05, 0.05, 0.05), Vector3.BACK, 10.0, 0.08, Vector3.ZERO, false, 1.0)

	func _physics_process(delta: float) -> void:
		life -= delta
		if target and is_instance_valid(target):
			var aim := target.body.global_position
			dir = dir.lerp((aim - global_position).normalized(), clampf(delta * 4.0, 0.0, 1.0)).normalized()
			if global_position.distance_to(aim) < 4.5:
				target.bolt_hit()
				queue_free()
				return
		global_position += dir * 42.0 * delta
		if dir.length() > 0.01:
			look_at(global_position + dir, Vector3.UP)
		if life <= 0.0:
			queue_free()


# ------------------------------------------------------------------ fasi del drago
func _on_phase(n: int) -> void:
	match n:
		2:
			Game.hud.show_dialog([
				{"who": "Vharzul", "text": "Mi ferisci come mi ferirono loro, con l'acciaio. Vediamo se sai combattere ciò che vola, cavaliere!"},
			], func(): Game.hud.hint("Riparati dietro i pilastri dal soffio di fuoco e usa le baliste (E) quando Vharzul ti passa vicino: servono 3 dardi.", 6.0))
		3:
			Game.hud.show_dialog([
				{"who": "Vharzul", "text": "La catena... brucia... Il re mi incatenò qui per rubarmi il fuoco, e da allora la montagna piange cenere."},
				{"who": "Vharzul", "text": "Colpisci, se devi. Ma guarda bene che cosa colpisci, Aldric dell'Ordine."},
			], _collapse_arena)


func _collapse_arena() -> void:
	Game.hud.hint("L'arena crolla e la lava sale! Resta sul disco centrale.", 5.0)
	Sfx.play("explode", 2.0, 0.4)
	for i in tiles.size():
		var t: StaticBody3D = tiles[i]
		var delay := 1.0 + i * 0.35
		var tw := create_tween()
		tw.tween_interval(delay)
		tw.tween_property(t, "position:y", t.position.y - 0.3, 0.6).set_trans(Tween.TRANS_SINE)
		tw.tween_property(t, "position:y", t.position.y - 9.0, 1.4).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_IN)
		tw.tween_callback(func(): t.visible = false)
	var lt := create_tween()
	lt.tween_interval(2.0)
	lt.tween_method(lava.set_surface, -2.0, 0.35, 7.0)
	if player:
		player.shake = 1.0


func debug_phase(n: int) -> void:
	if n >= 2:
		dragon.leg_hp = 0.0
		dragon._to_phase2()
		dragon.global_position = arena_c + Vector3(15, 13, 15)
		dragon.state = "flying"
	if n >= 3:
		dragon.bolts = 3
		dragon.global_position = dragon.center
		dragon._to_phase3()


func _on_dragon_defeated() -> void:
	boss_done = true
	boss_active = false
	Game.hud.hide_boss()
	Sfx.music("title")
	var ask := func():
		Game.hud.show_choice("Vharzul giace davanti a te, la runa della catena incrinata sul petto. Il tuo giuramento è uccidere il drago o rendergli giustizia?", [
			{"text": "Uccidi Vharzul", "cb": _ending_kill},
			{"text": "Spezza la catena e liberalo", "cb": _ending_free},
		])
	var speak := func():
		Game.hud.show_dialog([
			{"who": "Vharzul", "text": "Hai vinto, ultimo dei cento. La tua spada è sul mio cuore e sulla mia catena. Scegli."},
		], ask)
	get_tree().create_timer(2.0).timeout.connect(speak)


func _ending_kill() -> void:
	Game.main.show_ending("Finale: Il Giuramento della Spada", [
		{"who": "Aldric", "text": "Il giuramento era chiaro. Perdonami, Vharzul."},
		{"who": "Valdren", "text": "La spada di Aldric trafigge il cuore del drago. La cenere smette di cadere, ma il monte resta freddo e spento."},
		{"who": "Valdren", "text": "Valdren sopravvive, senza più un fuoco a scaldare le sue valli. Gli inverni tornano lunghi, e nessuno ricorderà perché."},
	], "kill")


func _ending_free() -> void:
	var lines := [
		{"who": "Aldric", "text": "Ho giurato di proteggere il regno. E il regno, un tempo, eri tu."},
		{"who": "Valdren", "text": "La lama spezza la runa e la catena cade in frantumi. Vharzul si leva in volo e il suo fuoco torna a scaldare le valli. La cenere si dirada."},
	]
	if Game.fragment_count() >= 6:
		lines.append_array([
			{"who": "Vharzul", "text": "Hai raccolto la mia storia pagina dopo pagina, cavaliere. Ora la racconterai al regno, e il nome di Ostram non nasconderà più la verità."},
			{"who": "Valdren", "text": "Aldric scende dal monte con il Libro del Giuramento completo. Davanti al popolo legge la verità, e per la prima volta da cento anni il drago e il regno vegliano insieme su Valdren."},
			{"who": "Valdren", "text": "L'Ordine rinasce, con un nuovo giuramento: proteggere tutto ciò che vive sotto il monte. Anche il suo custode."},
		])
		Game.main.show_ending("Finale vero: Il Custode del Monte", lines, "true")
	else:
		lines.append({"who": "Valdren", "text": "Ma senza la storia completa, in molti a Valdren temono ancora il drago, e guardano Aldric come un traditore. Forse un giorno la verità verrà a galla."})
		Game.main.show_ending("Finale: Il Giuramento della Giustizia", lines, "free")


# ------------------------------------------------------------------ morte durante lo scontro
func respawn_player() -> void:
	if boss_active and not boss_done:
		Game.data["l6_camp"] = true
		Game.save_game()
		Game.main.start_level(6)
		return
	super.respawn_player()


func intro_lines() -> Array:
	return [
		{"who": "Vharzul", "text": "Sei arrivato, ultimo dei cento. Nessun altro ha visto la vetta da così vicino ed è rimasto vivo per raccontarlo."},
		{"who": "Aldric", "text": "Ho visto la tua catena, Vharzul. Ho visto l'incisione del re. Ma hai ridotto il regno in cenere."},
		{"who": "Vharzul", "text": "Allora sali. E quando sarai davanti a me, decidi chi è il mostro."},
	]


func boss_intro_lines() -> Array:
	return [
		{"who": "Vharzul", "text": "Mostrami il tuo giuramento, cavaliere!"},
	]
