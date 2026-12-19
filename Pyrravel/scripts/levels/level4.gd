# Pyrravel – L'Ultimo Giuramento · Capitolo 4: Fortezza di Grauhold (trappole, leve, arena a ondate, boss Golem). © Roberto Di Flumeri
extends LevelBase

var portcullis: Props.Gate
var court_in: Props.Gate
var court_out: Props.Gate
var wave := 0
var wave_alive := 0
var waves_started := false
var stone: StandardMaterial3D
var stone_d: StandardMaterial3D


func build() -> void:
	setup_env({
		"sky_top": Color(0.08, 0.07, 0.09), "sky_hor": Color(0.32, 0.25, 0.25), "sky_bottom": Color(0.04, 0.03, 0.03),
		"fog": Color(0.18, 0.15, 0.15), "fog_d": 0.016,
		"sun": Color(0.85, 0.7, 0.6), "sun_e": 0.6, "sun_rot": Vector3(-55, 20, 0),
		"ambient": Color(0.45, 0.4, 0.42), "ambient_e": 0.5,
	})
	stone = U.mat(Color(0.33, 0.31, 0.3), 0.9)
	stone_d = U.mat(Color(0.22, 0.21, 0.2), 0.9)
	var floor_m := U.mat(Color(0.25, 0.24, 0.23), 0.9)
	var banner := U.mat(Color(0.35, 0.06, 0.06), 0.95)
	# piazzola d'arrivo e ponte sull'abisso
	U.solid_box(self, Vector3(14, 2, 10), Vector3(0, -1, 7), floor_m)
	U.solid_box(self, Vector3(6, 0.8, 22), Vector3(0, -0.4, -9), U.mat(Color(0.2, 0.14, 0.1), 0.95))
	for i in 8:
		var z := 1.0 - i * 2.7
		U.solid_box(self, Vector3(0.25, 1.2, 0.25), Vector3(-3.1, 0.6, z), stone_d)
		U.solid_box(self, Vector3(0.25, 1.2, 0.25), Vector3(3.1, 0.6, z), stone_d)
	U.wall(self, Vector3(0.4, 3, 22), Vector3(-3.3, 1.5, -9))
	U.wall(self, Vector3(0.4, 3, 22), Vector3(3.3, 1.5, -9))
	U.wall(self, Vector3(14, 6, 1), Vector3(0, 3, 12.5))
	U.wall(self, Vector3(1, 6, 10), Vector3(-7.5, 3, 7))
	U.wall(self, Vector3(1, 6, 10), Vector3(7.5, 3, 7))
	checkpoint = Vector3(0, 0.3, 7)
	# pavimento del castello
	ground(Vector2(50, 182), Vector3(0, 0, -111), floor_m)
	# facciata esterna con il portone
	U.solid_box(self, Vector3(20, 12, 2), Vector3(-13.5, 6, -19), stone)
	U.solid_box(self, Vector3(20, 12, 2), Vector3(13.5, 6, -19), stone)
	U.solid_box(self, Vector3(7, 5, 2), Vector3(0, 9.5, -19), stone)
	for x in [-22.0, 22.0]:
		U.solid_cyl(self, 3.0, 16.0, Vector3(x, 8, -19), stone_d, 10)
	for i in 10:
		U.part(self, U.box_mesh(Vector3(1.2, 1.2, 2)), stone, Vector3(-21.5 + i * 4.8, 12.6, -19))
	for x in [-6.0, 6.0]:
		U.part(self, U.box_mesh(Vector3(2.2, 5, 0.1)), banner, Vector3(x, 7.5, -17.9))
	torch_post(Vector3(-3.6, 0, -16))
	torch_post(Vector3(3.6, 0, -16))

	# corridoio degli spuntoni
	_walls_x(-20, -44, 3.5, 8.0)
	for i in 4:
		var tr := Props.SpikeTrap.new().setup(Vector3(7, 0.1, 3.4), 2.6, i * 0.22)
		add_child(tr)
		tr.position = Vector3(0, 0, -24 - i * 5.5)
	hint_zone(Vector3(0, 1, -21), Vector3(7, 6, 3), "Spuntoni nel pavimento! Guarda il ritmo: quando si abbassano, passa.", 4.0)
	torch_post(Vector3(-2.8, 0, -44), Color(1.0, 0.55, 0.2), 1.6, 9.0)

	# sala della leva
	_room(-44, -62, 11.0, 3.5)
	var lever := Props.Lever.new()
	add_child(lever)
	lever.position = Vector3(9.5, 0, -53)
	lever.rotation_degrees.y = -90
	portcullis = gate(Vector3(0, 0, -62), Vector3(7, 6, 0.5))
	lever.on_use = func(): portcullis.open()
	spawn_enemy("armor", Vector3(5, 0.5, -51), 10.0)
	spawn_enemy("armor", Vector3(-5, 0.5, -55), 10.0)
	pickup("potion_up", Vector3(-9.5, 0, -46))
	hint_zone(Vector3(0, 1, -47), Vector3(20, 6, 3), "La saracinesca è chiusa: cerca una leva nella sala.", 3.5)
	_banners(-53.0, 10.6)

	# corridoio delle lame
	_walls_x(-62, -88, 4.0, 9.0)
	U.solid_box(self, Vector3(8, 1, 26), Vector3(0, 9.5, -75), stone_d)
	for i in 3:
		var bl := Props.SwingBlade.new().setup(6.2, 2.4, i * 0.33)
		add_child(bl)
		bl.position = Vector3(0, 8.8, -68 - i * 7.0)
	hint_zone(Vector3(0, 1, -64), Vector3(8, 6, 3), "Lame oscillanti: aspetta che passino oppure rotola sotto al momento giusto.", 4.0)

	# sala dell'altare
	_room(-88, -100, 11.0, 4.0, 3.5)
	altar(Vector3(-9.5, 0, -94), 90.0)
	sera(Vector3(9, 0, -95), -90.0, [
		{"who": "Sera", "text": "Grauhold... qui i fabbri del re forgiarono qualcosa di cui nessuno vuole parlare. Ho trovato questo nelle segrete."},
		{"who": "Sera", "text": "Il golem che custodisce la sala del trono è tenuto in piedi da rune incise sulla schiena. Davanti è un muro: giragli intorno, e colpisci quando resta incastrato dopo uno schianto."},
	])
	_banners(-94.0, 10.6)

	# cortile: arena a ondate
	_room(-100, -140, 20.0, 3.5, 3.5, 10.0)
	court_in = gate(Vector3(0, 0, -100), Vector3(7, 6, 0.5), true)
	court_out = gate(Vector3(0, 0, -140), Vector3(7, 6, 0.5))
	for i in 4:
		pillar(Vector3(-12 + (i % 2) * 24, 0, -110 - int(i / 2) * 20), 9.0, 0.9)
	for i in 4:
		torch_post(Vector3(-18 + (i % 2) * 36, 0, -106 - int(i / 2) * 28), Color(1.0, 0.55, 0.2), 2.4, 16.0)
	add_trigger(Vector3(0, 1, -106), Vector3(16, 6, 5), _start_waves)
	fragment(Vector3(17.5, 0, -137))
	pickup("ferro", Vector3(-17, 0, -137), 8)

	# sala del trono
	_room(-140, -192, 17.0, 3.5, 0.0, 14.0)
	for i in 6:
		pillar(Vector3(-11 + (i % 2) * 22, 0, -150 - int(i / 2) * 13), 13.0, 1.0)
	U.solid_box(self, Vector3(8, 1.2, 5), Vector3(0, 0.6, -187), stone_d)
	U.solid_box(self, Vector3(3, 5, 1), Vector3(0, 3.2, -189), U.mat(Color(0.35, 0.3, 0.2), 0.5, Color.BLACK, 0.0, 0.6))
	_banners(-165.0, 16.6)
	for i in 4:
		torch_post(Vector3(-15 + (i % 2) * 30, 0, -148 - int(i / 2) * 30), Color(0.5, 0.75, 1.0), 2.4, 16.0)
	var gol := spawn_enemy("golem", Vector3(0, 0.5, -174))
	setup_boss(gol, Vector3(0, 0.5, -174), Vector3(0, 1, -150), Vector3(30, 6, 5), court_out)
	exit_pos = Vector3(0, 1.2, -186)


## Due muri paralleli lungo Z (corridoi).
func _walls_x(z0: float, z1: float, half_w: float, h: float) -> void:
	var len := absf(z1 - z0)
	var mz := (z0 + z1) * 0.5
	U.solid_box(self, Vector3(1.2, h, len), Vector3(-half_w - 0.6, h * 0.5, mz), stone)
	U.solid_box(self, Vector3(1.2, h, len), Vector3(half_w + 0.6, h * 0.5, mz), stone)


## Stanza rettangolare con aperture larghe door_w sul davanti e sul retro.
func _room(z0: float, z1: float, half_w: float, door_front: float, door_back := -1.0, h := 9.0) -> void:
	var len := absf(z1 - z0)
	var mz := (z0 + z1) * 0.5
	U.solid_box(self, Vector3(1.2, h, len), Vector3(-half_w - 0.6, h * 0.5, mz), stone)
	U.solid_box(self, Vector3(1.2, h, len), Vector3(half_w + 0.6, h * 0.5, mz), stone)
	var db := door_front if door_back < 0.0 else door_back
	for pair in [[z0, door_front], [z1, db]]:
		var z: float = pair[0]
		var d: float = pair[1]
		if d <= 0.0:
			U.solid_box(self, Vector3(half_w * 2.0 + 2.4, h, 1.2), Vector3(0, h * 0.5, z), stone)
			continue
		var side := half_w - d + 0.6
		U.solid_box(self, Vector3(side, h, 1.2), Vector3(-d - side * 0.5, h * 0.5, z), stone)
		U.solid_box(self, Vector3(side, h, 1.2), Vector3(d + side * 0.5, h * 0.5, z), stone)
		U.solid_box(self, Vector3(d * 2.0, h - 6.0, 1.2), Vector3(0, 6.0 + (h - 6.0) * 0.5, z), stone)


func _banners(z: float, x: float) -> void:
	var banner := U.mat(Color(0.35, 0.06, 0.06), 0.95)
	var gold := U.mat(Color(0.7, 0.5, 0.2), 0.5, Color.BLACK, 0.0, 0.6)
	for s in [-1.0, 1.0]:
		U.part(self, U.box_mesh(Vector3(0.08, 4.5, 1.8)), banner, Vector3(x * s, 5.5, z))
		U.part(self, U.box_mesh(Vector3(0.1, 0.6, 0.6)), gold, Vector3(x * s - 0.05 * s, 6.2, z))


# ------------------------------------------------------------------ ondate nel cortile
func _start_waves() -> void:
	if waves_started:
		return
	waves_started = true
	court_in.close()
	Sfx.music("battle")
	Game.hud.hint("Il cortile si chiude alle tue spalle! Sopravvivi alle guardie di Grauhold.", 3.5)
	get_tree().create_timer(1.5).timeout.connect(_next_wave)


func _next_wave() -> void:
	wave += 1
	var groups := [
		[["armor", Vector3(-6, 0.5, -124)], ["armor", Vector3(6, 0.5, -126)]],
		[["armor", Vector3(-10, 0.5, -118)], ["armor", Vector3(10, 0.5, -120)], ["husk", Vector3(0, 0.5, -130)]],
		[["armor", Vector3(-8, 0.5, -128)], ["armor", Vector3(8, 0.5, -128)], ["armor", Vector3(0, 0.5, -134)], ["husk", Vector3(0, 0.5, -114)]],
	]
	if wave > groups.size():
		_waves_done()
		return
	Game.hud.flash_text("ONDATA %d / 3" % wave)
	wave_alive = 0
	for g in groups[wave - 1]:
		var e := spawn_enemy(g[0], g[1], 60.0)
		U.burst(self, e.global_position + Vector3(0, 1, 0), Color(0.6, 0.7, 1.0), 30, 4.0)
		wave_alive += 1
		e.died.connect(_on_wave_enemy_died)


func _on_wave_enemy_died(_e: Enemy) -> void:
	wave_alive -= 1
	if wave_alive <= 0:
		get_tree().create_timer(1.8).timeout.connect(_next_wave)


func _waves_done() -> void:
	Sfx.music("calm")
	court_in.open()
	court_out.open()
	Game.hud.hint("Il cortile è libero. Il passaggio verso la sala del trono è aperto.", 4.0)


func intro_lines() -> Array:
	return [
		{"who": "Vharzul", "text": "Grauhold. Qui fu forgiata la mia catena. Lo senti l'odore del ferro e della vergogna?"},
		{"who": "Aldric", "text": "Basta parlare nella mia testa, drago."},
		{"who": "Vharzul", "text": "Allora ascolta le pietre. Ricordano meglio degli uomini."},
	]


func boss_intro_lines() -> Array:
	return [
		{"who": "Aldric", "text": "Un'armatura grande come una torre... le rune del re lo tengono in piedi."},
		{"who": "Fra' Odone (dalla preghiera)", "text": "Le rune sono incise sulla schiena, Aldric. E quando colpisce il suolo resta incastrato per un istante: è allora che devi colpire."},
	]


func on_boss_defeated() -> void:
	pickup("potion_up", Vector3(2, 0, -176))
	var show_exit := func(): spawn_exit(exit_pos)
	Game.hud.show_dialog([
		{"who": "Aldric", "text": "Dietro il trono... un'incisione. Una catena di rune avvolta attorno a un drago, e un re che ne raccoglie il fuoco in una coppa."},
		{"who": "Vharzul", "text": "Ora lo vedi. Re Ostram mi incatenò per rubare il mio fuoco. Da allora la montagna piange cenere."},
		{"who": "Aldric", "text": "Se è vero... allora il nostro giuramento è stato costruito su una menzogna."},
		{"who": "Vharzul", "text": "Le Gole di Lava ti separano dalla vetta. Il tuo vecchio compagno ti aspetta lì."},
	], show_exit)
