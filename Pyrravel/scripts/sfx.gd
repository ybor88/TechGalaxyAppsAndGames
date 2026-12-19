# Pyrravel – L'Ultimo Giuramento · suoni e musiche generati dal codice (nessun file audio esterno). © Roberto Di Flumeri
extends Node

const RATE := 22050

var _cache := {}
var _pool: Array[AudioStreamPlayer] = []
var _music: AudioStreamPlayer
var _music_name := ""
var _rng := RandomNumberGenerator.new()
var music_on := true
var sfx_on := true


func _ready() -> void:
	process_mode = Node.PROCESS_MODE_ALWAYS
	for i in 12:
		var p := AudioStreamPlayer.new()
		add_child(p)
		_pool.append(p)
	_music = AudioStreamPlayer.new()
	_music.volume_db = -9.0
	add_child(_music)


func play(sound: String, vol_db := 0.0, pitch := 1.0) -> void:
	if not sfx_on:
		return
	var s := _stream(sound)
	if s == null:
		return
	var p: AudioStreamPlayer = null
	for q in _pool:
		if not q.playing:
			p = q
			break
	if p == null:
		p = _pool[0]
		p.stop()
	p.stream = s
	p.volume_db = vol_db
	p.pitch_scale = pitch * _rng.randf_range(0.93, 1.07)
	p.play()


func music(track: String) -> void:
	if track == _music_name and _music.playing:
		return
	_music_name = track
	if track == "" or not music_on:
		_music.stop()
		return
	_music.stop()
	_music.stream = _stream("music_" + track)
	_music.play()


func set_music_on(on: bool) -> void:
	music_on = on
	if not on:
		_music.stop()
	elif _music_name != "":
		var t := _music_name
		_music_name = ""
		music(t)


func _stream(sound: String) -> AudioStreamWAV:
	if _cache.has(sound):
		return _cache[sound]
	var w := _make(sound)
	_cache[sound] = w
	return w


func _wav(s: PackedFloat32Array, loop := false) -> AudioStreamWAV:
	var bytes := PackedByteArray()
	bytes.resize(s.size() * 2)
	for i in s.size():
		bytes.encode_s16(i * 2, int(clampf(s[i], -1.0, 1.0) * 30000.0))
	var w := AudioStreamWAV.new()
	w.format = AudioStreamWAV.FORMAT_16_BITS
	w.mix_rate = RATE
	w.stereo = false
	w.data = bytes
	if loop:
		w.loop_mode = AudioStreamWAV.LOOP_FORWARD
		w.loop_begin = 0
		w.loop_end = s.size() - 1
	return w


## Rumore filtrato con inviluppo: base di fruscii, colpi e fiamme.
func _noise(dur: float, cutoff_a: float, cutoff_b: float, attack: float, vol: float) -> PackedFloat32Array:
	var n := int(dur * RATE)
	var out := PackedFloat32Array()
	out.resize(n)
	var lp := 0.0
	for i in n:
		var t := float(i) / n
		var c := lerpf(cutoff_a, cutoff_b, t)
		var a := clampf(c * TAU / RATE, 0.0, 1.0)
		lp += a * (_rng.randf_range(-1.0, 1.0) - lp)
		var env := (t / attack) if t < attack else pow(1.0 - (t - attack) / (1.0 - attack), 2.0)
		out[i] = lp * env * vol
	return out


func _tone(dur: float, f0: float, f1: float, vol: float, harm := 0.0, decay := 3.0) -> PackedFloat32Array:
	var n := int(dur * RATE)
	var out := PackedFloat32Array()
	out.resize(n)
	var ph := 0.0
	for i in n:
		var t := float(i) / n
		ph += lerpf(f0, f1, t) * TAU / RATE
		var v := sin(ph) + harm * sin(ph * 2.76) + harm * 0.5 * sin(ph * 5.4)
		out[i] = v * exp(-decay * t) * vol * minf(1.0, t * 80.0)
	return out


func _mix(a: PackedFloat32Array, b: PackedFloat32Array) -> PackedFloat32Array:
	var n := maxi(a.size(), b.size())
	var out := PackedFloat32Array()
	out.resize(n)
	for i in n:
		out[i] = (a[i] if i < a.size() else 0.0) + (b[i] if i < b.size() else 0.0)
	return out


func _make(sound: String) -> AudioStreamWAV:
	match sound:
		"swing":
			return _wav(_noise(0.2, 400.0, 2600.0, 0.5, 0.7))
		"swing_heavy":
			return _wav(_noise(0.38, 250.0, 1800.0, 0.55, 0.85))
		"hit":
			return _wav(_mix(_noise(0.16, 1800.0, 300.0, 0.02, 0.9), _tone(0.16, 160.0, 70.0, 0.6)))
		"hit_heavy":
			return _wav(_mix(_noise(0.3, 1200.0, 150.0, 0.02, 1.0), _tone(0.3, 110.0, 45.0, 0.8)))
		"clang":
			return _wav(_mix(_tone(0.45, 880.0, 860.0, 0.45, 0.6, 6.0), _noise(0.08, 4000.0, 2000.0, 0.02, 0.4)))
		"parry":
			return _wav(_mix(_tone(0.7, 1320.0, 1300.0, 0.5, 0.7, 4.0), _tone(0.7, 660.0, 650.0, 0.4, 0.3, 4.0)))
		"hurt":
			return _wav(_mix(_noise(0.22, 900.0, 200.0, 0.03, 0.8), _tone(0.22, 220.0, 120.0, 0.4)))
		"death":
			return _wav(_mix(_noise(0.9, 600.0, 80.0, 0.05, 0.8), _tone(0.9, 140.0, 40.0, 0.6, 0.2, 2.0)))
		"roar":
			var r := _noise(1.6, 300.0, 120.0, 0.25, 1.0)
			var tr := _tone(1.6, 90.0, 55.0, 0.6, 0.5, 1.2)
			return _wav(_mix(r, tr))
		"growl":
			return _wav(_mix(_noise(0.7, 500.0, 200.0, 0.2, 0.8), _tone(0.7, 120.0, 90.0, 0.4, 0.4, 2.0)))
		"fire":
			return _wav(_noise(1.0, 1500.0, 500.0, 0.15, 0.7))
		"explode":
			return _wav(_mix(_noise(0.8, 2500.0, 60.0, 0.01, 1.0), _tone(0.8, 80.0, 30.0, 0.7)))
		"pickup":
			var a := _tone(0.12, 660.0, 660.0, 0.4, 0.0, 2.0)
			var b := _tone(0.25, 990.0, 990.0, 0.4, 0.0, 3.0)
			var pad := PackedFloat32Array()
			pad.resize(int(0.08 * RATE))
			pad.append_array(b)
			return _wav(_mix(a, pad))
		"potion":
			return _wav(_mix(_tone(0.5, 300.0, 700.0, 0.35, 0.2, 2.0), _noise(0.5, 3000.0, 1000.0, 0.3, 0.15)))
		"power":
			return _wav(_mix(_noise(0.6, 600.0, 3000.0, 0.3, 0.7), _tone(0.6, 200.0, 600.0, 0.4, 0.4, 2.0)))
		"step":
			return _wav(_noise(0.08, 500.0, 200.0, 0.05, 0.35))
		"roll":
			return _wav(_noise(0.35, 300.0, 700.0, 0.3, 0.5))
		"ui":
			return _wav(_tone(0.1, 880.0, 880.0, 0.3, 0.0, 6.0))
		"gate":
			return _wav(_mix(_noise(1.2, 200.0, 120.0, 0.1, 0.8), _tone(1.2, 60.0, 50.0, 0.5, 0.8, 1.5)))
		"bolt":
			return _wav(_mix(_noise(0.4, 3000.0, 500.0, 0.02, 0.8), _tone(0.4, 300.0, 100.0, 0.4)))
		"altar":
			var c1 := _tone(1.6, 440.0, 440.0, 0.25, 0.1, 1.5)
			var c2 := _tone(1.6, 554.4, 554.4, 0.2, 0.1, 1.5)
			var c3 := _tone(1.6, 659.3, 659.3, 0.2, 0.1, 1.5)
			return _wav(_mix(_mix(c1, c2), c3))
		"music_calm":
			return _wav(_music_track(false), true)
		"music_battle":
			return _wav(_music_track(true), true)
		"music_title":
			return _wav(_music_track(false, true), true)
	return null


## Musica: bordone grave in La minore con accordi lenti; in battaglia aggiunge tamburi.
func _music_track(battle: bool, title := false) -> PackedFloat32Array:
	var bpm := 96.0 if battle else 60.0
	var beats := 16
	var dur := beats * 60.0 / bpm
	var n := int(dur * RATE)
	var out := PackedFloat32Array()
	out.resize(n)
	# progressione: La-, Fa, Do, Mi (radici in Hz)
	var roots := [110.0, 87.31, 130.81, 82.41]
	var thirds := [1.1892, 1.2599, 1.2599, 1.2599]
	var beat_len := 60.0 / bpm
	var p1 := 0.0
	var p2 := 0.0
	var p3 := 0.0
	var p4 := 0.0
	var lp := 0.0
	var kick_ph := 0.0
	for i in n:
		var t := float(i) / RATE
		var chord := int(t / (dur / 4.0)) % 4
		var root: float = roots[chord]
		var third: float = thirds[chord]
		p1 += root * 0.5 * TAU / RATE
		p2 += root * TAU / RATE
		p3 += root * third * TAU / RATE
		p4 += root * 1.4983 * TAU / RATE
		var swell := 0.6 + 0.4 * sin(t * TAU / (dur / 4.0) - PI * 0.5)
		var drone := sin(p1) * 0.35 + (fposmod(p1 / TAU, 1.0) * 2.0 - 1.0) * 0.08
		var pad := (sin(p2) + sin(p3) * 0.7 + sin(p4) * 0.6) * 0.12 * swell
		var v := drone + pad
		if title:
			var bell_t := fposmod(t, beat_len * 4.0)
			v += sin(p2 * 4.0) * exp(-bell_t * 2.5) * 0.08
		if battle:
			var bt := fposmod(t, beat_len)
			kick_ph += (55.0 + 90.0 * exp(-bt * 30.0)) * TAU / RATE
			v += sin(kick_ph) * exp(-bt * 9.0) * 0.55
			var half := fposmod(t + beat_len, beat_len * 2.0)
			if half < 0.15:
				lp += 0.35 * (_rng.randf_range(-1.0, 1.0) - lp)
				v += lp * exp(-half * 25.0) * 0.5
			var eighth := fposmod(t, beat_len * 0.5)
			v += sin(p2 * 2.0) * exp(-eighth * 14.0) * 0.06
		out[i] = v * 0.7
	# dissolvenza ai bordi per un loop senza scatti
	var fade := int(0.05 * RATE)
	for i in fade:
		var k := float(i) / fade
		out[i] *= k
		out[n - 1 - i] *= k
	return out
