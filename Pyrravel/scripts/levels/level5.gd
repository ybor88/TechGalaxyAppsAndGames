# Pyrravel – L'Ultimo Giuramento · Capitolo 5: Gole di Lava (piattaforme, colate, scudo ignifugo, Cavaliere Cinereo finale). © Roberto Di Flumeri
extends LevelBase

var rock_m: StandardMaterial3D
var rock_d: StandardMaterial3D


func build() -> void:
	setup_env({
		"sky_top": Color(0.1, 0.03, 0.02), "sky_hor": Color(0.55, 0.16, 0.05), "sky_bottom": Color(0.1, 0.03, 0.02),
		"fog": Color(0.24, 0.09, 0.05), "fog_d": 0.011,
		"sun": Color(1.0, 0.5, 0.3), "sun_e": 0.7, "sun_rot": Vector3(-50, 80, 0),
		"ambient": Color(0.6, 0.3, 0.22), "ambient_e": 0.5,
	})
	rock_m = U.mat(Color(0.14, 0.1, 0.09), 0.95)
	rock_d = U.mat(Color(0.08, 0.06, 0.055), 0.95)
	var basalt := U.mat(Color(0.18, 0.13, 0.11), 0.9)
	# lava che riempie il fondo del canyon
	var lava := Props.LavaZone.new().setup(Vector2(64, 230), 45.0)
	add_child(lava)
	lava.position = Vector3(0, -1.2, -95)
	bounds(Vector3(0, 0, -95), Vector2(60, 226), 40.0)
	# pareti del canyon
	for s in [-1, 1]:
		for i in 12:
			var z := 8.0 - i * 19.0
			var h := rng.randf_range(16, 26)
			U.solid_box(self, Vector3(6, h, 20), Vector3(s * (30 + rng.randf_range(0, 2)), h * 0.5 - 2, z), rock_d, Vector3(0, rng.randf_range(-6, 6), 0))
	checkpoint = Vector3(0, 0.3, 4)

	# primo tratto: sentiero di basalto attraversato dalle colate
	U.solid_box(self, Vector3(12, 3, 52), Vector3(0, -1.5, -18), basalt)
	U.solid_box(self, Vector3(8, 3, 8), Vector3(0, -1.5, 8), basalt)
	sera(Vector3(-4, 0, -2), 90.0, [
		{"who": "Sera", "text": "Ce l'hai fatta. Dammi lo scudo del tuo maestro, presto: ho il metallo giusto per temprarlo contro il fuoco."},
		{"who": "Sera", "text": "Ecco. Ora regge le fiamme: parando blocchi il fuoco del tutto. Ma la lava è un'altra storia, non metterci i piedi."},
		{"who": "Sera", "text": "E Aldric... il cavaliere nero ti aspetta in fondo alle gole. Qualunque cosa ti dica, ascoltala prima di colpire."},
	])
	altar(Vector3(4, 0, -2), -90.0)
	add_trigger(Vector3(0, 1, -8), Vector3(12, 6, 3), _give_shield)
	for i in 3:
		var lf := Props.LavaFlow.new().setup(Vector2(14, 3.2), 5.5, i * 0.3)
		add_child(lf)
		lf.position = Vector3(0, 0.01, -14 - i * 10.0)
	hint_zone(Vector3(0, 1, -10), Vector3(12, 6, 2), "Le colate scorrono a intervalli: quando la roccia si illumina, aspetta.", 4.0)
	for i in 2:
		var fj := Props.FireJet.new().setup(2.8, i * 0.5, 1.1)
		add_child(fj)
		fj.position = Vector3(-3.5 + i * 7.0, 0, -38)
	spawn_enemy("imp", Vector3(-4, 0.5, -34), 16.0)
	spawn_enemy("imp", Vector3(4, 0.5, -40), 16.0)

	# lago di lava con le piattaforme mobili
	U.solid_box(self, Vector3(8, 3, 4), Vector3(0, -1.5, -46), basalt)
	var plat_m := U.mat(Color(0.2, 0.15, 0.13), 0.9)
	var p1 := Props.MovingPlatform.new().setup(Vector3(0, -0.25, -51), Vector3(0, -0.25, -61), 4.5, Vector3(3.6, 0.5, 3.6), plat_m)
	add_child(p1)
	U.solid_box(self, Vector3(5, 3, 5), Vector3(0, -1.5, -66), basalt)
	var p2 := Props.MovingPlatform.new().setup(Vector3(-7, -0.25, -71), Vector3(7, -0.25, -71), 4.0, Vector3(3.6, 0.5, 3.6), plat_m, 0.25)
	add_child(p2)
	U.solid_box(self, Vector3(5, 3, 5), Vector3(7, -1.5, -76), basalt)
	var p3 := Props.MovingPlatform.new().setup(Vector3(7, -0.25, -81), Vector3(7, 2.75, -88), 4.0, Vector3(3.6, 0.5, 3.6), plat_m)
	add_child(p3)
	# deviazione verso l'isola del frammento
	U.solid_box(self, Vector3(4, 3, 4), Vector3(-8, -1.5, -76), basalt)
	var p4 := Props.MovingPlatform.new().setup(Vector3(-12, -0.25, -76), Vector3(-19, -0.25, -76), 3.5, Vector3(3, 0.5, 3), plat_m)
	add_child(p4)
	U.solid_box(self, Vector3(5, 3, 5), Vector3(-23.5, -1.5, -76), basalt)
	fragment(Vector3(-23.5, 0, -76))
	hint_zone(Vector3(0, 1, -47), Vector3(8, 6, 2), "Salta sulle piattaforme mentre si avvicinano. Se cadi nella lava torni indietro scottato!", 4.0)

	# sponda alta con il secondo altare
	U.solid_box(self, Vector3(16, 6, 20), Vector3(5, 0, -100), basalt)
	altar(Vector3(-0.5, 3, -96), 90.0)
	pickup("ferro", Vector3(10, 3, -94), 10)
	pickup("potion_up", Vector3(11, 3, -106))

	# ultimo tratto: salamandre, armature e getti di fuoco
	U.solid_box(self, Vector3(12, 6, 31), Vector3(3, 0, -125), basalt)
	for i in 3:
		var fj := Props.FireJet.new().setup(3.0, i * 0.33, 1.2)
		add_child(fj)
		fj.position = Vector3(-1.5 + (i % 2) * 9.0, 3, -114 - i * 6.0)
	spawn_enemy("imp", Vector3(0, 3.5, -118), 16.0)
	spawn_enemy("armor", Vector3(5, 3.5, -124), 14.0)
	spawn_enemy("imp", Vector3(7, 3.5, -130), 16.0)
	spawn_enemy("armor", Vector3(1, 3.5, -132), 14.0)

	# altopiano dello scontro finale con Corvin
	var arena_c := Vector3(3, 3, -158)
	U.solid_cyl(self, 19.0, 6.0, arena_c - Vector3(0, 3, 0), basalt, 20)
	U.part(self, U.cyl_mesh(18.5, 18.5, 0.05, 32), U.mat(Color(0.12, 0.08, 0.07), 0.9), arena_c + Vector3(0, 0.03, 0))
	ring_wall(arena_c, 19.5, 3.0, rock_d, 30.0, 22)
	var g := gate(arena_c + Vector3(0, 0, 18.9), Vector3(9.6, 4, 0.5), true)
	for i in 5:
		var a := TAU * i / 5.0 + 0.6
		var pp := arena_c + Vector3(sin(a) * 13.0, 0, cos(a) * 13.0)
		if pp.z > arena_c.z + 10.0:
			continue
		rock(pp, rng.randf_range(1.2, 1.8), rock_m)
	for i in 4:
		var fj := Props.FireJet.new().setup(4.0, i * 0.25, 1.0)
		add_child(fj)
		var a := TAU * i / 4.0 + 0.4
		fj.position = arena_c + Vector3(sin(a) * 9.0, 0, cos(a) * 9.0)
	var k := spawn_enemy("ash_knight2", arena_c + Vector3(0, 0.5, -8))
	setup_boss(k, arena_c + Vector3(0, 0.5, -8), arena_c + Vector3(0, 1, 13), Vector3(16, 6, 6), g)
	exit_pos = arena_c + Vector3(0, 0, -14)


func _give_shield() -> void:
	if bool(Game.data["fire_shield"]):
		return
	Game.data["fire_shield"] = true
	player.refresh_stats()
	Game.save_game()
	Game.hud.toast("Scudo ignifugo: ora pari anche il fuoco")


func intro_lines() -> Array:
	return [
		{"who": "Vharzul", "text": "Queste gole sono le mie ferite. La catena mi stringe, e la mia furia cola giù dalla montagna come sangue di fuoco."},
		{"who": "Aldric", "text": "Se dici il vero, perché bruci il regno invece di chiedere aiuto?"},
		{"who": "Vharzul", "text": "Chiedere? A chi? Agli uomini che mi incatenarono?"},
	]


func boss_intro_lines() -> Array:
	return [
		{"who": "Il Cavaliere Cinereo", "text": "Sei arrivato fin qui. Allora dovrai sapere cosa c'è davvero in cima alla montagna."},
		{"who": "Aldric", "text": "Lo so già, Corvin. Ho visto l'incisione a Grauhold."},
		{"who": "Il Cavaliere Cinereo", "text": "E allora perché sali ancora con la spada sguainata? Dimostrami che il tuo giuramento vale più del mio!"},
	]


func on_boss_defeated() -> void:
	var show_exit := func(): spawn_exit(exit_pos)
	Game.hud.show_dialog([
		{"who": "Il Cavaliere Cinereo", "text": "Ah... il fuoco si spegne. Ascoltami, Aldric. Quando arrivai in cima, il drago non mi attaccò. Mi guardò e basta."},
		{"who": "Il Cavaliere Cinereo", "text": "Io non ebbi il coraggio di scegliere, e la cenere mi prese. Tu... tu decidi cosa significa davvero il nostro giuramento."},
		{"who": "Aldric", "text": "Riposa, fratello. Porterò io il peso della scelta."},
	], show_exit)
