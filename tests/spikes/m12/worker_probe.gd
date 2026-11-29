extends SceneTree

const World := preload("res://world.gd")
const Terrain := preload("res://terrain.gd")
const KEY := Vector2i(-1, 0)
const CELL := Vector3i(-1, 6, 1)

class SurfaceJob:
	var thread := Thread.new()
	var gate := Semaphore.new()

	func start(heights: PackedInt32Array) -> void:
		if thread.start(generate.bind(heights)) != OK:
			printerr("Could not start surface worker")

	func generate(heights: PackedInt32Array) -> PackedVector3Array:
		gate.wait()
		var vertices := PackedVector3Array()
		for x in 16:
			for z in 16:
				var a := Vector3(x - 16, heights[x * 16 + z], z)
				for corner in [Vector3.ZERO, Vector3.RIGHT, Vector3(1, 0, 1),
						Vector3.ZERO, Vector3(1, 0, 1), Vector3.BACK]:
					vertices.append(a + corner)
		return vertices

	func finish() -> PackedVector3Array:
		gate.post()
		return thread.wait_to_finish()

func snapshot(world: World) -> PackedInt32Array:
	var heights := PackedInt32Array()
	for x in range(-16, 0):
		for z in 16:
			var y := world.height(x, z)
			while world.tile(Vector3i(x, y, z)) == 0:
				y -= 1
			heights.append(y + 1)
	return heights

func upload(build: Terrain.Build, vertices: PackedVector3Array) -> void:
	var arrays := []
	arrays.resize(Mesh.ARRAY_MAX)
	arrays[Mesh.ARRAY_VERTEX] = vertices
	build.mesh = ArrayMesh.new()
	build.mesh.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, arrays)

func _initialize() -> void:
	run.call_deferred()

func run() -> void:
	var terrain := Terrain.new()
	terrain.world = World.new()
	root.add_child(terrain)
	var old := terrain.prepare(KEY)
	var first := SurfaceJob.new()
	first.start(snapshot(terrain.world))
	var mined := terrain.world.act(1, "mine", CELL)
	var current := terrain.prepare(KEY)
	var second := SurfaceJob.new()
	second.start(snapshot(terrain.world))
	var fresh := second.finish()
	upload(current, fresh)
	var installed := terrain.publish(current)
	var stale := first.finish()
	upload(old, stale)
	var rejected := not terrain.publish(old)
	var offset := (15 * 16 + 1) * 6
	var passed := mined and installed and rejected and fresh[offset].y == 6 and stale[offset].y == 7
	passed = passed and terrain.chunks[KEY].mesh == current.mesh

	var player := AudioStreamPlayer.new()
	root.add_child(player)
	player.stream = AudioStreamWAV.load_from_file(OS.get_cmdline_user_args()[0])
	player.volume_db = -80
	player.play()
	await create_timer(0.12).timeout
	var audio_ok := AudioServer.get_driver_name() != "Dummy" and player.playing and player.get_playback_position() > 0
	print("worker publication=", passed, " audio playback=", audio_ok, " driver=", AudioServer.get_driver_name())
	player.stop()
	player.stream = null
	player.queue_free()
	terrain.queue_free()
	await create_timer(0.15).timeout
	quit(0 if passed and audio_ok else 1)
