# Pyrravel – L'Ultimo Giuramento · Capitolo 2: Foresta dei Rami Neri (torcia, arrampicata, bracieri, boss Treant). © Roberto Di Flumeri
extends LevelBase

var braziers_lit := 0
var stone_gate: Props.Gate


func build() -> void:
	setup_env({
		"sky_top": Color(0.02, 0.02, 0.04), "sky_hor": Color(0.1, 0.09, 0.12), "sky_bottom": Color(0.02, 0.02, 0.02),
		"fog": Color(0.08, 0.075, 0.09), "fog_d": 0.022,
		"sun": Color(0.65, 0.65, 0.8), "sun_e": 0.55, "sun_rot": Vector3(-60, 30, 0),
		"ambient": Color(0.5, 0.5, 0.58), "ambient_e": 0.7, "exposure": 1.35, "sat": 0.9,
	})
	var soil := U.mat(Color(0.08, 0.075, 0.07), 0.95)
	var ash_m := U.mat(Color(0.16, 0.15, 0.15), 0.95)
	var cliff := U.mat(Color(0.18, 0.16, 0.15), 0.95)
	# parte bassa del bosco
	ground(Vector2(64, 76), Vector3(0, 0, -30), soil)
	U.part(self, U.box_mesh(Vector3(6, 0.04, 70)), ash_m, Vector3(0, 0.02, -30))
	# altopiano (si sale arrampicandosi)
	U.solid_box(self, Vector3(64, 6, 110), Vector3(0, 2, -123), cliff, Vector3.ZERO, false)
	U.part(self, U.box_mesh(Vector3(64, 0.05, 110)), soil, Vector3(0, 5.03, -123))
	bounds(Vector3(0, 0, -72), Vector2(62, 164), 30.0)
	checkpoint = Vector3(0, 0.3, 4)

	pickup("torch", Vector3(0, 0, -5))
	hint_zone(Vector3(0, 1, -3), Vector3(14, 6, 4), "Nella foresta il buio è fitto. Raccogli la torcia e accendila.", 4.0)

	# alberi carbonizzati ai lati del sentiero
	for i in 70:
		var x := rng.randf_range(5.0, 30.0) * (1 if i % 2 == 0 else -1)
		var z := rng.randf_range(-66.0, 6.0)
		dead_tree(Vector3(x, 0, z), rng.randf_range(6, 11), i % 9 == 0)
	for i in 70:
		var x := rng.randf_range(4.0, 30.0) * (1 if i % 2 == 0 else -1)
		var z := rng.randf_range(-176.0, -70.0)
		if z < -120.0 and z > -170.0 and absf(x) < 22.0:
			continue
		dead_tree(Vector3(x, 5, z), rng.randf_range(6, 11), i % 9 == 0)
	scatter(func(p: Vector3): rock(p, rng.randf_range(0.5, 1.2), cliff), 16, Vector3(0, 0, -30), Vector2(56, 60), 8.0)

	# rovi che sbarrano il sentiero
	var th := Props.Thorns.new().setup(Vector3(12, 3, 1.5))
	add_child(th)
	th.position = Vector3(0, 0, -22)
	U.wall(self, Vector3(25, 6, 1.5), Vector3(-18.5, 3, -22))
	U.wall(self, Vector3(25, 6, 1.5), Vector3(18.5, 3, -22))
	for i in 14:
		dead_tree(Vector3(rng.randf_range(6.5, 30.0) * (1 if i % 2 == 0 else -1), 0, -22 + rng.randf_range(-1.0, 1.0)), rng.randf_range(6, 9))
	hint_zone(Vector3(0, 1, -17), Vector3(14, 6, 4), kb("Avvicinati ai rovi con la torcia accesa e premi E per bruciarli.", "Avvicinati ai rovi con la torcia accesa e premi Usa per bruciarli."), 4.0)

	spawn_enemy("husk", Vector3(-3, 0.5, -36), 13.0)
	spawn_enemy("wolf", Vector3(4, 0.5, -40), 13.0)
	spawn_enemy("husk", Vector3(2, 0.5, -52), 13.0)
	spawn_enemy("wolf", Vector3(-5, 0.5, -55), 13.0)
	spawn_enemy("wolf", Vector3(5, 0.5, -57), 13.0)
	pickup("ferro", Vector3(-12, 0, -45), 5)
	pickup("potion_up", Vector3(24, 0, -58))
	altar(Vector3(-6, 0, -30), 90.0)

	# parete con i rampicanti
	var cw := Props.ClimbWall.new().setup(Vector3(5, 5, 1.2))
	add_child(cw)
	cw.position = Vector3(0, 0, -67.4)
	hint_zone(Vector3(0, 1, -63), Vector3(14, 6, 5), kb("La parete con i rampicanti si può scalare: mettiti di fronte e premi Spazio, poi W per salire.", "La parete con i rampicanti si può scalare: mettiti di fronte e premi Salta, poi spingi la levetta in avanti."), 5.0)

	# sull'altopiano
	altar(Vector3(-7, 5, -76), 90.0)
	spawn_enemy("husk", Vector3(-8, 5.5, -90), 14.0)
	spawn_enemy("husk", Vector3(9, 5.5, -92), 14.0)
	spawn_enemy("wolf", Vector3(0, 5.5, -96), 14.0)
	# enigma dei tre bracieri
	for x in [-14.0, 0.0, 14.0]:
		var b := Props.Brazier.new()
		add_child(b)
		b.position = Vector3(x, 5, -88 if x != 0.0 else -84)
		b.on_use = _brazier_lit
	stone_gate = gate(Vector3(0, 5, -104), Vector3(10, 6, 0.6))
	var wallm := U.mat(Color(0.22, 0.2, 0.19), 0.95)
	U.solid_box(self, Vector3(26, 7, 1.6), Vector3(-18, 8.5, -104), wallm)
	U.solid_box(self, Vector3(26, 7, 1.6), Vector3(18, 8.5, -104), wallm)
	for x in [-5.6, 5.6]:
		U.solid_box(self, Vector3(1.4, 7.5, 1.8), Vector3(x, 8.75, -104), wallm)
		U.part(self, U.box_mesh(Vector3(0.8, 0.8, 0.1)), U.glow(Color(1.0, 0.5, 0.15), 1.5), Vector3(x, 10, -103.0))
	hint_zone(Vector3(0, 6, -80), Vector3(20, 6, 4), "Un cancello di pietra sbarra la strada. Le tre rune si accendono con il fuoco: accendi i bracieri con la torcia.", 5.0)

	sera(Vector3(-8, 5, -111), 90.0, [
		{"who": "Sera", "text": "Hai acceso i bracieri? Allora l'Ordine non ti ha insegnato solo a menare fendenti."},
		{"who": "Sera", "text": "Il Treant che vive nella radura era il guardiano di questo bosco. La cenere del drago gli è entrata nelle radici. Colpisci quando si sbilancia dopo uno schianto, e attento alle radici che spuntano dal terreno: non si possono parare."},
	])
	altar(Vector3(7, 5, -112), -90.0)
	pickup("ferro", Vector3(24, 5, -95), 6)
	# il frammento è nascosto dietro altri rovi, in un angolo dell'altopiano
	var th2 := Props.Thorns.new().setup(Vector3(6, 3, 1.5))
	add_child(th2)
	th2.position = Vector3(-26, 5, -96)
	U.solid_box(self, Vector3(1.2, 4, 8), Vector3(-22.4, 7, -100.5), wallm)
	fragment(Vector3(-27, 5, -100))

	# radura del Treant
	var arena_c := Vector3(0, 5, -145)
	ring_wall(arena_c, 22.0, 6.0, U.mat(Color(0.1, 0.09, 0.08), 0.95), 24.0, 22)
	var g := gate(Vector3(0, 5, -122.6), Vector3(8.6, 5, 0.5), true)
	stone_wall(Vector3(-4.6, 5, -122.6), Vector3(-9.4, 5, -123.3), 5.5, 1.2, wallm)
	stone_wall(Vector3(4.6, 5, -122.6), Vector3(9.4, 5, -123.3), 5.5, 1.2, wallm)
	for i in 8:
		var a := TAU * i / 8.0 + 0.3
		var p := arena_c + Vector3(sin(a) * 19.0, 0, cos(a) * 19.0)
		if p.z > -128.0:
			continue
		dead_tree(p, rng.randf_range(9, 13), true)
	for i in 4:
		var a := TAU * i / 4.0 + 0.8
		torch_post(arena_c + Vector3(sin(a) * 16.0, 0, cos(a) * 16.0), Color(1.0, 0.45, 0.15), 2.4, 16.0)
	var boss_ := spawn_enemy("treant", arena_c + Vector3(0, 0.5, -6))
	setup_boss(boss_, arena_c + Vector3(0, 0.5, -6), Vector3(0, 6, -130), Vector3(16, 6, 6), g)
	exit_pos = arena_c + Vector3(0, 0, -13)


func _brazier_lit() -> void:
	braziers_lit += 1
	if braziers_lit >= 3:
		Game.hud.hint("Le rune si accendono: il cancello di pietra si apre!", 3.0)
		stone_gate.open()
	else:
		Game.hud.toast("Braciere acceso (%d/3)" % braziers_lit)


func intro_lines() -> Array:
	return [
		{"who": "Vharzul", "text": "Senti come scricchiolano i rami? Un tempo questa foresta era verde. Il mio fuoco la scaldava, non la bruciava."},
		{"who": "Aldric", "text": "Menti. Il tuo fuoco ha ridotto il regno in cenere."},
		{"who": "Vharzul", "text": "Il fuoco brucia quando soffre, cavaliere. Chiediti chi mi ha fatto soffrire."},
	]


func boss_intro_lines() -> Array:
	return [
		{"who": "Treant di Carbone", "text": "(Il legno arde e scricchiola. Due occhi di brace si aprono nel tronco.)"},
		{"who": "Aldric", "text": "Anche il guardiano del bosco... Perdonami, vecchio albero."},
	]


func on_boss_defeated() -> void:
	var show_exit := func(): spawn_exit(exit_pos)
	var talk := func():
		Game.hud.show_dialog([
			{"who": "Fra' Odone (dalla preghiera)", "text": "Aldric, oltre la foresta c'è la Palude dei Giuramenti Infranti. Lì vagano gli spiriti dei cavalieri caduti, e l'acciaio comune non li tocca. Raggiungimi al santuario: benedirò la tua spada."},
		], show_exit)
	grant_power("spin", talk)
