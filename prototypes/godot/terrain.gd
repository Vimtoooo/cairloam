extends Node3D

const NORMALS := [Vector3i.UP, Vector3i.DOWN, Vector3i.LEFT, Vector3i.RIGHT, Vector3i.FORWARD, Vector3i.BACK]
const COLORS := [Color.BLACK, Color("#75945c"), Color("#dc9644"), Color("#679eab")]
const World := preload("res://world.gd")
var world: World
var chunks := {}
var pending := {}
var revision := 0

class Build:
	var key: Vector2i
	var revision: int
	var mesh: ArrayMesh
var material := StandardMaterial3D.new()

func _init() -> void:
	material.vertex_color_use_as_albedo = true

func stream(position: Vector3) -> void:
	var center := Vector2i(floori(position.x / World.EDGE), floori(position.z / World.EDGE))
	var needed := {}
	for x in range(maxi(-8, center.x - World.RADIUS), mini(8, center.x + World.RADIUS) + 1):
		for z in range(maxi(-8, center.y - World.RADIUS), mini(8, center.y + World.RADIUS) + 1):
			var key := Vector2i(x, z)
			needed[key] = true
			if not chunks.has(key):
				publish(prepare(key))
	for key in chunks.keys():
		if not needed.has(key):
			discard(key)

func discard(key: Vector2i) -> void:
	pending.erase(key)
	var node: Node = chunks[key]
	remove_child(node)
	node.queue_free()
	chunks.erase(key)

func refresh(cell: Vector3i) -> void:
	var dirty := {}
	for offset in [Vector3i.ZERO, Vector3i.LEFT, Vector3i.RIGHT, Vector3i.FORWARD, Vector3i.BACK]:
		var neighbor: Vector3i = cell + offset
		dirty[Vector2i(floori(float(neighbor.x) / World.EDGE), floori(float(neighbor.z) / World.EDGE))] = true
	for key in dirty:
		if chunks.has(key):
			publish(prepare(key))

func prepare(key: Vector2i) -> Build:
	var result := Build.new()
	revision += 1
	result.key = key
	result.revision = revision
	pending[key] = revision
	var surface := SurfaceTool.new()
	surface.begin(Mesh.PRIMITIVE_TRIANGLES)
	var edited_tops := {}
	for cell in world.edits:
		var column := Vector2i(cell.x, cell.z)
		edited_tops[column] = maxi(edited_tops.get(column, 0), cell.y)
	for dx in World.EDGE:
		for dz in World.EDGE:
			var x := key.x * World.EDGE + dx
			var z := key.y * World.EDGE + dz
			var top := maxi(world.height(x, z), edited_tops.get(Vector2i(x, z), 0))
			for y in range(top + 1):
				var cell := Vector3i(x, y, z)
				var kind := world.tile(cell)
				if kind == 0:
					continue
				for normal in NORMALS:
					if world.tile(cell + normal) == 0:
						face(surface, cell, normal, kind)
	result.mesh = surface.commit()
	return result

func publish(result: Build) -> bool:
	var key := result.key
	if pending.get(key) != result.revision:
		return false
	pending.erase(key)
	if chunks.has(key):
		discard(key)
	var node := MeshInstance3D.new()
	node.mesh = result.mesh
	node.material_override = material
	add_child(node)
	node.create_trimesh_collision()
	chunks[key] = node
	return true

func face(surface: SurfaceTool, cell: Vector3i, direction: Vector3i, kind: int) -> void:
	var n := Vector3(direction)
	var u := Vector3.RIGHT if direction.x == 0 else Vector3.UP
	var v := n.cross(u)
	var center := Vector3(cell) + Vector3.ONE * 0.5 + n * 0.5
	var a := center - (u + v) * 0.5
	var b := a + u
	var c := b + v
	var d := a + v
	var color: Color = COLORS[kind]
	if kind == 1 and direction != Vector3i.UP:
		color = Color("#926f53")
	for vertex in [a, d, c, a, c, b]:
		surface.set_normal(n)
		surface.set_color(color)
		surface.add_vertex(vertex)
