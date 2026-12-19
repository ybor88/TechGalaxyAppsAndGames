# Pyrravel – L'Ultimo Giuramento · funzioni comuni: materiali, mesh, collisioni, bersagli. © Roberto Di Flumeri
class_name U
extends RefCounted

const LAYER_WORLD := 1
const LAYER_PLAYER := 2
const LAYER_ENEMY := 4

static var _mats := {}
static var _flash: StandardMaterial3D
static var _soft: GradientTexture2D
static var _pmats := {}


## Puntino morbido e rotondo per le particelle.
static func soft_dot() -> GradientTexture2D:
	if _soft == null:
		var g := Gradient.new()
		g.set_color(0, Color(1, 1, 1, 1))
		g.set_color(1, Color(1, 1, 1, 0))
		g.add_point(0.35, Color(1, 1, 1, 0.75))
		_soft = GradientTexture2D.new()
		_soft.gradient = g
		_soft.fill = GradientTexture2D.FILL_RADIAL
		_soft.fill_from = Vector2(0.5, 0.5)
		_soft.fill_to = Vector2(1.0, 0.5)
		_soft.width = 64
		_soft.height = 64
	return _soft


## Materiale additivo per le particelle: si sommano alla luce come vere fiamme.
static func particle_mat(c: Color) -> StandardMaterial3D:
	var key := c.to_html()
	if _pmats.has(key):
		return _pmats[key]
	var m := StandardMaterial3D.new()
	m.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	m.transparency = BaseMaterial3D.TRANSPARENCY_ALPHA
	m.blend_mode = BaseMaterial3D.BLEND_MODE_ADD
	m.billboard_mode = BaseMaterial3D.BILLBOARD_PARTICLES
	m.vertex_color_use_as_albedo = true
	m.albedo_color = Color(c.r * 1.6, c.g * 1.6, c.b * 1.6, 1.0)
	m.albedo_texture = soft_dot()
	m.cull_mode = BaseMaterial3D.CULL_DISABLED
	m.no_depth_test = false
	_pmats[key] = m
	return m


## Materiale condiviso (in cache): colore, ruvidità, emissione, metallo.
static func mat(c: Color, rough := 0.85, emit := Color.BLACK, energy := 0.0, metal := 0.0) -> StandardMaterial3D:
	var key := "%s|%.2f|%s|%.2f|%.2f" % [c.to_html(), rough, emit.to_html(), energy, metal]
	if _mats.has(key):
		return _mats[key]
	var m := StandardMaterial3D.new()
	m.albedo_color = c
	m.roughness = rough
	m.metallic = metal
	if energy > 0.0:
		m.emission_enabled = true
		m.emission = emit
		m.emission_energy_multiplier = energy
	if c.a < 0.999:
		m.transparency = BaseMaterial3D.TRANSPARENCY_ALPHA
		m.cull_mode = BaseMaterial3D.CULL_DISABLED
	_mats[key] = m
	return m


## Materiale che brilla di luce propria (lava, rune, braci): non riceve ombre.
static func glow(c: Color, energy := 2.5) -> StandardMaterial3D:
	var key := "glow|%s|%.2f" % [c.to_html(), energy]
	if _mats.has(key):
		return _mats[key]
	var m := StandardMaterial3D.new()
	m.albedo_color = c
	m.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	m.emission_enabled = true
	m.emission = c
	m.emission_energy_multiplier = energy
	if c.a < 0.999:
		m.transparency = BaseMaterial3D.TRANSPARENCY_ALPHA
		m.cull_mode = BaseMaterial3D.CULL_DISABLED
	_mats[key] = m
	return m


## Sovrapposizione bianca per il lampo quando un nemico viene colpito.
static func flash_mat() -> StandardMaterial3D:
	if _flash == null:
		_flash = StandardMaterial3D.new()
		_flash.albedo_color = Color(1, 0.85, 0.6, 0.55)
		_flash.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
		_flash.transparency = BaseMaterial3D.TRANSPARENCY_ALPHA
	return _flash


static func box_mesh(size: Vector3) -> BoxMesh:
	var m := BoxMesh.new()
	m.size = size
	return m


static func cyl_mesh(top: float, bottom: float, h: float, seg := 10) -> CylinderMesh:
	var m := CylinderMesh.new()
	m.top_radius = top
	m.bottom_radius = bottom
	m.height = h
	m.radial_segments = seg
	m.rings = 1
	return m


static func sphere_mesh(r: float, seg := 12) -> SphereMesh:
	var m := SphereMesh.new()
	m.radius = r
	m.height = r * 2.0
	m.radial_segments = seg
	m.rings = maxi(4, seg / 2)
	return m


static func prism_mesh(size: Vector3) -> PrismMesh:
	var m := PrismMesh.new()
	m.size = size
	return m


## Aggiunge una mesh figlia di parent con posizione, rotazione (gradi) e scala.
static func part(parent: Node3D, mesh: Mesh, m: Material, pos := Vector3.ZERO, rot_deg := Vector3.ZERO, scl := Vector3.ONE) -> MeshInstance3D:
	var mi := MeshInstance3D.new()
	mi.mesh = mesh
	mi.material_override = m
	mi.position = pos
	mi.rotation_degrees = rot_deg
	mi.scale = scl
	parent.add_child(mi)
	return mi


static func pivot(parent: Node3D, pos: Vector3, name := "") -> Node3D:
	var p := Node3D.new()
	if name != "":
		p.name = name
	p.position = pos
	parent.add_child(p)
	return p


## Blocco solido visibile con collisione (muri, pavimenti, case).
static func solid_box(parent: Node3D, size: Vector3, pos: Vector3, m: Material, rot_deg := Vector3.ZERO, shadow := true) -> StaticBody3D:
	var b := StaticBody3D.new()
	b.collision_layer = LAYER_WORLD
	b.collision_mask = 0
	b.position = pos
	b.rotation_degrees = rot_deg
	parent.add_child(b)
	var cs := CollisionShape3D.new()
	var sh := BoxShape3D.new()
	sh.size = size
	cs.shape = sh
	b.add_child(cs)
	var mi := MeshInstance3D.new()
	mi.mesh = box_mesh(size)
	mi.material_override = m
	if not shadow:
		mi.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	b.add_child(mi)
	return b


static func solid_cyl(parent: Node3D, r: float, h: float, pos: Vector3, m: Material, seg := 10, top_r := -1.0) -> StaticBody3D:
	var b := StaticBody3D.new()
	b.collision_layer = LAYER_WORLD
	b.collision_mask = 0
	b.position = pos
	parent.add_child(b)
	var cs := CollisionShape3D.new()
	var sh := CylinderShape3D.new()
	sh.radius = r
	sh.height = h
	cs.shape = sh
	b.add_child(cs)
	var mi := MeshInstance3D.new()
	mi.mesh = cyl_mesh(r if top_r < 0.0 else top_r, r, h, seg)
	mi.material_override = m
	b.add_child(mi)
	return b


## Muro invisibile (bordi del livello).
static func wall(parent: Node3D, size: Vector3, pos: Vector3) -> StaticBody3D:
	var b := StaticBody3D.new()
	b.collision_layer = LAYER_WORLD
	b.collision_mask = 0
	b.position = pos
	parent.add_child(b)
	var cs := CollisionShape3D.new()
	var sh := BoxShape3D.new()
	sh.size = size
	cs.shape = sh
	b.add_child(cs)
	return b


static func flat(v: Vector3) -> Vector3:
	return Vector3(v.x, 0.0, v.z)


static func flat_dir(from: Vector3, to: Vector3) -> Vector3:
	var d := Vector3(to.x - from.x, 0.0, to.z - from.z)
	return d.normalized() if d.length() > 0.001 else Vector3.FORWARD


static func flat_dist(a: Vector3, b: Vector3) -> float:
	return Vector2(a.x - b.x, a.z - b.z).length()


## Tutto ciò che si può colpire (gruppo "hittable") dentro un arco davanti a origin.
static func targets_in_arc(tree: SceneTree, origin: Vector3, fwd: Vector3, rng: float, arc_deg: float) -> Array:
	var out: Array = []
	var f := flat(fwd).normalized()
	for n in tree.get_nodes_in_group("hittable"):
		if not is_instance_valid(n) or not n.is_alive():
			continue
		var c: Vector3 = n.hit_center()
		var r: float = n.hit_radius
		if absf(c.y - origin.y) > 2.6 + r:
			continue
		var d := Vector3(c.x - origin.x, 0.0, c.z - origin.z)
		var dist := d.length()
		if dist > rng + r:
			continue
		if dist > r + 0.4 and rad_to_deg(f.angle_to(d / dist)) > arc_deg * 0.5:
			continue
		out.append(n)
	return out


## Bersaglio più vicino per la mira (lock-on).
static func nearest_target(tree: SceneTree, origin: Vector3, max_dist: float) -> Node3D:
	var best: Node3D = null
	var bd := max_dist
	for n in tree.get_nodes_in_group("hittable"):
		if not is_instance_valid(n) or not n.is_alive() or not n.lockable:
			continue
		var d := flat_dist(origin, n.hit_center())
		if d < bd:
			bd = d
			best = n
	return best


## Particelle semplici (braci, cenere, scintille) compatibili con tutti i dispositivi.
static func particles(parent: Node3D, color: Color, amount: int, lifetime: float, box: Vector3, vel := Vector3(0, 1, 0), spread := 30.0, size := 0.08, gravity := Vector3.ZERO, one_shot := false, speed := 1.0) -> CPUParticles3D:
	var p := CPUParticles3D.new()
	p.amount = amount
	p.lifetime = lifetime
	p.one_shot = one_shot
	p.explosiveness = 0.9 if one_shot else 0.0
	p.emission_shape = CPUParticles3D.EMISSION_SHAPE_BOX
	p.emission_box_extents = box
	p.direction = vel.normalized() if vel.length() > 0.0 else Vector3.UP
	p.spread = spread
	p.initial_velocity_min = speed * 0.5
	p.initial_velocity_max = speed
	p.gravity = gravity
	p.scale_amount_min = 0.6
	p.scale_amount_max = 1.2
	var q := QuadMesh.new()
	q.size = Vector2(size, size) * 2.2
	q.material = particle_mat(color)
	p.mesh = q
	var g := Gradient.new()
	g.set_color(0, Color(1, 1, 1, 1))
	g.set_color(1, Color(1, 1, 1, 0))
	p.color_ramp = g
	parent.add_child(p)
	if one_shot:
		p.emitting = true
		p.finished.connect(p.queue_free)
	return p


## Esplosione di scintille in un punto (colpi, morti, parate).
static func burst(parent: Node, pos: Vector3, color: Color, amount := 18, speed := 4.0, size := 0.09) -> void:
	if parent == null:
		return
	var holder := Node3D.new()
	parent.add_child(holder)
	holder.global_position = pos
	var p := particles(holder, color, amount, 0.6, Vector3(0.1, 0.1, 0.1), Vector3.UP, 180.0, size, Vector3(0, -6, 0), true, speed)
	p.finished.connect(holder.queue_free)
