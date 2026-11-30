extends SceneTree

const Trip := preload("res://trip.gd")
var trip := Trip.new()
var failed := false
var frame_us := PackedInt64Array()
var previous_us := 0
var tick_us := PackedInt64Array()

func terrain_pixel() -> Color:
	var image := root.get_texture().get_image()
	return image.get_pixel(image.get_width() / 2 + 8, image.get_height() / 2)

func measure_edit(place: bool) -> Dictionary:
	await RenderingServer.frame_post_draw
	var before := terrain_pixel()
	await physics_frame
	var accepted := trip.edit(place, true)
	await RenderingServer.frame_post_draw
	var after := terrain_pixel()
	var elapsed := Time.get_ticks_usec() - accepted
	check(accepted > 0 and before != after, "Expected a visible accepted terrain edit")
	check(after.b > after.r if place else before.r > before.b, "Unexpected terrain color")
	return {"us": elapsed, "before": before.to_html(false), "after": after.to_html(false)}

func check_delayed_mine(cell: Vector3i, reload_column: bool) -> void:
	var terrain := trip.terrain
	var key := Vector2i(floori(float(cell.x) / trip.world.EDGE), floori(float(cell.z) / trip.world.EDGE))
	await RenderingServer.frame_post_draw
	var before := terrain_pixel()
	await physics_frame
	var delayed := terrain.prepare(key)
	if reload_column:
		terrain.stream(Vector3(112, 0, 0))
		check(not terrain.chunks.has(key), "Target column stayed loaded")
		check(trip.world.act(trip.world.last_intent + 1, "mine", cell), "Unloaded mine failed")
		terrain.stream(trip.body.position)
	else:
		trip.edit(false)
	var current: MeshInstance3D = terrain.chunks[key]
	var followup := terrain.prepare(key)
	check(not terrain.publish(delayed), "Accepted an obsolete mesh")
	check(terrain.chunks[key] == current, "Replaced current terrain or collision")
	await RenderingServer.frame_post_draw
	check(before != terrain_pixel() and trip.world.tile(cell) == 0, "Mine failed to stay visible")
	check(terrain.publish(followup), "Late completion invalidated the current request")

func sample_frame() -> void:
	var now := Time.get_ticks_usec()
	frame_us.append(now - previous_us)
	previous_us = now

func _initialize() -> void:
	run.call_deferred()

func check(condition: bool, message: String) -> void:
	if not condition:
		printerr(message)
		failed = true

func run() -> void:
	var args := OS.get_cmdline_user_args()
	if args.size() != 4:
		printerr("Expected run|reopen, fixture path, disposable save path, report path")
		quit(2)
		return
	var fixture = JSON.parse_string(FileAccess.get_file_as_string(args[1]))
	var profile := args[0] == "profile"
	var benchmark := args[0] == "benchmark" or profile
	if benchmark:
		check(not OS.is_debug_build(), "Benchmark requires a release template")
		check(DisplayServer.window_get_size() == Vector2i(1280, 720), "Unexpected window size")
		check(DisplayServer.window_get_vsync_mode() == DisplayServer.VSYNC_ENABLED, "VSync disabled")
		# Begin at the callback that constructs and streams the initial 81 columns.
		await process_frame
		process_frame.connect(sample_frame)
		previous_us = Time.get_ticks_usec()
	trip.save_path = args[2]
	root.add_child(trip)
	trip.set_process_unhandled_input(false)
	trip.set_physics_process(false)
	var world := trip.world
	var first := Vector3i(-1, world.height(-1, 1), 1)
	var second := Vector3i(0, world.height(0, 1), 1)
	if args[0] == "reopen":
		var report = JSON.parse_string(FileAccess.get_file_as_string(args[3]))
		check(trip.can_save and world.tile(first) == 3 and world.tile(second) == 0, "Reloaded blocks differ")
		check(world.player.is_equal_approx(Vector3(report.position[0], report.position[1], report.position[2])), "Reloaded position differs")
		write_report(args[3] + ".reopen", {"inventory": world.inventory()})
	elif args[0] == "run" or args[0] == "mesh-order" or benchmark:
		var report := {"coordinates": [], "inventory_checkpoints": []}
		if profile:
			report.edits = []
		for row in fixture.coordinates:
			report.coordinates.append(world.address(row.position))
		for target in fixture.route_x:
			var arrived := false
			for tick in 550:
				await physics_frame
				var dx := float(target) + 0.5 - trip.body.position.x
				var walk := Vector3.ZERO if absf(dx) < 0.08 else Vector3(0, 0, -signf(dx))
				var elapsed := trip.move_player(walk, false, 1.0 / 60.0, profile)
				if profile:
					tick_us.append(elapsed)
				if absf(dx) < 0.08 and trip.body.is_on_floor():
					arrived = true
					break
			check(arrived and trip.terrain.chunks.size() == 81, "Failed route stop at x=%s" % target)
			if not arrived:
				quit(1)
				return
		if not benchmark:
			check(trip.persist(), "Could not commit the pre-mining baseline")
		for step in fixture.steps:
			if benchmark:
				await physics_frame
			match step.action:
				"mine":
					var cell := first if int(step.column[0]) == first.x else second
					trip.eye.look_at(Vector3(cell) + Vector3(0.5, 1, 0.5))
					if args[0] == "mesh-order":
						await check_delayed_mine(cell, cell == second)
					elif profile:
						report.edits.append(await measure_edit(false))
					else:
						trip.edit(false)
					if not benchmark:
						await physics_frame
				"retry_previous":
					world.act(int(step.intent), "mine", first)
				"craft":
					world.act(int(step.intent), "craft", Vector3i.ZERO)
				"place_inside_player":
					world.act(int(step.intent), "place", Vector3i(world.player.floor()))
				"place_in_first_mined_cell":
					trip.eye.look_at(Vector3(first) + Vector3(0.5, 0, 0.5))
					if profile:
						report.edits.append(await measure_edit(true))
					else:
						trip.edit(true)
					if not benchmark:
						await physics_frame
				"save_exit_and_reopen":
					if benchmark:
						process_frame.disconnect(sample_frame)
						report.frame_us = Array(frame_us)
						if profile:
							report.tick_us = Array(tick_us)
					check(trip.persist(), "Saving failed")
					break
			report.inventory_checkpoints.append(world.inventory())
		report.position = [world.player.x, world.player.y, world.player.z]
		write_report(args[3], report)
	else:
		check(false, "Unknown replay mode")
	quit(1 if failed else 0)

func write_report(path: String, report: Dictionary) -> void:
	var file := FileAccess.open(path, FileAccess.WRITE)
	if file == null:
		check(false, "Could not open report")
		return
	file.store_string(JSON.stringify(report))
