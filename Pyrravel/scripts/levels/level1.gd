# Pyrravel – L'Ultimo Giuramento · Capitolo 1: Borgo di Cenere (tutorial, boss Lupo di Brace). © Roberto Di Flumeri
extends LevelBase


func build() -> void:
	setup_env({
		"sky_top": Color(0.1, 0.07, 0.07), "sky_hor": Color(0.48, 0.26, 0.16), "sky_bottom": Color(0.06, 0.04, 0.04),
		"fog": Color(0.26, 0.19, 0.16), "fog_d": 0.009,
		"sun": Color(1.0, 0.7, 0.5), "sun_e": 1.1, "sun_rot": Vector3(-42, 150, 0),
		"ambient": Color(0.5, 0.44, 0.42), "ambient_e": 0.6, "sat": 0.92,
	})
	var dirt := U.mat(Color(0.17, 0.155, 0.145), 0.95)
	var road := U.mat(Color(0.3, 0.27, 0.24), 0.95)
	var wood := U.mat(Color(0.12, 0.08, 0.06), 0.95)
	var stone := U.mat(Color(0.3, 0.28, 0.27), 0.9)
	ground(Vector2(76, 230), Vector3(0, 0, -88), dirt)
	U.part(self, U.box_mesh(Vector3(7, 0.04, 128)), road, Vector3(0, 0.02, -62))
	bounds(Vector3(0, 0, -88), Vector2(70, 222))
	checkpoint = Vector3(0, 0.3, 6)
	start_yaw = 0.0

	# ingresso del borgo: portale di legno bruciato e staccionate
	U.solid_box(self, Vector3(0.5, 5, 0.5), Vector3(-4.5, 2.5, -2), wood)
	U.solid_box(self, Vector3(0.5, 3.2, 0.5), Vector3(4.5, 1.6, -2), wood)
	U.part(self, U.box_mesh(Vector3(9.5, 0.4, 0.4)), wood, Vector3(-0.5, 4.6, -2), Vector3(0, 0, -8))
	for side in [-1, 1]:
		for i in 6:
			U.solid_box(self, Vector3(0.18, 1.3, 0.18), Vector3(side * (6.0 + i * 2.2), 0.65, -2.0), wood)
		U.part(self, U.box_mesh(Vector3(12, 0.12, 0.1)), wood, Vector3(side * 11.5, 0.9, -2.0))
	torch_post(Vector3(-5.5, 0, 0))

	# case bruciate lungo la strada
	var left_z := [-20.0, -32.0, -46.0, -72.0, -86.0, -100.0, -112.0]
	var right_z := [-16.0, -30.0, -44.0, -74.0, -84.0, -98.0, -114.0]
	for z in left_z:
		house(Vector3(-13.5 - rng.randf_range(0, 4), 0, z), 90.0, Vector3(rng.randf_range(5, 7), rng.randf_range(3, 4.2), rng.randf_range(4.5, 6)))
	for z in right_z:
		house(Vector3(14.5 + rng.randf_range(0, 4), 0, z), -90.0, Vector3(rng.randf_range(5, 7), rng.randf_range(3, 4.2), rng.randf_range(4.5, 6)))
	for i in 18:
		dead_tree(Vector3(rng.randf_range(24, 33) * (1 if i % 2 == 0 else -1), 0, rng.randf_range(-125, 5)), rng.randf_range(5, 8), i % 4 == 0)
	scatter(func(p: Vector3): rock(p, rng.randf_range(0.4, 1.1)), 22, Vector3(0, 0, -60), Vector2(60, 130), 10.0)
	for i in 10:
		var z := -10.0 - i * 11.0
		torch_post(Vector3(4.6 * (1 if i % 2 == 0 else -1), 0, z), Color(1.0, 0.55, 0.2), 1.6, 9.0)

	# piazza con la fontana secca, l'altare di Fra' Odone e la fucina di Sera
	U.solid_cyl(self, 2.6, 0.9, Vector3(0, 0.45, -60), stone, 12)
	U.part(self, U.cyl_mesh(2.2, 2.2, 0.1, 12), U.mat(Color(0.1, 0.08, 0.07)), Vector3(0, 0.92, -60))
	U.solid_cyl(self, 0.35, 2.4, Vector3(0, 1.2, -60), stone, 8)
	altar(Vector3(-7, 0, -58), 90.0)
	npc("Fra' Odone", "odone", Vector3(-7.5, 0, -62.5), 90.0, [
		{"who": "Fra' Odone", "text": "Aldric! Il borgo è perduto, ma gli altari dell'Ordine resistono ancora. Prega davanti a uno di essi: io sentirò la tua preghiera, salverò il tuo cammino e riempirò le tue fiaschette."},
		{"who": "Fra' Odone", "text": "Se cadrai, il Giuramento ti riporterà all'ultimo altare in cui hai pregato. E ricorda le rune: dove le vedi brillare, lì il nemico è più fragile."},
	], "Parla con Fra' Odone")
	sera(Vector3(8, 0, -61), -90.0, [
		{"who": "Sera", "text": "Un cavaliere dell'Ordine, vivo? Allora non è ancora finita. Sono Sera, fabbra errante."},
		{"who": "Sera", "text": "Portami il ferro di brace che lasciano le bestie e io renderò più forti la tua spada, lo scudo e l'armatura. Le scaglie di drago, poi, valgono più dell'oro."},
		{"who": "Sera", "text": "Del drago so più di quanto raccontino nelle taverne... ma ne parleremo quando avrai visto la montagna da vicino."},
	])

	# tutorial
	hint_zone(Vector3(0, 1, 0), Vector3(14, 6, 4), kb("Muoviti con WASD e guarda intorno con il mouse. Spazio per saltare.", "Usa la levetta a sinistra per muoverti e trascina sul lato destro per guardarti intorno."), 5.0)
	hint_zone(Vector3(0, 1, -13), Vector3(20, 6, 4), kb("Clic sinistro per attaccare: premilo più volte per una combo di tre colpi. F per un colpo pesante che sbilancia i nemici.", "Premi Attacco più volte per una combo di tre colpi, Pesante per un colpo che sbilancia i nemici."), 6.0)
	hint_zone(Vector3(0, 1, -31), Vector3(20, 6, 4), kb("Shift per schivare rotolando. Tieni premuto il clic destro per parare: se lo premi proprio mentre arriva il morso fai una PARATA PERFETTA e il nemico resta stordito.", "Schiva per rotolare via. Tieni premuto Para per difenderti: se lo tocchi proprio mentre arriva il colpo fai una PARATA PERFETTA e il nemico resta stordito."), 7.0)
	hint_zone(Vector3(0, 1, -50), Vector3(20, 6, 4), kb("Tab per mirare un nemico, R per bere una fiaschetta. Più avanti c'è un altare: premi E per pregare e salvare.", "Mira per agganciare un nemico, Pozione per curarti. Più avanti c'è un altare: avvicinati e premi Usa per salvare."), 6.0)
	hint_zone(Vector3(0, 1, -68), Vector3(20, 6, 4), "Raccogli il ferro di brace dei nemici e portalo a Sera per potenziarti. Nelle case in rovina si nascondono oggetti preziosi.", 5.0)

	spawn_enemy("wolf", Vector3(0, 0.5, -24), 12.0)
	spawn_enemy("wolf", Vector3(-3, 0.5, -41), 13.0)
	spawn_enemy("wolf", Vector3(3, 0.5, -43), 13.0)
	spawn_enemy("wolf", Vector3(-4, 0.5, -77))
	spawn_enemy("wolf", Vector3(5, 0.5, -79))
	spawn_enemy("wolf", Vector3(0, 0.5, -92))
	spawn_enemy("wolf", Vector3(-6, 0.5, -95))
	spawn_enemy("wolf", Vector3(6, 0.5, -96))
	spawn_enemy("wolf", Vector3(-2, 0.5, -107))
	spawn_enemy("wolf", Vector3(3, 0.5, -109))

	pickup("ferro", Vector3(-14.5, 0, -46), 4)
	pickup("ferro", Vector3(15.5, 0, -30), 4)
	pickup("potion_up", Vector3(-21, 0, -100))
	fragment(Vector3(16.5, 0, -84))

	# secondo altare prima dell'arena
	altar(Vector3(6, 0, -121), -90.0)

	# arena del Lupo di Brace
	var arena_c := Vector3(0, 0, -152)
	var palisade := U.mat(Color(0.14, 0.1, 0.08), 0.95)
	ring_wall(arena_c, 21.0, 4.0, palisade, 26.0, 20)
	stone_wall(Vector3(-4.6, 0, -131.2), Vector3(-9, 0, -131.6), 4.5, 1.0, palisade)
	stone_wall(Vector3(4.6, 0, -131.2), Vector3(9, 0, -131.6), 4.5, 1.0, palisade)
	var g := gate(Vector3(0, 0, -131.2), Vector3(8.6, 4.5, 0.4), true)
	for i in 6:
		var a := TAU * i / 6.0 + 0.4
		var p := arena_c + Vector3(sin(a) * 14.0, 0, cos(a) * 14.0)
		if p.z > -136.0:
			continue
		rock(p, rng.randf_range(1.0, 1.6))
	for i in 5:
		var a := TAU * i / 5.0 + 0.2
		torch_post(arena_c + Vector3(sin(a) * 19.0, 0, cos(a) * 19.0), Color(1.0, 0.5, 0.15), 2.2, 14.0)
	U.part(self, U.cyl_mesh(17.0, 17.0, 0.05, 32), U.mat(Color(0.14, 0.1, 0.09), 0.95), arena_c + Vector3(0, 0.03, 0))
	var b := spawn_enemy("ember_wolf", arena_c + Vector3(0, 0.6, -6))
	b.model().rotation.y = 0.0
	setup_boss(b, arena_c + Vector3(0, 0.6, -6), Vector3(0, 1, -138), Vector3(16, 6, 6), g)
	exit_pos = arena_c + Vector3(0, 0, -12)


func intro_lines() -> Array:
	return [
		{"who": "Una voce nella mente", "text": "Un altro cavaliere... Cento ne sono saliti prima di te, e la montagna li ha bruciati tutti. Torna indietro, piccolo giurato."},
		{"who": "Aldric", "text": "Ho giurato sul nome del mio maestro. Salirò fino in cima, Vharzul."},
	]


func boss_intro_lines() -> Array:
	return [
		{"who": "Aldric", "text": "Quella bestia... ha il fuoco del drago nelle vene. È lei che ha bruciato il borgo."},
	]


func on_boss_defeated() -> void:
	var show_exit := func(): spawn_exit(exit_pos)
	var talk := func():
		Game.hud.show_dialog([
			{"who": "Vharzul", "text": "Il mio fuoco scorreva in quel lupo come scorre in tutta Valdren. Ogni bestia che abbatti è una scintilla che qualcuno mi ha rubato."},
			{"who": "Aldric", "text": "Rubato? Che cosa intendi?"},
			{"who": "Vharzul", "text": "Sali, cavaliere. La Foresta dei Rami Neri ti aspetta. Lì il buio è più profondo della cenere."},
		], show_exit)
	grant_power("dash", talk)
